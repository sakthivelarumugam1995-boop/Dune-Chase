package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ChaseEngine
import com.example.game.DesertTrail
import com.example.game.GraphicsQuality
import com.example.game.PlayerRecords
import com.example.game.RenderMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.duneChaseDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "dune_chase_records")

class RecordsRepository(private val context: Context) {

  private object Keys {
    val totalCatches = intPreferencesKey("total_catches")
    val totalHunts = intPreferencesKey("total_hunts")
    val totalDistanceKm = floatPreferencesKey("total_distance_km")
    val totalFeathers = intPreferencesKey("total_feathers")
    val walletCoins = intPreferencesKey("wallet_coins")
    val walletDiamonds = intPreferencesKey("wallet_diamonds")
    val bankedNitros = intPreferencesKey("banked_nitros")
    val soundEnabled = booleanPreferencesKey("sound_enabled")
    val graphicsQuality = stringPreferencesKey("graphics_quality")
    val renderMode = stringPreferencesKey("render_mode")
    val hasSeenTutorial = booleanPreferencesKey("has_seen_tutorial")
    val lastSeenVersionCode = intPreferencesKey("last_seen_version_code")
    fun bestTime(trailKey: String) = floatPreferencesKey("best_time_$trailKey")
  }

  val recordsFlow: Flow<PlayerRecords> =
    context.duneChaseDataStore.data.map { prefs ->
      val bestMap = buildMap {
        for (trail in DesertTrail.entries) {
          prefs[Keys.bestTime(trail.key)]?.let { put(trail.key, it) }
        }
      }
      PlayerRecords(
        totalCatches = prefs[Keys.totalCatches] ?: 0,
        totalHunts = prefs[Keys.totalHunts] ?: 0,
        totalDistanceKm = prefs[Keys.totalDistanceKm] ?: 0f,
        totalFeathers = prefs[Keys.totalFeathers] ?: 0,
        walletCoins = prefs[Keys.walletCoins] ?: 0,
        walletDiamonds = prefs[Keys.walletDiamonds] ?: 0,
        bankedNitros = prefs[Keys.bankedNitros] ?: 0,
        bestTimesSec = bestMap,
        soundEnabled = prefs[Keys.soundEnabled] ?: true,
        graphicsQuality = GraphicsQuality.fromKey(prefs[Keys.graphicsQuality]),
        renderMode = RenderMode.fromKey(prefs[Keys.renderMode]),
        hasSeenTutorial = prefs[Keys.hasSeenTutorial] ?: false,
        lastSeenVersionCode = prefs[Keys.lastSeenVersionCode] ?: 0,
      )
    }

  suspend fun recordHuntFinish(
    trail: DesertTrail,
    caught: Boolean,
    elapsedSec: Float,
    distanceKm: Float,
    feathers: Int,
  ): Boolean {
    var isNewBest = false
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.totalHunts] = (prefs[Keys.totalHunts] ?: 0) + 1
      prefs[Keys.totalDistanceKm] = (prefs[Keys.totalDistanceKm] ?: 0f) + distanceKm
      prefs[Keys.totalFeathers] = (prefs[Keys.totalFeathers] ?: 0) + feathers
      if (caught) {
        prefs[Keys.totalCatches] = (prefs[Keys.totalCatches] ?: 0) + 1
        val bestKey = Keys.bestTime(trail.key)
        val prevBest = prefs[bestKey]
        if (prevBest == null || elapsedSec < prevBest) {
          prefs[bestKey] = elapsedSec
          isNewBest = true
        }
      }
    }
    return isNewBest
  }

  suspend fun addCurrency(coinsDelta: Int, diamondsDelta: Int) {
    if (coinsDelta == 0 && diamondsDelta == 0) return
    context.duneChaseDataStore.edit { prefs ->
      if (coinsDelta != 0) {
        prefs[Keys.walletCoins] = ((prefs[Keys.walletCoins] ?: 0) + coinsDelta).coerceAtLeast(0)
      }
      if (diamondsDelta != 0) {
        prefs[Keys.walletDiamonds] = ((prefs[Keys.walletDiamonds] ?: 0) + diamondsDelta).coerceAtLeast(0)
      }
    }
  }

  suspend fun exchangeCoinsForNitro(storeInBank: Boolean): Boolean {
    var success = false
    context.duneChaseDataStore.edit { prefs ->
      val currentCoins = prefs[Keys.walletCoins] ?: 0
      if (currentCoins >= ChaseEngine.COINS_PER_NITRO) {
        prefs[Keys.walletCoins] = currentCoins - ChaseEngine.COINS_PER_NITRO
        if (storeInBank) {
          prefs[Keys.bankedNitros] = (prefs[Keys.bankedNitros] ?: 0) + 1
        }
        success = true
      }
    }
    return success
  }

  suspend fun exchangeDiamondsForNitro(storeInBank: Boolean): Boolean {
    var success = false
    context.duneChaseDataStore.edit { prefs ->
      val currentDiamonds = prefs[Keys.walletDiamonds] ?: 0
      if (currentDiamonds >= ChaseEngine.DIAMONDS_PER_NITRO) {
        prefs[Keys.walletDiamonds] = currentDiamonds - ChaseEngine.DIAMONDS_PER_NITRO
        if (storeInBank) {
          prefs[Keys.bankedNitros] = (prefs[Keys.bankedNitros] ?: 0) + 1
        }
        success = true
      }
    }
    return success
  }

  suspend fun consumeBankedNitros(maxToTake: Int): Int {
    var taken = 0
    context.duneChaseDataStore.edit { prefs ->
      val banked = prefs[Keys.bankedNitros] ?: 0
      taken = banked.coerceAtMost(maxToTake).coerceAtLeast(0)
      if (taken > 0) {
        prefs[Keys.bankedNitros] = banked - taken
      }
    }
    return taken
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.soundEnabled] = enabled
    }
  }

  suspend fun setGraphicsQuality(quality: GraphicsQuality) {
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.graphicsQuality] = quality.key
    }
  }

  suspend fun setRenderMode(mode: RenderMode) {
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.renderMode] = mode.key
    }
  }

  suspend fun setTutorialSeen(seen: Boolean = true) {
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.hasSeenTutorial] = seen
    }
  }

  suspend fun setLastSeenVersionCode(versionCode: Int) {
    context.duneChaseDataStore.edit { prefs ->
      prefs[Keys.lastSeenVersionCode] = versionCode
    }
  }
}
