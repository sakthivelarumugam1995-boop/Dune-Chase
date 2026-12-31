package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val OstrichBoostShadow = NitroFlame.copy(alpha = 0.45f)
private val OstrichNormalShadow = Color(0x4A432616)
private val CartoonDustColor = Color(0xCCFFF4D8)
private val InkOutlineSoft = EspressoInk.copy(alpha = 0.25f)
private val PounceRingGold = NitroGold.copy(alpha = 0.85f)
private val OstrichWheelTint = OstrichSkin.copy(alpha = 0.32f)
private val OstrichWheelRing = Color(0x88FFF6E5)
private val OstrichWheelBlur = Color(0xFFD69A86)
private val OstrichLegShade = Color(0xFFB77B69)
private val OstrichRimWarm = Color(0x88FFE9B0)
private val BeaconRed = Color(0xFFD93829)
private val FoxNitroShadow = NitroCyan.copy(alpha = 0.38f)
private val FoxNormalShadow = Color(0x523E2110)
private val FoxNitroDust = NitroGold.copy(alpha = 0.65f)
private val FoxWheelTint = FoxRusset.copy(alpha = 0.35f)
private val RimGoldSoft = DesertGold.copy(alpha = 0.8f)
private val FoxCrownGlint = Color(0xAAFFF5CC)
private val NitroOuterConeColor = NitroBlue.copy(alpha = 0.72f)
private val NitroMidConeColor = NitroCyan.copy(alpha = 0.92f)

/**
 * Draws the articulated sprinting ostrich (prey) with classic slapstick cartoon motion:
 * spinning wheel-blur legs at high speed, billowing comic dust clouds, and bold ink outlines.
 */
