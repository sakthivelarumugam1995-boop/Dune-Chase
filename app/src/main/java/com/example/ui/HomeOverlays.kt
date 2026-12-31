package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.R
import com.example.game.PlayerRecords
import com.example.ui.theme.CanyonBrown
import com.example.ui.theme.DesertGold
import com.example.ui.theme.DuneCream
import com.example.ui.theme.DuneSandLight
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroGold
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SunTerracotta

private data class TutorialStep(
  val icon: ImageVector,
  val accent: Color,
  val titleRes: Int,
  val bodyRes: Int,
)

private val TutorialSteps =
  listOf(
    TutorialStep(
      icon = Icons.Rounded.Route,
      accent = SunTerracotta,
      titleRes = R.string.tutorial_step1_title,
      bodyRes = R.string.tutorial_step1_body,
    ),
    TutorialStep(
      icon = Icons.Rounded.Bolt,
      accent = NitroBlue,
      titleRes = R.string.tutorial_step2_title,
      bodyRes = R.string.tutorial_step2_body,
    ),
    TutorialStep(
      icon = Icons.Rounded.ViewInAr,
      accent = SageGreen,
      titleRes = R.string.tutorial_step3_title,
      bodyRes = R.string.tutorial_step3_body,
    ),
  )

@Composable
fun TutorialDialog(
  onDismiss: () -> Unit,
) {
  var stepIndex by remember { mutableIntStateOf(0) }
  val step = TutorialSteps[stepIndex]
  val isLast = stepIndex == TutorialSteps.lastIndex

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = DuneCream,
      border = BorderStroke(2.5.dp, DesertGold),
      modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp).testTag("tutorial_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.tutorial_header),
            style = MaterialTheme.typography.labelLarge,
            color = SunTerracotta,
          )
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("tutorial_skip_button"),
          ) {
            Text(
              text = stringResource(R.string.tutorial_skip),
              style = MaterialTheme.typography.labelMedium,
              color = CanyonBrown,
            )
          }
        }

        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(84.dp)
              .clip(CircleShape)
              .background(step.accent.copy(alpha = 0.16f)),
        ) {
          Icon(
            imageVector = step.icon,
            contentDescription = null,
            tint = step.accent,
            modifier = Modifier.size(44.dp),
          )
        }

        Text(
          text = stringResource(step.titleRes),
          style = MaterialTheme.typography.headlineLarge,
          color = EspressoInk,
          textAlign = TextAlign.Center,
        )

        Text(
          text = stringResource(step.bodyRes),
          style = MaterialTheme.typography.bodyMedium,
          color = CanyonBrown,
          textAlign = TextAlign.Center,
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(top = 4.dp),
        ) {
          TutorialSteps.indices.forEach { idx ->
            val active = idx == stepIndex
            Box(
              modifier =
                Modifier.height(8.dp)
                  .width(if (active) 24.dp else 8.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(if (active) SunTerracotta else DesertGold.copy(alpha = 0.45f)),
            )
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (stepIndex > 0) {
            OutlinedButton(
              onClick = { stepIndex-- },
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.5.dp, CanyonBrown.copy(alpha = 0.45f)),
              modifier = Modifier.weight(1f).height(50.dp).testTag("tutorial_back_button"),
            ) {
              Text(
                text = stringResource(R.string.tutorial_back),
                style = MaterialTheme.typography.labelLarge,
                color = CanyonBrown,
              )
            }
          }
          Button(
            onClick = {
              if (isLast) onDismiss() else stepIndex++
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SunTerracotta, contentColor = DuneCream),
            modifier = Modifier.weight(1.3f).height(50.dp).testTag("tutorial_next_button"),
          ) {
            Text(
              text = stringResource(if (isLast) R.string.tutorial_done else R.string.tutorial_next),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
fun WhatsNewSheetContent(
  onShare: () -> Unit,
  onClose: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = NitroBlue.copy(alpha = 0.16f),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.NewReleases,
            contentDescription = null,
            tint = NitroBlue,
            modifier = Modifier.size(24.dp),
          )
        }
      }
      Column {
        Text(
          text = stringResource(R.string.updates_title),
          style = MaterialTheme.typography.headlineLarge,
          color = EspressoInk,
        )
        Text(
          text = "Dune Chase v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
          style = MaterialTheme.typography.labelMedium,
          color = SunTerracotta,
        )
      }
    }

    UpdateNoteRow(Icons.Rounded.ViewInAr, NitroBlue, stringResource(R.string.update_note_render))
    UpdateNoteRow(Icons.Rounded.Route, SunTerracotta, stringResource(R.string.update_note_tutorial))
    UpdateNoteRow(Icons.Rounded.Forum, SageGreen, stringResource(R.string.update_note_community))
    UpdateNoteRow(Icons.Rounded.Star, DesertGold, stringResource(R.string.update_note_social))
    UpdateNoteRow(Icons.Rounded.Speed, CanyonBrown, stringResource(R.string.update_note_perf))

    Spacer(modifier = Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onShare,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, NitroBlue),
        modifier = Modifier.weight(1f).height(50.dp).testTag("updates_share_button"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, tint = NitroBlue, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_share_app), style = MaterialTheme.typography.labelLarge, color = NitroBlue, maxLines = 1)
      }
      Button(
        onClick = onClose,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SunTerracotta, contentColor = DuneCream),
        modifier = Modifier.weight(1f).height(50.dp).testTag("updates_close_button"),
      ) {
        Text(stringResource(R.string.tutorial_done), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun UpdateNoteRow(icon: ImageVector, accent: Color, text: String) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DuneSandLight,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.16f),
        modifier = Modifier.size(36.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
      }
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = EspressoInk,
      )
    }
  }
}

