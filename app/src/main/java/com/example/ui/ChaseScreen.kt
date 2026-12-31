package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CalloutType
import com.example.game.ChaseEngine
import com.example.game.ChaseHudSnapshot
import com.example.game.DesertRenderCache
import com.example.game.GraphicsQuality
import com.example.game.RenderMode
import com.example.game.ScreenMode
import com.example.game.drawDesertChase2DScene
import com.example.game.drawDesertChaseScene
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CanyonBrown
import com.example.ui.theme.DesertGold
import com.example.ui.theme.DuneCream
import com.example.ui.theme.DuneSandLight
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroFlame
import com.example.ui.theme.NitroGold
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SunTerracotta
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ChaseScreen(
  viewModel: ChaseViewModel,
  screenMode: ScreenMode,
  hud: ChaseHudSnapshot,
  graphicsQuality: GraphicsQuality = GraphicsQuality.FHD_1080P,
  renderMode: RenderMode = RenderMode.THREE_D,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val renderCache = remember { DesertRenderCache() }
  val frameTickSec = remember { mutableFloatStateOf(0f) }
  var lastFrameNanos by remember { mutableLongStateOf(0L) }

  BackHandler {
    when (screenMode) {
      ScreenMode.PLAYING -> viewModel.pauseHunt()
      ScreenMode.PAUSED -> viewModel.resumeHunt()
      else -> viewModel.goHome()
    }
  }

  // Smooth 60-120fps game loop driven by Compose frame clock
  LaunchedEffect(screenMode) {
    lastFrameNanos = 0L
    if (screenMode == ScreenMode.PLAYING) {
      while (true) {
        withFrameNanos { now ->
          if (lastFrameNanos == 0L) {
            lastFrameNanos = now
            return@withFrameNanos
          }
          val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
          lastFrameNanos = now
          frameTickSec.floatValue += dt
          val events = viewModel.onGameFrame(dt)
          if (events.nitroGranted || events.finishedCaught) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (events.stumbled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
        }
      }
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .pointerInput(screenMode) {
          if (screenMode == ScreenMode.PLAYING) {
            detectHorizontalDragGestures { change, dragAmount ->
              change.consume()
              val sensitivity = 3.0f / size.width.coerceAtLeast(1)
              viewModel.onSteerDrag(dragAmount * sensitivity)
            }
          }
        }
  ) {
    // Full-bleed live sunlit desert chase Canvas (reads frameTickSec strictly in draw phase)
    Canvas(modifier = Modifier.fillMaxSize().testTag("desert_chase_canvas")) {
      if (renderMode == RenderMode.TWO_D) {
        drawDesertChase2DScene(viewModel.engine, frameTickSec.floatValue, graphicsQuality, renderCache)
      } else {
        drawDesertChaseScene(viewModel.engine, frameTickSec.floatValue, graphicsQuality, renderCache)
      }
    }

    // Minimalist Top HUD (safe-drawing padded for notch/status bar)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .statusBarsPadding()
          .displayCutoutPadding()
          .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Fox Live Speedometer
        SpeedBadge(
          label = stringResource(R.string.label_fox),
          speedKmh = hud.foxSpeedKmh.roundToInt(),
          accent = if (hud.nitroActive) NitroCyan else SunTerracotta,
          highlighted = hud.nitroActive,
        )

        // Center Gap + 2 km Nitro Cycle Meter
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = EspressoInk.copy(alpha = 0.72f),
          border = BorderStroke(1.2.dp, DesertGold.copy(alpha = 0.7f)),
          modifier = Modifier.weight(1f),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = String.format(Locale.US, "%.2f KM", hud.foxDistanceKm),
                style = MaterialTheme.typography.labelSmall,
                color = DesertGold,
              )
              Text(
                text = "${hud.gapMeters.roundToInt()}M",
                style = MaterialTheme.typography.labelLarge,
                color = if (hud.gapMeters < 100f) NitroGold else DuneCream,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            val closeness =
              (1f - ((hud.gapMeters - 26f) / (hud.escapeGapMeters - 26f)).coerceIn(0f, 1f))
            LinearProgressIndicator(
              progress = { closeness },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
              color = if (hud.gapMeters < 120f) NitroGold else SunTerracotta,
              trackColor = DuneCream.copy(alpha = 0.22f),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.label_gap),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = DuneCream.copy(alpha = 0.7f),
              )
              Text(
                text =
                  if (hud.nitroCharges >= hud.nitroMaxCharges) "NITRO FULL"
                  else String.format(Locale.US, "NITRO %.1f KM", hud.distanceToNextNitroKm),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = NitroCyan,
              )
            }
          }
        }

        // Ostrich Live Speedometer
        SpeedBadge(
          label = if (hud.ostrichBoostActive) stringResource(R.string.action_boost) else stringResource(R.string.label_ostrich),
          speedKmh = hud.ostrichSpeedKmh.roundToInt(),
          accent =
            when {
              hud.ostrichBoostActive -> NitroFlame
              hud.ostrichSpeedKmh >= 68f -> AlertRed
              else -> CanyonBrown
            },
          highlighted = hud.ostrichBoostActive || hud.ostrichSpeedKmh >= 75f,
        )

        // Pause Button (48.dp touch target)
        Surface(
          shape = CircleShape,
          color = EspressoInk.copy(alpha = 0.68f),
          border = BorderStroke(1.2.dp, DesertGold.copy(alpha = 0.6f)),
        ) {
          IconButton(
            onClick = { viewModel.pauseHunt() },
            modifier = Modifier.testTag("pause_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.cd_pause_button),
              tint = DuneCream,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Dynamic Gameplay Callout Pill
      Spacer(modifier = Modifier.height(10.dp))
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        androidx.compose.animation.AnimatedVisibility(
          visible = hud.activeCallout != null && screenMode == ScreenMode.PLAYING,
          enter = fadeIn() + scaleIn(initialScale = 0.8f),
          exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
          hud.activeCallout?.let { callout ->
            val bgColor =
              when (callout.type) {
                CalloutType.NITRO_READY, CalloutType.NITRO_ACTIVE, CalloutType.NITRO_EXCHANGED -> NitroBlue
                CalloutType.STUMBLE, CalloutType.OSTRICH_BOOST -> AlertRed
                CalloutType.SOFT_SAND -> CanyonBrown
                CalloutType.FEATHER, CalloutType.CLOSING_IN, CalloutType.COIN -> SunTerracotta
                CalloutType.SLIPSTREAM -> SageGreen
                CalloutType.DIAMOND -> NitroBlue
              }
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = bgColor.copy(alpha = 0.92f),
              border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
            ) {
              Text(
                text = stringResource(callout.type.textRes),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }

    // Bottom Controls: drag hint (until steered) + tactile circular NITRO boost trigger
    if (screenMode == ScreenMode.PLAYING) {
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        // Live Coin & Diamond wallet + feather counter on bottom-left
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!hud.hasSteeredOnce) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = EspressoInk.copy(alpha = 0.62f),
              border = BorderStroke(1.dp, DesertGold.copy(alpha = 0.7f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = null,
                  tint = DesertGold,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.hint_drag_to_steer),
                  style = MaterialTheme.typography.labelSmall,
                  color = DuneCream,
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = DesertGold,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = EspressoInk.copy(alpha = 0.72f),
            border = BorderStroke(1.2.dp, DesertGold.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = NitroGold, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(hud.walletCoins.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DuneCream)
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(21.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(hud.walletDiamonds.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DuneCream)
              }
            }
          }
        }

        // Right side: quick one-tap exchange chips (50 coins / 20 diamonds) + NITRO blast button
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val canTradeCoins =
            hud.walletCoins >= ChaseEngine.COINS_PER_NITRO && hud.nitroCharges < hud.nitroMaxCharges
          val canTradeDiamonds =
            hud.walletDiamonds >= ChaseEngine.DIAMONDS_PER_NITRO && hud.nitroCharges < hud.nitroMaxCharges

          if (canTradeCoins) {
            Surface(
              onClick = { viewModel.exchangeCoinsForNitro() },
              shape = RoundedCornerShape(24.dp),
              color = SunTerracotta,
              border = BorderStroke(1.5.dp, NitroGold),
              modifier = Modifier.semantics { contentDescription = "Exchange 50 coins for 1 nitro" }.testTag("hud_exchange_coins_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = NitroGold, modifier = Modifier.size(22.dp))
                Text("50→+1⚡", style = MaterialTheme.typography.labelLarge, color = DuneCream)
              }
            }
          }
          if (canTradeDiamonds) {
            Surface(
              onClick = { viewModel.exchangeDiamondsForNitro() },
              shape = RoundedCornerShape(24.dp),
              color = NitroBlue,
              border = BorderStroke(1.5.dp, NitroCyan),
              modifier = Modifier.semantics { contentDescription = "Exchange 20 diamonds for 1 nitro" }.testTag("hud_exchange_diamonds_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                Text("20→+1⚡", style = MaterialTheme.typography.labelLarge, color = Color.White)
              }
            }
          }

          Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (hud.nitroCharges > 0 && hud.nitroUsedCount == 0 && !hud.nitroActive) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = NitroBlue.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, NitroGold),
              ) {
                Text(
                  text = stringResource(R.string.tooltip_tap_nitro),
                  style = MaterialTheme.typography.labelSmall,
                  color = DuneCream,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }

            NitroButton(
              hud = hud,
              frameTickProvider = { frameTickSec.floatValue },
              onClick = {
                if (viewModel.onActivateNitro()) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
              },
            )
          }
        }
      }
    }

    // PAUSED Overlay
    if (screenMode == ScreenMode.PAUSED) {
      OverlayBackdrop {
        Surface(
          shape = RoundedCornerShape(28.dp),
          color = DuneCream,
          border = BorderStroke(2.dp, DesertGold),
          modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 360.dp),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.label_paused),
              style = MaterialTheme.typography.displayMedium,
              color = EspressoInk,
            )
            // Quick 2D / 3D rendering switch mid-hunt
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RenderMode.entries.forEach { mode ->
                val selected = mode == renderMode
                Surface(
                  onClick = { viewModel.setRenderMode(mode) },
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) NitroBlue else DuneSandLight,
                  border = BorderStroke(1.5.dp, if (selected) EspressoInk.copy(alpha = 0.25f) else DesertGold.copy(alpha = 0.55f)),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("pause_render_${mode.key}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = stringResource(mode.labelRes),
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) DuneCream else EspressoInk,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
            Button(
              onClick = { viewModel.resumeHunt() },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = SunTerracotta, contentColor = DuneCream),
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("resume_button"),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.headlineMedium)
            }
            OutlinedButton(
              onClick = { viewModel.startHunt() },
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.5.dp, SunTerracotta),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("restart_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SunTerracotta)
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_hunt_again), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SunTerracotta)
            }
            OutlinedButton(
              onClick = { viewModel.goHome() },
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.5.dp, CanyonBrown.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("quit_home_button"),
            ) {
              Icon(Icons.Rounded.Home, contentDescription = null, tint = CanyonBrown)
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_quit), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CanyonBrown)
            }
          }
        }
      }
    }

    // CAUGHT / ESCAPED Result Overlay
    if (screenMode == ScreenMode.CAUGHT || screenMode == ScreenMode.ESCAPED) {
      val caught = screenMode == ScreenMode.CAUGHT
      OverlayBackdrop {
        Surface(
          shape = RoundedCornerShape(28.dp),
          color = DuneCream,
          border = BorderStroke(2.5.dp, if (caught) DesertGold else AlertRed.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(0.9f).widthIn(max = 380.dp),
        ) {
          Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(92.dp)
                  .clip(CircleShape)
                  .border(3.dp, if (caught) SunTerracotta else AlertRed, CircleShape),
            ) {
              Image(
                painter =
                  painterResource(
                    id =
                      if (caught) R.drawable.img_fox_badge_1798091973300
                      else R.drawable.img_ostrich_badge_1798091974193
                  ),
                contentDescription =
                  stringResource(if (caught) R.string.cd_fox_portrait else R.string.cd_ostrich_portrait),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (caught && hud.newBestTime) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = DesertGold,
              ) {
                Text(
                  text = stringResource(R.string.result_new_record),
                  style = MaterialTheme.typography.labelSmall,
                  color = EspressoInk,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
              text = stringResource(if (caught) R.string.result_caught_title else R.string.result_escaped_title),
              style = MaterialTheme.typography.displayMedium,
              color = if (caught) SunTerracotta else AlertRed,
              textAlign = TextAlign.Center,
            )
            Text(
              text = stringResource(if (caught) R.string.result_caught_subtitle else R.string.result_escaped_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = CanyonBrown,
              textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ResultStatCell(stringResource(R.string.label_dist), String.format(Locale.US, "%.2f km", hud.foxDistanceKm), Modifier.weight(1f))
              ResultStatCell(stringResource(R.string.label_time), String.format(Locale.US, "%.1fs", hud.elapsedSec), Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ResultStatCell(stringResource(R.string.label_peak), "${hud.peakOstrichSpeedKmh.roundToInt()} km/h", Modifier.weight(1f))
              ResultStatCell(stringResource(R.string.label_coins), "+${hud.coinsCollected}", Modifier.weight(1f))
              ResultStatCell(stringResource(R.string.label_diamonds), "+${hud.diamondsCollected}", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
              onClick = { if (caught) viewModel.nextTrailAndHunt() else viewModel.startHunt() },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = SunTerracotta, contentColor = DuneCream),
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("result_primary_button"),
            ) {
              Icon(
                imageVector = if (caught) Icons.Rounded.PlayArrow else Icons.Rounded.Refresh,
                contentDescription = null,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(if (caught) R.string.action_next_trail else R.string.action_hunt_again),
                style = MaterialTheme.typography.headlineMedium,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { viewModel.startHunt() },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, SunTerracotta.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("result_retry_button"),
              ) {
                Text(stringResource(R.string.action_hunt_again), style = MaterialTheme.typography.labelMedium, color = SunTerracotta)
              }
              OutlinedButton(
                onClick = { viewModel.goHome() },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, CanyonBrown.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("result_home_button"),
              ) {
                Text(stringResource(R.string.action_trails), style = MaterialTheme.typography.labelMedium, color = CanyonBrown)
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  AppActions.shareResult(
                    context = context,
                    caught = caught,
                    distanceKm = hud.foxDistanceKm,
                    elapsedSec = hud.elapsedSec,
                    peakSpeedKmh = hud.peakOstrichSpeedKmh.roundToInt(),
                  )
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, NitroBlue),
                modifier = Modifier.weight(1f).height(48.dp).testTag("result_share_button"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_share_app), tint = NitroBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(stringResource(R.string.action_share_app), style = MaterialTheme.typography.labelMedium, color = NitroBlue, maxLines = 1)
              }
              OutlinedButton(
                onClick = { AppActions.rateApp(context) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, DesertGold),
                modifier = Modifier.weight(1f).height(48.dp).testTag("result_rate_button"),
              ) {
                Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.cd_rate_app), tint = DesertGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(stringResource(R.string.action_rate_app), style = MaterialTheme.typography.labelMedium, color = EspressoInk, maxLines = 1)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SpeedBadge(
  label: String,
  speedKmh: Int,
  accent: Color,
  highlighted: Boolean,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (highlighted) accent.copy(alpha = 0.94f) else EspressoInk.copy(alpha = 0.72f),
    border = BorderStroke(1.5.dp, accent),
    modifier = Modifier.width(68.dp),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = if (highlighted) EspressoInk else accent,
        maxLines = 1,
      )
      Text(
        text = speedKmh.toString(),
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 24.sp),
        color = if (highlighted) EspressoInk else DuneCream,
      )
      Text(
        text = stringResource(R.string.label_kmh),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = if (highlighted) EspressoInk.copy(alpha = 0.8f) else DuneCream.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun NitroButton(
  hud: ChaseHudSnapshot,
  frameTickProvider: () -> Float,
  onClick: () -> Unit,
) {
  val ready = hud.nitroCharges > 0 && !hud.nitroActive
  val nitroDesc = stringResource(R.string.cd_nitro_button)
  val arcSweep =
    when {
      hud.nitroActive -> hud.nitroRemainingRatio * 360f
      hud.nitroCharges > 0 -> 360f
      else -> hud.nitroProgressToNext * 360f
    }
  val arcColor =
    when {
      hud.nitroActive -> NitroGold
      ready -> NitroCyan
      else -> NitroCyan.copy(alpha = 0.8f)
    }
  val buttonBrush =
    remember(hud.nitroActive, ready) {
      Brush.radialGradient(
        colors =
          when {
            hud.nitroActive -> listOf(NitroGold, NitroFlame, EspressoInk)
            ready -> listOf(NitroCyan, NitroBlue, EspressoInk)
            else -> listOf(EspressoInk.copy(alpha = 0.86f), EspressoInk.copy(alpha = 0.94f))
          }
      )
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.size(114.dp)
        .graphicsLayer {
          val pulseScale = if (ready) 1f + sin(frameTickProvider() * 8f) * 0.05f else 1f
          scaleX = pulseScale
          scaleY = pulseScale
        }
        .clip(CircleShape)
        .background(buttonBrush)
        .border(2.5.dp, if (ready || hud.nitroActive) Color.White else DesertGold.copy(alpha = 0.6f), CircleShape)
        .clickable(enabled = ready, onClick = onClick)
        .semantics { contentDescription = nitroDesc }
        .testTag("nitro_button"),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
      drawArc(
        color = Color.White.copy(alpha = 0.2f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = 9f, cap = StrokeCap.Round),
      )
      drawArc(
        color = arcColor,
        startAngle = -90f,
        sweepAngle = arcSweep,
        useCenter = false,
        topLeft = Offset.Zero,
        size = Size(size.width, size.height),
        style = Stroke(width = 9f, cap = StrokeCap.Round),
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = Icons.Rounded.Bolt,
        contentDescription = null,
        tint = if (hud.nitroActive) EspressoInk else if (ready) Color.White else NitroCyan.copy(alpha = 0.78f),
        modifier = Modifier.size(36.dp),
      )
      Text(
        text =
          when {
            hud.nitroActive -> stringResource(R.string.action_boost)
            ready -> "×${hud.nitroCharges} ${stringResource(R.string.action_ready)}"
            else -> String.format(Locale.US, "%.1f", hud.distanceToNextNitroKm)
          },
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = if (hud.nitroActive) EspressoInk else DuneCream,
      )
    }
  }
}

@Composable
private fun OverlayBackdrop(content: @Composable () -> Unit) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0x9A23130A)),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun ResultStatCell(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = DuneSandLight,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = EspressoInk,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = CanyonBrown,
      )
    }
  }
}
