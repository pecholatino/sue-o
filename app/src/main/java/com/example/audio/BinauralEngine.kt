package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.roundToInt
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

  private var audioTrack: AudioTrack? = null
  private var generatorJob: Job? = null

  fun start(initialBeatHz: Double = 14.0) {
    stop()
    targetBeatHz = initialBeatHz
    isPaused = false
    isRunning = true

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
        var currentGain = 0.0

        while (isActive && isRunning) {
          if (isPaused) {
            delay(50)
            continue
          }

          val beat = targetBeatHz
          val phaseIncLeft = twoPi * baseFreqHz / sampleRate
          val phaseIncRight = twoPi * (baseFreqHz + beat) / sampleRate
          val maxAmplitude = 0.35 * Short.MAX_VALUE

          for (i in 0 until framesPerChunk) {
            if (currentGain < 1.0) {
              currentGain = (currentGain + 0.0005).coerceAtMost(1.0)
            }
            val sampleL = (sin(phaseLeft) * maxAmplitude * currentGain).roundToInt().toShort()
            val sampleR = (sin(phaseRight) * maxAmplitude * currentGain).roundToInt().toShort()
            pcmBuffer[i * 2] = sampleL
            pcmBuffer[i * 2 + 1] = sampleR

            phaseLeft += phaseIncLeft
            if (phaseLeft >= twoPi) phaseLeft -= twoPi
            phaseRight += phaseIncRight
            if (phaseRight >= twoPi) phaseRight -= twoPi
          }

          runCatching {
            track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
          }
        }
      }
  }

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
