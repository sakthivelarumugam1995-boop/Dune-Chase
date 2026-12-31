package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core deterministic simulation engine for Dune Chase.
 *
 * Physics honors the player brief directly:
 * - Ostrich runs along a curved desert path, accelerating from 20 km/h up to 80 km/h (105 km/h boost every 5 km).
 * - Fox cruises at 10 km/h on the black desert highway (85 km/h during Nitro).
 * - Every 2.0 km traveled grants a Nitro Boost charge to catch the ostrich.
 */
class ChaseEngine {

  companion object {
    const val FOX_BASE_SPEED_KMH = 10f
    const val FOX_SLIPSTREAM_BONUS_KMH = 4f
    const val FOX_OFFROAD_SPEED_KMH = 8f
    const val FOX_STUMBLE_SPEED_KMH = 5f
    const val FOX_NITRO_SPEED_KMH = 85f

    const val OSTRICH_MIN_SPEED_KMH = 20f
    const val OSTRICH_MAX_SPEED_KMH = 80f
    const val OSTRICH_BOOST_INTERVAL_KM = 5.0f
    const val OSTRICH_BOOST_DURATION_SEC = 3.2f
    const val OSTRICH_BOOST_SPEED_KMH = 105f

    const val NITRO_INTERVAL_KM = 2.0f
    const val NITRO_DURATION_SEC = 3.9f
    const val NITRO_MAX_CHARGES = 5

    const val COIN_INTERVAL_KM = 0.1f // 100 meters
    const val DIAMOND_INTERVAL_KM = 0.5f // 500 meters
    const val COINS_PER_NITRO = 50
    const val DIAMONDS_PER_NITRO = 20

    const val CATCH_GAP_METERS = 30f
    const val STUMBLE_DURATION_SEC = 0.65f

    // Arcade distance pacing calibrated for the 10 km/h fox cruise (~20s per 2.0 km gate).
    const val DISPLAY_TIME_SCALE = 36.0f
    // Scales net speed difference into tense, fair pursuit distance.
    const val PURSUIT_GAP_SCALE = 0.08f
    const val VISIBLE_HORIZON_KM = 0.52f
  }

  var trail: DesertTrail = DesertTrail.SUNBURST
    private set

  var status: ScreenMode = ScreenMode.HOME
    private set

  var foxDistanceKm: Float = 0f
    private set

  var foxLaneX: Float = 0f // -1.35..1.35 (trail surface is -0.96..0.96)
    private set

  private var targetSteerLaneX: Float = 0f

  var foxSpeedKmh: Float = FOX_BASE_SPEED_KMH
    private set

  var ostrichSpeedKmh: Float = OSTRICH_MIN_SPEED_KMH
    private set

  var gapMeters: Float = DesertTrail.SUNBURST.startGapMeters
    private set

  var elapsedSec: Float = 0f
    private set

  var nitroCharges: Int = 0
    private set

  var nitroRemainingSec: Float = 0f
    private set

  var ostrichBoostRemainingSec: Float = 0f
    private set

  var nitroUsedCount: Int = 0
    private set

  var feathersCollected: Int = 0
    private set

  var coinsCollected: Int = 0
    private set

  var diamondsCollected: Int = 0
    private set

  var peakOstrichSpeedKmh: Float = OSTRICH_MIN_SPEED_KMH
    private set

  var stumbleRemainingSec: Float = 0f
    private set

  var shakeIntensity: Float = 0f
    private set

  var nitroFlashAlpha: Float = 0f
    private set

  var slipstreaming: Boolean = false
    private set

  var offRoad: Boolean = false
    private set

  var hasSteeredOnce: Boolean = false
    private set

  var nextNitroGateIndex: Int = 1 // 1 -> 2.0 km, 2 -> 4.0 km, ...
    private set

  var nextOstrichBoostIndex: Int = 1 // 1 -> 5.0 km, 2 -> 10.0 km, ...
    private set

  var horizonParallax: Float = 0f
    private set

  var foxStridePhase: Float = 0f
    private set

