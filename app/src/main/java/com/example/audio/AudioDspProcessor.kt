package com.example.audio

import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

data class AudioTrimResult(
  val modified: Boolean,
  val originalSamples: Int,
  val trimmedSamples: Int,
  val appliedGain: Double = 1.0,
  val peakBefore: Int = 0,
  val peakAfter: Int = 0,
  val activeRmsBefore: Double = 0.0,
  val activeRmsAfter: Double = 0.0,
)

data class WavData(
  val sampleRate: Int,
  val channels: Int,
  val samples: ShortArray,
)

object AudioDspProcessor {
  private const val TAG = "AudioDspProcessor"

  const val HIGH_PASS_CUTOFF_HZ = 75.0
  const val WINDOW_MS = 10
  const val ACTIVITY_FLOOR_RMS = 65.0 // ~-54 dBFS
  const val VOICE_DETECT_THRESHOLD_RMS = 328.0 // ~-40 dBFS (32767 * 10^(-40/20))
  const val DEFAULT_TRIM_PAD_START_MS = 150
  const val DEFAULT_TRIM_PAD_END_MS = 250
  const val DEFAULT_FADE_IN_MS = 120
  const val DEFAULT_FADE_OUT_MS = 320
  const val TARGET_ACTIVE_RMS = 6500.0 // ~-14 dBFS
  const val MAX_VOICE_GAIN = 14.0 // ~+22.9 dB
  const val SILENCE_PEAK_THRESHOLD = 180
  const val SILENCE_ACTIVE_RMS_THRESHOLD = 55.0
  const val BOOST_SKIP_ACTIVE_RMS = 4900.0
  const val BOOST_SKIP_PEAK = 24500
  const val SOFT_KNEE_START = 20316.0
  const val SOFT_KNEE_CEILING = 30146.0

  private fun debugLog(msg: String) {
    runCatching { Log.d(TAG, msg) }
  }

