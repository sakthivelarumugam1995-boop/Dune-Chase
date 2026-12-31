package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.game.ChaseEngine
import com.example.game.DesertTrail
import com.example.game.GraphicsQuality
import com.example.game.PlayerRecords
import com.example.game.RenderMode
import com.example.ui.theme.CanyonBrown
import com.example.ui.theme.DesertGold
import com.example.ui.theme.DuneCream
import com.example.ui.theme.DuneSandLight
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroGold
import com.example.ui.theme.SunTerracotta
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  selectedTrail: DesertTrail,
  records: PlayerRecords,
  recordsLoaded: Boolean,
  onSelectTrail: (DesertTrail) -> Unit,
  onStartHunt: () -> Unit,
  onToggleSound: () -> Unit,
  onExchangeCoins: () -> Unit,
  onExchangeDiamonds: () -> Unit,
  onSelectGraphics: (GraphicsQuality) -> Unit,
  onSelectRenderMode: (RenderMode) -> Unit,
  onTutorialSeen: () -> Unit,
  onUpdateSeen: () -> Unit,
  onOpenWebsite: (String) -> Unit,
) {
  val context = LocalContext.current
  var showRecordsSheet by remember { mutableStateOf(false) }
  var showExchangeSheet by remember { mutableStateOf(false) }
  var showTutorialDialog by remember { mutableStateOf(false) }
  var showCommunitySheet by remember { mutableStateOf(false) }
  var showUpdatesSheet by remember { mutableStateOf(false) }

  val hasNewUpdate = recordsLoaded && records.lastSeenVersionCode < BuildConfig.VERSION_CODE

  LaunchedEffect(recordsLoaded, records.hasSeenTutorial) {
    if (recordsLoaded && !records.hasSeenTutorial) {
      showTutorialDialog = true
    }
  }

  val motion = rememberInfiniteTransition(label = "home_ambient")
  val foxBob =
    motion.animateFloat(
      initialValue = -5f,
      targetValue = 5f,
      animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "fox_bob",
    )
  val foxTilt =
    motion.animateFloat(
      initialValue = -4f,
      targetValue = 4f,
      animationSpec = infiniteRepeatable(tween(680, easing = LinearEasing), RepeatMode.Reverse),
      label = "fox_tilt",
    )
  val ostrichBob =
    motion.animateFloat(
      initialValue = 5f,
      targetValue = -5f,
      animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "ostrich_bob",
    )
  val ostrichTilt =
    motion.animateFloat(
      initialValue = 4f,
      targetValue = -4f,
      animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
      label = "ostrich_tilt",
    )
  val bannerZoom =
    motion.animateFloat(
      initialValue = 1.02f,
      targetValue = 1.09f,
      animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "banner_zoom",
    )
  val bannerPan =
    motion.animateFloat(
      initialValue = -10f,
      targetValue = 10f,
      animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "banner_pan",
    )

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_desert_hero_1798091971137),
      contentDescription = stringResource(R.string.cd_desert_background),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color(0x38204E6B),
              0.38f to Color(0x10FFD470),
              0.68f to Color(0x664A2510),
              1.0f to Color(0xCC2C1408),
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .displayCutoutPadding()
          .padding(horizontal = 18.dp, vertical = 10.dp)
          .widthIn(max = 560.dp)
          .align(Alignment.Center)
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top utility bar: Records, Wallet/Exchange trigger, Sound toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = { showRecordsSheet = true },
          shape = RoundedCornerShape(24.dp),
          color = DuneCream.copy(alpha = 0.9f),
          border = BorderStroke(1.5.dp, DesertGold),
          modifier = Modifier.testTag("records_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = stringResource(R.string.cd_records_button),
              tint = SunTerracotta,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "${records.totalCatches}",
              style = MaterialTheme.typography.labelLarge,
              color = EspressoInk,
            )
          }
        }

        // Compact Coins / Diamonds / Banked Nitro wallet button opening exchange sheet
        Surface(
          onClick = { showExchangeSheet = true },
          shape = RoundedCornerShape(24.dp),
          color = EspressoInk.copy(alpha = 0.82f),
          border = BorderStroke(1.5.dp, DesertGold),
          modifier = Modifier.testTag("exchange_wallet_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = stringResource(R.string.cd_exchange_button),
                tint = NitroGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = records.walletCoins.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = DuneCream,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Diamond,
                contentDescription = null,
                tint = NitroCyan,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = records.walletDiamonds.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = DuneCream,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (records.bankedNitros > 0) NitroGold else DuneCream.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = records.bankedNitros.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (records.bankedNitros > 0) NitroGold else DuneCream.copy(alpha = 0.75f),
              )
            }
          }
        }

        Surface(
          shape = CircleShape,
          color = DuneCream.copy(alpha = 0.9f),
          border = BorderStroke(1.5.dp, DesertGold),
        ) {
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("sound_toggle_button"),
          ) {
            Icon(
              imageVector =
                if (records.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = stringResource(R.string.cd_sound_toggle),
              tint = EspressoInk,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      if (hasNewUpdate) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          onClick = { showUpdatesSheet = true },
          shape = RoundedCornerShape(18.dp),
          color = NitroBlue.copy(alpha = 0.92f),
          border = BorderStroke(1.2.dp, NitroCyan),
          modifier = Modifier.fillMaxWidth().testTag("update_banner_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.NewReleases,
              contentDescription = stringResource(R.string.cd_updates_button),
              tint = NitroGold,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.update_banner_text),
              style = MaterialTheme.typography.labelMedium,
              color = DuneCream,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = stringResource(R.string.action_updates),
              style = MaterialTheme.typography.labelSmall,
              color = NitroGold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Bold sunlit game title
      Text(
        text = stringResource(R.string.app_name).uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp, lineHeight = 52.sp),
        color = DuneCream,
        textAlign = TextAlign.Center,
        modifier = Modifier.shadow(elevation = 10.dp, ambientColor = EspressoInk, spotColor = EspressoInk),
      )
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SunTerracotta.copy(alpha = 0.94f),
      ) {
        Text(
          text = stringResource(R.string.hero_subtitle),
          style = MaterialTheme.typography.labelSmall,
          color = DuneCream,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = {
            onSelectRenderMode(
              if (records.renderMode == RenderMode.THREE_D) RenderMode.TWO_D else RenderMode.THREE_D
            )
          },
          shape = RoundedCornerShape(24.dp),
          color = if (records.renderMode == RenderMode.THREE_D) NitroBlue.copy(alpha = 0.94f) else SunTerracotta.copy(alpha = 0.94f),
          border = BorderStroke(1.2.dp, DuneCream.copy(alpha = 0.85f)),
          modifier = Modifier.testTag("home_render_mode_toggle"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(48.dp).padding(horizontal = 16.dp),
          ) {
            Text(
              text = "${stringResource(records.renderMode.labelRes)} · ${stringResource(records.graphicsQuality.labelRes)}",
              style = MaterialTheme.typography.labelSmall,
              color = DuneCream,
              maxLines = 1,
            )
          }
        }
        Surface(
          onClick = { onOpenWebsite("index.html") },
          shape = RoundedCornerShape(24.dp),
          color = EspressoInk.copy(alpha = 0.88f),
          border = BorderStroke(1.2.dp, DesertGold),
          modifier = Modifier.testTag("open_website_button"),
        ) {
          Row(
            modifier = Modifier.height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = stringResource(R.string.cd_open_website),
              tint = DesertGold,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.action_website),
              style = MaterialTheme.typography.labelSmall,
              color = DuneCream,
              maxLines = 1,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Animated retro slapstick desert chase cartoon showcase card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = DuneCream,
        border = BorderStroke(2.5.dp, EspressoInk.copy(alpha = 0.78f)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 8.8f),
      ) {
        Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) {
          Image(
            painter = painterResource(id = R.drawable.img_cartoon_chase_banner_1798093099606),
            contentDescription = stringResource(R.string.cd_desert_background),
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.fillMaxSize().graphicsLayer {
                val z = bannerZoom.value
                scaleX = z
                scaleY = z
                translationX = bannerPan.value
              },
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = EspressoInk.copy(alpha = 0.76f),
            border = BorderStroke(1.dp, NitroGold),
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
          ) {
            Text(
              text = "100M 🪙  ·  500M 💎  ·  2KM ⚡",
              style = MaterialTheme.typography.labelSmall,
              color = DuneCream,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Animated Fox vs Ostrich duel showcase portraits
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RunnerShowcaseBadge(
          imageRes = R.drawable.img_fox_badge_1798091973300,
          contentDesc = stringResource(R.string.cd_fox_portrait),
          name = stringResource(R.string.label_fox),
          speedLabel = "10 KM/H",
          accentColor = SunTerracotta,
          offsetYProvider = { foxBob.value },
          rotationProvider = { foxTilt.value },
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "VS",
            style = MaterialTheme.typography.displayMedium,
            color = DesertGold,
          )
          Surface(
            onClick = { showExchangeSheet = true },
            shape = RoundedCornerShape(14.dp),
            color = EspressoInk.copy(alpha = 0.8f),
            border = BorderStroke(1.2.dp, NitroCyan),
            modifier = Modifier.testTag("home_exchange_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = NitroCyan,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.action_nitro),
                style = MaterialTheme.typography.labelSmall,
                color = NitroCyan,
              )
            }
          }
        }

        RunnerShowcaseBadge(
          imageRes = R.drawable.img_ostrich_badge_1798091974193,
          contentDesc = stringResource(R.string.cd_ostrich_portrait),
          name = stringResource(R.string.label_ostrich),
          speedLabel = "20→80",
          accentColor = CanyonBrown,
          offsetYProvider = { ostrichBob.value },
          rotationProvider = { ostrichTilt.value },
        )
      }

      Spacer(modifier = Modifier.weight(1f, fill = true))
      Spacer(modifier = Modifier.height(14.dp))

      // Desert Trail Selector Card
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = DuneCream.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, DesertGold.copy(alpha = 0.85f)),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DesertTrail.entries.forEach { trail ->
              val selected = trail == selectedTrail
              Surface(
                onClick = { onSelectTrail(trail) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) SunTerracotta else DuneSandLight,
                border = BorderStroke(1.5.dp, if (selected) EspressoInk.copy(alpha = 0.2f) else DesertGold.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f).testTag("trail_${trail.key}"),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = stringResource(trail.nameRes).substringBefore(" "),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) DuneCream else EspressoInk,
                    maxLines = 1,
                  )
                  val best = records.bestTimeFor(trail)
                  Text(
                    text = if (best != null) String.format(Locale.US, "%.1fs", best) else "${trail.startGapMeters.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) DuneCream.copy(alpha = 0.9f) else CanyonBrown,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Terrain,
              contentDescription = null,
              tint = SunTerracotta,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(selectedTrail.descRes),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = CanyonBrown,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = onStartHunt,
            shape = RoundedCornerShape(18.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = SunTerracotta,
                contentColor = DuneCream,
              ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("start_hunt_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_start_hunt),
              style = MaterialTheme.typography.headlineMedium,
              color = DuneCream,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Quick Desert Hub Action Strip: Guide, Community, Share, Rate
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HubActionTile(
          icon = Icons.AutoMirrored.Rounded.HelpOutline,
          label = stringResource(R.string.action_guide),
          tint = NitroCyan,
          testTag = "hub_guide_button",
          modifier = Modifier.weight(1f),
          onClick = { showTutorialDialog = true },
        )
        HubActionTile(
          icon = Icons.Rounded.Forum,
          label = stringResource(R.string.action_community),
          tint = NitroGold,
          testTag = "hub_community_button",
          modifier = Modifier.weight(1f),
          onClick = { showCommunitySheet = true },
        )
        HubActionTile(
          icon = Icons.Rounded.Share,
          label = stringResource(R.string.action_share_app),
          tint = DuneCream,
          testTag = "hub_share_button",
          modifier = Modifier.weight(1f),
          onClick = { AppActions.shareApp(context) },
        )
        HubActionTile(
          icon = Icons.Rounded.Star,
          label = stringResource(R.string.action_rate_app),
          tint = DesertGold,
          testTag = "hub_rate_button",
          modifier = Modifier.weight(1f),
          onClick = { AppActions.rateApp(context) },
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
    }

    if (showTutorialDialog) {
      TutorialDialog(
        onDismiss = {
          showTutorialDialog = false
          onTutorialSeen()
        },
      )
    }

    if (showUpdatesSheet) {
      ModalBottomSheet(
        onDismissRequest = {
          showUpdatesSheet = false
          onUpdateSeen()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuneCream,
      ) {
        WhatsNewSheetContent(
          onShare = { AppActions.shareApp(context) },
          onClose = {
            showUpdatesSheet = false
            onUpdateSeen()
          },
        )
      }
    }

    if (showCommunitySheet) {
      ModalBottomSheet(
        onDismissRequest = { showCommunitySheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuneCream,
      ) {
        CommunitySheetContent(
          records = records,
          onOpenWebHub = {
            showCommunitySheet = false
            onOpenWebsite("index.html#community")
          },
          onClose = { showCommunitySheet = false },
        )
      }
    }

    if (showRecordsSheet) {
      ModalBottomSheet(
        onDismissRequest = { showRecordsSheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuneCream,
      ) {
        RecordsSheetContent(
          records = records,
          onSelectGraphics = onSelectGraphics,
          onSelectRenderMode = onSelectRenderMode,
          onOpenUpdates = {
            showRecordsSheet = false
            showUpdatesSheet = true
          },
          onOpenLegalPage = { page ->
            showRecordsSheet = false
            onOpenWebsite(page)
          },
          onClose = { showRecordsSheet = false },
        )
      }
    }

    if (showExchangeSheet) {
      ModalBottomSheet(
        onDismissRequest = { showExchangeSheet = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuneCream,
      ) {
        NitroExchangeSheetContent(
          records = records,
          onExchangeCoins = onExchangeCoins,
          onExchangeDiamonds = onExchangeDiamonds,
          onClose = { showExchangeSheet = false },
        )
      }
    }
  }
}

@Composable
private fun RunnerShowcaseBadge(
  imageRes: Int,
  contentDesc: String,
  name: String,
  speedLabel: String,
  accentColor: Color,
  offsetYProvider: () -> Float,
  rotationProvider: () -> Float,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.graphicsLayer {
        translationY = offsetYProvider() * density
        rotationZ = rotationProvider()
      },
  ) {
    Box(
      modifier =
        Modifier.size(82.dp)
          .shadow(8.dp, CircleShape)
          .clip(CircleShape)
          .border(3.dp, DuneCream, CircleShape)
          .background(DesertGold),
    ) {
      Image(
        painter = painterResource(id = imageRes),
        contentDescription = contentDesc,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = accentColor,
      border = BorderStroke(1.dp, DuneCream.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = name,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          color = DuneCream.copy(alpha = 0.85f),
        )
        Text(
          text = speedLabel,
          style = MaterialTheme.typography.labelMedium,
          color = DuneCream,
        )
      }
    }
  }
}

@Composable
private fun NitroExchangeSheetContent(
  records: PlayerRecords,
  onExchangeCoins: () -> Unit,
  onExchangeDiamonds: () -> Unit,
  onClose: () -> Unit,
) {
  val canBuyWithCoins = records.walletCoins >= ChaseEngine.COINS_PER_NITRO
  val canBuyWithDiamonds = records.walletDiamonds >= ChaseEngine.DIAMONDS_PER_NITRO

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = stringResource(R.string.label_exchange),
      style = MaterialTheme.typography.headlineLarge,
      color = EspressoInk,
    )
    Text(
      text = stringResource(R.string.label_exchange_hint),
      style = MaterialTheme.typography.bodyMedium,
      color = CanyonBrown,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      StatTile(stringResource(R.string.label_coins), records.walletCoins.toString(), Modifier.weight(1f))
      StatTile(stringResource(R.string.label_diamonds), records.walletDiamonds.toString(), Modifier.weight(1f))
      StatTile(stringResource(R.string.label_banked_nitro), records.bankedNitros.toString(), Modifier.weight(1f))
    }

    ExchangeOptionCard(
      icon = Icons.Rounded.MonetizationOn,
      iconTint = NitroGold,
      title = stringResource(R.string.label_exchange_coins),
      current = records.walletCoins,
      cost = ChaseEngine.COINS_PER_NITRO,
      enabled = canBuyWithCoins,
      barColor = DesertGold,
      testTag = "sheet_exchange_coins_button",
      onClick = onExchangeCoins,
    )

    ExchangeOptionCard(
      icon = Icons.Rounded.Diamond,
      iconTint = NitroCyan,
      title = stringResource(R.string.label_exchange_diamonds),
      current = records.walletDiamonds,
      cost = ChaseEngine.DIAMONDS_PER_NITRO,
      enabled = canBuyWithDiamonds,
      barColor = NitroBlue,
      testTag = "sheet_exchange_diamonds_button",
      onClick = onExchangeDiamonds,
    )

    TextButton(
      onClick = onClose,
      modifier = Modifier.align(Alignment.End).testTag("close_exchange_button"),
    ) {
      Text(
        text = stringResource(R.string.label_close),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = SunTerracotta,
      )
    }
  }
}

@Composable
private fun ExchangeOptionCard(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  current: Int,
  cost: Int,
  enabled: Boolean,
  barColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = DuneSandLight,
    border = BorderStroke(1.5.dp, if (enabled) barColor else DesertGold.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
          Column {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EspressoInk)
            Text("$current / $cost", style = MaterialTheme.typography.labelSmall, color = CanyonBrown)
          }
        }
        Button(
          onClick = onClick,
          enabled = enabled,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SunTerracotta, contentColor = DuneCream),
          modifier = Modifier.height(48.dp).testTag(testTag),
        ) {
          Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("+1", style = MaterialTheme.typography.labelLarge)
        }
      }
      LinearProgressIndicator(
        progress = { (current.toFloat() / cost.toFloat()).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
        color = barColor,
        trackColor = DuneCream,
      )
    }
  }
}

