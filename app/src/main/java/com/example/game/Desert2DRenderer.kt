package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.theme.FoxCream
import com.example.ui.theme.FoxRusset
import com.example.ui.theme.FoxShadow
import com.example.ui.theme.FoxTip
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroFlame
import com.example.ui.theme.NitroGold
import com.example.ui.theme.OstrichCharcoal
import com.example.ui.theme.OstrichIvory
import com.example.ui.theme.OstrichSkin
import com.example.ui.theme.OuterSandDark
import com.example.ui.theme.OuterSandLight
import com.example.ui.theme.RoadDark
import com.example.ui.theme.RoadLight
import com.example.ui.theme.ShoulderDark
import com.example.ui.theme.ShoulderLight
import com.example.ui.theme.SunCore
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private val SandRippleColor = Color(0x28A96B2C)
private val RoadEdgeLineColor = Color(0x88FFF6E5)
private val RoadCenterDashColor = Color(0xF0FFE082)
private val Shadow2DColor = Color(0x4623130A)
private val RockBodyColor = Color(0xFFA0512D)
private val RockLitColor = Color(0xFFD08350)
private val AcaciaCanopyDark = Color(0xFF566E36)
private val AcaciaCanopyLight = Color(0xFF7B944F)
private val ShrubDark = Color(0xFF76874E)
private val ShrubLight = Color(0xFF97A766)
private val SpireBodyColor = Color(0xFFBA6536)
private val SpireLitColor = Color(0xFFD88450)
private val CoinRimColor = Color(0xFFD98E16)
private val CoinShineColor = Color(0xFFFFF8D0)
private val Vignette2DColor = Color(0x22381A08)
private val Vignette2DFallbackColor = Vignette2DColor.copy(alpha = 0.06f)
private val SandDarkBandColor = OuterSandDark.copy(alpha = 0.52f)
private val RoadShadow2DColor = Shadow2DColor.copy(alpha = 0.24f)
private val AsphaltSheen2DColor = Color(0x0DFFFFFF)
private val ParticleSand2D = Color(0xFFEFC98A)
private val NitroLineCyan2D = NitroCyan.copy(alpha = 0.45f)
private val NitroLineGold2D = NitroGold.copy(alpha = 0.38f)
private val RockOutline2DColor = EspressoInk.copy(alpha = 0.28f)
private val CactusTopMid = Color(0xFF6B8F4E)
private val CactusTopLit = Color(0xFF8AB068)
private val AcaciaLeafLit2D = Color(0xFF9AB466)
private val FeatherHalo2DColor = NitroGold.copy(alpha = 0.35f)
private val CoinHalo2DColor = NitroGold.copy(alpha = 0.34f)
private val DiamondShadow2DColor = NitroBlue.copy(alpha = 0.32f)
private val DiamondShine2DColor = Color(0xE0FFFFFF)
private val SoftShadow2DColor = Shadow2DColor.copy(alpha = 0.28f)
private val PounceRing2DColor = NitroGold.copy(alpha = 0.65f)
private val OstrichBeacon2DColor = NitroFlame.copy(alpha = 0.45f)
private val OstrichBoostHalo2DColor = NitroFlame.copy(alpha = 0.36f)
private val OstrichBeak2DColor = Color(0xFFE5A444)
private val SlipstreamArc2DColor = Color(0x8800E5FF)
private val NitroFlameCyan2DColor = NitroCyan.copy(alpha = 0.85f)
private val FoxStumbled2DColor = Color(0xFFB33828)
private val FoxGoggleCyan2DColor = NitroCyan.copy(alpha = 0.85f)

/**
 * Crisp zero-allocation top-down 2D desert highway arcade renderer.
 * Uses the exact same ChaseEngine coordinates, S-curves, collectibles, and Nitro Gates
 * so switching between 2D and 3D works instantaneously mid-hunt.
 */