  var ostrichStridePhase: Float = 0f
    private set

  var foxLeanAngle: Float = 0f
    private set

  var currentCurve: Float = 0f
    private set

  val props = ArrayList<TrackProp>(48)
  val scenery = ArrayList<RoadsideScenery>(96)
  val particles = ArrayList<DustParticle>(140)
  private val particlePool = ArrayList<DustParticle>(160)

  private var activeCallout: ActiveCallout? = null
  private var activeCalloutRemainingSec: Float = 0f
  private var nextCalloutId: Int = 1
  private val reusableEvents = StepEvents()
  private var lastSpawnedPropKm: Float = 0.25f
  private var nextCoinIndex: Int = 1 // 1 -> 100 m, 2 -> 200 m, ...
  private var nextDiamondIndex: Int = 1 // 1 -> 500 m, 2 -> 1000 m, ...
  private var lastSpawnedSceneryKm: Float = 0f
  private var closedInCalledOut: Boolean = false
  private var softSandCalloutCooldown: Float = 0f
  private var slipstreamCalloutCooldown: Float = 0f
  private var particleSpawnTimer: Float = 0f
  private var ostrichParticleTimer: Float = 0f
  private var rng = Random(2026)

  val isNitroActive: Boolean
    get() = nitroRemainingSec > 0f

  val isOstrichBoostActive: Boolean
    get() = ostrichBoostRemainingSec > 0f

  val isStumbled: Boolean
    get() = stumbleRemainingSec > 0f

  val ostrichDistanceKm: Float
    get() = foxDistanceKm + gapMeters / 1000f

  val currentCalloutId: Int
    get() = activeCallout?.id ?: -1

  /**
   * Multi-harmonic S-curve road curvature at any distance [distKm].
   */
  fun curveAt(distKm: Float, targetTrail: DesertTrail = trail): Float {
    val f = targetTrail.curveFreq
    val s1 = sin(distKm * 3.1f * f)
    val s2 = 0.55f * sin(distKm * 6.4f * f + 1.1f)
    val s3 = 0.30f * cos(distKm * 1.9f * f - 0.5f)
    return (s1 + s2 + s3) * 0.62f * targetTrail.curveAmp
  }

  /**
   * Smooth lateral weaving of the ostrich along the curved desert trail.
   */
  fun ostrichLaneAt(distKm: Float, targetTrail: DesertTrail = trail): Float {
    val curve = curveAt(distKm, targetTrail)
    val weave = 0.42f * sin(distKm * 5.2f * targetTrail.curveFreq + 0.6f)
    return (curve * 0.22f + weave).coerceIn(-0.62f, 0.62f)
  }

  fun startNewChase(
    selectedTrail: DesertTrail,
    startActive: Boolean = true,
    startingNitroCharges: Int = 0,
  ) {
    trail = selectedTrail
    status = if (startActive) ScreenMode.PLAYING else ScreenMode.HOME
    foxDistanceKm = 0f
    foxLaneX = 0f
    targetSteerLaneX = 0f
    foxSpeedKmh = FOX_BASE_SPEED_KMH
    ostrichSpeedKmh = OSTRICH_MIN_SPEED_KMH
    gapMeters = selectedTrail.startGapMeters
    elapsedSec = 0f
    nitroCharges = startingNitroCharges.coerceIn(0, NITRO_MAX_CHARGES)
    nitroRemainingSec = 0f
    ostrichBoostRemainingSec = 0f
    nitroUsedCount = 0
    feathersCollected = 0
    coinsCollected = 0
    diamondsCollected = 0
    peakOstrichSpeedKmh = OSTRICH_MIN_SPEED_KMH
    stumbleRemainingSec = 0f
    shakeIntensity = 0f
    nitroFlashAlpha = 0f
    slipstreaming = false
    offRoad = false
    hasSteeredOnce = false
    nextNitroGateIndex = 1
    nextOstrichBoostIndex = 1
    horizonParallax = 0f
    foxStridePhase = 0f
    ostrichStridePhase = 0f
    foxLeanAngle = 0f
    currentCurve = curveAt(0f, selectedTrail)
    activeCallout = null
    activeCalloutRemainingSec = 0f
    closedInCalledOut = false
    softSandCalloutCooldown = 0f
    slipstreamCalloutCooldown = 0f
    lastSpawnedPropKm = 0.24f
    nextCoinIndex = 1
    nextDiamondIndex = 1
    lastSpawnedSceneryKm = -0.05f
    rng = Random(System.nanoTime().toInt())

    props.clear()
    scenery.clear()
    recycleAllParticles()
    populateWorldAhead()
  }

