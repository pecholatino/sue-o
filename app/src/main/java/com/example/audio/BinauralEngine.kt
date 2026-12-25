package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BinauralEngine {
  private val sampleRate = 44100
  private val baseFreqHz = 200.0
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile private var targetBeatHz: Double = 14.0
  @Volatile private var isPaused: Boolean = false
  @Volatile private var isRunning: Boolean = false

  // Per-sample master S-curve cosine envelope state (click-free fades)
  private val envLock = Any()
  private var envStart: Double = 0.0
  private var envTarget: Double = 0.0
  private var envCurrent: Double = 0.0
  private var envTotalSamples: Long = 0L
  private var envElapsedSamples: Long = 0L

  private var audioTrack: AudioTrack? = null
  private var generatorJob: Job? = null

  fun start(initialBeatHz: Double = 14.0, initialGain: Double = 0.0) {
    stop()
    targetBeatHz = initialBeatHz
    isPaused = false
    isRunning = true

    val clampedInitial = initialGain.coerceIn(0.0, 1.0)
    synchronized(envLock) {
      envStart = clampedInitial
      envTarget = clampedInitial
      envCurrent = clampedInitial
      envTotalSamples = 0L
      envElapsedSamples = 0L
    }

    val minBufferBytes =
      AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_STEREO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
    val bufferBytes = maxOf(minBufferBytes, sampleRate / 5 * 4)

    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        )
        .setBufferSizeInBytes(bufferBytes)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()

    audioTrack = track
    runCatching { track.play() }

    generatorJob =
      scope.launch {
        val framesPerChunk = 1024
        val pcmBuffer = ShortArray(framesPerChunk * 2)
        var phaseLeft = 0.0
        var phaseRight = 0.0
        val twoPi = 2.0 * PI

        while (isActive && isRunning) {
          if (isPaused) {
            delay(50)
            continue
          }

          val beat = targetBeatHz
          val phaseIncLeft = twoPi * baseFreqHz / sampleRate
          val phaseIncRight = twoPi * (baseFreqHz + beat) / sampleRate
          val maxAmplitude = 0.58 * Short.MAX_VALUE

          // Snapshot envelope state once per chunk to keep per-sample computation lock-free
          var start: Double
          var target: Double
          var total: Long
          var elapsed: Long
          var current: Double
          synchronized(envLock) {
            start = envStart
            target = envTarget
            total = envTotalSamples
            elapsed = envElapsedSamples
            current = envCurrent
          }

          for (i in 0 until framesPerChunk) {
            val envGain =
              if (total > 0L && elapsed < total) {
                elapsed++
                val progress = (elapsed.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
                val sCurve = 0.5 * (1.0 - cos(PI * progress))
                current = start + (target - start) * sCurve
                if (elapsed >= total) {
                  current = target
                  total = 0L
                }
                current
              } else {
                current
              }

            val sampleL = (sin(phaseLeft) * maxAmplitude * envGain).roundToInt().toShort()
            val sampleR = (sin(phaseRight) * maxAmplitude * envGain).roundToInt().toShort()
            pcmBuffer[i * 2] = sampleL
            pcmBuffer[i * 2 + 1] = sampleR

            phaseLeft += phaseIncLeft
            if (phaseLeft >= twoPi) phaseLeft -= twoPi
            phaseRight += phaseIncRight
            if (phaseRight >= twoPi) phaseRight -= twoPi
          }

          // Commit updated envelope progress only if no new fadeTo() superseded it
          synchronized(envLock) {
            if (envStart == start && envTarget == target && envTotalSamples > 0L) {
              envElapsedSamples = elapsed
              envCurrent = current
              if (total == 0L) {
                envTotalSamples = 0L
                envCurrent = target
              }
            }
          }

          runCatching {
            track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
          }
        }
      }
  }

  /**
   * Smoothly transitions the per-sample master envelope to [target] (0.0..1.0)
   * over [durationMs] using a cosine S-curve so frequencies never click or jump.
   */
  fun fadeTo(target: Double, durationMs: Long) {
    val clamped = target.coerceIn(0.0, 1.0)
    synchronized(envLock) {
      envStart = envCurrent
      envTarget = clamped
      val samples = ((sampleRate * durationMs.coerceAtLeast(0L)) / 1000.0).roundToLong()
      if (samples <= 0L || abs(envTarget - envStart) < 1e-6) {
        envCurrent = clamped
        envTotalSamples = 0L
        envElapsedSamples = 0L
      } else {
        envTotalSamples = samples
        envElapsedSamples = 0L
      }
    }
  }

  fun fadeIn(durationMs: Long = 1400L) = fadeTo(1.0, durationMs)

  fun fadeOut(durationMs: Long = 1400L) = fadeTo(0.0, durationMs)

  fun currentEnvelopeGain(): Double = synchronized(envLock) { envCurrent }

  fun updateBeatHz(hz: Double) {
    targetBeatHz = hz.coerceIn(0.5, 40.0)
  }

  fun pause() {
    isPaused = true
    runCatching { audioTrack?.pause() }
  }

  fun resume() {
    isPaused = false
    runCatching { audioTrack?.play() }
  }

  fun stop() {
    isRunning = false
    isPaused = false
    generatorJob?.cancel()
    generatorJob = null
    synchronized(envLock) {
      envStart = 0.0
      envTarget = 0.0
      envCurrent = 0.0
      envTotalSamples = 0L
      envElapsedSamples = 0L
    }
    runCatching {
      audioTrack?.let { track ->
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING ||
          track.playState == AudioTrack.PLAYSTATE_PAUSED
        ) {
          track.pause()
          track.flush()
          track.stop()
        }
        track.release()
      }
    }
    audioTrack = null
  }

  fun release() {
    stop()
    scope.cancel()
  }
}