fun DrawScope.drawDesertChase2DScene(
  engine: ChaseEngine,
  frameTimeSec: Float,
  graphicsQuality: GraphicsQuality = GraphicsQuality.FHD_1080P,
  cache: DesertRenderCache,
) {
  val w = size.width
  val h = size.height
  val isHighRes = graphicsQuality == GraphicsQuality.ULTRA || graphicsQuality == GraphicsQuality.FHD_1080P
  val is1080p = graphicsQuality == GraphicsQuality.FHD_1080P

  val shakeMag = engine.shakeIntensity * 12f
  val shakeX = if (shakeMag > 0.2f) sin(frameTimeSec * 58f) * shakeMag else 0f
  val shakeY = if (shakeMag > 0.2f) cos(frameTimeSec * 49f) * shakeMag * 0.6f else 0f

  val visibleKm = ChaseEngine.VISIBLE_HORIZON_KM * 0.72f
  val sliceCount =
    when (graphicsQuality) {
      GraphicsQuality.SMOOTH -> 28
      GraphicsQuality.HIGH -> 42
      GraphicsQuality.ULTRA -> 56
      GraphicsQuality.FHD_1080P -> 72
    }
  val dz = visibleKm / sliceCount
  val roadHalfW = (w * 0.285f).coerceIn(110f, 260f)
  val foxScreenY = h * 0.80f + shakeY * 0.5f
  val topY = -h * 0.04f
  val trackSpanY = foxScreenY - topY
  val cameraShiftX = -engine.foxLaneX * w * 0.09f

  cache.ensureSliceCapacity(sliceCount)
  val sliceY = cache.sliceY
  val sliceCenterX = cache.sliceCenterX
  val sliceHalfW = cache.sliceHalfW

  var curveSlope = 0f
  var curveOffset = 0f
  val curveStrength = 2.65f
  val baseDist = engine.foxDistanceKm - 0.04f

  for (i in 0..sliceCount) {
    val relZ = i * dz
    val t = relZ / visibleKm
    sliceY[i] = (h * 1.04f) - t * (h * 1.08f)
    sliceHalfW[i] = roadHalfW

    val worldDist = baseDist + relZ
    val curv = engine.curveAt(worldDist)
    curveSlope += curv * dz
    curveOffset += curveSlope * dz * curveStrength
    sliceCenterX[i] = w * 0.5f + shakeX + cameraShiftX + curveOffset * w * 0.36f
  }

  // 1. Sunlit golden desert floor + scrolling wind-blown dune ripples
  drawRect(color = OuterSandLight, size = Size(w, h))
  val bandMeters = 0.025f
  for (i in sliceCount - 1 downTo 0) {
    val yFar = sliceY[i + 1]
    val yNear = sliceY[i]
    val worldDist = baseDist + i * dz
    val bandAlt = (floor(worldDist / bandMeters).toInt() and 1) == 0
    if (!bandAlt) {
      drawRect(
        color = SandDarkBandColor,
        topLeft = Offset(0f, yFar - 0.6f),
        size = Size(w, (yNear - yFar) + 1.2f),
      )
    }
    if (isHighRes && (i % 4 == 0)) {
      val rippleOffset = sin(worldDist * 26f) * 24f
      drawLine(
        color = SandRippleColor,
        start = Offset(w * 0.04f + rippleOffset, yNear),
        end = Offset(w * 0.24f + rippleOffset, yNear - 4f),
        strokeWidth = if (is1080p) 3.2f else 2.2f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = SandRippleColor,
        start = Offset(w * 0.76f - rippleOffset, yNear + 3f),
        end = Offset(w * 0.96f - rippleOffset, yNear - 2f),
        strokeWidth = if (is1080p) 3.2f else 2.2f,
        cap = StrokeCap.Round,
      )
    }
  }

  // 2. Winding top-down black asphalt highway with raised curbs & crisp lane markings
  for (i in sliceCount - 1 downTo 0) {
    val yFar = sliceY[i + 1]
    val yNear = sliceY[i]
    val cxFar = sliceCenterX[i + 1]
    val cxNear = sliceCenterX[i]
    val hw = roadHalfW
    val worldDist = baseDist + i * dz
    val bandAlt = (floor(worldDist / 0.020f).toInt() and 1) == 0

    // Soft curb drop shadow on sand (1080p / High+)
    if (graphicsQuality != GraphicsQuality.SMOOTH) {
      drawQuad2D(
        cache.roadPath,
        cxFar + 6f, yFar, hw * 1.18f,
        cxNear + 6f, yNear, hw * 1.18f,
        RoadShadow2DColor,
      )
    }

    // Terracotta shoulder curb
    drawQuad2D(
      cache.roadPath,
      cxFar, yFar, hw * 1.15f,
      cxNear, yNear, hw * 1.15f,
      if (bandAlt) ShoulderLight else ShoulderDark,
    )

    // Black asphalt surface
    drawQuad2D(
      cache.roadPath,
      cxFar, yFar, hw,
      cxNear, yNear, hw,
      if (bandAlt) RoadLight else RoadDark,
    )

    // Subtle specular asphalt center strip on 1080p FHD
    if (is1080p && bandAlt) {
      drawQuad2D(
        cache.roadPath,
        cxFar, yFar, hw * 0.56f,
        cxNear, yNear, hw * 0.56f,
        AsphaltSheen2DColor,
      )
    }

    // Crisp outer highway shoulder stripes
    val edgeOff = hw * 0.90f
    drawLine(
      color = RoadEdgeLineColor,
      start = Offset(cxFar - edgeOff, yFar),
      end = Offset(cxNear - edgeOff, yNear),
      strokeWidth = if (is1080p) 3.4f else 2.4f,
    )
    drawLine(
      color = RoadEdgeLineColor,
      start = Offset(cxFar + edgeOff, yFar),
      end = Offset(cxNear + edgeOff, yNear),
      strokeWidth = if (is1080p) 3.4f else 2.4f,
    )

    // Dashed yellow centerline popping on black asphalt
    if (bandAlt) {
      drawQuad2D(
        cache.roadPath,
        cxFar, yFar, hw * 0.042f,
        cxNear, yNear, hw * 0.042f,
        RoadCenterDashColor,
      )
    }
  }

  // Projection helper onto the curved top-down road
  fun project2DX(relZ: Float, laneX: Float): Float {
    val idxF = ((relZ + 0.04f) / dz).coerceIn(0f, (sliceCount - 1).toFloat())
    val idx = idxF.toInt().coerceIn(0, sliceCount - 1)
    val frac = idxF - idx
    val cx = sliceCenterX[idx] + (sliceCenterX[idx + 1] - sliceCenterX[idx]) * frac
    return cx + laneX * roadHalfW
  }

  fun project2DY(relZ: Float): Float {
    val t = ((relZ + 0.04f) / visibleKm)
    return (h * 1.04f) - t * (h * 1.08f)
  }

  val unitScale = (roadHalfW / 128f).coerceIn(0.88f, 1.85f)

  // 3. Roadside scenery (top-down acacia canopies, saguaro tops, sandstone spires, shrubs)
  for (i in 0 until engine.scenery.size) {
    val item = engine.scenery[i]
    val relZ = item.distKm - engine.foxDistanceKm
    if (relZ in -0.05f..visibleKm) {
      val sx = project2DX(relZ, item.side * item.offset)
      val sy = project2DY(relZ)
      drawScenery2D(sx, sy, unitScale * item.scale, item.variant, is1080p, cache.scratchPath)
    }
  }

  // 4. 2 km Nitro Gate banners across the top-down highway
  val firstGate = (floor(engine.foxDistanceKm / ChaseEngine.NITRO_INTERVAL_KM).toInt() + 1).coerceAtLeast(1)
  for (gateIdx in firstGate..firstGate + 1) {
    val gateDistKm = gateIdx * ChaseEngine.NITRO_INTERVAL_KM
    val relZ = gateDistKm - engine.foxDistanceKm
    if (relZ in -0.04f..visibleKm) {
      val lx = project2DX(relZ, -1.08f)
      val rx = project2DX(relZ, 1.08f)
      val gy = project2DY(relZ)
      drawNitroGate2D(lx, rx, gy, unitScale, frameTimeSec, is1080p)
    }
  }

  // 5. Track props (boulders, cacti, feathers, spinning coins, diamonds)
  for (i in 0 until engine.props.size) {
    val prop = engine.props[i]
    if (prop.interacted) continue
    val relZ = prop.distKm - engine.foxDistanceKm
    if (relZ in -0.04f..visibleKm) {
      val px = project2DX(relZ, prop.laneX)
      val py = project2DY(relZ)
      drawProp2D(px, py, unitScale, prop.kind, frameTimeSec, is1080p, cache.scratchPath, cache.scratchPath2)
    }
  }

  // 6. Top-down sprinting Ostrich prey
  val ostrichRelZ = (engine.ostrichDistanceKm - engine.foxDistanceKm).coerceIn(0.02f, visibleKm - 0.04f)
  val ostLane = engine.ostrichLaneAt(engine.ostrichDistanceKm)
  val ostX = project2DX(ostrichRelZ, ostLane)
  val ostY = project2DY(ostrichRelZ).coerceIn(h * 0.14f, foxScreenY - 82f * unitScale)
  drawOstrich2D(
    cx = ostX,
    cy = ostY,
    scale = unitScale * 1.18f,
    stridePhase = engine.ostrichStridePhase,
    isBoostActive = engine.isOstrichBoostActive,
    showPounceRing = engine.gapMeters <= 95f,
    showBeacon = engine.gapMeters > 420f,
    scratchPath = cache.scratchPath,
  )

  // 7. Particles in crisp 2D space (indexed loop avoids Iterator allocation)
  val particles = engine.particles
  for (i in 0 until particles.size) {
    val p = particles[i]
    val progress = p.age / p.life
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val col =
      when (p.kind) {
        ParticleKind.SAND -> ParticleSand2D.copy(alpha = alpha * 0.65f)
        ParticleKind.NITRO -> if (((p.age * 20f).toInt() and 1) == 0) NitroCyan.copy(alpha = alpha * 0.9f) else NitroGold.copy(alpha = alpha * 0.9f)
        ParticleKind.GOLD -> DesertGold.copy(alpha = alpha)
        ParticleKind.ROCK -> CanyonBrown.copy(alpha = alpha * 0.85f)
        ParticleKind.DIAMOND -> NitroCyan.copy(alpha = alpha)
      }
    drawCircle(
      color = col,
      radius = p.radius * (0.75f + 0.55f * progress),
      center = Offset(p.x * w, p.y * h),
    )
  }

  // 8. Top-down Fox hunter player
  val foxX = project2DX(0.0f, engine.foxLaneX)
  val foxY = (foxScreenY - trackSpanY * 0.02f)
  drawFox2D(
    cx = foxX,
    cy = foxY,
    scale = unitScale * 1.24f,
    stridePhase = engine.foxStridePhase,
    leanAngleRad = engine.foxLeanAngle,
    isNitroActive = engine.isNitroActive,
    isSlipstreaming = engine.slipstreaming,
    isStumbled = engine.isStumbled,
    scratchPath = cache.scratchPath,
    scratchPath2 = cache.scratchPath2,
  )

  // 9. Crisp 2D speed streaks during Nitro & sunlit dust motes on High+/1080p
  if (graphicsQuality != GraphicsQuality.SMOOTH) {
    val moteCount = if (is1080p) 18 else 8
    for (m in 0 until moteCount) {
      val mx = ((m * 0.173f + frameTimeSec * 0.03f) % 1f) * w
      val my = ((m * 0.231f + frameTimeSec * (0.09f + (m % 3) * 0.025f)) % 1f) * h
      val alpha = 0.16f + 0.16f * abs(sin(frameTimeSec * 2f + m))
      drawCircle(color = SunCore.copy(alpha = alpha), radius = 2f + (m % 3) * 1.2f, center = Offset(mx, my))
    }
  }
  if (engine.isNitroActive) {
    for (i in 0 until 10) {
      val sx = ((i * 0.113f + 0.04f) % 1f) * w
      val sy = ((frameTimeSec * 2.8f + i * 0.27f) % 1f) * h
      drawLine(
        color = if ((i and 1) == 0) NitroLineCyan2D else NitroLineGold2D,
        start = Offset(sx, sy),
        end = Offset(sx, sy + h * 0.12f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round,
      )
    }
  }
  if (engine.nitroFlashAlpha > 0.02f) {
    drawRect(color = NitroCyan.copy(alpha = engine.nitroFlashAlpha * 0.20f), size = Size(w, h))
  }
  if (isHighRes) {
    cache.vignetteBrush?.let {
      drawRect(brush = it, size = Size(w, h))
    } ?: drawRect(color = Vignette2DFallbackColor, size = Size(w, h))
  }
}

private fun DrawScope.drawQuad2D(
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

private fun DrawScope.drawNitroGate2D(
  lx: Float,
  rx: Float,
  y: Float,
  s: Float,
  frameTimeSec: Float,
  is1080p: Boolean,
) {
  val barH = (24f * s).coerceAtLeast(10f)
  val pulse = 0.72f + 0.28f * sin(frameTimeSec * 8f)
  val gateW = (rx - lx).coerceAtLeast(4f)
  val gateTop = y - barH * 0.5f
  // Cast ground shadow beneath overhead banner
  drawRect(
    color = Shadow2DColor,
    topLeft = Offset(lx, y + 6f * s),
    size = Size(gateW, barH),
  )
  // Layered solid bands replace per-frame horizontalGradient Shader allocation
  drawRect(color = NitroBlue, topLeft = Offset(lx, gateTop), size = Size(gateW, barH))
  drawRect(color = NitroCyan, topLeft = Offset(lx + gateW * 0.16f, gateTop), size = Size(gateW * 0.68f, barH))
  drawRect(color = NitroGold, topLeft = Offset(lx + gateW * 0.36f, gateTop), size = Size(gateW * 0.28f, barH))
  drawRect(
    color = Color.White.copy(alpha = pulse),
    topLeft = Offset(lx, gateTop),
    size = Size(gateW, barH),
    style = Stroke(width = if (is1080p) 2.8f else 2f),
  )
  drawCircle(color = NitroCyan.copy(alpha = pulse), radius = 14f * s, center = Offset(lx, y))
  drawCircle(color = NitroCyan.copy(alpha = pulse), radius = 14f * s, center = Offset(rx, y))
}

private fun DrawScope.drawProp2D(
  x: Float,
  y: Float,
  s: Float,
  kind: ObstacleKind,
  frameTimeSec: Float,
  is1080p: Boolean,
  scratchPath: Path,
  scratchPath2: Path,
) {
  when (kind) {
    ObstacleKind.BOULDER -> {
      drawOval(color = Shadow2DColor, topLeft = Offset(x - 20f * s, y - 12f * s), size = Size(48f * s, 32f * s))
      val rock =
        scratchPath.apply {
          reset()
          moveTo(x - 22f * s, y + 2f * s)
          lineTo(x - 14f * s, y - 18f * s)
          lineTo(x + 12f * s, y - 16f * s)
          lineTo(x + 22f * s, y + 4f * s)
          lineTo(x + 6f * s, y + 18f * s)
          lineTo(x - 14f * s, y + 15f * s)
          close()
        }
      drawPath(rock, color = RockBodyColor)
      val facet =
        scratchPath2.apply {
          reset()
          moveTo(x - 14f * s, y - 18f * s)
          lineTo(x + 12f * s, y - 16f * s)
          lineTo(x + 4f * s, y + 2f * s)
          lineTo(x - 12f * s, y + 2f * s)
          close()
        }
      drawPath(facet, color = RockLitColor)
      drawPath(rock, color = RockOutline2DColor, style = Stroke(width = if (is1080p) 2.2f else 1.5f))
    }
    ObstacleKind.CACTUS -> {
      drawOval(color = Shadow2DColor, topLeft = Offset(x - 14f * s, y - 8f * s), size = Size(34f * s, 22f * s))
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 20f * s, y - 6f * s),
        size = Size(40f * s, 12f * s),
        cornerRadius = CornerRadius(6f * s, 6f * s),
      )
      drawCircle(color = CactusTopMid, radius = 11f * s, center = Offset(x, y))
      drawCircle(color = CactusTopLit, radius = 5f * s, center = Offset(x - 2f * s, y - 2f * s))
    }
    ObstacleKind.FEATHER -> {
      val pulse = 0.85f + 0.15f * sin(frameTimeSec * 6f + x * 0.03f)
      drawCircle(color = FeatherHalo2DColor, radius = 24f * s * pulse, center = Offset(x, y))
      rotate(degrees = frameTimeSec * 36f, pivot = Offset(x, y)) {
        val f =
          scratchPath.apply {
            reset()
            moveTo(x, y + 18f * s)
            quadraticTo(x - 14f * s, y, x, y - 20f * s)
            quadraticTo(x + 14f * s, y, x, y + 18f * s)
            close()
          }
        drawPath(f, color = NitroGold)
        drawPath(f, color = NitroFlame, style = Stroke(width = 1.8f))
      }
    }
    ObstacleKind.COIN -> {
      val pulse = 0.88f + 0.12f * sin(frameTimeSec * 7f)
      val r = 72f * s * pulse
      drawCircle(color = Shadow2DColor, radius = r * 0.92f, center = Offset(x + 8f * s, y + 10f * s))
      drawCircle(color = CoinHalo2DColor, radius = r * 1.32f, center = Offset(x, y))
      drawCircle(color = CoinRimColor, radius = r, center = Offset(x, y))
      drawCircle(color = NitroGold, radius = r * 0.80f, center = Offset(x, y))
      drawCircle(color = CoinShineColor, radius = r * 0.34f, center = Offset(x - r * 0.24f, y - r * 0.24f))
    }
    ObstacleKind.DIAMOND -> {
      val pulse = 0.78f + 0.22f * sin(frameTimeSec * 8f)
      val r = 78f * s
      drawCircle(color = DiamondShadow2DColor, radius = r * 0.98f, center = Offset(x + 8f * s, y + 10f * s))
      drawCircle(color = NitroCyan.copy(alpha = 0.36f * pulse), radius = r * 1.40f, center = Offset(x, y))
      val gem =
        scratchPath.apply {
          reset()
          moveTo(x, y - r)
          lineTo(x + r * 0.82f, y)
          lineTo(x, y + r)
          lineTo(x - r * 0.82f, y)
          close()
        }
      drawPath(gem, color = NitroCyan)
      val shine =
        scratchPath2.apply {
          reset()
          moveTo(x, y - r)
          lineTo(x - r * 0.45f, y)
          lineTo(x, y - r * 0.18f)
          lineTo(x + r * 0.45f, y)
          close()
        }
      drawPath(shine, color = DiamondShine2DColor)
      drawPath(gem, color = Color.White, style = Stroke(width = if (is1080p) 4.2f else 3f))
    }
  }
}

