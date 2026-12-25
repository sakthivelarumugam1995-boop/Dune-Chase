package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight procedural PCM sound effects generator.
 * Synthesizes tiny audio buffers on a background dispatcher so zero media files are needed.
 */
class SoundEffects {
  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var enabled: Boolean = true

  fun playNitroBoost() {
    if (!enabled) return
    playPcm {
      val durationSec = 0.42
      val count = (sampleRate * durationSec).toInt()
      ShortArray(count) { i ->
        val t = i.toDouble() / sampleRate
        val p = t / durationSec
        val freq = 180.0 + 620.0 * p * p
        val env = sin(p * PI) * 0.42
        val wave = sin(2.0 * PI * freq * t) * 0.65 + sin(4.0 * PI * freq * t) * 0.25
        (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  fun playNitroReady() {
    if (!enabled) return
    playTwoTone(587.33, 880.0, 0.26, 0.34)
  }

  fun playFeather() {
    if (!enabled) return
    playTwoTone(987.77, 1318.51, 0.16, 0.24)
  }

  fun playCoin() {
    if (!enabled) return
    playTwoTone(1046.5, 1396.91, 0.12, 0.20)
  }

  fun playDiamond() {
    if (!enabled) return
    playPcm {
      val notes = doubleArrayOf(1174.66, 1567.98, 2093.0)
      val noteLen = 0.065
      val totalSec = notes.size * noteLen + 0.14
      val count = (sampleRate * totalSec).toInt()
      ShortArray(count) { i ->
        val t = i.toDouble() / sampleRate
        val noteIdx = (t / noteLen).toInt().coerceAtMost(notes.lastIndex)
        val localT = t - noteIdx * noteLen
        val freq = notes[noteIdx]
        val env = exp(-localT * 8.0) * 0.24
        val wave = sin(2.0 * PI * freq * localT)
        (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  fun playStumble() {
    if (!enabled) return
    playPcm {
      val durationSec = 0.2
      val count = (sampleRate * durationSec).toInt()
      ShortArray(count) { i ->
        val t = i.toDouble() / sampleRate
        val p = t / durationSec
        val freq = 155.0 - 95.0 * p
        val env = exp(-t * 14.0) * 0.5
        val wave = sin(2.0 * PI * freq * t)
        (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  fun playCatchFanfare() {
    if (!enabled) return
    playPcm {
      val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
      val noteLen = 0.11
      val totalSec = notes.size * noteLen + 0.25
      val count = (sampleRate * totalSec).toInt()
      ShortArray(count) { i ->
        val t = i.toDouble() / sampleRate
        val noteIdx = (t / noteLen).toInt().coerceAtMost(notes.lastIndex)
        val localT = t - noteIdx * noteLen
        val freq = notes[noteIdx]
        val env = exp(-localT * 5.2) * 0.36
        val wave = sin(2.0 * PI * freq * localT) + 0.2 * sin(4.0 * PI * freq * localT)
        (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  fun playEscapeTone() {
    if (!enabled) return
    playTwoTone(392.0, 261.63, 0.36, 0.28)
  }

  private fun playTwoTone(f1: Double, f2: Double, durationSec: Double, gain: Double) {
    playPcm {
      val count = (sampleRate * durationSec).toInt()
      val split = count / 2
      ShortArray(count) { i ->
        val t = i.toDouble() / sampleRate
        val freq = if (i < split) f1 else f2
        val localT = if (i < split) t else t - durationSec * 0.5
        val env = exp(-localT * 9.0) * gain
        val wave = sin(2.0 * PI * freq * localT)
        (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  private fun playPcm(buildSamples: () -> ShortArray) {
    scope.launch {
      runCatching {
        val samples = buildSamples()
        val byteSize = samples.size * 2
        val track =
          AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        val waitMs = (samples.size * 1000L / sampleRate) + 120L
        Thread.sleep(waitMs)
        track.stop()
        track.release()
      }
    }
  }

  fun release() {
    scope.cancel()
  }
}
