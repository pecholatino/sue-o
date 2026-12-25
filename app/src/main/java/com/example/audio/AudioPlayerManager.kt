package com.example.audio

import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

class AudioPlayerManager {

  private var mediaPlayer: MediaPlayer? = null
  private var pendingCompletion: CompletableDeferred<Boolean>? = null

  @Volatile private var currentVolume: Float = 1.0f
  @Volatile private var isPausedBySession: Boolean = false

  fun playFile(
    file: File,
    volume: Float = 1.0f,
    looping: Boolean = false,
    onCompletion: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    stop()
    if (!file.exists() || file.length() <= 0L) {
      onError("No se encontró el audio guardado.")
      return
    }

    val safeVol = volume.coerceIn(0f, 1f)
    currentVolume = safeVol
    isPausedBySession = false

    runCatching {
      val mp = MediaPlayer()
      mp.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build()
      )
      mp.setDataSource(file.absolutePath)
      mp.isLooping = looping
      mp.setVolume(safeVol, safeVol)
      mp.setOnCompletionListener {
        if (!looping) {
          val deferred = pendingCompletion
          pendingCompletion = null
          stopPlayerOnly()
          deferred?.complete(true)
          onCompletion()
        }
      }
      mp.setOnErrorListener { _, _, _ ->
        val deferred = pendingCompletion
        pendingCompletion = null
        stopPlayerOnly()
        deferred?.complete(false)
        onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
        true
      }
      mp.prepare()
      mediaPlayer = mp
      if (!isPausedBySession) {
        mp.start()
      }
    }.onFailure {
      stop()
      onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
    }
  }

  /**
   * Plays [file] once and suspends until its real natural completion (`OnCompletionListener`).
   * Returns `true` if playback completed naturally, or `false` if an error occurred, `stop()`
   * was called, or the calling coroutine was cancelled.
   */
  suspend fun playFileAndAwaitCompletion(
    file: File,
    volume: Float = 1.0f,
  ): Boolean {
    stop()
    if (!file.exists() || file.length() <= 0L) return false

    val deferred = CompletableDeferred<Boolean>()
    pendingCompletion = deferred
    val safeVol = volume.coerceIn(0f, 1f)
    currentVolume = safeVol
    isPausedBySession = false

    val started =
      runCatching {
        val mp = MediaPlayer()
        mp.setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        mp.setDataSource(file.absolutePath)
        mp.isLooping = false
        mp.setVolume(safeVol, safeVol)
        mp.setOnCompletionListener {
          if (pendingCompletion === deferred) {
            pendingCompletion = null
          }
          stopPlayerOnly()
          deferred.complete(true)
        }
        mp.setOnErrorListener { _, _, _ ->
          if (pendingCompletion === deferred) {
            pendingCompletion = null
          }
          stopPlayerOnly()
          deferred.complete(false)
          true
        }
        mp.prepare()
        mediaPlayer = mp
        if (!isPausedBySession) {
          mp.start()
        }
        true
      }.getOrDefault(false)

    if (!started) {
      if (pendingCompletion === deferred) {
        pendingCompletion = null
      }
      stopPlayerOnly()
      deferred.complete(false)
      return false
    }

    return try {
      deferred.await()
    } finally {
      if (pendingCompletion === deferred) {
        pendingCompletion = null
      }
      if (!deferred.isCompleted) {
        deferred.complete(false)
      }
      if (!deferred.getCompleted()) {
        stopPlayerOnly()
      }
    }
  }

  /**
   * Smoothly fades the active MediaPlayer volume from [from] to [to] over [durationMs]
   * using a cosine S-curve, honoring session pause state.
   */
  suspend fun fadeVolume(from: Float, to: Float, durationMs: Long) {
    val startVol = from.coerceIn(0f, 1f)
    val endVol = to.coerceIn(0f, 1f)
    if (durationMs <= 0L) {
      setVolume(endVol)
      return
    }

    val stepMs = 20L
    val totalSteps = (durationMs / stepMs).coerceAtLeast(1L).toInt()
    setVolume(startVol)

    var step = 0
    while (step < totalSteps) {
      val mp = mediaPlayer ?: return
      if (isPausedBySession) {
        delay(50L)
        continue
      }
      step++
      val progress = (step.toDouble() / totalSteps.toDouble()).coerceIn(0.0, 1.0)
      val sCurve = 0.5 * (1.0 - cos(PI * progress))
      val nextVol = (startVol + (endVol - startVol) * sCurve).toFloat().coerceIn(0f, 1f)
      currentVolume = nextVol
      runCatching { mp.setVolume(nextVol, nextVol) }
      delay(stepMs)
    }
    setVolume(endVol)
  }

  fun setVolume(volume: Float) {
    val safeVol = volume.coerceIn(0f, 1f)
    currentVolume = safeVol
    runCatching { mediaPlayer?.setVolume(safeVol, safeVol) }
  }

  fun currentVolume(): Float = currentVolume

  fun getDurationMs(file: File? = null): Long {
    if (file == null) {
      val mp = mediaPlayer ?: return 0L
      return runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
    }
    if (!file.exists() || file.length() <= 0L) return 0L
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        ?.coerceAtLeast(0L) ?: 0L
    } catch (_: Throwable) {
      0L
    } finally {
      runCatching { retriever.release() }
    }
  }

  fun pause() {
    isPausedBySession = true
    runCatching {
      mediaPlayer?.let {
        if (it.isPlaying) it.pause()
      }
    }
  }

  fun resume() {
    isPausedBySession = false
    runCatching {
      mediaPlayer?.let {
        if (!it.isPlaying) it.start()
      }
    }
  }

  fun progressFraction(): Float {
    val mp = mediaPlayer ?: return 0f
    return runCatching {
      val dur = mp.duration
      if (dur > 0) (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    }.getOrDefault(0f)
  }

  fun isPlaying(): Boolean =
    runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

  fun stop() {
    isPausedBySession = false
    val deferred = pendingCompletion
    pendingCompletion = null
    stopPlayerOnly()
    deferred?.complete(false)
  }

  private fun stopPlayerOnly() {
    val mp = mediaPlayer
    mediaPlayer = null
    if (mp != null) {
      runCatching {
        if (mp.isPlaying) mp.stop()
      }
      runCatching { mp.reset() }
      runCatching { mp.release() }
    }
  }
}