  fun setTargetSteer(normalizedDelta: Float) {
    if (abs(normalizedDelta) > 0.002f) {
      hasSteeredOnce = true
    }
    targetSteerLaneX = (targetSteerLaneX + normalizedDelta).coerceIn(-1.32f, 1.32f)
  }

  fun setTargetLane(laneX: Float) {
    hasSteeredOnce = true
    targetSteerLaneX = laneX.coerceIn(-1.32f, 1.32f)
  }

  fun activateNitro(sound: SoundEffects? = null): Boolean {
    if (status != ScreenMode.PLAYING || nitroCharges <= 0 || isNitroActive) return false
    nitroCharges -= 1
    nitroRemainingSec = NITRO_DURATION_SEC
    nitroUsedCount += 1
    nitroFlashAlpha = 0.85f
    shakeIntensity = 1.0f
    stumbleRemainingSec = 0f
    pushCallout(CalloutType.NITRO_ACTIVE, 1.45f)
    sound?.playNitroBoost()
    return true
  }

  fun grantExchangedNitro(sound: SoundEffects? = null): Boolean {
    if (nitroCharges >= NITRO_MAX_CHARGES) return false
    nitroCharges += 1
    nitroFlashAlpha = 0.45f
    pushCallout(CalloutType.NITRO_EXCHANGED, 1.35f)
    sound?.playNitroReady()
    return true
  }

  fun pause() {
    if (status == ScreenMode.PLAYING) {
      status = ScreenMode.PAUSED
    }
  }

  fun resume() {
    if (status == ScreenMode.PAUSED) {
      status = ScreenMode.PLAYING
    }
  }

  fun goHome() {
    status = ScreenMode.HOME
  }

  /**
   * Advances simulation by [rawDtSec] seconds. Returns event callback flags via [StepEvents].
   */
  fun step(rawDtSec: Float, sound: SoundEffects? = null): StepEvents {
    val events = reusableEvents
    events.reset()
    val dt = rawDtSec.coerceIn(0f, 0.05f)
    if (status != ScreenMode.PLAYING) return events

    elapsedSec += dt

    // Smooth steering response with subtle natural curve drift push.
    currentCurve = curveAt(foxDistanceKm)
    val driftPush = -currentCurve * 0.14f * (foxSpeedKmh / FOX_BASE_SPEED_KMH)
    targetSteerLaneX = (targetSteerLaneX + driftPush * dt).coerceIn(-1.32f, 1.32f)
    val prevLane = foxLaneX
    val steerLerp = (dt * 11f).coerceAtMost(1f)
    foxLaneX += (targetSteerLaneX - foxLaneX) * steerLerp
    val laneVelocity = if (dt > 0f) (foxLaneX - prevLane) / dt else 0f
    foxLeanAngle += ((laneVelocity * 0.11f + currentCurve * 0.08f).coerceIn(-0.42f, 0.42f) - foxLeanAngle) *
      (dt * 10f).coerceAtMost(1f)

    // Decay timers.
    if (stumbleRemainingSec > 0f) stumbleRemainingSec = (stumbleRemainingSec - dt).coerceAtLeast(0f)
    if (nitroRemainingSec > 0f) nitroRemainingSec = (nitroRemainingSec - dt).coerceAtLeast(0f)
    if (ostrichBoostRemainingSec > 0f) ostrichBoostRemainingSec = (ostrichBoostRemainingSec - dt).coerceAtLeast(0f)
    if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)
    if (nitroFlashAlpha > 0f) nitroFlashAlpha = (nitroFlashAlpha - dt * 2.0f).coerceAtLeast(0f)
    if (softSandCalloutCooldown > 0f) softSandCalloutCooldown -= dt
    if (slipstreamCalloutCooldown > 0f) slipstreamCalloutCooldown -= dt
    if (activeCallout != null) {
      activeCalloutRemainingSec -= dt
      if (activeCalloutRemainingSec <= 0f) {
        activeCallout = null
        activeCalloutRemainingSec = 0f
      }
    }