  /**
   * Removes DC offset per channel and applies a 1st-order RC high-pass filter (~75 Hz)
   * to suppress low-frequency microphone rumble prior to silence detection and normalization.
   */
  fun removeDcAndHighPassInPlace(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int,
    cutoffHz: Double = HIGH_PASS_CUTOFF_HZ,
  ) {
    if (samples.isEmpty() || sampleRate <= 0 || channels <= 0) return
    val chCount = channels.coerceAtLeast(1)
    val frames = samples.size / chCount
    if (frames <= 0) return

    val means = DoubleArray(chCount)
    for (frame in 0 until frames) {
      val base = frame * chCount
      for (ch in 0 until chCount) {
        means[ch] += samples[base + ch].toDouble()
      }
    }
    for (ch in 0 until chCount) {
      means[ch] /= frames.toDouble()
    }

    val rc = 1.0 / (2.0 * PI * cutoffHz.coerceAtLeast(1.0))
    val dt = 1.0 / sampleRate.toDouble()
    val alpha = rc / (rc + dt)

    val prevX = DoubleArray(chCount)
    val prevY = DoubleArray(chCount)

    for (frame in 0 until frames) {
      val base = frame * chCount
      for (ch in 0 until chCount) {
        val idx = base + ch
        val x = samples[idx].toDouble() - means[ch]
        val y = if (frame == 0) x else alpha * (prevY[ch] + x - prevX[ch])
        prevX[ch] = x
        prevY[ch] = y
        samples[idx] = y.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
  }

  data class SignalStats(val peak: Int, val activeRms: Double, val activeWindowCount: Int)

  /**
   * Computes peak amplitude and active RMS across 10 ms windows using a fixed low floor
   * so brief peaks or loud syllables do not mask the body of a quiet voice.
   */
  fun measureSignalStats(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int,
    activityFloorRms: Double = ACTIVITY_FLOOR_RMS,
  ): SignalStats {
    if (samples.isEmpty() || sampleRate <= 0 || channels <= 0) {
      return SignalStats(0, 0.0, 0)
    }
    var peak = 0
    for (s in samples) {
      val a = abs(s.toInt())
      if (a > peak) peak = a
    }

    val windowFrames = ((sampleRate * WINDOW_MS) / 1000.0).roundToInt().coerceAtLeast(1)
    val windowSamples = windowFrames * channels.coerceAtLeast(1)

    var activeSqSum = 0.0
    var activeSampleCount = 0L
    var activeWindows = 0

    var pos = 0
    while (pos < samples.size) {
      val end = (pos + windowSamples).coerceAtMost(samples.size)
      val count = end - pos
      if (count > 0) {
        var winSq = 0.0
        for (i in pos until end) {
          val v = samples[i].toDouble()
          winSq += v * v
        }
        val winRms = sqrt(winSq / count.toDouble())
        if (winRms >= activityFloorRms) {
          activeSqSum += winSq
          activeSampleCount += count.toLong()
          activeWindows++
        }
      }
      pos = end
    }

    val activeRms = if (activeSampleCount > 0L) sqrt(activeSqSum / activeSampleCount.toDouble()) else 0.0
    return SignalStats(peak = peak, activeRms = activeRms, activeWindowCount = activeWindows)
  }

  fun applySoftKneeLimiter(value: Double): Double {
    val absVal = abs(value)
    if (absVal <= SOFT_KNEE_START) return value
    val sign = if (value >= 0.0) 1.0 else -1.0
    val headroom = SOFT_KNEE_CEILING - SOFT_KNEE_START
    val excess = (absVal - SOFT_KNEE_START) / headroom
    val limited = SOFT_KNEE_START + headroom * tanh(excess)
    return sign * limited.coerceAtMost(SOFT_KNEE_CEILING)
  }

  /**
   * Upward voice normalization toward TARGET_ACTIVE_RMS (~-14 dBFS), capped at MAX_VOICE_GAIN (14.0x).
   * Pure silence is untouched, already-clear voices are never attenuated, and a tanh soft-knee limiter
   * prevents clipping on loud transient peaks.
   */
  fun normalizeVoiceInPlace(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int,
    targetRms: Double = TARGET_ACTIVE_RMS,
    maxGain: Double = MAX_VOICE_GAIN,
    activityFloorRms: Double = ACTIVITY_FLOOR_RMS,
  ): Double {
    if (samples.isEmpty()) return 1.0
    val stats = measureSignalStats(samples, sampleRate, channels, activityFloorRms)
    if (stats.peak < SILENCE_PEAK_THRESHOLD || stats.activeRms < SILENCE_ACTIVE_RMS_THRESHOLD) {
      debugLog("normalizeVoice skipped (silence): peak=${stats.peak}, activeRms=${stats.activeRms}")
      return 1.0
    }

    val desiredGain = targetRms / stats.activeRms
    if (desiredGain <= 1.0) {
      debugLog("normalizeVoice skipped (already clear): peak=${stats.peak}, activeRms=${stats.activeRms}")
      return 1.0
    }

    val gain = desiredGain.coerceAtMost(maxGain)
    for (i in samples.indices) {
      val boosted = samples[i].toDouble() * gain
      val limited = applySoftKneeLimiter(boosted)
      samples[i] = limited.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    debugLog(
      "normalizeVoice applied gain=${"%.2f".format(gain)} (activeRmsBefore=${"%.1f".format(stats.activeRms)}, peakBefore=${stats.peak})"
    )
    return gain
  }

  fun applyCosineFadesInPlace(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int,
    fadeInMs: Int,
    fadeOutMs: Int,
  ) {
    val chCount = channels.coerceAtLeast(1)
    val totalFrames = samples.size / chCount
    if (totalFrames <= 1 || sampleRate <= 0) return

    val fadeInFrames = ((sampleRate * fadeInMs.coerceAtLeast(0)) / 1000.0).roundToInt()
      .coerceAtMost(totalFrames / 2)
    val fadeOutFrames = ((sampleRate * fadeOutMs.coerceAtLeast(0)) / 1000.0).roundToInt()
      .coerceAtMost(totalFrames / 2)

    if (fadeInFrames > 1) {
      for (f in 0 until fadeInFrames) {
        val factor = 0.5 * (1.0 - cos(PI * f.toDouble() / (fadeInFrames - 1).toDouble()))
        val base = f * chCount
        for (ch in 0 until chCount) {
          samples[base + ch] = (samples[base + ch].toDouble() * factor).roundToInt().toShort()
        }
      }
    }

    if (fadeOutFrames > 1) {
      val startFrame = totalFrames - fadeOutFrames
      for (i in 0 until fadeOutFrames) {
        val factor = 0.5 * (1.0 + cos(PI * i.toDouble() / (fadeOutFrames - 1).toDouble()))
        val base = (startFrame + i) * chCount
        for (ch in 0 until chCount) {
          samples[base + ch] = (samples[base + ch].toDouble() * factor).roundToInt().toShort()
        }
      }
    }
  }

  fun trimSilenceAndApplyFades(
    wavFile: File,
    silenceThresholdRms: Double = VOICE_DETECT_THRESHOLD_RMS,
    fadeInMs: Int = DEFAULT_FADE_IN_MS,
    fadeOutMs: Int = DEFAULT_FADE_OUT_MS,
    paddingStartMs: Int = DEFAULT_TRIM_PAD_START_MS,
    paddingEndMs: Int = DEFAULT_TRIM_PAD_END_MS,
    normalizeVoice: Boolean = true,
  ): AudioTrimResult {
    val wav = readWav(wavFile) ?: return AudioTrimResult(false, 0, 0, appliedGain = 1.0)
    val originalCount = wav.samples.size
    if (originalCount == 0) {
      return AudioTrimResult(false, 0, 0, appliedGain = 1.0)
    }

    val working = wav.samples.copyOf()
    // Clean DC offset and low rumble before detecting silence and normalizing
    removeDcAndHighPassInPlace(working, wav.sampleRate, wav.channels)
    val statsBefore = measureSignalStats(working, wav.sampleRate, wav.channels, ACTIVITY_FLOOR_RMS)

    val chCount = wav.channels.coerceAtLeast(1)
    val windowFrames = ((wav.sampleRate * WINDOW_MS) / 1000.0).roundToInt().coerceAtLeast(1)
    val windowSamples = windowFrames * chCount
    val padStartFrames = ((wav.sampleRate * paddingStartMs.coerceAtLeast(0)) / 1000.0).roundToInt()
    val padEndFrames = ((wav.sampleRate * paddingEndMs.coerceAtLeast(0)) / 1000.0).roundToInt()

    fun findBounds(thresholdRms: Double): Pair<Int, Int> {
      var first = -1
      var last = -1
      var pos = 0
      while (pos < working.size) {
        val end = (pos + windowSamples).coerceAtMost(working.size)
        val count = end - pos
        if (count > 0) {
          var sq = 0.0
          for (i in pos until end) {
            val v = working[i].toDouble()
            sq += v * v
          }
          val rms = sqrt(sq / count.toDouble())
          if (rms > thresholdRms) {
            if (first < 0) first = pos
            last = end
          }
        }
        pos = end
      }
      return first to last
    }

    var (firstActiveSample, lastActiveSample) = findBounds(silenceThresholdRms)
    // Fallback for extremely soft voices below -40 dBFS so we do not lose whispered phrases
    if (firstActiveSample < 0 && silenceThresholdRms > ACTIVITY_FLOOR_RMS) {
      val fallback = findBounds(ACTIVITY_FLOOR_RMS)
      firstActiveSample = fallback.first
      lastActiveSample = fallback.second
    }

    val processed: ShortArray
    if (firstActiveSample >= 0 && lastActiveSample > firstActiveSample) {
      val startSample = (firstActiveSample - padStartFrames * chCount).coerceAtLeast(0)
      val alignedStart = startSample - (startSample % chCount)
      val endSample = (lastActiveSample + padEndFrames * chCount).coerceAtMost(working.size)
      val alignedEnd = endSample - (endSample % chCount)
      processed =
        if (alignedEnd > alignedStart) {
          working.copyOfRange(alignedStart, alignedEnd)
        } else {
          working
        }
    } else {
      processed = working
    }

    val appliedGain =
      if (normalizeVoice && firstActiveSample >= 0) {
        normalizeVoiceInPlace(processed, wav.sampleRate, chCount)
      } else {
        1.0
      }

    if (firstActiveSample >= 0) {
      applyCosineFadesInPlace(processed, wav.sampleRate, chCount, fadeInMs, fadeOutMs)
    }

    val statsAfter = measureSignalStats(processed, wav.sampleRate, chCount, ACTIVITY_FLOOR_RMS)
    val written = writeWav(wavFile, wav.sampleRate, chCount, processed)
    debugLog(
      "trimSilenceAndApplyFades: orig=$originalCount trimmed=${processed.size} gain=${"%.2f".format(appliedGain)} " +
        "rms=${"%.1f".format(statsBefore.activeRms)}->${"%.1f".format(statsAfter.activeRms)} peak=${statsBefore.peak}->${statsAfter.peak}"
    )
    return AudioTrimResult(
      modified = written,
      originalSamples = originalCount,
      trimmedSamples = processed.size,
      appliedGain = appliedGain,
      peakBefore = statsBefore.peak,
      peakAfter = statsAfter.peak,
      activeRmsBefore = statsBefore.activeRms,
      activeRmsAfter = statsAfter.activeRms,
    )
  }

  /**
   * Idempotently boosts an existing saved WAV recording if its active voice level is quiet.
   * Skips non-WAV files (e.g. legacy M4A), pure silence, or recordings that are already clear.
   */
  fun boostExistingVoiceIfQuiet(file: File): Boolean {
    if (!file.exists() || file.length() <= 44L) return false
    val wav = readWav(file) ?: return false
    if (wav.samples.isEmpty()) return false

    val working = wav.samples.copyOf()
    removeDcAndHighPassInPlace(working, wav.sampleRate, wav.channels)
    val stats = measureSignalStats(working, wav.sampleRate, wav.channels, ACTIVITY_FLOOR_RMS)

    if (stats.activeRms >= BOOST_SKIP_ACTIVE_RMS || stats.peak >= BOOST_SKIP_PEAK) {
      debugLog(
        "boostExistingVoiceIfQuiet skipped (already loud enough): activeRms=${"%.1f".format(stats.activeRms)}, peak=${stats.peak}"
      )
      return false
    }
    if (stats.peak < SILENCE_PEAK_THRESHOLD || stats.activeRms < SILENCE_ACTIVE_RMS_THRESHOLD) {
      debugLog(
        "boostExistingVoiceIfQuiet skipped (silence): activeRms=${"%.1f".format(stats.activeRms)}, peak=${stats.peak}"
      )
      return false
    }

    val appliedGain = normalizeVoiceInPlace(working, wav.sampleRate, wav.channels)
    if (appliedGain <= 1.001) return false

    applyCosineFadesInPlace(working, wav.sampleRate, wav.channels, fadeInMs = 10, fadeOutMs = 15)
    val ok = writeWav(file, wav.sampleRate, wav.channels, working)
    debugLog(
      "boostExistingVoiceIfQuiet boosted file=${file.name} gain=${"%.2f".format(appliedGain)} ok=$ok"
    )
    return ok
  }

  fun readWav(file: File): WavData? = runCatching {
    if (!file.exists() || file.length() < 44L) return null
    val bytes = file.readBytes()
    if (bytes.size < 44) return null
    val riff = String(bytes, 0, 4, Charsets.US_ASCII)
    val wave = String(bytes, 8, 4, Charsets.US_ASCII)
    if (riff != "RIFF" || wave != "WAVE") return null

    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    var pos = 12
    var audioFormat = 0
    var channels = 0
    var sampleRate = 0
    var bitsPerSample = 0
    var dataOffset = -1
    var dataSize = 0

    while (pos + 8 <= bytes.size) {
      val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
      val chunkSize = bb.getInt(pos + 4)
      if (chunkSize < 0) return null
      val chunkDataStart = pos + 8
      if (chunkId == "fmt " && chunkDataStart + 16 <= bytes.size) {
        audioFormat = bb.getShort(chunkDataStart).toInt() and 0xFFFF
        channels = bb.getShort(chunkDataStart + 2).toInt() and 0xFFFF
        sampleRate = bb.getInt(chunkDataStart + 4)
        bitsPerSample = bb.getShort(chunkDataStart + 14).toInt() and 0xFFFF
      } else if (chunkId == "data") {
        dataOffset = chunkDataStart
        dataSize = chunkSize.coerceAtMost(bytes.size - chunkDataStart)
        break
      }
      val paddedSize = chunkSize + (chunkSize and 1)
      pos = chunkDataStart + paddedSize
    }

    if (audioFormat != 1 || bitsPerSample != 16 || channels <= 0 || sampleRate <= 0 || dataOffset < 0) {
      return null
    }
    val sampleCount = dataSize / 2
    val samples = ShortArray(sampleCount)
    bb.position(dataOffset)
    for (i in 0 until sampleCount) {
      samples[i] = bb.short
    }
    WavData(sampleRate = sampleRate, channels = channels, samples = samples)
  }.getOrNull()

  fun writeWav(file: File, sampleRate: Int, channels: Int, samples: ShortArray): Boolean = runCatching {
    file.parentFile?.mkdirs()
    val dataSize = samples.size * 2
    val header = buildWavHeader(sampleRate, channels, dataSize)
    val tempFile = File(file.parentFile, "${file.name}.tmp")
    FileOutputStream(tempFile).use { fos ->
      fos.write(header)
      val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
      for (s in samples) buf.putShort(s)
      fos.write(buf.array())
      fos.flush()
    }
    if (file.exists()) file.delete()
    if (!tempFile.renameTo(file)) {
      tempFile.copyTo(file, overwrite = true)
      tempFile.delete()
    }
    true
  }.getOrElse {
    debugLog("writeWav error: ${it.message}")
    false
  }

  fun buildWavHeader(sampleRate: Int, channels: Int, dataSizeBytes: Int): ByteArray {
    val byteRate = sampleRate * channels * 2
    val blockAlign = channels * 2
    val out = ByteArrayOutputStream(44)
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(36 + dataSizeBytes)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16) // PCM fmt chunk size
    header.putShort(1) // PCM format
    header.putShort(channels.toShort())
    header.putInt(sampleRate)
    header.putInt(byteRate)
    header.putShort(blockAlign.toShort())
    header.putShort(16) // bits per sample
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSizeBytes)
    out.write(header.array())
    return out.toByteArray()
  }
}