fun DrawScope.drawOstrichRunner(
  centerX: Float,
  footY: Float,
  scale: Float,
  stridePhase: Float,
  speedKmh: Float,
  curveLean: Float,
  showBeacon: Boolean,
  showPounceRing: Boolean,
  isBoostActive: Boolean = false,
  scratchPath: Path = Path(),
) {
  val s = scale.coerceIn(0.28f, 2.85f)
  val fastRatio = ((speedKmh - 20f) / 60f).coerceIn(0f, 1f)
  val inkStroke = (2.4f * s).coerceAtLeast(1.0f)

  // Ground shadow
  drawOval(
    color = if (isBoostActive) OstrichBoostShadow else OstrichNormalShadow,
    topLeft = Offset(centerX - 32f * s, footY - 5f * s),
    size = Size(64f * s, 14f * s),
  )

  // Blazing turbo boost flame behind ostrich every 5 km (layered polygons — zero Shader allocation!)
  if (isBoostActive) {
    val flicker = 1f + sin(stridePhase * 7f) * 0.18f
    val flamePath =
      scratchPath.apply {
        reset()
        moveTo(centerX - 24f * s, footY - 18f * s)
        lineTo(centerX, footY + 34f * s * flicker)
        lineTo(centerX + 24f * s, footY - 18f * s)
        close()
      }
    drawPath(path = flamePath, color = NitroFlame)
    val corePath =
      scratchPath.apply {
        reset()
        moveTo(centerX - 13f * s, footY - 18f * s)
        lineTo(centerX, footY + 18f * s * flicker)
        lineTo(centerX + 13f * s, footY - 18f * s)
        close()
      }
    drawPath(path = corePath, color = NitroGold)
  }

  // Cartoon billowing dust cloud puffs directly beneath fast-moving feet
  val puffScale = (0.7f + fastRatio * 0.65f) * s
  for (p in 0..2) {
    val phaseOff = (stridePhase * 0.8f + p * 1.9f) % 6.28f
    val drift = sin(phaseOff) * 16f * s
    val rise = abs(cos(phaseOff)) * 10f * s
    val r = (9f + p * 4f) * puffScale
    drawCircle(
      color = CartoonDustColor,
      radius = r,
      center = Offset(centerX + drift, footY - 2f * s - rise * 0.4f),
    )
    drawCircle(
      color = InkOutlineSoft,
      radius = r,
      center = Offset(centerX + drift, footY - 2f * s - rise * 0.4f),
      style = Stroke(width = (1.5f * s).coerceAtLeast(0.8f)),
    )
  }

  // Golden pounce lock ring when fox closes inside 95m
  if (showPounceRing) {
    val pulse = 1f + sin(stridePhase * 2.2f) * 0.14f
    drawOval(
      color = PounceRingGold,
      topLeft = Offset(centerX - 44f * s * pulse, footY - 12f * s * pulse),
      size = Size(88f * s * pulse, 24f * s * pulse),
      style = Stroke(width = (3.5f * s).coerceAtLeast(1.8f)),
    )
  }

  val bob = abs(sin(stridePhase)) * 8.5f * s
  val legL = sin(stridePhase) * 20f * s
  val legR = sin(stridePhase + Math.PI.toFloat()) * 20f * s
  val neckSway = sin(stridePhase * 0.5f) * 6f * s + curveLean * 14f * s
  val wingFlap = sin(stridePhase * 1.6f) * (8f + fastRatio * 12f) * s

  translate(left = centerX, top = footY - bob) {
    rotate(degrees = (curveLean * 16f).coerceIn(-20f, 20f), pivot = Offset(0f, -25f * s)) {
      if (speedKmh >= 48f) {
        // Classic slapstick cartoon spinning wheel-blur legs!
        val wheelR = 20f * s
        val wheelCenter = Offset(0f, -15f * s)
        drawCircle(
          color = OstrichWheelTint,
          radius = wheelR,
          center = wheelCenter,
        )
        drawCircle(
          color = OstrichWheelRing,
          radius = wheelR * 0.85f,
          center = wheelCenter,
          style = Stroke(width = (3.6f * s).coerceAtLeast(1.4f)),
        )
        for (k in 0..3) {
          val ang = stridePhase * 2.6f + k * 1.57f
          drawArc(
            color = OstrichWheelBlur,
            startAngle = (ang * 57.3f) % 360f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(wheelCenter.x - wheelR, wheelCenter.y - wheelR),
            size = Size(wheelR * 2f, wheelR * 2f),
            style = Stroke(width = (5.2f * s).coerceAtLeast(1.8f), cap = StrokeCap.Round),
          )
        }
      } else {
        // Distinct alternating long ostrich strides
        val legStroke = (5.8f * s).coerceAtLeast(1.8f)
        drawLine(
          color = OstrichSkin,
          start = Offset(-9f * s, -28f * s),
          end = Offset(-13f * s, -12f * s + legL * 0.45f),
          strokeWidth = legStroke,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = OstrichLegShade,
          start = Offset(-13f * s, -12f * s + legL * 0.45f),
          end = Offset(-10f * s, (legL * 0.25f).coerceAtMost(2f * s)),
          strokeWidth = (legStroke * 0.85f).coerceAtLeast(1.5f),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = OstrichSkin,
          start = Offset(9f * s, -28f * s),
          end = Offset(13f * s, -12f * s + legR * 0.45f),
          strokeWidth = legStroke,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = OstrichLegShade,
          start = Offset(13f * s, -12f * s + legR * 0.45f),
          end = Offset(10f * s, (legR * 0.25f).coerceAtMost(2f * s)),
          strokeWidth = (legStroke * 0.85f).coerceAtLeast(1.5f),
          cap = StrokeCap.Round,
        )
      }

      // Left ivory fluttering wing with bold cartoon ink outline
      val leftWing =
        scratchPath.apply {
          reset()
          moveTo(-14f * s, -48f * s)
          quadraticTo(-48f * s, -64f * s - wingFlap, -54f * s, -34f * s - wingFlap * 0.6f)
          quadraticTo(-34f * s, -26f * s, -16f * s, -34f * s)
          close()
        }
      drawPath(leftWing, color = OstrichIvory)
      drawPath(leftWing, color = EspressoInk, style = Stroke(width = inkStroke, join = StrokeJoin.Round))

      // Right ivory fluttering wing with bold cartoon ink outline
      val rightWing =
        scratchPath.apply {
          reset()
          moveTo(14f * s, -48f * s)
          quadraticTo(48f * s, -64f * s + wingFlap, 54f * s, -34f * s + wingFlap * 0.6f)
          quadraticTo(34f * s, -26f * s, 16f * s, -34f * s)
          close()
        }
      drawPath(rightWing, color = OstrichIvory)
      drawPath(rightWing, color = EspressoInk, style = Stroke(width = inkStroke, join = StrokeJoin.Round))

      // Plump dark charcoal body + ink contour
      drawOval(
        color = OstrichCharcoal,
        topLeft = Offset(-26f * s, -64f * s),
        size = Size(52f * s, 40f * s),
      )
      drawOval(
        color = EspressoInk,
        topLeft = Offset(-26f * s, -64f * s),
        size = Size(52f * s, 40f * s),
        style = Stroke(width = inkStroke),
      )
      // Cel-shaded sunlit rim highlight (fiery flame tint during 5 km boost)
      drawArc(
        color = if (isBoostActive) NitroGold else OstrichRimWarm,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(-23f * s, -62f * s),
        size = Size(46f * s, 28f * s),
        style = Stroke(width = (3.4f * s).coerceAtLeast(1f), cap = StrokeCap.Round),
      )

      // Fluffy ivory tail plume bouncing at rear
      val tailPath =
        scratchPath.apply {
          reset()
          moveTo(-13f * s, -42f * s)
          quadraticTo(-19f * s, -20f * s, -4f * s, -18f * s)
          quadraticTo(0f, -13f * s, 6f * s, -20f * s)
          quadraticTo(19f * s, -20f * s, 13f * s, -42f * s)
          close()
        }
      drawPath(tailPath, color = OstrichIvory)
      drawPath(tailPath, color = EspressoInk, style = Stroke(width = inkStroke * 0.85f, join = StrokeJoin.Round))

      // Long tan ostrich neck extending forward/up
      val neckPath =
        scratchPath.apply {
          reset()
          moveTo(-7f * s, -56f * s)
          quadraticTo(-5f * s + neckSway * 0.5f, -84f * s, -4f * s + neckSway, -104f * s)
          lineTo(5f * s + neckSway, -104f * s)
          quadraticTo(7f * s + neckSway * 0.5f, -84f * s, 8f * s, -56f * s)
          close()
        }
      drawPath(neckPath, color = OstrichSkin)
      drawPath(neckPath, color = EspressoInk, style = Stroke(width = inkStroke * 0.8f))

      // Head + bold comic outline
      drawOval(
        color = OstrichSkin,
        topLeft = Offset(-11f * s + neckSway, -119f * s),
        size = Size(23f * s, 19f * s),
      )
      drawOval(
        color = EspressoInk,
        topLeft = Offset(-11f * s + neckSway, -119f * s),
        size = Size(23f * s, 19f * s),
        style = Stroke(width = inkStroke * 0.85f),
      )
      // Zippy swept-back crown plume feathers
      val crest =
        scratchPath.apply {
          reset()
          moveTo(neckSway, -118f * s)
          lineTo(-9f * s + neckSway, -132f * s)
          lineTo(2f * s + neckSway, -124f * s)
          lineTo(10f * s + neckSway, -134f * s)
          lineTo(6f * s + neckSway, -118f * s)
          close()
        }
      drawPath(crest, color = OstrichIvory)
      drawPath(crest, color = EspressoInk, style = Stroke(width = inkStroke * 0.7f, join = StrokeJoin.Round))

      // Expressive wide cartoon eyes
      if (s > 0.34f) {
        val eyeR = (2.8f * s).coerceAtLeast(1.2f)
        drawCircle(color = Color.White, radius = eyeR * 1.45f, center = Offset(-5.5f * s + neckSway, -110f * s))
        drawCircle(color = EspressoInk, radius = eyeR * 0.72f, center = Offset(-5.5f * s + neckSway, -110f * s))
        drawCircle(color = Color.White, radius = eyeR * 1.45f, center = Offset(6.8f * s + neckSway, -110f * s))
        drawCircle(color = EspressoInk, radius = eyeR * 0.72f, center = Offset(6.8f * s + neckSway, -110f * s))
      }

      // Comic speed-smear arcs when ostrich accelerates past 55 km/h
      if (speedKmh >= 55f) {
        val smearAlpha = ((speedKmh - 55f) / 25f).coerceIn(0f, 0.75f)
        drawLine(
          color = Color.White.copy(alpha = smearAlpha),
          start = Offset(-36f * s, -66f * s),
          end = Offset(-46f * s, -48f * s),
          strokeWidth = (2.5f * s).coerceAtLeast(1f),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color.White.copy(alpha = smearAlpha),
          start = Offset(36f * s, -66f * s),
          end = Offset(46f * s, -48f * s),
          strokeWidth = (2.5f * s).coerceAtLeast(1f),
          cap = StrokeCap.Round,
        )
      }
    }
  }

  // Distance beacon chevron when ostrich is far down the winding trail
  if (showBeacon) {
    val arrowY = footY - 140f * s - abs(sin(stridePhase * 0.7f)) * 9f
    val chevron =
      scratchPath.apply {
        reset()
        moveTo(centerX - 11f, arrowY - 10f)
        lineTo(centerX + 11f, arrowY - 10f)
        lineTo(centerX, arrowY + 4f)
        close()
      }
    drawPath(chevron, color = BeaconRed)
    drawPath(chevron, color = Color.White, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
  }
}

/**
 * Draws the articulated sprinting desert fox (player) with classic slapstick cartoon style:
 * bold ink contours, wheel-spin legs during Nitro, whipping tail, and billowing dust puffs.
 */
fun DrawScope.drawFoxRunner(
  centerX: Float,
  footY: Float,
  scale: Float,
  stridePhase: Float,
  leanAngleRad: Float,
  isNitroActive: Boolean,
  isSlipstreaming: Boolean,
  isStumbled: Boolean,
  scratchPath: Path = Path(),
  scratchPath2: Path = Path(),
) {
  val s = scale
  val inkStroke = 3.0f * s
  val bob = abs(sin(stridePhase)) * (if (isNitroActive) 6f else 11f) * s
  val tailWag = sin(stridePhase * 0.9f) * 22f * s - leanAngleRad * 48f * s
  val legSpread = sin(stridePhase) * 16f * s
  val leanDeg = (leanAngleRad * 34f).coerceIn(-20f, 20f) + (if (isStumbled) sin(stridePhase * 6f) * 16f else 0f)

  // Warm grounded shadow on desert sand
  drawOval(
    color = if (isNitroActive) FoxNitroShadow else FoxNormalShadow,
    topLeft = Offset(centerX - 44f * s, footY - 6f * s),
    size = Size(88f * s, 20f * s),
  )

  // Rounded comic dust puffs kicking up under paws
  for (i in 0..1) {
    val side = if (i == 0) -1f else 1f
    val puffR = (9f + abs(sin(stridePhase + i * 1.6f)) * 7f) * s
    val puffX = centerX + side * 26f * s
    val puffY = footY - 4f * s - abs(cos(stridePhase + i * 1.2f)) * 6f * s
    drawCircle(color = if (isNitroActive) FoxNitroDust else CartoonDustColor, radius = puffR, center = Offset(puffX, puffY))
    drawCircle(color = InkOutlineSoft, radius = puffR, center = Offset(puffX, puffY), style = Stroke(width = 1.6f * s))
  }

  // Slipstream wind arcs curving past fox when drafting
  if (isSlipstreaming) {
    val arcAlpha = 0.58f + 0.25f * sin(stridePhase * 2f)
    drawArc(
      color = Color.White.copy(alpha = arcAlpha),
      startAngle = 195f,
      sweepAngle = 150f,
      useCenter = false,
      topLeft = Offset(centerX - 58f * s, footY - 122f * s),
      size = Size(116f * s, 96f * s),
      style = Stroke(width = 3.8f * s, cap = StrokeCap.Round),
    )
  }

  // Nitro jet cone behind fox (layered solid polygons — zero per-frame Shader allocation!)
  if (isNitroActive) {
    val flicker = 1f + sin(stridePhase * 8f) * 0.16f
    val outerFlame =
      scratchPath.apply {
        reset()
        moveTo(centerX - 30f * s, footY - 26f * s)
        lineTo(centerX, footY + 50f * s * flicker)
        lineTo(centerX + 30f * s, footY - 26f * s)
        close()
      }
    drawPath(path = outerFlame, color = NitroOuterConeColor)
    val midFlame =
      scratchPath.apply {
        reset()
        moveTo(centerX - 22f * s, footY - 24f * s)
        lineTo(centerX, footY + 38f * s * flicker)
        lineTo(centerX + 22f * s, footY - 24f * s)
        close()
      }
    drawPath(path = midFlame, color = NitroMidConeColor)
    val goldFlame =
      scratchPath.apply {
        reset()
        moveTo(centerX - 14f * s, footY - 22f * s)
        lineTo(centerX, footY + 26f * s * flicker)
        lineTo(centerX + 14f * s, footY - 22f * s)
        close()
      }
    drawPath(path = goldFlame, color = NitroGold)
    val coreFlame =
      scratchPath.apply {
        reset()
        moveTo(centerX - 8f * s, footY - 22f * s)
        lineTo(centerX, footY + 11f * s * flicker)
        lineTo(centerX + 8f * s, footY - 22f * s)
        close()
      }
    drawPath(path = coreFlame, color = Color.White)
  }

  translate(left = centerX, top = footY - bob) {
    rotate(degrees = leanDeg, pivot = Offset(0f, -20f * s)) {
      if (isNitroActive) {
        // Slapstick spinning wheel-legs during NITRO!
        val wheelR = 23f * s
        val center = Offset(0f, -18f * s)
        drawCircle(color = FoxWheelTint, radius = wheelR, center = center)
        for (k in 0..3) {
          val ang = stridePhase * 3.0f + k * 1.57f
          drawArc(
            color = FoxCream,
            startAngle = (ang * 57.3f) % 360f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(center.x - wheelR, center.y - wheelR),
            size = Size(wheelR * 2f, wheelR * 2f),
            style = Stroke(width = 5.5f * s, cap = StrokeCap.Round),
          )
        }
      } else {
        // Hind legs kicking up sand
        drawRoundRect(
          color = FoxShadow,
          topLeft = Offset(-24f * s, -32f * s + legSpread * 0.4f),
          size = Size(13f * s, 28f * s),
          cornerRadius = CornerRadius(7f * s, 7f * s),
        )
        drawRoundRect(
          color = FoxTip,
          topLeft = Offset(-23f * s, -12f * s + legSpread * 0.4f),
          size = Size(11f * s, 10f * s),
          cornerRadius = CornerRadius(5f * s, 5f * s),
        )
        drawRoundRect(
          color = FoxShadow,
          topLeft = Offset(11f * s, -32f * s - legSpread * 0.4f),
          size = Size(13f * s, 28f * s),
          cornerRadius = CornerRadius(7f * s, 7f * s),
        )
        drawRoundRect(
          color = FoxTip,
          topLeft = Offset(12f * s, -12f * s - legSpread * 0.4f),
          size = Size(11f * s, 10f * s),
          cornerRadius = CornerRadius(5f * s, 5f * s),
        )
      }

      // Torso (bold cartoon contour)
      drawOval(
        color = FoxRusset,
        topLeft = Offset(-28f * s, -72f * s),
        size = Size(56f * s, 50f * s),
      )
      drawOval(
        color = EspressoInk,
        topLeft = Offset(-28f * s, -72f * s),
        size = Size(56f * s, 50f * s),
        style = Stroke(width = inkStroke),
      )
      // Golden/nitro rim glow along back
      drawArc(
        color = if (isNitroActive) NitroCyan else RimGoldSoft,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(-25f * s, -69f * s),
        size = Size(50f * s, 40f * s),
        style = Stroke(width = 4.2f * s, cap = StrokeCap.Round),
      )

      // Bushy swaying white-tipped tail sweeping dramatically!
      val tailPath =
        scratchPath.apply {
          reset()
          moveTo(-11f * s, -38f * s)
          cubicTo(
            -18f * s + tailWag * 0.55f,
            -14f * s,
            -14f * s + tailWag * 1.15f,
            10f * s,
            tailWag * 1.25f,
            14f * s,
          )
          cubicTo(
            16f * s + tailWag * 1.0f,
            4f * s,
            18f * s + tailWag * 0.45f,
            -14f * s,
            11f * s,
            -38f * s,
          )
          close()
        }
      drawPath(tailPath, color = FoxRusset)
      drawCircle(
        color = FoxCream,
        radius = 12f * s,
        center = Offset(tailWag * 1.05f, 4f * s),
      )
      drawPath(tailPath, color = EspressoInk, style = Stroke(width = inkStroke * 0.85f, join = StrokeJoin.Round))

      // Head & windswept neck ruff with comic outline
      drawOval(
        color = FoxRusset,
        topLeft = Offset(-23f * s, -104f * s),
        size = Size(46f * s, 38f * s),
      )
      drawOval(
        color = EspressoInk,
        topLeft = Offset(-23f * s, -104f * s),
        size = Size(46f * s, 38f * s),
        style = Stroke(width = inkStroke),
      )
      // Cream cheek tufts peeking from behind head
      drawOval(color = FoxCream, topLeft = Offset(-28f * s, -87f * s), size = Size(16f * s, 14f * s))
      drawOval(color = FoxCream, topLeft = Offset(12f * s, -87f * s), size = Size(16f * s, 14f * s))

      // Tall expressive cartoon desert fox ears!
      val leftEar =
        scratchPath.apply {
          reset()
          moveTo(-20f * s, -94f * s)
          lineTo(-35f * s + cos(stridePhase) * 2.5f * s, -136f * s)
          lineTo(-6f * s, -101f * s)
          close()
        }
      drawPath(leftEar, color = FoxRusset)
      val leftEarTip =
        scratchPath2.apply {
          reset()
          moveTo(-26f * s, -116f * s)
          lineTo(-35f * s + cos(stridePhase) * 2.5f * s, -136f * s)
          lineTo(-18f * s, -118f * s)
          close()
        }
      drawPath(leftEarTip, color = FoxTip)
      drawPath(leftEar, color = EspressoInk, style = Stroke(width = inkStroke * 0.85f, join = StrokeJoin.Round))

      val rightEar =
        scratchPath.apply {
          reset()
          moveTo(20f * s, -94f * s)
          lineTo(35f * s - cos(stridePhase) * 2.5f * s, -136f * s)
          lineTo(6f * s, -101f * s)
          close()
        }
      drawPath(rightEar, color = FoxRusset)
      val rightEarTip =
        scratchPath2.apply {
          reset()
          moveTo(26f * s, -116f * s)
          lineTo(35f * s - cos(stridePhase) * 2.5f * s, -136f * s)
          lineTo(18f * s, -118f * s)
          close()
        }
      drawPath(rightEarTip, color = FoxTip)
      drawPath(rightEar, color = EspressoInk, style = Stroke(width = inkStroke * 0.85f, join = StrokeJoin.Round))

      // Sunny rim glint on crown
      drawArc(
        color = if (isNitroActive) NitroCyan else FoxCrownGlint,
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(-20f * s, -103f * s),
        size = Size(40f * s, 26f * s),
        style = Stroke(width = 3f * s, cap = StrokeCap.Round),
      )
    }
  }
}
