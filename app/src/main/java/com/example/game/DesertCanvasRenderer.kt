package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.CactusGreen
import com.example.ui.theme.CanyonBrown
import com.example.ui.theme.DesertGold
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MesaFar
import com.example.ui.theme.MesaMid
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroFlame
import com.example.ui.theme.NitroGold
import com.example.ui.theme.OuterSandDark
import com.example.ui.theme.OuterSandLight
import com.example.ui.theme.RoadDark
import com.example.ui.theme.RoadLight
import com.example.ui.theme.ShoulderDark
import com.example.ui.theme.ShoulderLight
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SunCore
import com.example.ui.theme.SunHalo
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/**
 * Reusable per-Canvas render scratch buffers eliminating ~200+ Path, FloatArray, Brush,
 * and lambda allocations every frame so 60-120 fps rendering runs with near-zero GC churn.
 */
class DesertRenderCache {
  var sliceY = FloatArray(0)
  var sliceHalfW = FloatArray(0)
  var sliceCenterX = FloatArray(0)
  var slicePerspNorm = FloatArray(0)

  val roadPath = Path()
  val mesaPath = Path()
  val dunePath = Path()
  val scratchPath = Path()
  val scratchPath2 = Path()

  val drawPool = ArrayList<RenderItem>(160)
  var drawCount = 0

  var cachedW = -1f
  var cachedH = -1f
  var cachedSunX = -1000f
  var cachedSunY = -1000f
  var skyBrush: Brush? = null
  var hazeBrush: Brush? = null
  var vignetteBrush: Brush? = null
  var sunGlowBrush: Brush? = null

  fun ensureSliceCapacity(sliceCount: Int) {
    val needed = sliceCount + 1
    if (sliceY.size < needed) {
      sliceY = FloatArray(needed)
      sliceHalfW = FloatArray(needed)
      sliceCenterX = FloatArray(needed)
      slicePerspNorm = FloatArray(needed)
    }
  }

  fun ensureBrushes(w: Float, h: Float, horizonY: Float, sunX: Float, sunY: Float) {
    if (w != cachedW || h != cachedH) {
      cachedW = w
      cachedH = h
      skyBrush =
        Brush.verticalGradient(
          0.0f to SkyZenith,
          0.52f to SkyMid,
          0.92f to SkyHorizon,
          1.0f to Color(0xFFFFEDC2),
          startY = 0f,
          endY = horizonY + 8f,
        )
      hazeBrush =
        Brush.verticalGradient(
          0.0f to SkyHorizon.copy(alpha = 0.72f),
          1.0f to Color.Transparent,
          startY = horizonY - 6f,
          endY = horizonY - 6f + h * 0.09f,
        )
      vignetteBrush =
        Brush.radialGradient(
          0.55f to Color.Transparent,
          1.0f to Color(0x28381A08),
          center = Offset(w * 0.5f, h * 0.5f),
          radius = maxOf(w, h) * 0.72f,
        )
      cachedSunX = -1000f
    }
    if (abs(sunX - cachedSunX) > 2.5f || abs(sunY - cachedSunY) > 1f) {
      cachedSunX = sunX
      cachedSunY = sunY
      sunGlowBrush =
        Brush.radialGradient(
          colors = listOf(SunCore, SunHalo.copy(alpha = 0.62f), SunHalo.copy(alpha = 0.12f), Color.Transparent),
          center = Offset(sunX, sunY),
          radius = w * 0.46f,
        )
    }
  }

  fun beginDrawList() {
    drawCount = 0
  }

  fun addRenderItem(
    type: Int,
    distKm: Float,
    laneX: Float,
    scale: Float,
    variant: Int = 0,
    obstacleKind: ObstacleKind? = null,
  ) {
    val item =
      if (drawCount < drawPool.size) {
        drawPool[drawCount]
      } else {
        RenderItem().also { drawPool.add(it) }
      }
    item.type = type
    item.distKm = distKm
    item.laneX = laneX
    item.scale = scale
    item.variant = variant
    item.obstacleKind = obstacleKind
    drawCount++
  }

  fun sortDrawListDescending() {
    // Insertion sort is nearly O(n) for mostly depth-ordered lists and allocates zero memory.
    for (i in 1 until drawCount) {
      val key = drawPool[i]
      val keyDist = key.distKm
      var j = i - 1
      while (j >= 0 && drawPool[j].distKm < keyDist) {
        drawPool[j + 1] = drawPool[j]
        j--
      }
      drawPool[j + 1] = key
    }
  }

  class RenderItem {
    var type: Int = 0 // 0=scenery, 1=prop, 2=gate, 3=ostrich
    var distKm: Float = 0f
    var laneX: Float = 0f
    var scale: Float = 1f
    var variant: Int = 0
    var obstacleKind: ObstacleKind? = null
  }
}

