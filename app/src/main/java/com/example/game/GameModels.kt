package com.example.game

import androidx.annotation.StringRes
import com.example.R

enum class DesertTrail(
  val key: String,
  @param:StringRes val nameRes: Int,
  @param:StringRes val descRes: Int,
  val startGapMeters: Float,
  val curveAmp: Float,
  val curveFreq: Float,
  val rampDistanceKm: Float,
  val obstacleRate: Float,
  val escapeGapMeters: Float,
) {
  SUNBURST(
    key = "sunburst",
    nameRes = R.string.trail_sunburst,
    descRes = R.string.trail_desc_sunburst,
    startGapMeters = 320f,
    curveAmp = 1.05f,
    curveFreq = 1.35f,
    rampDistanceKm = 3.2f,
    obstacleRate = 0.75f,
    escapeGapMeters = 900f,
  ),
  CRIMSON(
    key = "crimson",
    nameRes = R.string.trail_crimson,
    descRes = R.string.trail_desc_crimson,
    startGapMeters = 390f,
    curveAmp = 1.38f,
    curveFreq = 1.65f,
    rampDistanceKm = 2.55f,
    obstacleRate = 1.0f,
    escapeGapMeters = 940f,
  ),
  MIRAGE(
    key = "mirage",
    nameRes = R.string.trail_mirage,
    descRes = R.string.trail_desc_mirage,
    startGapMeters = 450f,
    curveAmp = 1.68f,
    curveFreq = 1.95f,
    rampDistanceKm = 2.1f,
    obstacleRate = 1.25f,
    escapeGapMeters = 980f,
  );

  fun next(): DesertTrail {
    val all = entries
    return all[(ordinal + 1) % all.size]
  }
}

enum class ScreenMode {
  HOME,
  PLAYING,
  PAUSED,
  CAUGHT,
  ESCAPED,
  WEBSITE,
}

enum class ObstacleKind {
  BOULDER,
  CACTUS,
  FEATHER,
  COIN,
  DIAMOND,
}

enum class ParticleKind {
  SAND,
  NITRO,
  GOLD,
  ROCK,
  DIAMOND,
}

enum class CalloutType(@param:StringRes val textRes: Int) {
  NITRO_READY(R.string.callout_nitro_ready),
  NITRO_ACTIVE(R.string.callout_nitro_active),
  SLIPSTREAM(R.string.callout_drafting),
  SOFT_SAND(R.string.callout_offroad),
  STUMBLE(R.string.callout_stumble),
  FEATHER(R.string.callout_feather),
  CLOSING_IN(R.string.callout_closing),
  COIN(R.string.callout_coin),
  DIAMOND(R.string.callout_diamond),
  NITRO_EXCHANGED(R.string.callout_nitro_exchanged),
  OSTRICH_BOOST(R.string.callout_ostrich_boost),
}

data class TrackProp(
  val distKm: Float,
  val laneX: Float, // -1f..1f on trail, outside for scenery
  val kind: ObstacleKind,
  var interacted: Boolean = false,
)

data class RoadsideScenery(
  val distKm: Float,
  val side: Float, // -1 left, +1 right
  val offset: Float, // > 1.25f off road
  val variant: Int, // 0 acacia, 1 cactus, 2 rock spire, 3 shrub
  val scale: Float,
)

data class DustParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var age: Float,
  var life: Float,
  var radius: Float,
  var kind: ParticleKind,
)

data class ActiveCallout(
  val type: CalloutType,
  val remainingSec: Float,
  val id: Int,
)

data class ChaseHudSnapshot(
  val foxSpeedKmh: Float = 10f,
  val ostrichSpeedKmh: Float = 20f,
  val foxDistanceKm: Float = 0f,
  val gapMeters: Float = 320f,
  val startGapMeters: Float = 320f,
  val escapeGapMeters: Float = 900f,
  val elapsedSec: Float = 0f,
  val nitroCharges: Int = 0,
  val nitroMaxCharges: Int = 5,
  val nitroProgressToNext: Float = 0f, // 0f..1f inside each 2 km cycle
  val distanceToNextNitroKm: Float = 2f,
  val nitroActive: Boolean = false,
  val ostrichBoostActive: Boolean = false,
  val nitroRemainingRatio: Float = 0f, // 0f..1f
  val nitroUsedCount: Int = 0,
  val feathersCollected: Int = 0,
  val coinsCollected: Int = 0,
  val diamondsCollected: Int = 0,
  val walletCoins: Int = 0,
  val walletDiamonds: Int = 0,
  val bankedNitros: Int = 0,
  val peakOstrichSpeedKmh: Float = 20f,
  val slipstreaming: Boolean = false,
  val offRoad: Boolean = false,
  val stumbled: Boolean = false,
  val newBestTime: Boolean = false,
  val hasSteeredOnce: Boolean = false,
  val activeCallout: ActiveCallout? = null,
)

enum class RenderMode(
  val key: String,
  @param:StringRes val labelRes: Int,
  @param:StringRes val descRes: Int,
) {
  TWO_D("2d", R.string.render_mode_2d, R.string.render_mode_desc_2d),
  THREE_D("3d", R.string.render_mode_3d, R.string.render_mode_desc_3d);

  companion object {
    fun fromKey(key: String?): RenderMode =
      entries.firstOrNull { it.key == key } ?: THREE_D
  }
}

enum class GraphicsQuality(
  val key: String,
  @param:StringRes val labelRes: Int,
  @param:StringRes val descRes: Int,
  val sliceCount: Int,
) {
  SMOOTH("smooth", R.string.gfx_smooth, R.string.gfx_desc_smooth, 36),
  HIGH("high", R.string.gfx_high, R.string.gfx_desc_high, 52),
  ULTRA("ultra", R.string.gfx_ultra, R.string.gfx_desc_ultra, 68),
  FHD_1080P("1080p", R.string.gfx_1080p, R.string.gfx_desc_1080p, 96);

  companion object {
    fun fromKey(key: String?): GraphicsQuality =
      entries.firstOrNull { it.key == key } ?: FHD_1080P
  }
}

data class PlayerRecords(
  val totalCatches: Int = 0,
  val totalHunts: Int = 0,
  val totalDistanceKm: Float = 0f,
  val totalFeathers: Int = 0,
  val walletCoins: Int = 0,
  val walletDiamonds: Int = 0,
  val bankedNitros: Int = 0,
  val bestTimesSec: Map<String, Float> = emptyMap(),
  val soundEnabled: Boolean = true,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.FHD_1080P,
  val renderMode: RenderMode = RenderMode.THREE_D,
  val hasSeenTutorial: Boolean = false,
  val lastSeenVersionCode: Int = 0,
) {
  fun bestTimeFor(trail: DesertTrail): Float? = bestTimesSec[trail.key]
}