private fun DrawScope.drawScenery2D(
  x: Float,
  y: Float,
  s: Float,
  variant: Int,
  is1080p: Boolean,
  scratchPath: Path,
) {
  when (variant) {
    0 -> {
      drawCircle(color = SoftShadow2DColor, radius = 38f * s, center = Offset(x + 8f * s, y + 8f * s))
      drawCircle(color = AcaciaCanopyDark, radius = 36f * s, center = Offset(x, y))
      drawCircle(color = AcaciaCanopyLight, radius = 26f * s, center = Offset(x - 6f * s, y - 5f * s))
      if (is1080p) {
        drawCircle(color = AcaciaLeafLit2D, radius = 12f * s, center = Offset(x - 10f * s, y - 8f * s))
      }
    }
    1 -> {
      drawOval(color = SoftShadow2DColor, topLeft = Offset(x - 12f * s, y - 6f * s), size = Size(30f * s, 20f * s))
      drawRoundRect(
        color = CactusGreen,
        topLeft = Offset(x - 18f * s, y - 6f * s),
        size = Size(36f * s, 12f * s),
        cornerRadius = CornerRadius(6f * s, 6f * s),
      )
      drawCircle(color = CactusTopMid, radius = 10f * s, center = Offset(x, y))
    }
    2 -> {
      val spire =
        scratchPath.apply {
          reset()
          moveTo(x - 28f * s, y + 8f * s)
          lineTo(x - 18f * s, y - 22f * s)
          lineTo(x + 14f * s, y - 20f * s)
          lineTo(x + 28f * s, y + 10f * s)
          lineTo(x + 4f * s, y + 26f * s)
          close()
        }
      drawPath(spire, color = SpireBodyColor)
      drawCircle(color = SpireLitColor, radius = 12f * s, center = Offset(x - 4f * s, y - 5f * s))
    }
    else -> {
      drawCircle(color = ShrubDark, radius = 18f * s, center = Offset(x, y))
      drawCircle(color = ShrubLight, radius = 12f * s, center = Offset(x - 3f * s, y - 3f * s))
    }
  }
}