private val DefaultRenderCache = DesertRenderCache()
private val SunRayCos = FloatArray(8) { cos(it * 45.0 * Math.PI / 180.0).toFloat() }
private val SunRaySin = FloatArray(8) { sin(it * 45.0 * Math.PI / 180.0).toFloat() }
private val SunRayColor = Color(0x28FFF8D6)
private val HighwayDashColor = Color(0xF0FFE082)
private val HighwayEdgeColor = Color(0x88FFF6E5)
private val HighwaySheenColor = Color(0x14FFFFFF)
private val HorizonShimmerColor = Color(0x28FFF8DC)
private val CastShadowColor = Color(0x4823130A)
private val BoulderBaseColor = Color(0xFF8F4523)
private val BoulderMidColor = Color(0xFFB55E34)
private val BoulderLitColor = Color(0xFFD98752)
private val CactusHighlightColor = Color(0xFF729652)
private val SpireShadeColor = Color(0xFF8D4824)
private val SpireLitColor = Color(0xFFD57B48)

/**
 * Full-screen sunny desert 3D chase renderer for Dune Chase.
 * Renders sky, sunbeams, parallax mesas/dunes, winding S-curve highway with 3D curbs,
 * 2 km Nitro Gate archways, extruded props, cast shadows, dust motes, ostrich prey, and fox player.
 */
