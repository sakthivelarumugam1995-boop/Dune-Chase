package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RecordsRepository
import com.example.game.ChaseEngine
import com.example.game.ChaseHudSnapshot
import com.example.game.DesertTrail
import com.example.game.GraphicsQuality
import com.example.game.PlayerRecords
import com.example.game.RenderMode
import com.example.game.ScreenMode
import com.example.game.SoundEffects
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChaseViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val repository = RecordsRepository(application.applicationContext)
  val sound = SoundEffects()
  val engine = ChaseEngine()

  val records: StateFlow<PlayerRecords> =
    repository.recordsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = PlayerRecords(),
    )

  private val _selectedTrail = MutableStateFlow(DesertTrail.SUNBURST)
  val selectedTrail: StateFlow<DesertTrail> = _selectedTrail.asStateFlow()

  private val _screenMode = MutableStateFlow(ScreenMode.HOME)
  val screenMode: StateFlow<ScreenMode> = _screenMode.asStateFlow()

  private val _websitePage = MutableStateFlow("index.html")
  val websitePage: StateFlow<String> = _websitePage.asStateFlow()

  private val _hud = MutableStateFlow(ChaseHudSnapshot())
  val hud: StateFlow<ChaseHudSnapshot> = _hud.asStateFlow()

  private val _recordsLoaded = MutableStateFlow(false)
  val recordsLoaded: StateFlow<Boolean> = _recordsLoaded.asStateFlow()

  private var lastResultNewBest = false
  private var hudAccumSec = 0f
  private var lastCalloutId = -1
  private var lastOffRoad = false
  private var lastSlipstream = false
  private var lastStumbled = false
  private var lastNitroActive = false
  private var lastOstrichBoost = false

  init {
    engine.startNewChase(DesertTrail.SUNBURST, startActive = false)
    viewModelScope.launch {
      repository.recordsFlow.collect { rec ->
        _recordsLoaded.value = true
        sound.enabled = rec.soundEnabled
        pushHudSnapshot()
      }
    }
  }

  private fun pushHudSnapshot() {
    val rec = records.value
    _hud.value =
      engine.snapshot(
        newBestTime = lastResultNewBest,
        walletCoins = rec.walletCoins,
        walletDiamonds = rec.walletDiamonds,
        bankedNitros = rec.bankedNitros,
      )
  }

  fun selectTrail(trail: DesertTrail) {
    _selectedTrail.value = trail
    engine.startNewChase(trail, startActive = false)
    pushHudSnapshot()
  }

  fun startHunt(trail: DesertTrail = _selectedTrail.value) {
    _selectedTrail.value = trail
    lastResultNewBest = false
    viewModelScope.launch {
      val startingNitros = repository.consumeBankedNitros(maxToTake = 3)
      engine.startNewChase(
        selectedTrail = trail,
        startActive = true,
        startingNitroCharges = startingNitros,
      )
      _screenMode.value = ScreenMode.PLAYING
      hudAccumSec = 0f
      lastCalloutId = -1
      pushHudSnapshot()
    }
  }

  fun nextTrailAndHunt() {
    startHunt(_selectedTrail.value.next())
  }

  fun pauseHunt() {
    if (_screenMode.value == ScreenMode.PLAYING) {
      engine.pause()
      _screenMode.value = ScreenMode.PAUSED
    }
  }

  fun resumeHunt() {
    if (_screenMode.value == ScreenMode.PAUSED) {
      engine.resume()
      _screenMode.value = ScreenMode.PLAYING
    }
  }

  fun goHome() {
    engine.goHome()
    _screenMode.value = ScreenMode.HOME
    pushHudSnapshot()
  }

  fun openWebsite(page: String = "index.html") {
    val safePage =
      when (page) {
        "privacy.html", "terms.html", "index.html#community" -> page
        else -> "index.html"
      }
    _websitePage.value = safePage
    engine.goHome()
    _screenMode.value = ScreenMode.WEBSITE
  }

  fun toggleSound() {
    val next = !records.value.soundEnabled
    sound.enabled = next
    viewModelScope.launch {
      repository.setSoundEnabled(next)
    }
  }

  fun setGraphicsQuality(quality: GraphicsQuality) {
    viewModelScope.launch {
      repository.setGraphicsQuality(quality)
    }
  }

  fun setRenderMode(mode: RenderMode) {
    viewModelScope.launch {
      repository.setRenderMode(mode)
    }
  }

  fun markTutorialSeen() {
    viewModelScope.launch {
      repository.setTutorialSeen(true)
    }
  }

  fun markUpdateSeen(versionCode: Int) {
    viewModelScope.launch {
      repository.setLastSeenVersionCode(versionCode)
    }
  }

  fun exchangeCoinsForNitro() {
    val inHunt = _screenMode.value == ScreenMode.PLAYING || _screenMode.value == ScreenMode.PAUSED
    if (inHunt && engine.nitroCharges >= ChaseEngine.NITRO_MAX_CHARGES) return
    viewModelScope.launch {
      val ok = repository.exchangeCoinsForNitro(storeInBank = !inHunt)
      if (ok) {
        if (inHunt) {
          engine.grantExchangedNitro(sound)
        } else {
          sound.playNitroReady()
        }
        pushHudSnapshot()
      }
    }
  }

  fun exchangeDiamondsForNitro() {
    val inHunt = _screenMode.value == ScreenMode.PLAYING || _screenMode.value == ScreenMode.PAUSED
    if (inHunt && engine.nitroCharges >= ChaseEngine.NITRO_MAX_CHARGES) return
    viewModelScope.launch {
      val ok = repository.exchangeDiamondsForNitro(storeInBank = !inHunt)
      if (ok) {
        if (inHunt) {
          engine.grantExchangedNitro(sound)
        } else {
          sound.playNitroReady()
        }
        pushHudSnapshot()
      }
    }
  }

  fun onSteerDrag(normalizedDeltaX: Float) {
    engine.setTargetSteer(normalizedDeltaX)
  }

  fun onActivateNitro(): Boolean {
    val fired = engine.activateNitro(sound)
    if (fired) {
      pushHudSnapshot()
    }
    return fired
  }

  fun onGameFrame(dtSec: Float): ChaseEngine.StepEvents {
    val events = engine.step(dtSec, sound)
    if (events.coinsGained > 0 || events.diamondsGained > 0) {
      val c = events.coinsGained
      val d = events.diamondsGained
      viewModelScope.launch {
        repository.addCurrency(coinsDelta = c, diamondsDelta = d)
      }
    }
    if (events.finishedCaught) {
      _screenMode.value = ScreenMode.CAUGHT
      val trail = engine.trail
      val elapsed = engine.elapsedSec
      val dist = engine.foxDistanceKm
      val feathers = engine.feathersCollected
      viewModelScope.launch {
        lastResultNewBest =
          repository.recordHuntFinish(
            trail = trail,
            caught = true,
            elapsedSec = elapsed,
            distanceKm = dist,
            feathers = feathers,
          )
        pushHudSnapshot()
      }
    } else if (events.finishedEscaped) {
      _screenMode.value = ScreenMode.ESCAPED
      val trail = engine.trail
      val elapsed = engine.elapsedSec
      val dist = engine.foxDistanceKm
      val feathers = engine.feathersCollected
      viewModelScope.launch {
        repository.recordHuntFinish(
          trail = trail,
          caught = false,
          elapsedSec = elapsed,
          distanceKm = dist,
          feathers = feathers,
        )
        pushHudSnapshot()
      }
    }
    hudAccumSec += dtSec
    val calloutId = engine.currentCalloutId
    val discreteChanged =
      events.nitroGranted ||
        events.ostrichBoosted ||
        events.featherPicked ||
        events.coinsGained > 0 ||
        events.diamondsGained > 0 ||
        events.stumbled ||
        events.finishedCaught ||
        events.finishedEscaped ||
        calloutId != lastCalloutId ||
        engine.offRoad != lastOffRoad ||
        engine.slipstreaming != lastSlipstream ||
        engine.isStumbled != lastStumbled ||
        engine.isNitroActive != lastNitroActive ||
        engine.isOstrichBoostActive != lastOstrichBoost
    if (discreteChanged || hudAccumSec >= 0.05f) {
      hudAccumSec = 0f
      lastCalloutId = calloutId
      lastOffRoad = engine.offRoad
      lastSlipstream = engine.slipstreaming
      lastStumbled = engine.isStumbled
      lastNitroActive = engine.isNitroActive
      lastOstrichBoost = engine.isOstrichBoostActive
      pushHudSnapshot()
    }
    return events
  }

  override fun onCleared() {
    super.onCleared()
    sound.release()
  }
}