    // Ostrich speed: starts at 20 km/h, rises smoothly up to 80 km/h, and turbo boosts every 5 km!
    val nextOstrichBoostKm = nextOstrichBoostIndex * OSTRICH_BOOST_INTERVAL_KM
    if (ostrichDistanceKm >= nextOstrichBoostKm) {
      nextOstrichBoostIndex += 1
      ostrichBoostRemainingSec = OSTRICH_BOOST_DURATION_SEC
      pushCallout(CalloutType.OSTRICH_BOOST, 1.75f)
      sound?.playNitroBoost()
      events.ostrichBoosted = true
    }

    val rampProgress = (foxDistanceKm / trail.rampDistanceKm).coerceIn(0f, 1f)
    val baseOstrichSpeed =
      OSTRICH_MIN_SPEED_KMH + (OSTRICH_MAX_SPEED_KMH - OSTRICH_MIN_SPEED_KMH) * rampProgress
    val ostrichCurveMag = abs(curveAt(ostrichDistanceKm))
    val cornerDip = (ostrichCurveMag * 5.2f).coerceAtMost(9.5f) * (0.35f + 0.65f * rampProgress)
    val targetOstrichSpeed =
      if (isOstrichBoostActive) {
        OSTRICH_BOOST_SPEED_KMH
      } else {
        (baseOstrichSpeed - cornerDip).coerceIn(OSTRICH_MIN_SPEED_KMH, OSTRICH_MAX_SPEED_KMH)
      }
    ostrichSpeedKmh += (targetOstrichSpeed - ostrichSpeedKmh) * (dt * (if (isOstrichBoostActive) 9.0f else 4.5f)).coerceAtMost(1f)
    if (!isOstrichBoostActive && baseOstrichSpeed >= OSTRICH_MAX_SPEED_KMH - 0.5f && ostrichCurveMag < 0.35f) {
      ostrichSpeedKmh = OSTRICH_MAX_SPEED_KMH
    }
    if (ostrichSpeedKmh > peakOstrichSpeedKmh) peakOstrichSpeedKmh = ostrichSpeedKmh

    // Fox speed conditions.
    offRoad = abs(foxLaneX) > 0.96f
    val ostrichLane = ostrichLaneAt(ostrichDistanceKm)
    slipstreaming =
      !isNitroActive &&
        !isStumbled &&
        !offRoad &&
        gapMeters in 30f..260f &&
        abs(foxLaneX - ostrichLane) < 0.30f

    val targetFoxSpeed =
      when {
        isNitroActive -> FOX_NITRO_SPEED_KMH
        isStumbled -> FOX_STUMBLE_SPEED_KMH
        offRoad -> FOX_OFFROAD_SPEED_KMH
        slipstreaming -> FOX_BASE_SPEED_KMH + FOX_SLIPSTREAM_BONUS_KMH
        else -> FOX_BASE_SPEED_KMH
      }
    foxSpeedKmh += (targetFoxSpeed - foxSpeedKmh) * (dt * 8.5f).coerceAtMost(1f)

    // Advance odometer and gap.
    val kmPerSecFactor = DISPLAY_TIME_SCALE / 3600f
    val foxStepKm = foxSpeedKmh * kmPerSecFactor * dt
    foxDistanceKm += foxStepKm
    horizonParallax += currentCurve * foxStepKm * 2.4f