fun DrawScope.drawDesertChaseScene(
  engine: ChaseEngine,
  frameTimeSec: Float,
  graphicsQuality: GraphicsQuality = GraphicsQuality.FHD_1080P,
  cache: DesertRenderCache = DefaultRenderCache,
) {
  val w = size.width
  val h = size.height
  val horizonY = h * 0.42f
  val isUltraOr1080p =
    graphicsQuality == GraphicsQuality.ULTRA || graphicsQuality == GraphicsQuality.FHD_1080P
  val is1080p = graphicsQuality == GraphicsQuality.FHD_1080P

  // Camera shake offset when stumbling or firing nitro
  val shakeMag = engine.shakeIntensity * 14f
  val shakeX = if (shakeMag > 0.2f) sin(frameTimeSec * 58f) * shakeMag else 0f
  val shakeY = if (shakeMag > 0.2f) cos(frameTimeSec * 49f) * shakeMag * 0.6f else 0f

  val sunX = w * 0.72f - (engine.horizonParallax * 60f) % (w * 0.18f)
  val sunY = h * 0.17f
  cache.ensureBrushes(w, h, horizonY, sunX, sunY)

  // 1. Radiant sunny desert sky gradient (cached)
  cache.skyBrush?.let {
    drawRect(brush = it, size = Size(w, horizonY + 8f))
  }

  // 2. Radiant sun + soft rotating sunbeams
  cache.sunGlowBrush?.let {
    drawCircle(brush = it, radius = w * 0.46f, center = Offset(sunX, sunY))
  }
  if (graphicsQuality != GraphicsQuality.SMOOTH) {
    rotate(degrees = frameTimeSec * 5f, pivot = Offset(sunX, sunY)) {
      val rayWidth =
        when (graphicsQuality) {
          GraphicsQuality.FHD_1080P -> 32f
          GraphicsQuality.ULTRA -> 26f
          else -> 20f
        }
      val rayLen = w * 0.68f
      val start = Offset(sunX, sunY)
      for (i in 0 until 8) {
        drawLine(
          color = SunRayColor,
          start = start,
          end = Offset(sunX + SunRayCos[i] * rayLen, sunY + SunRaySin[i] * rayLen),
          strokeWidth = rayWidth,
        )
      }
    }
  }
  drawCircle(color = SunCore, radius = w * 0.082f, center = Offset(sunX, sunY))

  // ULTRA / 1080P volumetric solar lens-flare rings drifting along sun-to-center axis
  if (isUltraOr1080p) {
    val cx = w * 0.5f
    val cy = h * 0.48f
    val dx = cx - sunX
    val dy = cy - sunY
    drawCircle(color = SunHalo.copy(alpha = 0.24f), radius = w * 0.036f, center = Offset(sunX + dx * 0.45f, sunY + dy * 0.45f))
    drawCircle(color = NitroGold.copy(alpha = 0.16f), radius = w * 0.058f, center = Offset(sunX + dx * 0.85f, sunY + dy * 0.85f))
    drawCircle(color = NitroCyan.copy(alpha = 0.11f), radius = w * 0.024f, center = Offset(sunX + dx * 1.15f, sunY + dy * 1.15f))
    if (is1080p) {
      drawCircle(color = SunCore.copy(alpha = 0.16f), radius = w * 0.016f, center = Offset(sunX + dx * 0.65f, sunY + dy * 0.65f))
      drawCircle(color = SunHalo.copy(alpha = 0.10f), radius = w * 0.082f, center = Offset(sunX + dx * 1.38f, sunY + dy * 1.38f))
    }
  }

  // Subtle sunlit desert wisps in the blue sky
  val cloudShift = (engine.horizonParallax * 90f + frameTimeSec * 6f) % (w * 1.4f)
  drawCloudWisp(w * 0.25f - cloudShift * 0.25f, h * 0.14f, w * 0.22f)
  drawCloudWisp(w * 0.88f - cloudShift * 0.18f, h * 0.26f, w * 0.18f)

  // 3. Far sandstone mesas & rolling golden dunes
  drawParallaxMesasAndDunes(w, horizonY, engine.horizonParallax, cache)

  // Ground base fill beneath horizon
  drawRect(
    color = OuterSandLight,
    topLeft = Offset(0f, horizonY),
    size = Size(w, h - horizonY),
  )

  // 4. Pseudo-3D curved desert track geometry scaled by GraphicsQuality
  val sliceCount = graphicsQuality.sliceCount
  val maxDist = ChaseEngine.VISIBLE_HORIZON_KM
  val dz = maxDist / sliceCount
  val camBottomY = h * 1.04f + shakeY
  val perspectiveK = 0.095f
  val minPersp = 1f / (1f + maxDist / perspectiveK)

  cache.ensureSliceCapacity(sliceCount)
  val sliceY = cache.sliceY
  val sliceHalfW = cache.sliceHalfW
  val sliceCenterX = cache.sliceCenterX
  val slicePerspNorm = cache.slicePerspNorm

  var curveSlope = 0f
  var curveOffset = 0f
  val curveStrength = 3.8f
  val cameraShiftX = -engine.foxLaneX * w * 0.11f

  for (i in 0..sliceCount) {
    val z = i * dz
    val persp = 1f / (1f + z / perspectiveK)
    val perspNorm = ((persp - minPersp) / (1f - minPersp)).coerceIn(0f, 1f)
    slicePerspNorm[i] = perspNorm
    sliceY[i] = horizonY + (camBottomY - horizonY) * perspNorm
    sliceHalfW[i] = w * (0.045f + 0.50f * perspNorm.pow(1.04f))

    val worldDist = engine.foxDistanceKm + z
    val curv = engine.curveAt(worldDist)
    curveSlope += curv * dz
    curveOffset += curveSlope * dz * curveStrength
    sliceCenterX[i] = w * 0.5f + shakeX + cameraShiftX + curveOffset * w * 0.42f
  }

  // Draw slices far-to-near for crisp depth
  val bandMeters = 0.022f
  for (i in sliceCount - 1 downTo 0) {
    val yFar = sliceY[i + 1]
    val yNear = sliceY[i]
    val cxFar = sliceCenterX[i + 1]
    val cxNear = sliceCenterX[i]
    val hwFar = sliceHalfW[i + 1]
    val hwNear = sliceHalfW[i]

    val worldDist = engine.foxDistanceKm + i * dz
    val bandAlt = (floor(worldDist / bandMeters).toInt() and 1) == 0

    // Outer sunlit desert sand strip
    drawRect(
      color = if (bandAlt) OuterSandLight else OuterSandDark,
      topLeft = Offset(0f, yFar - 1f),
      size = Size(w, (yNear - yFar) + 2f),
    )

    // Raised terracotta trail shoulder
    val shFactor = 1.18f
    drawTrapezoid(
      cache.roadPath,
      cxFar, yFar, hwFar * shFactor,
      cxNear, yNear, hwNear * shFactor,
      if (bandAlt) ShoulderLight else ShoulderDark,
    )

    // Black asphalt highway surface
    drawTrapezoid(
      cache.roadPath,
      cxFar, yFar, hwFar,
      cxNear, yNear, hwNear,
      if (bandAlt) RoadLight else RoadDark,
    )

    // 1080P specular asphalt sheen along the central highway crown
    if (is1080p && bandAlt) {
      drawTrapezoid(
        cache.roadPath,
        cxFar, yFar, hwFar * 0.52f,
        cxNear, yNear, hwNear * 0.52f,
        HighwaySheenColor,
      )
    }

    // Crisp 3D outer highway lane stripes on High / Ultra / 1080P
    if (graphicsQuality != GraphicsQuality.SMOOTH) {
      val edgeStroke = if (is1080p) 3.0f else 2.0f
      drawLine(
        color = HighwayEdgeColor,
        start = Offset(cxFar - hwFar * 0.90f, yFar),
        end = Offset(cxNear - hwNear * 0.90f, yNear),
        strokeWidth = edgeStroke,
      )
      drawLine(
        color = HighwayEdgeColor,
        start = Offset(cxFar + hwFar * 0.90f, yFar),
        end = Offset(cxNear + hwNear * 0.90f, yNear),
        strokeWidth = edgeStroke,
      )
    }

    // Crisp yellow-gold highway center dashes popping on black asphalt
    if (bandAlt) {
      drawTrapezoid(
        cache.roadPath,
        cxFar, yFar, hwFar * 0.05f,
        cxNear, yNear, hwNear * 0.05f,
        HighwayDashColor,
      )
    }
  }

  // Warm heat shimmer haze band at the horizon (cached)
  cache.hazeBrush?.let {
    drawRect(
      brush = it,
      topLeft = Offset(0f, horizonY - 6f),
      size = Size(w, h * 0.09f),
    )
  }

  // ULTRA / 1080P heat-wave shimmer ribbons & golden specular horizon glow
  if (isUltraOr1080p) {
    val waveCount = if (is1080p) 3 else 2
    for (waveIdx in 0..waveCount) {
      val wy = horizonY + 12f + waveIdx * 16f
      val shimmerX = sin(frameTimeSec * 3.8f + waveIdx * 2.1f) * 28f
      drawLine(
        color = HorizonShimmerColor,
        start = Offset(w * 0.14f + shimmerX, wy),
        end = Offset(w * 0.86f + shimmerX, wy),
        strokeWidth = if (is1080p) 3.6f else 3.0f,
        cap = StrokeCap.Round,
      )
    }
  }

  // Helper to project any world point onto the curved perspective road
  fun projectX(idx: Int, frac: Float, laneX: Float): Float {
    val cx = sliceCenterX[idx] + (sliceCenterX[idx + 1] - sliceCenterX[idx]) * frac
    val hw = sliceHalfW[idx] + (sliceHalfW[idx + 1] - sliceHalfW[idx]) * frac
    return cx + laneX * hw
  }

  fun projectY(idx: Int, frac: Float): Float =
    sliceY[idx] + (sliceY[idx + 1] - sliceY[idx]) * frac

  fun projectScale(idx: Int, frac: Float): Float =
    (slicePerspNorm[idx] + (slicePerspNorm[idx + 1] - slicePerspNorm[idx]) * frac).coerceIn(0.08f, 1.3f)

  // Gather renderables into pooled value list (zero lambda / wrapper allocation per frame!)
  cache.beginDrawList()

  for (i in 0 until engine.scenery.size) {
    val item = engine.scenery[i]
    val relZ = item.distKm - engine.foxDistanceKm
    if (relZ in 0.01f..maxDist) {
      cache.addRenderItem(type = 0, distKm = item.distKm, laneX = item.side * item.offset, scale = item.scale, variant = item.variant)
    }
  }

  for (i in 0 until engine.props.size) {
    val prop = engine.props[i]
    if (prop.interacted) continue
    val relZ = prop.distKm - engine.foxDistanceKm
    if (relZ in 0.01f..maxDist) {
      cache.addRenderItem(type = 1, distKm = prop.distKm, laneX = prop.laneX, scale = 1f, obstacleKind = prop.kind)
    }
  }

  // 2 km Nitro Gate archways!
  val firstGate = (floor(engine.foxDistanceKm / ChaseEngine.NITRO_INTERVAL_KM).toInt() + 1).coerceAtLeast(1)
  for (gateIdx in firstGate..firstGate + 1) {
    val gateDistKm = gateIdx * ChaseEngine.NITRO_INTERVAL_KM
    val relZ = gateDistKm - engine.foxDistanceKm
    if (relZ in 0.01f..maxDist) {
      cache.addRenderItem(type = 2, distKm = gateDistKm, laneX = 0f, scale = 1f)
    }
  }

  // Ostrich prey projected right onto the winding curve!
  val ostrichDist = engine.ostrichDistanceKm
  val clampedOstrichRelZ = (ostrichDist - engine.foxDistanceKm).coerceIn(0.03f, maxDist - 0.01f)
  val ostrichRenderDist = engine.foxDistanceKm + clampedOstrichRelZ
  val ostrichLane = engine.ostrichLaneAt(ostrichDist)
  cache.addRenderItem(type = 3, distKm = ostrichRenderDist, laneX = ostrichLane, scale = 1f)

  cache.sortDrawListDescending()
  for (i in 0 until cache.drawCount) {
    val item = cache.drawPool[i]
    val relZ = item.distKm - engine.foxDistanceKm
    if (relZ < 0.008f || relZ > maxDist) continue
    val idxF = relZ / dz
    val idx = idxF.toInt().coerceIn(0, sliceCount - 1)
    val frac = idxF - idx
    val y = projectY(idx, frac)
    val pScale = projectScale(idx, frac)
    when (item.type) {
      0 -> drawSceneryItem(projectX(idx, frac, item.laneX), y, pScale * item.scale, item.variant, is1080p, cache.scratchPath)
      1 -> item.obstacleKind?.let { drawTrackProp(projectX(idx, frac, item.laneX), y, pScale, it, frameTimeSec, is1080p, cache.scratchPath, cache.scratchPath2) }
      2 -> {
        val lx = projectX(idx, frac, -1.08f)
        val rx = projectX(idx, frac, 1.08f)
        drawNitroGateArch(lx, y, rx, y, pScale, frameTimeSec, is1080p, cache.scratchPath)
      }
      3 ->
        drawOstrichRunner(
          centerX = projectX(idx, frac, item.laneX),
          footY = y,
          scale = (pScale * 2.15f).coerceIn(0.48f, 2.55f),
          stridePhase = engine.ostrichStridePhase,
          speedKmh = engine.ostrichSpeedKmh,
          curveLean = engine.curveAt(ostrichDist),
          showBeacon = engine.gapMeters > 420f,
          showPounceRing = engine.gapMeters <= 95f,
          isBoostActive = engine.isOstrichBoostActive,
          scratchPath = cache.scratchPath,
        )
    }
  }

  // 5. Sand, gold feather, rock, and nitro particles
  for (p in engine.particles) {
    val alpha = (1f - p.age / p.life).coerceIn(0f, 1f)
    val px = p.x * w
    val py = p.y * h
    val r = p.radius * (0.7f + 0.6f * (p.age / p.life))
    val col =
      when (p.kind) {
        ParticleKind.SAND -> Color(0xFFEFC98A).copy(alpha = alpha * 0.62f)
        ParticleKind.NITRO -> if ((p.age * 20f).toInt() % 2 == 0) NitroCyan.copy(alpha = alpha * 0.9f) else NitroGold.copy(alpha = alpha * 0.9f)
        ParticleKind.GOLD -> DesertGold.copy(alpha = alpha)
        ParticleKind.ROCK -> CanyonBrown.copy(alpha = alpha * 0.85f)
        ParticleKind.DIAMOND -> NitroCyan.copy(alpha = alpha)
      }
    drawCircle(color = col, radius = r, center = Offset(px, py))
  }

  // 6. Fox player in foreground chase camera!
  val foxIdxF = (0.055f / dz)
  val foxIdx = foxIdxF.toInt().coerceIn(0, sliceCount - 1)
  val foxX = projectX(foxIdx, foxIdxF - foxIdx, engine.foxLaneX)
  val foxY = h * 0.875f + shakeY * 0.45f
  drawFoxRunner(
    centerX = foxX,
    footY = foxY,
    scale = (w / 235f).coerceIn(1.52f, 2.30f),
    stridePhase = engine.foxStridePhase,
    leanAngleRad = engine.foxLeanAngle,
    isNitroActive = engine.isNitroActive,
    isSlipstreaming = engine.slipstreaming,
    isStumbled = engine.isStumbled,
    scratchPath = cache.scratchPath,
    scratchPath2 = cache.scratchPath2,
  )

  // Ambient sunlit dust motes floating across the canyon light beams
  if (graphicsQuality != GraphicsQuality.SMOOTH) {
    val moteCount =
      when (graphicsQuality) {
        GraphicsQuality.FHD_1080P -> 26
        GraphicsQuality.ULTRA -> 18
        else -> 9
      }
    for (m in 0 until moteCount) {
      val mx = ((m * 0.173f + frameTimeSec * 0.04f * (1f + (m % 3) * 0.3f)) % 1f) * w
      val my = ((m * 0.241f + sin(frameTimeSec * 1.4f + m) * 0.03f) % 0.78f).coerceAtLeast(0.05f) * h
      val mr = 2.0f + (m % 3) * 1.4f
      val alpha = 0.22f + 0.18f * abs(sin(frameTimeSec * 2.2f + m))
      drawCircle(color = SunCore.copy(alpha = alpha), radius = mr, center = Offset(mx, my))
    }
  }

  // 7. Nitro speed lines & golden burst flash
  if (engine.isNitroActive) {
    for (i in 0 until 14) {
      val angle = (i * (360f / 14f) + frameTimeSec * 40f) * Math.PI.toFloat() / 180f
      val inner = w * (0.34f + ((i * 37) % 10) * 0.015f)
      val outer = w * 0.86f
      drawLine(
        color = if (i % 2 == 0) NitroCyan.copy(alpha = 0.42f) else NitroGold.copy(alpha = 0.36f),
        start = Offset(w * 0.5f + cos(angle) * inner, h * 0.46f + sin(angle) * inner * 1.1f),
        end = Offset(w * 0.5f + cos(angle) * outer, h * 0.46f + sin(angle) * outer * 1.1f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round,
      )
    }
  }
  if (engine.nitroFlashAlpha > 0.02f) {
    drawRect(
      color = NitroCyan.copy(alpha = engine.nitroFlashAlpha * 0.22f),
      size = Size(w, h),
    )
  }
  // Subtle warm sunlit vignette framing the desert vista on ULTRA / 1080P (cached)
  if (isUltraOr1080p) {
    cache.vignetteBrush?.let {
      drawRect(brush = it, size = Size(w, h))
    }
  }
}

private fun DrawScope.drawTrapezoid(
  path: Path,
  cxFar: Float,
  yFar: Float,
  hwFar: Float,
  cxNear: Float,
  yNear: Float,
  hwNear: Float,
  color: Color,
) {
  path.reset()
  path.moveTo(cxFar - hwFar, yFar - 0.8f)
  path.lineTo(cxFar + hwFar, yFar - 0.8f)
  path.lineTo(cxNear + hwNear, yNear + 0.8f)
  path.lineTo(cxNear - hwNear, yNear + 0.8f)
  path.close()
  drawPath(path, color = color)
}

private fun DrawScope.drawCloudWisp(cx: Float, cy: Float, width: Float) {
  drawOval(
    color = Color(0x52FFFFFF),
    topLeft = Offset(cx - width * 0.5f, cy),
    size = Size(width, width * 0.16f),
  )
  drawOval(
    color = Color(0x45FFFFFF),
    topLeft = Offset(cx - width * 0.28f, cy - width * 0.07f),
    size = Size(width * 0.55f, width * 0.18f),
  )
}

private fun DrawScope.drawParallaxMesasAndDunes(
  w: Float,
  horizonY: Float,
  parallax: Float,
  cache: DesertRenderCache,
) {
  // Distant sandstone mesas
  val mesaShift = (parallax * 140f) % w
  val mesaPath =
    cache.mesaPath.apply {
      reset()
      moveTo(-w, horizonY)
      for (rep in -1..2) {
        val ox = rep * w - mesaShift
        lineTo(ox + w * 0.06f, horizonY - 26f)
        lineTo(ox + w * 0.14f, horizonY - 68f)
        lineTo(ox + w * 0.30f, horizonY - 68f)
        lineTo(ox + w * 0.37f, horizonY - 22f)
        lineTo(ox + w * 0.52f, horizonY - 14f)
        lineTo(ox + w * 0.59f, horizonY - 52f)
        lineTo(ox + w * 0.72f, horizonY - 52f)
        lineTo(ox + w * 0.78f, horizonY - 18f)
        lineTo(ox + w * 1.0f, horizonY)
      }
      close()
    }
  drawPath(mesaPath, color = MesaFar)

  // Midground rolling golden sand dunes
  val duneShift = (parallax * 260f) % w
  val dunePath =
    cache.dunePath.apply {
      reset()
      moveTo(-w, horizonY + 4f)
      val steps = 32
      val stepW = (w * 3f) / steps
      for (i in 0..steps) {
        val x = -w + i * stepW
        val wave =
          sin((x + duneShift) / w * Math.PI * 2.0).toFloat() * 18f +
            cos((x + duneShift) / w * Math.PI * 4.0).toFloat() * 8f
        lineTo(x, horizonY - 18f + wave)
      }
      lineTo(w * 2f, horizonY + 10f)
      close()
    }
  drawPath(dunePath, color = MesaMid.copy(alpha = 0.75f))
}

private fun DrawScope.drawNitroGateArch(
  leftX: Float,
  leftY: Float,
  rightX: Float,
  rightY: Float,
  s: Float,
  frameTimeSec: Float,
  is1080p: Boolean,
  scratchPath: Path,
) {
  val archH = 225f * s
  val poleW = (16f * s).coerceAtLeast(4f)
  val pulse = 0.72f + 0.28f * sin(frameTimeSec * 8f)

  // Directional cast ground shadow across the black highway on 1080P
  if (is1080p) {
    drawOval(
      color = CastShadowColor,
      topLeft = Offset(leftX - poleW * 0.4f, leftY - 4f * s),
      size = Size((rightX - leftX + poleW).coerceAtLeast(8f), 14f * s),
    )
  }

  // Left & right 3D desert timber posts with sunlit highlight bevel
  drawRoundRect(
    color = CanyonBrown,
    topLeft = Offset(leftX - poleW * 0.5f, leftY - archH),
    size = Size(poleW, archH),
    cornerRadius = CornerRadius(poleW * 0.4f, poleW * 0.4f),
  )
  drawRoundRect(
    color = CanyonBrown,
    topLeft = Offset(rightX - poleW * 0.5f, rightY - archH),
    size = Size(poleW, archH),
    cornerRadius = CornerRadius(poleW * 0.4f, poleW * 0.4f),
  )
  if (is1080p) {
    drawRect(
      color = DesertGold.copy(alpha = 0.35f),
      topLeft = Offset(leftX - poleW * 0.35f, leftY - archH),
      size = Size(poleW * 0.25f, archH),
    )
    drawRect(
      color = DesertGold.copy(alpha = 0.35f),
      topLeft = Offset(rightX - poleW * 0.35f, rightY - archH),
      size = Size(poleW * 0.25f, archH),
    )
  }

  // Enlarged glowing overhead NITRO banner beam
  val bannerH = (42f * s).coerceAtLeast(12f)
  val bannerPath =
    scratchPath.apply {
      reset()
      moveTo(leftX - poleW * 0.5f, leftY - archH)
      lineTo(rightX + poleW * 0.5f, rightY - archH)
      lineTo(rightX + poleW * 0.5f, rightY - archH + bannerH)
      lineTo(leftX - poleW * 0.5f, leftY - archH + bannerH)
      close()
    }
  drawPath(
    bannerPath,
    brush =
      Brush.horizontalGradient(
        colors = listOf(NitroBlue, NitroCyan, NitroGold, NitroCyan, NitroBlue),
        startX = leftX,
        endX = rightX,
      ),
  )
  drawPath(bannerPath, color = Color.White.copy(alpha = pulse), style = Stroke(width = (3.0f * s).coerceAtLeast(1.2f)))

  // Larger glowing energy beacons on top of each pole
  drawCircle(
    color = NitroCyan.copy(alpha = pulse),
    radius = (18f * s).coerceAtLeast(4.5f),
    center = Offset(leftX, leftY - archH),
  )
  drawCircle(
    color = NitroCyan.copy(alpha = pulse),
    radius = (18f * s).coerceAtLeast(4.5f),
    center = Offset(rightX, rightY - archH),
  )
}

private fun DrawScope.drawTrackProp(
  x: Float,
  y: Float,
  scale: Float,
  kind: ObstacleKind,
  frameTimeSec: Float,
  is1080p: Boolean,
  scratchPath: Path,
  scratchPath2: Path,
) {
  val s = scale
  when (kind) {
    ObstacleKind.BOULDER -> {
      drawOval(
        color = CastShadowColor,
        topLeft = Offset(x - 36f * s, y - 5f * s),
        size = Size(76f * s, 14f * s),
      )
      val rock =
        scratchPath.apply {
          reset()
          moveTo(x - 28f * s, y)
          lineTo(x - 22f * s, y - 28f * s)
          lineTo(x - 4f * s, y - 42f * s)
          lineTo(x + 20f * s, y - 26f * s)
          lineTo(x + 28f * s, y)
          close()
        }
      drawPath(rock, color = BoulderMidColor)
      // 3D shaded right face
      val shaded =
        scratchPath2.apply {
          reset()
          moveTo(x - 4f * s, y - 42f * s)
          lineTo(x + 20f * s, y - 26f * s)
          lineTo(x + 28f * s, y)
          lineTo(x + 4f * s, y)
          close()
        }
      drawPath(shaded, color = BoulderBaseColor)
      // 3D sunlit left rock facet
      val facet =
        scratchPath2.apply {
          reset()
          moveTo(x - 22f * s, y - 28f * s)
          lineTo(x - 4f * s, y - 42f * s)
          lineTo(x + 6f * s, y - 16f * s)
          lineTo(x - 14f * s, y - 10f * s)
          close()
        }
      drawPath(facet, color = BoulderLitColor)
      drawPath(rock, color = EspressoInk.copy(alpha = 0.25f), style = Stroke(width = (if (is1080p) 2.4f else 2f) * s.coerceAtLeast(0.5f)))
    }
    ObstacleKind.CACTUS -> {
      drawOval(
        color = CastShadowColor,
        topLeft = Offset(x - 20f * s, y - 4f * s),
        size = Size(44f * s, 10f * s),
      )
      val trunkW = 14f * s
      val trunkH = 62f * s
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - trunkW * 0.5f, y - trunkH),
        size = Size(trunkW, trunkH),
        cornerRadius = CornerRadius(trunkW * 0.5f, trunkW * 0.5f),
      )
      // Arms
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 22f * s, y - 44f * s),
        size = Size(16f * s, 10f * s),
        cornerRadius = CornerRadius(5f * s, 5f * s),
      )
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 22f * s, y - 58f * s),
        size = Size(9f * s, 20f * s),
        cornerRadius = CornerRadius(4.5f * s, 4.5f * s),
      )
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x + 6f * s, y - 34f * s),
        size = Size(16f * s, 10f * s),
        cornerRadius = CornerRadius(5f * s, 5f * s),
      )
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x + 13f * s, y - 49f * s),
        size = Size(9f * s, 22f * s),
        cornerRadius = CornerRadius(4.5f * s, 4.5f * s),
      )
      if (is1080p) {
        // Sunlit 3D cylindrical rim highlight
        drawRoundRect(
          color = CactusHighlightColor,
          topLeft = Offset(x - trunkW * 0.34f, y - trunkH + 4f * s),
          size = Size(trunkW * 0.28f, trunkH - 8f * s),
          cornerRadius = CornerRadius(trunkW * 0.2f, trunkW * 0.2f),
        )
      }
    }
    ObstacleKind.FEATHER -> {
      val hover = sin(frameTimeSec * 5f + x * 0.05f) * 8f * s
      // Golden shimmer halo
      drawCircle(
        color = NitroGold.copy(alpha = 0.36f),
        radius = (26f * s).coerceAtLeast(6f),
        center = Offset(x, y - 36f * s + hover),
      )
      rotate(degrees = sin(frameTimeSec * 3.5f) * 18f, pivot = Offset(x, y - 36f * s + hover)) {
        val feather =
          scratchPath.apply {
            reset()
            moveTo(x, y - 16f * s + hover)
            quadraticTo(x - 16f * s, y - 34f * s + hover, x, y - 58f * s + hover)
            quadraticTo(x + 16f * s, y - 34f * s + hover, x, y - 16f * s + hover)
            close()
          }
        drawPath(feather, color = NitroGold)
        drawPath(feather, color = NitroFlame, style = Stroke(width = (2f * s).coerceAtLeast(1f)))
        drawLine(
          color = Color.White,
          start = Offset(x, y - 18f * s + hover),
          end = Offset(x, y - 52f * s + hover),
          strokeWidth = (2.2f * s).coerceAtLeast(1f),
        )
      }
    }
    ObstacleKind.COIN -> {
      val hover = sin(frameTimeSec * 6f + x * 0.04f) * 8f * s
      val spinX = 0.42f + 0.58f * kotlin.math.abs(cos(frameTimeSec * 4.2f + y * 0.03f))
      val cy = y - 48f * s + hover
      val r = (36f * s).coerceAtLeast(9f)
      // Warm ground shadow
      drawOval(
        color = Color(0x45000000),
        topLeft = Offset(x - 26f * s, y - 5f * s),
        size = Size(52f * s, 12f * s),
      )
      // Radiant halo
      drawCircle(
        color = NitroGold.copy(alpha = 0.42f),
        radius = r * 1.48f,
        center = Offset(x, cy),
      )
      // 3D extruded coin rim edge thickness during spin
      if (is1080p) {
        drawOval(
          color = Color(0xFFB36D0D),
          topLeft = Offset(x - r * spinX + 5f * s, cy - r),
          size = Size(r * 2f * spinX, r * 2f),
        )
      }
      // Enlarged spinning gold coin disc
      drawOval(
        color = Color(0xFFD98E16),
        topLeft = Offset(x - r * spinX, cy - r),
        size = Size(r * 2f * spinX, r * 2f),
      )
      drawOval(
        color = NitroGold,
        topLeft = Offset(x - r * 0.82f * spinX, cy - r * 0.82f),
        size = Size(r * 1.64f * spinX, r * 1.64f),
      )
      // Crisp inner shine stripe
      drawOval(
        color = Color(0xFFFFF8D0),
        topLeft = Offset(x - r * 0.34f * spinX, cy - r * 0.5f),
        size = Size(r * 0.5f * spinX, r * 0.9f),
      )
    }
    ObstacleKind.DIAMOND -> {
      val hover = sin(frameTimeSec * 5f + x * 0.03f) * 12f * s
      val cy = y - 60f * s + hover
      val rw = (38f * s).coerceAtLeast(10f)
      val rh = (48f * s).coerceAtLeast(13f)
      val pulse = 0.72f + 0.28f * sin(frameTimeSec * 7f)
      // Cool cyan shadow & radiant halo
      drawOval(
        color = NitroBlue.copy(alpha = 0.38f),
        topLeft = Offset(x - 32f * s, y - 6f * s),
        size = Size(64f * s, 15f * s),
      )
      drawCircle(
        color = NitroCyan.copy(alpha = 0.42f * pulse),
        radius = rw * 1.85f,
        center = Offset(x, cy),
      )
      // Faceted diamond crystal silhouette
      val gemPath =
        scratchPath.apply {
          reset()
          moveTo(x, cy - rh)
          lineTo(x + rw, cy - rh * 0.15f)
          lineTo(x, cy + rh * 0.95f)
          lineTo(x - rw, cy - rh * 0.15f)
          close()
        }
      drawPath(
        path = gemPath,
        brush =
          Brush.linearGradient(
            colors = listOf(Color.White, NitroCyan, NitroBlue),
            start = Offset(x - rw, cy - rh),
            end = Offset(x + rw, cy + rh),
          ),
      )
      // Upper left bright facet highlight
      val topFacet =
        scratchPath2.apply {
          reset()
          moveTo(x, cy - rh)
          lineTo(x - rw * 0.45f, cy - rh * 0.15f)
          lineTo(x, cy - rh * 0.02f)
          lineTo(x + rw * 0.45f, cy - rh * 0.15f)
          close()
        }
      drawPath(topFacet, color = Color.White.copy(alpha = 0.85f))
      drawPath(
        gemPath,
        color = Color.White.copy(alpha = 0.9f),
        style = Stroke(width = (2.2f * s).coerceAtLeast(1f)),
      )
    }
  }
}

