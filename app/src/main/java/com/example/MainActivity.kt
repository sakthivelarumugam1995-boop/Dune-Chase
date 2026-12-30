package com.example

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.ScreenMode
import com.example.ui.ChaseScreen
import com.example.ui.ChaseViewModel
import com.example.ui.HomeScreen
import com.example.ui.WebsiteScreen
import com.example.ui.theme.DuneChaseTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    super.onCreate(savedInstanceState)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.isNavigationBarContrastEnforced = false
    }
    setContent {
      DuneChaseTheme {
        val chaseViewModel: ChaseViewModel = viewModel()
        val screenMode by chaseViewModel.screenMode.collectAsStateWithLifecycle()
        val selectedTrail by chaseViewModel.selectedTrail.collectAsStateWithLifecycle()
        val records by chaseViewModel.records.collectAsStateWithLifecycle()
        val hud by chaseViewModel.hud.collectAsStateWithLifecycle()
        val websitePage by chaseViewModel.websitePage.collectAsStateWithLifecycle()

        val routeKey =
          when (screenMode) {
            ScreenMode.HOME -> 0
            ScreenMode.WEBSITE -> 1
            else -> 2
          }
        Crossfade(targetState = routeKey, label = "root_screen") { route ->
          when (route) {
            0 ->
              HomeScreen(
                selectedTrail = selectedTrail,
                records = records,
                onSelectTrail = { chaseViewModel.selectTrail(it) },
                onStartHunt = { chaseViewModel.startHunt() },
                onToggleSound = { chaseViewModel.toggleSound() },
                onExchangeCoins = { chaseViewModel.exchangeCoinsForNitro() },
                onExchangeDiamonds = { chaseViewModel.exchangeDiamondsForNitro() },
                onSelectGraphics = { chaseViewModel.setGraphicsQuality(it) },
                onSelectRenderMode = { chaseViewModel.setRenderMode(it) },
                onOpenWebsite = { page -> chaseViewModel.openWebsite(page) },
              )
            1 ->
              WebsiteScreen(
                initialPage = websitePage,
                onBackHome = { chaseViewModel.goHome() },
              )
            else ->
              ChaseScreen(
                viewModel = chaseViewModel,
                screenMode = screenMode,
                hud = hud,
                graphicsQuality = records.graphicsQuality,
                renderMode = records.renderMode,
              )
          }
        }
      }
    }
  }
}