    val netClosingKmh = foxSpeedKmh - ostrichSpeedKmh
    val boostClosingBonus = if (isNitroActive && netClosingKmh > 0f) 4.2f else 1.0f
    val gapDeltaMeters = -netClosingKmh * kmPerSecFactor * 1000f * PURSUIT_GAP_SCALE * boostClosingBonus * dt
    gapMeters = (gapMeters + gapDeltaMeters).coerceAtLeast(0f)

    // Stride animation phases synced visibly to runner speeds.
    foxStridePhase += dt * ((foxSpeedKmh + 22f) / 4.2f)
    ostrichStridePhase += dt * (ostrichSpeedKmh / 3.9f)

    // Grant Nitro Boost at every 2.0 km gate!
    val gateDistanceKm = nextNitroGateIndex * NITRO_INTERVAL_KM
    if (foxDistanceKm >= gateDistanceKm) {
      nextNitroGateIndex += 1
      if (nitroCharges < NITRO_MAX_CHARGES) {
        nitroCharges += 1
      }
      nitroFlashAlpha = 0.5f
      pushCallout(CalloutType.NITRO_READY, 1.8f)
      sound?.playNitroReady()
      events.nitroGranted = true
    }

    // Callouts for gameplay feedback.
    if (offRoad && softSandCalloutCooldown <= 0f && !isNitroActive && !isStumbled) {
      pushCallout(CalloutType.SOFT_SAND, 0.9f)
      softSandCalloutCooldown = 3.2f
    } else if (slipstreaming && slipstreamCalloutCooldown <= 0f && !isNitroActive) {
      pushCallout(CalloutType.SLIPSTREAM, 1.0f)
      slipstreamCalloutCooldown = 4.5f
    }
    if (!closedInCalledOut && gapMeters <= 95f) {
      closedInCalledOut = true
      pushCallout(CalloutType.CLOSING_IN, 1.4f)
    } else if (gapMeters > 180f) {
      closedInCalledOut = false
    }

    // Check prop collisions near fox (indexed loop avoids Iterator allocation).
    for (i in 0 until props.size) {
      val prop = props[i]
      if (prop.interacted) continue
      val dz = prop.distKm - foxDistanceKm
      if (dz in -0.018f..0.024f) {
        val hitWidth =
          when (prop.kind) {
            ObstacleKind.COIN, ObstacleKind.DIAMOND -> 0.44f
            ObstacleKind.FEATHER -> 0.34f
            ObstacleKind.BOULDER, ObstacleKind.CACTUS -> 0.23f
          }
        if (abs(foxLaneX - prop.laneX) <= hitWidth) {
          prop.interacted = true
          when (prop.kind) {
            ObstacleKind.COIN -> {
              coinsCollected += 1
              events.coinsGained += 1
              spawnBurst(foxLaneX * 0.14f, 0.78f, ParticleKind.GOLD, 8)
              pushCallout(CalloutType.COIN, 0.7f)
              sound?.playCoin()
            }
            ObstacleKind.DIAMOND -> {
              diamondsCollected += 1
              events.diamondsGained += 1
              spawnBurst(foxLaneX * 0.14f, 0.76f, ParticleKind.DIAMOND, 14)
              pushCallout(CalloutType.DIAMOND, 1.05f)
              sound?.playDiamond()
            }
            ObstacleKind.FEATHER -> {
              feathersCollected += 1
              gapMeters = (gapMeters - 10f).coerceAtLeast(CATCH_GAP_METERS + 1f)
              spawnBurst(0f, 0.80f, ParticleKind.GOLD, 10)
              pushCallout(CalloutType.FEATHER, 0.85f)
              sound?.playFeather()
              events.featherPicked = true
            }
            ObstacleKind.BOULDER, ObstacleKind.CACTUS -> {
              if (!isNitroActive) {
                stumbleRemainingSec = STUMBLE_DURATION_SEC
                shakeIntensity = 0.85f
                spawnBurst(0f, 0.82f, ParticleKind.ROCK, 12)
                pushCallout(CalloutType.STUMBLE, 0.95f)
                sound?.playStumble()
                events.stumbled = true
              } else {
                spawnBurst(0f, 0.82f, ParticleKind.ROCK, 9)
                shakeIntensity = 0.35f
              }
            }
          }
        }
      }
    }