private fun DrawScope.drawSceneryItem(
  x: Float,
  y: Float,
  scale: Float,
  variant: Int,
  is1080p: Boolean,
  scratchPath: Path,
) {
  val s = scale.coerceIn(0.14f, 1.5f)
  when (variant) {
    0 -> {
      // Classic savanna flat-top acacia tree
      drawOval(
        color = Color(0x30432616),
        topLeft = Offset(x - 42f * s, y - 6f * s),
        size = Size(84f * s, 14f * s),
      )
      drawLine(
        color = Color(0xFF5A3722),
        start = Offset(x, y),
        end = Offset(x - 4f * s, y - 78f * s),
        strokeWidth = (9f * s).coerceAtLeast(2f),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFF5A3722),
        start = Offset(x - 2f * s, y - 48f * s),
        end = Offset(x + 26f * s, y - 76f * s),
        strokeWidth = (5f * s).coerceAtLeast(1.4f),
      )
      drawOval(
        color = Color(0xFF607740),
        topLeft = Offset(x - 62f * s, y - 96f * s),
        size = Size(124f * s, 26f * s),
      )
      drawOval(
        color = Color(0xFF7D9252),
        topLeft = Offset(x - 44f * s, y - 102f * s),
        size = Size(84f * s, 18f * s),
      )
    }
    1 -> {
      // Tall saguaro cactus
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 8f * s, y - 82f * s),
        size = Size(16f * s, 82f * s),
        cornerRadius = CornerRadius(8f * s, 8f * s),
      )
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 26f * s, y - 60f * s),
        size = Size(20f * s, 12f * s),
        cornerRadius = CornerRadius(6f * s, 6f * s),
      )
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 26f * s, y - 78f * s),
        size = Size(11f * s, 28f * s),
        cornerRadius = CornerRadius(5f * s, 5f * s),
      )
      if (is1080p) {
        drawRoundRect(
          color = CactusHighlightColor,
          topLeft = Offset(x - 5.5f * s, y - 78f * s),
          size = Size(4.2f * s, 74f * s),
          cornerRadius = CornerRadius(2f * s, 2f * s),
        )
      }
    }
    2 -> {
      // Red sandstone spire with 3D sunlit & shaded facets
      val spire =
        scratchPath.apply {
          reset()
          moveTo(x - 34f * s, y)
          lineTo(x - 16f * s, y - 92f * s)
          lineTo(x + 8f * s, y - 96f * s)
          lineTo(x + 32f * s, y)
          close()
        }
      drawPath(spire, color = if (is1080p) SpireShadeColor else Color(0xFFBA6536))
      if (is1080p) {
        val lit =
          scratchPath.apply {
            reset()
            moveTo(x - 34f * s, y)
            lineTo(x - 16f * s, y - 92f * s)
            lineTo(x + 2f * s, y - 94f * s)
            lineTo(x + 2f * s, y)
            close()
          }
        drawPath(lit, color = SpireLitColor)
      }
    }
    else -> {
      // Dry desert scrub bush
      drawOval(
        color = Color(0xFF839158),
        topLeft = Offset(x - 24f * s, y - 20f * s),
        size = Size(48f * s, 24f * s),
      )
      drawOval(
        color = Color(0xFF9AA76B),
        topLeft = Offset(x - 14f * s, y - 26f * s),
        size = Size(28f * s, 18f * s),
      )
    }
  }
}