@Composable
fun CommunitySheetContent(
  records: PlayerRecords,
  onOpenWebHub: () -> Unit,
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
      text = stringResource(R.string.community_title),
      style = MaterialTheme.typography.headlineLarge,
      color = EspressoInk,
    )
    Text(
      text = stringResource(R.string.community_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = CanyonBrown,
    )

    // Personal Challenge Milestones backed by real local DataStore progress
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = DuneSandLight,
      border = BorderStroke(1.dp, DesertGold.copy(alpha = 0.6f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SunTerracotta, modifier = Modifier.size(18.dp))
          Text(
            text = stringResource(R.string.community_challenges),
            style = MaterialTheme.typography.labelLarge,
            color = EspressoInk,
          )
        }
        ChallengeBar(stringResource(R.string.challenge_first_catch), records.totalCatches, 1, SunTerracotta)
        ChallengeBar(stringResource(R.string.challenge_five_catches), records.totalCatches, 5, NitroBlue)
        ChallengeBar(stringResource(R.string.challenge_distance_10km), records.totalDistanceKm.toInt(), 10, SageGreen)
        ChallengeBar(stringResource(R.string.challenge_coins_50), records.walletCoins, 50, DesertGold)
      }
    }

    // Pro Chase Tips
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = EspressoInk.copy(alpha = 0.06f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.community_tips_title),
          style = MaterialTheme.typography.labelLarge,
          color = SunTerracotta,
        )
        Text(stringResource(R.string.community_tip_1), style = MaterialTheme.typography.bodyMedium, color = CanyonBrown)
        Text(stringResource(R.string.community_tip_2), style = MaterialTheme.typography.bodyMedium, color = CanyonBrown)
        Text(stringResource(R.string.community_tip_3), style = MaterialTheme.typography.bodyMedium, color = CanyonBrown)
      }
    }

    // Real Community & Feedback actions
    Button(
      onClick = { AppActions.sharePlayerStats(context, records) },
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = NitroBlue, contentColor = DuneCream),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("community_share_stats_button"),
    ) {
      Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(stringResource(R.string.action_share_stats), style = MaterialTheme.typography.labelLarge)
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = {
          AppActions.sendFeedbackEmail(
            context = context,
            subject = "Dune Chase v${BuildConfig.VERSION_NAME} — Feedback & Tips",
            bodyHint = "Share your favorite trail, desert tips, or feature ideas:\n\n",
          )
        },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, SunTerracotta),
        modifier = Modifier.weight(1f).height(48.dp).testTag("community_feedback_button"),
      ) {
        Icon(Icons.Rounded.Email, contentDescription = null, tint = SunTerracotta, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(stringResource(R.string.action_feedback), style = MaterialTheme.typography.labelMedium, color = SunTerracotta, maxLines = 1)
      }
      OutlinedButton(
        onClick = onOpenWebHub,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, CanyonBrown.copy(alpha = 0.6f)),
        modifier = Modifier.weight(1f).height(48.dp).testTag("community_web_hub_button"),
      ) {
        Icon(Icons.Rounded.Language, contentDescription = null, tint = CanyonBrown, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(stringResource(R.string.action_web_hub), style = MaterialTheme.typography.labelMedium, color = CanyonBrown, maxLines = 1)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = { AppActions.rateApp(context) },
        modifier = Modifier.testTag("community_rate_button"),
      ) {
        Icon(Icons.Rounded.Star, contentDescription = null, tint = DesertGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.action_rate_app), style = MaterialTheme.typography.labelLarge, color = EspressoInk)
      }
      TextButton(
        onClick = onClose,
        modifier = Modifier.testTag("community_close_button"),
      ) {
        Text(stringResource(R.string.label_close), style = MaterialTheme.typography.labelLarge, color = SunTerracotta)
      }
    }
  }
}

@Composable
private fun ChallengeBar(
  label: String,
  current: Int,
  target: Int,
  color: Color,
) {
  val done = current >= target
  val progress = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (done) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SageGreen, modifier = Modifier.size(15.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = EspressoInk)
      }
      Text(
        text = "${current.coerceAtMost(target)}/$target",
        style = MaterialTheme.typography.labelSmall,
        color = if (done) SageGreen else CanyonBrown,
        fontWeight = FontWeight.Bold,
      )
    }
    LinearProgressIndicator(
      progress = { progress },
      modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
      color = if (done) SageGreen else color,
      trackColor = DuneCream,
    )
  }
}