    // Populate upcoming desert trail & prune passed objects without allocating lambdas.
    populateWorldAhead()
    compactProps(foxDistanceKm - 0.04f)
    compactScenery(foxDistanceKm - 0.05f)

    // Spawn dust & nitro particles.
    updateParticles(dt)

    // Check win / lose conditions.
    if (gapMeters <= CATCH_GAP_METERS) {
      status = ScreenMode.CAUGHT
      spawnBurst(0f, 0.70f, ParticleKind.GOLD, 22)
      sound?.playCatchFanfare()
      events.finishedCaught = true
    } else if (gapMeters >= trail.escapeGapMeters) {
      status = ScreenMode.ESCAPED
      sound?.playEscapeTone()
      events.finishedEscaped = true
    }

    return events
  }

  private fun pushCallout(type: CalloutType, durationSec: Float) {
    activeCallout = ActiveCallout(type = type, remainingSec = durationSec, id = nextCalloutId++)
    activeCalloutRemainingSec = durationSec
  }

  private fun compactProps(minDistKm: Float) {
    var writeIdx = 0
    for (readIdx in 0 until props.size) {
      val item = props[readIdx]
      if (item.distKm >= minDistKm) {
        if (writeIdx != readIdx) props[writeIdx] = item
        writeIdx++
      }
    }
    while (props.size > writeIdx) props.removeAt(props.size - 1)
  }

  private fun compactScenery(minDistKm: Float) {
    var writeIdx = 0
    for (readIdx in 0 until scenery.size) {
      val item = scenery[readIdx]
      if (item.distKm >= minDistKm) {
        if (writeIdx != readIdx) scenery[writeIdx] = item
        writeIdx++
      }
    }
    while (scenery.size > writeIdx) scenery.removeAt(scenery.size - 1)
  }

  private fun populateWorldAhead() {
    val horizonLimit = foxDistanceKm + VISIBLE_HORIZON_KM + 0.35f

    // Guaranteed coin every 100 m (0.1 km) along the curved trail.
    while (nextCoinIndex * COIN_INTERVAL_KM <= horizonLimit) {
      val coinDistKm = nextCoinIndex * COIN_INTERVAL_KM
      val isDiamondMark = nextCoinIndex % 5 == 0
      val baseLane = ostrichLaneAt(coinDistKm)
      val coinLane = (if (isDiamondMark) baseLane - 0.22f else baseLane).coerceIn(-0.78f, 0.78f)
      props.add(TrackProp(coinDistKm, coinLane, ObstacleKind.COIN))
      nextCoinIndex += 1
    }

    // Guaranteed diamond every 500 m (0.5 km) along the curved trail.
    while (nextDiamondIndex * DIAMOND_INTERVAL_KM <= horizonLimit) {
      val diamondDistKm = nextDiamondIndex * DIAMOND_INTERVAL_KM
      val diamondLane = (ostrichLaneAt(diamondDistKm) + 0.22f).coerceIn(-0.78f, 0.78f)
      props.add(TrackProp(diamondDistKm, diamondLane, ObstacleKind.DIAMOND))
      nextDiamondIndex += 1
    }

    // Props (boulders, cacti, bonus feathers) kept clear of 2 km gates and pickup spots.
    while (lastSpawnedPropKm < horizonLimit) {
      val spacing = (0.095f / trail.obstacleRate) + rng.nextFloat() * 0.085f
      lastSpawnedPropKm += spacing
      val mod2 = lastSpawnedPropKm % NITRO_INTERVAL_KM
      if (mod2 < 0.06f || mod2 > NITRO_INTERVAL_KM - 0.06f) continue
      val modCoin = lastSpawnedPropKm % COIN_INTERVAL_KM
      if (modCoin < 0.025f || modCoin > COIN_INTERVAL_KM - 0.025f) continue

      val roll = rng.nextFloat()
      val kind =
        when {
          roll < 0.32f -> ObstacleKind.FEATHER
          roll < 0.70f -> ObstacleKind.BOULDER
          else -> ObstacleKind.CACTUS
        }
      val laneX =
        if (kind == ObstacleKind.FEATHER) {
          ostrichLaneAt(lastSpawnedPropKm) + (rng.nextFloat() - 0.5f) * 0.3f
        } else {
          val side = if (rng.nextBoolean()) 1f else -1f
          side * (0.24f + rng.nextFloat() * 0.58f)
        }
      props.add(TrackProp(lastSpawnedPropKm, laneX.coerceIn(-0.84f, 0.84f), kind))
    }

    // Scenery props (acacia trees, tall saguaros, sandstone rock spires, dry desert shrubs)
    while (lastSpawnedSceneryKm < horizonLimit) {
      lastSpawnedSceneryKm += 0.028f + rng.nextFloat() * 0.022f
      val side = if (rng.nextBoolean()) -1f else 1f
      val offset = 1.38f + rng.nextFloat() * 2.1f
      val variant = rng.nextInt(4)
      val scale = 0.75f + rng.nextFloat() * 0.55f
      scenery.add(RoadsideScenery(lastSpawnedSceneryKm, side, offset, variant, scale))
    }
  }

  private fun recycleAllParticles() {
    for (i in 0 until particles.size) {
      if (particlePool.size < 180) particlePool.add(particles[i])
    }
    particles.clear()
  }

  private fun acquireParticle(
    x: Float,
    y: Float,
    vx: Float,
    vy: Float,
    life: Float,
    radius: Float,
    kind: ParticleKind,
  ) {
    val p =
      if (particlePool.isNotEmpty()) {
        particlePool.removeAt(particlePool.size - 1).apply {
          this.x = x
          this.y = y
          this.vx = vx
          this.vy = vy
          this.age = 0f
          this.life = life
          this.radius = radius
          this.kind = kind
        }
      } else {
        DustParticle(x, y, vx, vy, 0f, life, radius, kind)
      }
    particles.add(p)
  }

  private fun updateParticles(dt: Float) {
    particleSpawnTimer += dt
    val sandRate = if (offRoad) 0.025f else 0.045f
    if (particleSpawnTimer >= sandRate && particles.size < 120) {
      particleSpawnTimer = 0f
      val kind = if (isNitroActive && rng.nextFloat() < 0.68f) ParticleKind.NITRO else ParticleKind.SAND
      acquireParticle(
        x = 0.5f + foxLaneX * 0.08f + (rng.nextFloat() - 0.5f) * 0.08f,
        y = 0.855f + (rng.nextFloat() - 0.5f) * 0.02f,
        vx = (rng.nextFloat() - 0.5f) * (if (kind == ParticleKind.NITRO) 0.25f else 0.14f) - currentCurve * 0.06f,
        vy = 0.14f + rng.nextFloat() * 0.18f,
        life = if (kind == ParticleKind.NITRO) 0.34f else 0.50f,
        radius = if (kind == ParticleKind.NITRO) 5f + rng.nextFloat() * 8f else 4f + rng.nextFloat() * 9f,
        kind = kind,
      )
    }

    ostrichParticleTimer += dt
    if (ostrichParticleTimer >= 0.065f && gapMeters < 650f && particles.size < 130) {
      ostrichParticleTimer = 0f
      val depth = (gapMeters / 1000f / VISIBLE_HORIZON_KM).coerceIn(0.05f, 0.96f)
      val yScreen = 0.44f + (1f - depth) * 0.30f
      acquireParticle(
        x = 0.5f + (rng.nextFloat() - 0.5f) * 0.02f,
        y = yScreen,
        vx = (rng.nextFloat() - 0.5f) * 0.05f,
        vy = 0.03f + rng.nextFloat() * 0.03f,
        life = 0.45f,
        radius = (1f - depth) * 7f + 2f,
        kind = ParticleKind.SAND,
      )
    }

    // O(n) write-index compaction with pool recycling (avoids O(n^2) ArrayList iterator.remove()).
    var writeIdx = 0
    val count = particles.size
    for (readIdx in 0 until count) {
      val p = particles[readIdx]
      p.age += dt
      if (p.age >= p.life) {
        if (particlePool.size < 180) particlePool.add(p)
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        if (writeIdx != readIdx) particles[writeIdx] = p
        writeIdx++
      }
    }
    while (particles.size > writeIdx) particles.removeAt(particles.size - 1)
  }

  private fun spawnBurst(normOffsetX: Float, normY: Float, kind: ParticleKind, count: Int) {
    val twoPi = Math.PI.toFloat() * 2f
    for (i in 0 until count) {
      if (particles.size >= 140) break
      val angle = rng.nextFloat() * twoPi
      val speed = 0.08f + rng.nextFloat() * 0.28f
      acquireParticle(
        x = 0.5f + normOffsetX,
        y = normY,
        vx = cos(angle) * speed,
        vy = sin(angle) * speed * 0.7f,
        life = 0.38f + rng.nextFloat() * 0.25f,
        radius = 4f + rng.nextFloat() * 7f,
        kind = kind,
      )
    }
  }

  fun snapshot(
    newBestTime: Boolean = false,
    walletCoins: Int = 0,
    walletDiamonds: Int = 0,
    bankedNitros: Int = 0,
  ): ChaseHudSnapshot {
    val cycleProgress = (foxDistanceKm % NITRO_INTERVAL_KM) / NITRO_INTERVAL_KM
    val distToNext = (nextNitroGateIndex * NITRO_INTERVAL_KM - foxDistanceKm).coerceAtLeast(0f)
    return ChaseHudSnapshot(
      foxSpeedKmh = foxSpeedKmh,
      ostrichSpeedKmh = ostrichSpeedKmh,
      foxDistanceKm = foxDistanceKm,
      gapMeters = gapMeters,
      startGapMeters = trail.startGapMeters,
      escapeGapMeters = trail.escapeGapMeters,
      elapsedSec = elapsedSec,
      nitroCharges = nitroCharges,
      nitroMaxCharges = NITRO_MAX_CHARGES,
      nitroProgressToNext = if (nitroCharges >= NITRO_MAX_CHARGES) 1f else cycleProgress,
      distanceToNextNitroKm = distToNext,
      nitroActive = isNitroActive,
      ostrichBoostActive = isOstrichBoostActive,
      nitroRemainingRatio = (nitroRemainingSec / NITRO_DURATION_SEC).coerceIn(0f, 1f),
      nitroUsedCount = nitroUsedCount,
      feathersCollected = feathersCollected,
      coinsCollected = coinsCollected,
      diamondsCollected = diamondsCollected,
      walletCoins = walletCoins,
      walletDiamonds = walletDiamonds,
      bankedNitros = bankedNitros,
      peakOstrichSpeedKmh = peakOstrichSpeedKmh,
      slipstreaming = slipstreaming,
      offRoad = offRoad,
      stumbled = isStumbled,
      newBestTime = newBestTime,
      hasSteeredOnce = hasSteeredOnce,
      activeCallout = activeCallout,
    )
  }

  data class StepEvents(
    var nitroGranted: Boolean = false,
    var ostrichBoosted: Boolean = false,
    var featherPicked: Boolean = false,
    var coinsGained: Int = 0,
    var diamondsGained: Int = 0,
    var stumbled: Boolean = false,
    var finishedCaught: Boolean = false,
    var finishedEscaped: Boolean = false,
  ) {
    fun reset() {
      nitroGranted = false
      ostrichBoosted = false
      featherPicked = false
      coinsGained = 0
      diamondsGained = 0
      stumbled = false
      finishedCaught = false
      finishedEscaped = false
    }
  }
}
