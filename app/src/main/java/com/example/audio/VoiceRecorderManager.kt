package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.log10
import kotlin.math.sqrt

class VoiceRecorderManager(private val context: Context) {

  private var audioRecord: AudioRecord? = null
  private var captureThread: Thread? = null
  private val isCapturing = AtomicBoolean(false)
  private var activeOutputFile: File? = null

  @Volatile private var latestAmplitude: Float = 0.04f
  @Volatile private var heldPeakAmplitude: Float = 0.04f
  private val meterLock = Any()

  private val audioManager: AudioManager by lazy {
    context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  }
  private var focusRequest: AudioFocusRequest? = null

  companion object {
    const val SAMPLE_RATE = 44100
    const val CHANNELS = 1
    private const val MIN_METER = 0.04f
    private const val MIN_DBFS = -58.0
    private const val MAX_DBFS = -14.0
    private const val ATTACK_ALPHA = 0.65f
    private const val DECAY_ALPHA = 0.18f

    /**
     * Logarithmic dBFS voice meter:
     * <= -58 dBFS -> 0.04
     * -35 dBFS    -> ~0.50 (approx 0.52)
     * >= -14 dBFS -> 1.00
     */
    fun computeNormalizedVoiceMeter(rms: Double): Float {
      if (rms <= 0.0 || !rms.isFinite()) return MIN_METER
      val dbfs = 20.0 * log10((rms / 32767.0).coerceAtLeast(1e-9))
      if (dbfs <= MIN_DBFS) return MIN_METER
      if (dbfs >= MAX_DBFS) return 1.0f
      val normalized = (dbfs - MIN_DBFS) / (MAX_DBFS - MIN_DBFS)
      return normalized.toFloat().coerceIn(MIN_METER, 1.0f)
    }
  }

  @SuppressLint("MissingPermission")
  fun startRecording(outputFile: File): Result<Unit> {
    stopAndRelease()
    return runCatching {
      outputFile.parentFile?.mkdirs()
      if (outputFile.exists()) outputFile.delete()

      requestAudioFocus()

      val minBufBytes =
        AudioRecord.getMinBufferSize(
          SAMPLE_RATE,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      check(minBufBytes > 0) { "No se pudo inicializar el búfer del micrófono." }
      val bufferSizeBytes = (minBufBytes * 2).coerceAtLeast(4096)

      val ar =
        AudioRecord(
          MediaRecorder.AudioSource.MIC,
          SAMPLE_RATE,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferSizeBytes,
        )
      if (ar.state != AudioRecord.STATE_INITIALIZED) {
        runCatching { ar.release() }
        abandonAudioFocus()
        throw IllegalStateException("El micrófono no pudo inicializarse.")
      }

      synchronized(meterLock) {
        latestAmplitude = MIN_METER
        heldPeakAmplitude = MIN_METER
      }

      activeOutputFile = outputFile
      audioRecord = ar
      isCapturing.set(true)

      try {
        ar.startRecording()
      } catch (t: Throwable) {
        isCapturing.set(false)
        runCatching { ar.release() }
        audioRecord = null
        activeOutputFile = null
        abandonAudioFocus()
        throw t
      }

      val readChunkShorts = 1024
      val thread =
        Thread({
          var totalDataBytes = 0L
          var raf: RandomAccessFile? = null
          try {
            raf = RandomAccessFile(outputFile, "rw")
            raf.setLength(0L)
            raf.write(AudioDspProcessor.buildWavHeader(SAMPLE_RATE, CHANNELS, 0))

            val pcm = ShortArray(readChunkShorts)
            val byteBuf = ByteBuffer.allocate(readChunkShorts * 2).order(ByteOrder.LITTLE_ENDIAN)

            while (isCapturing.get()) {
              val read = ar.read(pcm, 0, pcm.size)
              if (read > 0) {
                byteBuf.clear()
                var sum = 0.0
                for (i in 0 until read) {
                  val sample = pcm[i]
                  byteBuf.putShort(sample)
                  sum += sample.toDouble()
                }
                raf.write(byteBuf.array(), 0, read * 2)
                totalDataBytes += (read * 2).toLong()

                // Subtract block DC mean before calculating RMS
                val dcMean = sum / read.toDouble()
                var sqSum = 0.0
                for (i in 0 until read) {
                  val centered = pcm[i].toDouble() - dcMean
                  sqSum += centered * centered
                }
                val rms = sqrt(sqSum / read.toDouble())
                val rawMeter = computeNormalizedVoiceMeter(rms)

                synchronized(meterLock) {
                  val alpha = if (rawMeter >= latestAmplitude) ATTACK_ALPHA else DECAY_ALPHA
                  latestAmplitude = (latestAmplitude + (rawMeter - latestAmplitude) * alpha).coerceIn(MIN_METER, 1.0f)
                  if (rawMeter > heldPeakAmplitude) {
                    heldPeakAmplitude = rawMeter
                  }
                }
              }
            }

            // Finalize WAV header sizes
            val safeDataSize = totalDataBytes.coerceAtMost(Int.MAX_VALUE.toLong() - 36L).toInt()
            raf.seek(0L)
            raf.write(AudioDspProcessor.buildWavHeader(SAMPLE_RATE, CHANNELS, safeDataSize))
          } catch (_: Throwable) {
            // Capture stopped or failed; caller validates final file length
          } finally {
            runCatching { raf?.close() }
          }
        }, "TutaKilla-VoiceCapture")

      captureThread = thread
      thread.start()
    }
  }

  fun getNormalizedAmplitude(): Float {
    if (!isCapturing.get()) return 0f
    return synchronized(meterLock) {
      val reported = maxOf(latestAmplitude, heldPeakAmplitude)
      heldPeakAmplitude = latestAmplitude
      reported
    }
  }

  fun stopRecording(): Result<Unit> {
    val ar = audioRecord
    val thread = captureThread
    val file = activeOutputFile
    audioRecord = null
    captureThread = null
    activeOutputFile = null
    isCapturing.set(false)

    return try {
      if (ar != null) {
        runCatching { ar.stop() }
      }
      thread?.join(2000L)
      if (ar != null) {
        runCatching { ar.release() }
      }
      abandonAudioFocus()

      if (file != null && file.exists() && file.length() > 44L) {
        AudioDspProcessor.trimSilenceAndApplyFades(file, normalizeVoice = true)
      }
      synchronized(meterLock) {
        latestAmplitude = MIN_METER
        heldPeakAmplitude = MIN_METER
      }
      Result.success(Unit)
    } catch (t: Throwable) {
      if (ar != null) runCatching { ar.release() }
      abandonAudioFocus()
      Result.failure(t)
    }
  }

  fun stopAndRelease() {
    val ar = audioRecord
    val thread = captureThread
    audioRecord = null
    captureThread = null
    activeOutputFile = null
    isCapturing.set(false)

    if (ar != null) {
      runCatching { ar.stop() }
    }
    runCatching { thread?.join(1500L) }
    if (ar != null) {
      runCatching { ar.release() }
    }
    synchronized(meterLock) {
      latestAmplitude = MIN_METER
      heldPeakAmplitude = MIN_METER
    }
    abandonAudioFocus()
  }

  private fun requestAudioFocus() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req =
          AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            )
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
          null,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
        )
      }
    }
  }

  private fun abandonAudioFocus() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
      } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
      }
    }
  }
}
