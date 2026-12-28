package com.example.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.DesertGold
import com.example.ui.theme.DuneCream
import com.example.ui.theme.EspressoInk

private const val WEBSITE_ASSET_PREFIX = "file:///android_asset/website/"
private const val PUBLIC_GAME_URL = "https://ais-pre-n252x4hmtarjhf34lg65ma-297842788638.asia-northeast1.run.app"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteScreen(
  initialPage: String = "index.html",
  onBackHome: () -> Unit,
) {
  val safePage =
    when (initialPage) {
      "privacy.html", "terms.html" -> initialPage
      else -> "index.html"
    }
  val startUrl = WEBSITE_ASSET_PREFIX + safePage
  val headerTitle =
    when (safePage) {
      "privacy.html" -> stringResource(R.string.action_privacy_policy)
      "terms.html" -> stringResource(R.string.action_terms)
      else -> stringResource(R.string.label_website_title)
    }
  val context = LocalContext.current
  val webView =
    remember(context, startUrl) {
      WebView(context).apply {
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          allowFileAccess = false
          allowContentAccess = false
          mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
          setSupportMultipleWindows(false)
          loadWithOverviewMode = true
          useWideViewPort = true
        }
        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val uri = request?.url ?: return true
              val urlStr = uri.toString()
              if (urlStr.startsWith(WEBSITE_ASSET_PREFIX)) {
                return false
              }
              if (uri.scheme == "https" || uri.scheme == "mailto") {
                try {
                  val action = if (uri.scheme == "mailto") Intent.ACTION_SENDTO else Intent.ACTION_VIEW
                  context.startActivity(Intent(action, uri))
                } catch (_: ActivityNotFoundException) {
                  // No handler available on device
                }
              }
              return true
            }
          }
        loadUrl(startUrl)
      }
    }

  DisposableEffect(webView) {
    onDispose {
      webView.stopLoading()
      webView.destroy()
    }
  }

  BackHandler {
    if (webView.canGoBack()) {
      webView.goBack()
    } else {
      onBackHome()
    }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(EspressoInk)
        .statusBarsPadding()
        .navigationBarsPadding()
        .displayCutoutPadding(),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(EspressoInk)
          .padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        shape = CircleShape,
        color = DuneCream.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, DesertGold.copy(alpha = 0.65f)),
      ) {
        IconButton(
          onClick = onBackHome,
          modifier = Modifier.testTag("website_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back_home),
            tint = DuneCream,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Text(
        text = headerTitle,
        style = MaterialTheme.typography.headlineMedium,
        color = DesertGold,
      )

      Surface(
        shape = CircleShape,
        color = DuneCream.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, DesertGold.copy(alpha = 0.65f)),
      ) {
        IconButton(
          onClick = {
            val shareIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Dune Chase")
                putExtra(Intent.EXTRA_TEXT, "Play Dune Chase: $PUBLIC_GAME_URL")
              }
            try {
              context.startActivity(Intent.createChooser(shareIntent, "Share Dune Chase"))
            } catch (_: ActivityNotFoundException) {
              // Ignore if no share target exists
            }
          },
          modifier = Modifier.testTag("website_share_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = stringResource(R.string.cd_share_website),
            tint = DuneCream,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    AndroidView(
      factory = { webView },
      modifier = Modifier.fillMaxWidth().weight(1f).testTag("website_webview"),
    )
  }
}