private fun DrawScope.drawOstrich2D(
  cx: Float,
  cy: Float,
  scale: Float,
  stridePhase: Float,
  isBoostActive: Boolean,
  showPounceRing: Boolean,
  showBeacon: Boolean,
  scratchPath: Path,
) {
  val bob = sin(stridePhase * 2f) * 3.5f * scale
  val legSwing = sin(stridePhase) * 14f * scale

  if (showPounceRing) {
    drawCircle(
      color = PounceRing2DColor,
      radius = 48f * scale,
      center = Offset(cx, cy),
      style = Stroke(width = 4f),
    )
  }
  if (showBeacon) {
    drawCircle(color = OstrichBeacon2DColor, radius = 24f * scale, center = Offset(cx, cy - 34f * scale))
  }
  if (isBoostActive) {
    drawCircle(color = OstrichBoostHalo2DColor, radius = 42f * scale, center = Offset(cx, cy + 10f * scale))
  }

  // Ground shadow
  drawOval(
    color = Shadow2DColor,
    topLeft = Offset(cx - 22f * scale, cy - 16f * scale),
    size = Size(50f * scale, 40f * scale),
  )

  // Alternating sprinting legs from top-down view
  drawLine(
    color = OstrichSkin,
    start = Offset(cx - 9f * scale, cy + 4f * scale),
    end = Offset(cx - 11f * scale, cy + 4f * scale + legSwing),
    strokeWidth = (6f * scale).coerceAtLeast(2.5f),
    cap = StrokeCap.Round,
  )
  drawLine(
    color = OstrichSkin,
    start = Offset(cx + 9f * scale, cy + 4f * scale),
    end = Offset(cx + 11f * scale, cy + 4f * scale - legSwing),
    strokeWidth = (6f * scale).coerceAtLeast(2.5f),
    cap = StrokeCap.Round,
  )

  // Fluffy ivory tail plumes pointing backward (+Y)
  drawOval(
    color = OstrichIvory,
    topLeft = Offset(cx - 12f * scale + bob * 0.3f, cy + 12f * scale),
    size = Size(24f * scale, 22f * scale),
  )

  // Charcoal plump body + white wing tips
  drawOval(
    color = OstrichCharcoal,
    topLeft = Offset(cx - 21f * scale, cy - 22f * scale + bob * 0.25f),
    size = Size(42f * scale, 46f * scale),
  )
  drawOval(
    color = OstrichIvory,
    topLeft = Offset(cx - 27f * scale, cy - 8f * scale),
    size = Size(12f * scale, 22f * scale),
  )
  drawOval(
    color = OstrichIvory,
    topLeft = Offset(cx + 15f * scale, cy - 8f * scale),
    size = Size(12f * scale, 22f * scale),
  )

  // Long neck stretching forward (-Y) + head & beak
  drawLine(
    color = OstrichSkin,
    start = Offset(cx, cy - 16f * scale),
    end = Offset(cx + bob * 0.5f, cy - 42f * scale),
    strokeWidth = (9f * scale).coerceAtLeast(3f),
    cap = StrokeCap.Round,
  )
  drawCircle(color = OstrichSkin, radius = 9f * scale, center = Offset(cx + bob * 0.5f, cy - 45f * scale))
  val beak =
    scratchPath.apply {
      reset()
      moveTo(cx - 4f * scale + bob * 0.5f, cy - 52f * scale)
      lineTo(cx + 4f * scale + bob * 0.5f, cy - 52f * scale)
      lineTo(cx + bob * 0.5f, cy - 61f * scale)
      close()
    }
  drawPath(beak, color = OstrichBeak2DColor)
}

