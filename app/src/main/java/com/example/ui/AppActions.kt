package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.game.PlayerRecords
import java.util.Locale

object AppActions {
  const val PUBLIC_GAME_URL =
    "https://ais-pre-n252x4hmtarjhf34lg65ma-297842788638.asia-northeast1.run.app"
  const val DEVELOPER_EMAIL = "sakthivelarumugam1995@gmail.com"

  fun rateApp(context: Context) {
    val pkg = context.packageName
    val marketIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
      val webIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      try {
        context.startActivity(webIntent)
      } catch (_: ActivityNotFoundException) {
        // No store or browser handler available on this device.
      }
    }
  }

  fun shareApp(
    context: Context,
    extraMessage: String? = null,
  ) {
    val playUrl = "https://play.google.com/store/apps/details?id=${context.packageName}"
    val body =
      buildString {
        if (!extraMessage.isNullOrBlank()) {
          appendLine(extraMessage)
          appendLine()
        } else {
          appendLine("Race across sunlit desert highways in Dune Chase!")
          appendLine("Switch between 2D & 3D 1080p modes, collect coins & diamonds, and fire Nitro boosts to catch the speeding ostrich.")
          appendLine()
        }
        appendLine("Play now: $PUBLIC_GAME_URL")
        append("Google Play: $playUrl")
      }
    launchShareChooser(context, "Dune Chase", body)
  }

  fun sharePlayerStats(context: Context, records: PlayerRecords) {
    val bestAny = records.bestTimesSec.values.minOrNull()
    val bestLine =
      if (bestAny != null) {
        String.format(Locale.US, "Best catch: %.1fs · ", bestAny)
      } else {
        ""
      }
    val summary =
      String.format(
        Locale.US,
        "My Dune Chase stats: %d catches · %.1f km driven · %sCan you beat my desert record?",
        records.totalCatches,
        records.totalDistanceKm,
        bestLine,
      )
    shareApp(context, extraMessage = summary)
  }

  fun shareResult(
    context: Context,
    caught: Boolean,
    distanceKm: Float,
    elapsedSec: Float,
    peakSpeedKmh: Int,
  ) {
    val msg =
      if (caught) {
        String.format(
          Locale.US,
          "I caught the ostrich in Dune Chase in %.1fs (%.2f km, peak %d km/h)! Think you can beat my run?",
          elapsedSec,
          distanceKm,
          peakSpeedKmh,
        )
      } else {
        String.format(
          Locale.US,
          "I ran %.2f km chasing the %d km/h ostrich in Dune Chase! Try to catch it!",
          distanceKm,
          peakSpeedKmh,
        )
      }
    shareApp(context, extraMessage = msg)
  }

  fun sendFeedbackEmail(
    context: Context,
    subject: String,
    bodyHint: String,
  ) {
    val uri =
      Uri.parse(
        "mailto:$DEVELOPER_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(bodyHint)}",
      )
    val intent = Intent(Intent.ACTION_SENDTO, uri)
    try {
      context.startActivity(Intent.createChooser(intent, "Send feedback"))
    } catch (_: ActivityNotFoundException) {
      // No email client configured on device.
    }
  }

  private fun launchShareChooser(context: Context, subject: String, text: String) {
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
      }
    try {
      context.startActivity(Intent.createChooser(intent, "Share Dune Chase"))
    } catch (_: ActivityNotFoundException) {
      // No share target available on device.
    }
  }
}
