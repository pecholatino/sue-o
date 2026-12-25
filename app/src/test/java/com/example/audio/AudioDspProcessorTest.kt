package com.example.audio

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AudioDspProcessorTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private val sampleRate = 44100
  private val channels = 1

  private fun generateSine(
    durationSec: Double,
    freqHz: Double,
    amplitude: Double,
    dcOffset: Double = 0.0,
  ): ShortArray {
    val count = (sampleRate * durationSec).roundToInt()
    return ShortArray(count) { i ->
      val sample = dcOffset + amplitude * sin(2.0 * PI * freqHz * i / sampleRate)
      sample.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  private fun createWavFile(name: String, samples: ShortArray): File {
    val file = tempFolder.newFile(name)
    assertTrue(AudioDspProcessor.writeWav(file, sampleRate, channels, samples))
    return file
  }

  @Test
  fun quietVoiceIsAmplifiedWithoutClippingAndSilenceIsUntouched() {
    // Quiet voice body (~900 peak, ~636 RMS) with leading/trailing silence and slight DC offset
    val leadSilence = ShortArray(sampleRate / 10)
    val voice = generateSine(durationSec = 0.6, freqHz = 220.0, amplitude = 900.0, dcOffset = 200.0)
    val tailSilence = ShortArray(sampleRate / 10)
    val combined = leadSilence + voice + tailSilence

    val wavFile = createWavFile("quiet_voice.wav", combined)
    val result = AudioDspProcessor.trimSilenceAndApplyFades(wavFile, normalizeVoice = true)

    assertTrue("Expected WAV to be modified", result.modified)
    assertTrue("Expected upward gain > 4x, got ${result.appliedGain}", result.appliedGain > 4.0)
    assertTrue("Expected active RMS after boost > 4500, got ${result.activeRmsAfter}", result.activeRmsAfter > 4500.0)
    assertTrue("Expected no clipping (peak <= ${AudioDspProcessor.SOFT_KNEE_CEILING.toInt()}), got ${result.peakAfter}",
      result.peakAfter <= AudioDspProcessor.SOFT_KNEE_CEILING.toInt())

    // Pure silence should never be amplified
    val silence = ShortArray(sampleRate / 2) { 25.toShort() }
    val silenceStatsBefore = AudioDspProcessor.measureSignalStats(silence, sampleRate, channels)
    val silenceGain = AudioDspProcessor.normalizeVoiceInPlace(silence, sampleRate, channels)
    val silenceStatsAfter = AudioDspProcessor.measureSignalStats(silence, sampleRate, channels)

    assertEquals("Silence gain must be 1.0", 1.0, silenceGain, 0.0001)
    assertEquals("Silence peak must remain untouched", silenceStatsBefore.peak, silenceStatsAfter.peak)
  }

  @Test
  fun boostExistingVoiceIfQuietBoostsOnceAndIsIdempotent() {
    val quietSamples = generateSine(durationSec = 0.8, freqHz = 240.0, amplitude = 1100.0)
    val wavFile = createWavFile("existing_quiet.wav", quietSamples)
    val statsBefore = AudioDspProcessor.measureSignalStats(quietSamples, sampleRate, channels)

    val firstBoost = AudioDspProcessor.boostExistingVoiceIfQuiet(wavFile)
    assertTrue("First call should boost quiet WAV", firstBoost)

    val afterWav = AudioDspProcessor.readWav(wavFile)!!
    val statsAfter = AudioDspProcessor.measureSignalStats(afterWav.samples, sampleRate, channels)
    assertTrue(
      "Boosted RMS should exceed 4900, was ${statsAfter.activeRms} (before ${statsBefore.activeRms})",
      statsAfter.activeRms >= AudioDspProcessor.BOOST_SKIP_ACTIVE_RMS,
    )

    val secondBoost = AudioDspProcessor.boostExistingVoiceIfQuiet(wavFile)
    assertFalse("Second call must be idempotent and skip already boosted WAV", secondBoost)
  }

  @Test
  fun softKneeLimiterPreventsClippingWhenQuietVoiceHasLoudTransientPeak() {
    val samples = generateSine(durationSec = 0.8, freqHz = 220.0, amplitude = 1000.0)
    // Inject a brief loud transient peak (pop/syllable spike) that would clip hard after boost
    for (i in 4000 until 4012) {
      samples[i] = 28000.toShort()
    }
    for (i in 4012 until 4024) {
      samples[i] = (-28000).toShort()
    }

    val gain = AudioDspProcessor.normalizeVoiceInPlace(samples, sampleRate, channels)
    assertTrue("Expected significant boost on quiet body despite brief spike, got $gain", gain > 4.0)

    val peak = samples.maxOf { abs(it.toInt()) }
    assertTrue(
      "Soft-knee limiter must keep peak <= ${AudioDspProcessor.SOFT_KNEE_CEILING.toInt()}, got $peak",
      peak <= AudioDspProcessor.SOFT_KNEE_CEILING.toInt(),
    )
    assertTrue(
      "Peak should smoothly engage soft-knee above ${AudioDspProcessor.SOFT_KNEE_START.toInt()}, got $peak",
      peak > AudioDspProcessor.SOFT_KNEE_START.toInt(),
    )
  }

  @Test
  fun normalizedVoiceMeterRespondsLogarithmicallyAcrossDbfsRange() {
    fun rmsForDbfs(dbfs: Double): Double = 32767.0 * 10.0.pow(dbfs / 20.0)

    val silenceMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(0.0)
    val floorMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-58.0))
    val belowFloorMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-70.0))
    val quietMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-45.0))
    val normalMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-35.0))
    val loudMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-14.0))
    val hotMeter = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsForDbfs(-6.0))

    assertEquals(0.04f, silenceMeter, 0.001f)
    assertEquals(0.04f, floorMeter, 0.001f)
    assertEquals(0.04f, belowFloorMeter, 0.001f)
    assertEquals(0.52f, normalMeter, 0.06f) // ~0.50 at -35 dBFS
    assertEquals(1.00f, loudMeter, 0.001f)
    assertEquals(1.00f, hotMeter, 0.001f)

    assertTrue("Meter must increase monotonically from floor to normal", floorMeter < quietMeter && quietMeter < normalMeter)
    assertTrue("Meter must increase monotonically from normal to loud", normalMeter < loudMeter)
  }

  @Test
  fun trimSilenceWithMinus40DbThresholdKeepsNaturalMarginsAndFades() {
    // 1.0s leading silence + 0.6s clear voice + 1.0s trailing silence
    val leadSilence = ShortArray(sampleRate)
    val voice = generateSine(durationSec = 0.6, freqHz = 220.0, amplitude = 2500.0)
    val tailSilence = ShortArray(sampleRate)
    val combined = leadSilence + voice + tailSilence

    val wavFile = createWavFile("trim_margins.wav", combined)
    val result = AudioDspProcessor.trimSilenceAndApplyFades(wavFile, normalizeVoice = true)

    assertTrue("Expected WAV to be trimmed", result.modified)
    val expectedMinSamples = (sampleRate * (0.6 + 0.15 + 0.25 - 0.04)).roundToInt()
    val expectedMaxSamples = (sampleRate * (0.6 + 0.15 + 0.25 + 0.06)).roundToInt()
    assertTrue(
      "Trimmed length should preserve ~150ms start + 250ms end margins ($expectedMinSamples..$expectedMaxSamples), got ${result.trimmedSamples}",
      result.trimmedSamples in expectedMinSamples..expectedMaxSamples,
    )

    val outWav = AudioDspProcessor.readWav(wavFile)!!
    assertEquals("First sample should start at zero after cosine fade-in", 0, outWav.samples.first().toInt())
    assertEquals("Last sample should end at zero after cosine fade-out", 0, outWav.samples.last().toInt())
  }
}