private fun DrawScope.drawFox2D(
  cx: Float,
  cy: Float,
  scale: Float,
  stridePhase: Float,
  leanAngleRad: Float,
  isNitroActive: Boolean,
  isSlipstreaming: Boolean,
  isStumbled: Boolean,
  scratchPath: Path,
  scratchPath2: Path,
) {
  val leanDeg = (leanAngleRad * 57.29578f).coerceIn(-18f, 18f)
  val wag = sin(stridePhase * 1.4f) * 14f * scale
  val stride = sin(stridePhase) * 11f * scale

  if (isSlipstreaming) {
    drawArc(
      color = SlipstreamArc2DColor,
      startAngle = 210f,
      sweepAngle = 120f,
      useCenter = false,
      topLeft = Offset(cx - 44f * scale, cy - 60f * scale),
      size = Size(88f * scale, 50f * scale),
      style = Stroke(width = 4f, cap = StrokeCap.Round),
    )
  }

  rotate(degrees = leanDeg, pivot = Offset(cx, cy)) {
    if (isNitroActive) {
      val flameLen = (52f + 16f * abs(sin(stridePhase * 3f))) * scale
      val flame =
        scratchPath.apply {
          reset()
          moveTo(cx - 18f * scale, cy + 20f * scale)
          lineTo(cx, cy + 20f * scale + flameLen)
          lineTo(cx + 18f * scale, cy + 20f * scale)
          close()
        }
      drawPath(flame, color = NitroFlameCyan2DColor)
      val innerFlame =
        scratchPath2.apply {
          reset()
          moveTo(cx - 9f * scale, cy + 20f * scale)
          lineTo(cx, cy + 16f * scale + flameLen * 0.65f)
          lineTo(cx + 9f * scale, cy + 20f * scale)
          close()
        }
      drawPath(innerFlame, color = NitroGold)
    }

    // Drop shadow
    drawOval(
      color = Shadow2DColor,
      topLeft = Offset(cx - 18f * scale, cy - 22f * scale),
      size = Size(44f * scale, 58f * scale),
    )

    // Bushy tail wagging behind (+Y)
    val tail =
      scratchPath.apply {
        reset()
        moveTo(cx, cy + 18f * scale)
        quadraticTo(cx + wag * 0.7f - 14f * scale, cy + 38f * scale, cx + wag, cy + 58f * scale)
        quadraticTo(cx + wag * 0.7f + 14f * scale, cy + 38f * scale, cx, cy + 18f * scale)
        close()
      }
    drawPath(tail, color = FoxRusset)
    drawCircle(color = FoxCream, radius = 8f * scale, center = Offset(cx + wag * 0.92f, cy + 54f * scale))

    // Striding paws
    drawOval(
      color = FoxTip,
      topLeft = Offset(cx - 20f * scale, cy - 16f * scale + stride),
      size = Size(10f * scale, 18f * scale),
    )
    drawOval(
      color = FoxTip,
      topLeft = Offset(cx + 10f * scale, cy - 16f * scale - stride),
      size = Size(10f * scale, 18f * scale),
    )

    // Fox torso
    drawOval(
      color = if (isStumbled) FoxStumbled2DColor else FoxRusset,
      topLeft = Offset(cx - 16f * scale, cy - 22f * scale),
      size = Size(32f * scale, 48f * scale),
    )
    drawOval(
      color = FoxShadow,
      topLeft = Offset(cx - 10f * scale, cy - 10f * scale),
      size = Size(20f * scale, 26f * scale),
    )

    // Fox head + pointed dark-tipped ears
    drawCircle(color = FoxRusset, radius = 16f * scale, center = Offset(cx, cy - 26f * scale))
    val ears =
      scratchPath2.apply {
        reset()
        moveTo(cx - 14f * scale, cy - 28f * scale)
        lineTo(cx - 18f * scale, cy - 46f * scale)
        lineTo(cx - 4f * scale, cy - 36f * scale)
        close()
        moveTo(cx + 14f * scale, cy - 28f * scale)
        lineTo(cx + 18f * scale, cy - 46f * scale)
        lineTo(cx + 4f * scale, cy - 36f * scale)
        close()
      }
    drawPath(ears, color = FoxTip)

    // Pointed muzzle facing forward (-Y) + glossy nose
    val snout =
      scratchPath.apply {
        reset()
        moveTo(cx - 8f * scale, cy - 35f * scale)
        lineTo(cx + 8f * scale, cy - 35f * scale)
        lineTo(cx, cy - 49f * scale)
        close()
      }
    drawPath(snout, color = FoxCream)
    drawCircle(color = FoxTip, radius = 3.6f * scale, center = Offset(cx, cy - 48f * scale))

    // Aviator goggles accent (matches the Dune Chase app icon!)
    drawRoundRect(
      color = EspressoInk,
      topLeft = Offset(cx - 14f * scale, cy - 34f * scale),
      size = Size(28f * scale, 7f * scale),
      cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale),
    )
    drawCircle(color = FoxGoggleCyan2DColor, radius = 4.2f * scale, center = Offset(cx - 6f * scale, cy - 30.5f * scale))
    drawCircle(color = FoxGoggleCyan2DColor, radius = 4.2f * scale, center = Offset(cx + 6f * scale, cy - 30.5f * scale))
  }
}