@Composable
private fun RecordsSheetContent(
  records: PlayerRecords,
  onSelectGraphics: (GraphicsQuality) -> Unit,
  onSelectRenderMode: (RenderMode) -> Unit,
  onOpenUpdates: () -> Unit,
  onOpenLegalPage: (String) -> Unit,
  onClose: () -> Unit,
) {
  val context = LocalContext.current
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = stringResource(R.string.label_records),
      style = MaterialTheme.typography.headlineLarge,
      color = EspressoInk,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      StatTile(stringResource(R.string.label_caught_total), records.totalCatches.toString(), Modifier.weight(1f))
      StatTile(stringResource(R.string.label_total_km), String.format(Locale.US, "%.1f", records.totalDistanceKm), Modifier.weight(1f))
      StatTile(stringResource(R.string.label_feathers), records.totalFeathers.toString(), Modifier.weight(1f))
    }

    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = stringResource(R.string.label_render_mode),
      style = MaterialTheme.typography.headlineMedium,
      color = SunTerracotta,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RenderMode.entries.forEach { mode ->
        val selected = mode == records.renderMode
        Surface(
          onClick = { onSelectRenderMode(mode) },
          shape = RoundedCornerShape(14.dp),
          color = if (selected) NitroBlue else DuneSandLight,
          border = BorderStroke(1.5.dp, if (selected) EspressoInk.copy(alpha = 0.25f) else DesertGold.copy(alpha = 0.5f)),
          modifier = Modifier.weight(1f).height(48.dp).testTag("render_mode_${mode.key}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = stringResource(mode.labelRes),
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) DuneCream else EspressoInk,
            )
          }
        }
      }
    }
    Text(
      text = stringResource(records.renderMode.descRes),
      style = MaterialTheme.typography.bodyMedium,
      color = CanyonBrown,
    )

    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = stringResource(R.string.label_graphics_quality),
      style = MaterialTheme.typography.headlineMedium,
      color = SunTerracotta,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      GraphicsQuality.entries.chunked(2).forEach { rowItems ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rowItems.forEach { quality ->
            val selected = quality == records.graphicsQuality
            Surface(
              onClick = { onSelectGraphics(quality) },
              shape = RoundedCornerShape(14.dp),
              color = if (selected) SunTerracotta else DuneSandLight,
              border = BorderStroke(1.5.dp, if (selected) EspressoInk.copy(alpha = 0.25f) else DesertGold.copy(alpha = 0.5f)),
              modifier = Modifier.weight(1f).height(48.dp).testTag("gfx_${quality.key}"),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
              ) {
                Text(
                  text = stringResource(quality.labelRes),
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) DuneCream else EspressoInk,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
    Text(
      text = stringResource(records.graphicsQuality.descRes),
      style = MaterialTheme.typography.bodyMedium,
      color = CanyonBrown,
    )

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.label_rules_title),
      style = MaterialTheme.typography.headlineMedium,
      color = SunTerracotta,
    )

    RuleRow(Icons.Rounded.Speed, stringResource(R.string.rule_ostrich))
    RuleRow(Icons.Rounded.Route, stringResource(R.string.rule_fox))
    RuleRow(Icons.Rounded.Bolt, stringResource(R.string.rule_nitro))
    RuleRow(Icons.Rounded.Terrain, stringResource(R.string.rule_steer))

    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { AppActions.rateApp(context) },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, DesertGold),
        modifier = Modifier.weight(1f).height(48.dp).testTag("records_rate_button"),
      ) {
        Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.cd_rate_app), tint = DesertGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.action_rate_app), style = MaterialTheme.typography.labelSmall, color = EspressoInk, maxLines = 1)
      }
      OutlinedButton(
        onClick = { AppActions.shareApp(context) },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, NitroBlue),
        modifier = Modifier.weight(1f).height(48.dp).testTag("records_share_button"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_share_app), tint = NitroBlue, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.action_share_app), style = MaterialTheme.typography.labelSmall, color = NitroBlue, maxLines = 1)
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = { onOpenLegalPage("privacy.html") },
        modifier = Modifier.testTag("privacy_policy_button"),
      ) {
        Text(
          text = stringResource(R.string.action_privacy_policy),
          style = MaterialTheme.typography.labelMedium,
          color = CanyonBrown,
          maxLines = 1,
        )
      }
      TextButton(
        onClick = { onOpenLegalPage("terms.html") },
        modifier = Modifier.testTag("terms_button"),
      ) {
        Text(
          text = stringResource(R.string.action_terms),
          style = MaterialTheme.typography.labelMedium,
          color = CanyonBrown,
          maxLines = 1,
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = onOpenUpdates,
        modifier = Modifier.testTag("records_updates_button"),
      ) {
        Text(
          text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${stringResource(R.string.updates_title)}",
          style = MaterialTheme.typography.labelSmall,
          color = SunTerracotta,
        )
      }
      TextButton(
        onClick = onClose,
        modifier = Modifier.testTag("close_records_button"),
      ) {
        Text(
          text = stringResource(R.string.label_close),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = SunTerracotta,
        )
      }
    }
  }
}

@Composable
private fun HubActionTile(
  icon: ImageVector,
  label: String,
  tint: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = EspressoInk.copy(alpha = 0.80f),
    border = BorderStroke(1.2.dp, DesertGold.copy(alpha = 0.65f)),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.height(58.dp).padding(horizontal = 4.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = DuneCream,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DuneSandLight,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineLarge,
        color = EspressoInk,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = CanyonBrown,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun RuleRow(icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = DesertGold.copy(alpha = 0.45f),
      modifier = Modifier.size(34.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = EspressoInk,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = CanyonBrown,
    )
  }
}
