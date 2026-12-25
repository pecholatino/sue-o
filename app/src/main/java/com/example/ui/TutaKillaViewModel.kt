package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDspProcessor
import com.example.audio.AudioPlayerManager
import com.example.audio.BinauralEngine
import com.example.audio.VoiceRecorderManager
import com.example.data.AudioRepository
import com.example.licensing.ActivationResult
import com.example.licensing.LicenseManager
import com.example.licensing.LicenseStatus
import com.example.licensing.UpdateCheckResult
import com.example.licensing.UpdateChecker
import com.example.model.DailyAffirmation
import com.example.model.PlaybackMode
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AudioKind {
  VOICE,
  MUSIC,
}

enum class StudioPhase {
  READY,
  PERMISSION_NEEDED,
  RECORDING,
  SAVED,
}

data class PreviewPlaybackState(
  val playingDayIndex: Int? = null,
  val playingKind: AudioKind? = null,
  val progress: Float = 0f,
)

data class RecordingStudioState(
  val isVisible: Boolean = false,
  val dayIndex: Int = 0,
  val phase: StudioPhase = StudioPhase.READY,
  val isPermissionPermanentlyDenied: Boolean = false,
  val elapsedMs: Long = 0L,
  val amplitudes: List<Float> = List(28) { 0.08f },
  val isPlayingPreview: Boolean = false,
  val previewProgress: Float = 0f,
  val hasExistingRecording: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
)

data class TherapySessionState(
  val isActive: Boolean = false,
  val isPaused: Boolean = false,
  val isTestMode: Boolean = false,
  val sessionType: SessionType = SessionType.SUENIO,
  val mode: PlaybackMode = PlaybackMode.SCREEN_ONLY,
  val totalSeconds: Int = 1800,
  val remainingSeconds: Int = 1800,
  val hzActual: Double = 14.0,
  val phaseName: String = "BETA - Despierto",
  val colorLabel: String = "BETA - 14.0 Hz",
  val rgbLabel: String = "RGB 255,248,214",
  val backgroundColor: Color = Color(0xFFFFF8D6),
  val isDarkText: Boolean = true,
  val todayAffirmation: DailyAffirmation = TutaKillaAffirmations.forToday(SessionType.SUENIO),
)

class TutaKillaViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs =
    application.getSharedPreferences("tuta_killa_prefs", android.content.Context.MODE_PRIVATE)

  private val repository = AudioRepository(application)
  private val licenseManager = LicenseManager(application)
  private val recorder = VoiceRecorderManager(application)
  private val previewPlayer = AudioPlayerManager()
  private val sessionExtraPlayer = AudioPlayerManager()
  private val binauralEngine = BinauralEngine()

  private val _licenseStatus = MutableStateFlow(licenseManager.currentStatus())
  val licenseStatus: StateFlow<LicenseStatus> = _licenseStatus.asStateFlow()

  private val _activationFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
  val activationFeedback: StateFlow<Pair<Boolean, String>?> = _activationFeedback.asStateFlow()

  private val _updateResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
  val updateResult: StateFlow<UpdateCheckResult> = _updateResult.asStateFlow()

  private val _qrTestUrl =
    MutableStateFlow(
      prefs.getString("qr_test_url", null)?.takeIf { it.isNotBlank() }
        ?: UpdateChecker.FALLBACK_APK_URL
    )
  val qrTestUrl: StateFlow<String> = _qrTestUrl.asStateFlow()

  private val _activeSession = MutableStateFlow(SessionType.SUENIO)
  val activeSession: StateFlow<SessionType> = _activeSession.asStateFlow()

  fun updateQrTestUrl(url: String) {
    _qrTestUrl.value = url
    prefs.edit().putString("qr_test_url", url).apply()
  }

  private val _voiceDays = MutableStateFlow(repository.getVoiceStatusForWeek(SessionType.SUENIO))
  val voiceDays: StateFlow<List<Boolean>> = _voiceDays.asStateFlow()

  private val _musicDays = MutableStateFlow(repository.getMusicStatusForWeek(SessionType.SUENIO))
  val musicDays: StateFlow<List<Boolean>> = _musicDays.asStateFlow()

  private val _previewState = MutableStateFlow(PreviewPlaybackState())
  val previewState: StateFlow<PreviewPlaybackState> = _previewState.asStateFlow()

  private val _studioState = MutableStateFlow(RecordingStudioState())
  val studioState: StateFlow<RecordingStudioState> = _studioState.asStateFlow()

  private val _therapyState = MutableStateFlow(TherapySessionState())
  val therapyState: StateFlow<TherapySessionState> = _therapyState.asStateFlow()

  private val _userBanner = MutableStateFlow<String?>(null)
  val userBanner: StateFlow<String?> = _userBanner.asStateFlow()

  private var recordingTickerJob: Job? = null
  private var previewTickerJob: Job? = null
  private var therapyFlickerJob: Job? = null
  private var therapySecondsJob: Job? = null
  private var voiceRepeatJob: Job? = null

  private var therapyStartMs: Long = 0L
  private var therapyPhaseAccum: Double = 0.0
  private var therapyLastFrameMs: Long = 0L

  fun selectSession(session: SessionType) {
    stopPreviewPlayback()
    _activeSession.value = session
    refreshWeekStatus()
  }

  fun refreshWeekStatus() {
    val session = _activeSession.value
    _voiceDays.value = repository.getVoiceStatusForWeek(session)
    _musicDays.value = repository.getMusicStatusForWeek(session)
  }

  fun hasTodayVoice(): Boolean {
    val today = TutaKillaAffirmations.todayDayIndex()
    return _voiceDays.value.getOrNull(today) == true
  }

  fun hasAvailableMusic(): Boolean {
    val session = _activeSession.value
    val today = TutaKillaAffirmations.todayDayIndex()
    return repository.availableMusicFile(session, today) != null
  }

  fun clearBanner() {
    _userBanner.value = null
  }

  fun refreshLicenseStatus() {
    _licenseStatus.value = licenseManager.currentStatus()
  }

  fun activateLicenseCode(rawCode: String) {
    when (val res = licenseManager.activateCode(rawCode)) {
      is ActivationResult.Activated -> {
        _licenseStatus.value = res.status
        _activationFeedback.value = true to res.message
      }
      is ActivationResult.Rejected -> {
        _activationFeedback.value = false to res.message
      }
    }
  }

  fun clearActivationFeedback() {
    _activationFeedback.value = null
  }

  fun checkForUpdates() {
    if (_updateResult.value is UpdateCheckResult.Checking) return
    _updateResult.value = UpdateCheckResult.Checking
    viewModelScope.launch {
      _updateResult.value = UpdateChecker.checkForUpdates()
    }
  }

  // --- Modern Compose Voice Recording Studio ---

  fun openRecordingStudio(dayIndex: Int) {
    if (_studioState.value.phase == StudioPhase.RECORDING) {
      recordingTickerJob?.cancel()
      recordingTickerJob = null
      recorder.stopAndRelease()
      repository.discardTempRecording()
    }
    stopPreviewPlayback()
    val safeDay = dayIndex.coerceIn(0, 6)
    val session = _activeSession.value
    val exists = repository.hasVoice(session, safeDay)
    _studioState.value =
      RecordingStudioState(
        isVisible = true,
        dayIndex = safeDay,
        phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
        hasExistingRecording = exists,
        statusMessage = if (exists) "Ya tienes una grabación para este día" else null,
      )
  }

  fun closeRecordingStudio() {
    if (_studioState.value.phase == StudioPhase.RECORDING) {
      cancelActiveRecording()
    }
    stopPreviewPlayback()
    _studioState.update { it.copy(isVisible = false, isPlayingPreview = false, errorMessage = null) }
  }

  fun showMicrophonePermissionHelp(permanentlyDenied: Boolean) {
    _studioState.update {
      it.copy(
        phase = StudioPhase.PERMISSION_NEEDED,
        isPermissionPermanentlyDenied = permanentlyDenied,
        errorMessage = null,
      )
    }
  }

  fun dismissPermissionHelp() {
    val day = _studioState.value.dayIndex
    val exists = repository.hasVoice(_activeSession.value, day)
    _studioState.update {
      it.copy(
        phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
        errorMessage = null,
      )
    }
  }

  fun startInAppRecording() {
    stopPreviewPlayback()
    val tempFile = repository.tempVoiceFile()
    val result = recorder.startRecording(tempFile)
    if (result.isFailure) {
      val msg =
        "No se pudo activar el micrófono en este momento. Puedes volver a intentar o usar \"Subir audio ya grabado\"."
      _studioState.update {
        it.copy(
          phase = StudioPhase.READY,
          errorMessage = msg,
        )
      }
      return
    }

    val startMs = System.currentTimeMillis()
    _studioState.update {
      it.copy(
        phase = StudioPhase.RECORDING,
        elapsedMs = 0L,
        amplitudes = List(28) { 0.08f },
        errorMessage = null,
        statusMessage = "Habla tranquilo, te estamos grabando...",
      )
    }

    recordingTickerJob?.cancel()
    recordingTickerJob =
      viewModelScope.launch {
        while (isActive && _studioState.value.phase == StudioPhase.RECORDING) {
          val amp = recorder.getNormalizedAmplitude()
          val elapsed = System.currentTimeMillis() - startMs
          _studioState.update { state ->
            val updatedAmps = (state.amplitudes.drop(1) + amp)
            state.copy(elapsedMs = elapsed, amplitudes = updatedAmps)
          }
          delay(65L)
        }
      }
  }

  fun stopAndSaveInAppRecording() {
    if (_studioState.value.phase != StudioPhase.RECORDING) return
    recordingTickerJob?.cancel()
    recordingTickerJob = null

    val stopRes = recorder.stopRecording()
    val dayIndex = _studioState.value.dayIndex
    val session = _activeSession.value

    if (stopRes.isFailure) {
      repository.discardTempRecording()
      _studioState.update {
        it.copy(
          phase = if (repository.hasVoice(session, dayIndex)) StudioPhase.SAVED else StudioPhase.READY,
          errorMessage = "La grabación fue muy corta. Intenta hablar al menos 1 segundo.",
        )
      }
      return
    }

    val commitRes = repository.commitTempRecording(session, dayIndex)
    commitRes
      .onSuccess {
        refreshWeekStatus()
        val dayName = TutaKillaAffirmations.forSession(session)[dayIndex].dayName
        _studioState.update {
          it.copy(
            phase = StudioPhase.SAVED,
            hasExistingRecording = true,
            errorMessage = null,
            statusMessage = "✅ ¡Listo! Tu voz de $dayName quedó guardada y nivelada.",
          )
        }
      }
      .onFailure { err ->
        repository.discardTempRecording()
        _studioState.update {
          it.copy(
            phase = if (repository.hasVoice(session, dayIndex)) StudioPhase.SAVED else StudioPhase.READY,
            errorMessage = err.message ?: "No se pudo guardar la grabación.",
          )
        }
      }
  }

  fun cancelActiveRecording() {
    recordingTickerJob?.cancel()
    recordingTickerJob = null
    recorder.stopAndRelease()
    repository.discardTempRecording()
    val dayIndex = _studioState.value.dayIndex
    val exists = repository.hasVoice(_activeSession.value, dayIndex)
    _studioState.update {
      it.copy(
        phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
        elapsedMs = 0L,
      )
    }
  }

  fun toggleStudioPreview() {
    val state = _studioState.value
    if (state.isPlayingPreview) {
      stopPreviewPlayback()
      return
    }
    val file = repository.voiceFile(_activeSession.value, state.dayIndex)
    stopPreviewPlayback()
    _studioState.update { it.copy(isPlayingPreview = true, previewProgress = 0f, errorMessage = null) }
    previewTickerJob =
      viewModelScope.launch {
        withContext(Dispatchers.IO) {
          AudioDspProcessor.boostExistingVoiceIfQuiet(file)
        }
        if (!_studioState.value.isPlayingPreview) return@launch
        previewPlayer.playFile(
          file = file,
          volume = 1.0f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _studioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _studioState.update { it.copy(isPlayingPreview = false, errorMessage = err) }
          },
        )
        while (isActive && _studioState.value.isPlayingPreview) {
          _studioState.update { it.copy(previewProgress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  // --- List Card Audio Preview & Deletion ---

  fun toggleCardPreview(dayIndex: Int, kind: AudioKind) {
    val current = _previewState.value
    if (current.playingDayIndex == dayIndex && current.playingKind == kind) {
      stopPreviewPlayback()
      return
    }
    stopPreviewPlayback()
    val session = _activeSession.value
    val file =
      when (kind) {
        AudioKind.VOICE -> repository.voiceFile(session, dayIndex)
        AudioKind.MUSIC -> repository.musicFile(session, dayIndex)
      }
    _previewState.value = PreviewPlaybackState(dayIndex, kind, 0f)
    previewTickerJob =
      viewModelScope.launch {
        if (kind == AudioKind.VOICE) {
          withContext(Dispatchers.IO) {
            AudioDspProcessor.boostExistingVoiceIfQuiet(file)
          }
          if (_previewState.value.playingDayIndex != dayIndex || _previewState.value.playingKind != kind) {
            return@launch
          }
        }
        previewPlayer.playFile(
          file = file,
          volume = if (kind == AudioKind.VOICE) 1.0f else 0.7f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
            _userBanner.value = err
          },
        )
        while (isActive && _previewState.value.playingDayIndex == dayIndex) {
          _previewState.update { it.copy(progress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  fun toggleTodayVoicePreview() {
    val today = TutaKillaAffirmations.todayDayIndex()
    if (!repository.hasVoice(_activeSession.value, today)) return
    toggleCardPreview(today, AudioKind.VOICE)
  }

  fun toggleAvailableMusicPreview() {
    val session = _activeSession.value
    val today = TutaKillaAffirmations.todayDayIndex()
    val targetDay =
      if (repository.hasMusic(session, today)) {
        today
      } else {
        (0..6).firstOrNull { repository.hasMusic(session, it) } ?: return
      }
    toggleCardPreview(targetDay, AudioKind.MUSIC)
  }

  fun stopPreviewPlayback() {
    previewTickerJob?.cancel()
    previewTickerJob = null
    previewPlayer.stop()
    _previewState.value = PreviewPlaybackState()
    _studioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
  }

  fun importAudioForDay(dayIndex: Int, kind: AudioKind, uri: Uri) {
    stopPreviewPlayback()
    val session = _activeSession.value
    viewModelScope.launch {
      val res =
        repository.importAudioFromUri(
          session = session,
          dayIndex = dayIndex,
          isVoice = (kind == AudioKind.VOICE),
          uri = uri,
        )
      res
        .onSuccess {
          refreshWeekStatus()
          val dayName = TutaKillaAffirmations.forSession(session)[dayIndex].dayName
          if (kind == AudioKind.VOICE) {
            _userBanner.value = "✅ Tu voz de $dayName quedó guardada y nivelada."
            if (_studioState.value.isVisible && _studioState.value.dayIndex == dayIndex) {
              _studioState.update {
                it.copy(
                  phase = StudioPhase.SAVED,
                  hasExistingRecording = true,
                  errorMessage = null,
                  statusMessage = "✅ Audio guardado y nivelado para $dayName.",
                )
              }
            }
          } else {
            _userBanner.value = "🎵 Música guardada para $dayName."
          }
        }
        .onFailure { err ->
          val msg = err.message ?: "No se pudo importar el audio."
          _userBanner.value = msg
          if (_studioState.value.isVisible) {
            _studioState.update { it.copy(errorMessage = msg) }
          }
        }
    }
  }

  fun deleteAudioForDay(dayIndex: Int, kind: AudioKind) {
    stopPreviewPlayback()
    val session = _activeSession.value
    when (kind) {
      AudioKind.VOICE -> repository.deleteVoice(session, dayIndex)
      AudioKind.MUSIC -> repository.deleteMusic(session, dayIndex)
    }
    refreshWeekStatus()
    if (_studioState.value.isVisible && _studioState.value.dayIndex == dayIndex && kind == AudioKind.VOICE) {
      _studioState.update {
        it.copy(
          phase = StudioPhase.READY,
          hasExistingRecording = false,
          statusMessage = "Grabación borrada. Puedes grabar otra cuando quieras.",
        )
      }
    }
  }

  // --- Active Therapy Session (Light Flicker + Binaural Beats + Voice/Music) ---

  fun startTherapySession(
    sessionType: SessionType,
    mode: PlaybackMode,
    isTestMode: Boolean = false,
  ) {
    stopPreviewPlayback()
    val currentLicense = licenseManager.currentStatus()
    _licenseStatus.value = currentLicense
    if (!currentLicense.canUseSessions) {
      _userBanner.value = "Tu prueba de 7 días terminó. Activa un código para continuar."
      return
    }
    if (mode == PlaybackMode.VOICE && !currentLicense.canUseVoice) {
      _userBanner.value = "Grabar y escuchar tu propia voz es parte del Plan PRO."
      return
    }

    _activeSession.value = sessionType
    val today = TutaKillaAffirmations.todayDayIndex()

    if (mode == PlaybackMode.VOICE && !repository.hasVoice(sessionType, today)) {
      _userBanner.value = "Primero graba tu voz de hoy para usar esta opción."
      return
    }
    val musicFile =
      if (mode == PlaybackMode.MUSIC) repository.availableMusicFile(sessionType, today) else null
    if (mode == PlaybackMode.MUSIC && musicFile == null) {
      _userBanner.value = "Primero sube una música para usar esta opción."
      return
    }

    val totalSecs = if (isTestMode) 60 else sessionType.durationMinutes * 60
    val affirmation = TutaKillaAffirmations.forToday(sessionType)

    therapyStartMs = System.currentTimeMillis()
    therapyLastFrameMs = therapyStartMs
    therapyPhaseAccum = 0.0

    _therapyState.value =
      TherapySessionState(
        isActive = true,
        isPaused = false,
        isTestMode = isTestMode,
        sessionType = sessionType,
        mode = mode,
        totalSeconds = totalSecs,
        remainingSeconds = totalSecs,
        hzActual = 14.0,
        phaseName = "BETA - Despierto",
        colorLabel = "BETA - 14.0 Hz",
        rgbLabel = "RGB 255,248,214",
        backgroundColor = Color(0xFFFFF8D6),
        isDarkText = true,
        todayAffirmation = affirmation,
      )

    binauralEngine.start(14.0)

    if (mode == PlaybackMode.MUSIC && musicFile != null) {
      sessionExtraPlayer.playFile(file = musicFile, volume = 0.5f, looping = true)
    } else if (mode == PlaybackMode.VOICE) {
      startVoiceRepetitionLoop(sessionType, today)
    }

    startTherapyLoops()
  }

  private fun startVoiceRepetitionLoop(sessionType: SessionType, dayIndex: Int) {
    voiceRepeatJob?.cancel()
    val voiceFile = repository.voiceFile(sessionType, dayIndex)
    voiceRepeatJob =
      viewModelScope.launch {
        withContext(Dispatchers.IO) {
          AudioDspProcessor.boostExistingVoiceIfQuiet(voiceFile)
        }
        while (isActive && _therapyState.value.isActive) {
          if (!_therapyState.value.isPaused) {
            sessionExtraPlayer.playFile(file = voiceFile, volume = 1.0f, looping = false)
          }
          delay(45_000L)
        }
      }
  }

  private fun startTherapyLoops() {
    therapySecondsJob?.cancel()
    therapySecondsJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          delay(1000L)
          val state = _therapyState.value
          if (state.isPaused) continue
          if (state.remainingSeconds <= 1) {
            stopTherapySession()
            break
          }
          val nextRemaining = state.remainingSeconds - 1
          val prog = 1.0 - (nextRemaining.toDouble() / state.totalSeconds.toDouble())
          val hz = calculateHz(state.sessionType, prog)
          binauralEngine.updateBeatHz(hz)
          val phaseName =
            when {
              hz >= 12.0 -> "BETA - Despierto"
              hz >= 8.0 -> "ALFA - Relajado"
              hz >= 4.0 -> "THETA - Soñando"
              else -> "DELTA - Dormido"
            }
          _therapyState.update {
            it.copy(
              remainingSeconds = nextRemaining,
              hzActual = hz,
              phaseName = phaseName,
            )
          }
        }
      }

    therapyFlickerJob?.cancel()
    therapyFlickerJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          val state = _therapyState.value
          if (!state.isPaused) {
            val now = System.currentTimeMillis()
            val elapsedSec = (now - therapyStartMs) / 1000.0
            val prog = (elapsedSec / state.totalSeconds.toDouble()).coerceIn(0.0, 1.0)
            val hz = calculateHz(state.sessionType, prog)
            var dt = (now - therapyLastFrameMs) / 1000.0
            if (dt > 0.05 || dt < 0.0) dt = 0.016
            therapyLastFrameMs = now
            therapyPhaseAccum += hz * dt
            val phaseFrac = therapyPhaseAccum % 1.0
            val isAlphaBand = hz in 7.5..12.5
            val fuerza = if (isAlphaBand) 0.85 else 0.55
            val pulsoBajo = if (isAlphaBand) 0.05 else 0.45
            val pulso = if (phaseFrac < 0.5) 1.0 else pulsoBajo
            val baseRgb = colorForHz(hz)
            var factor = (1.0 - fuerza) + (fuerza * pulso)
            if (hz < 7.5 && factor < 0.35) factor = 0.35

            val r = (baseRgb[0] * factor).roundToInt().coerceIn(0, 255)
            val g = (baseRgb[1] * factor).roundToInt().coerceIn(0, 255)
            val b = (baseRgb[2] * factor).roundToInt().coerceIn(0, 255)
            val shortPhase =
              when {
                hz >= 12.0 -> "BETA"
                hz >= 8.0 -> "ALFA"
                hz >= 4.0 -> "THETA"
                else -> "DELTA"
              }

            _therapyState.update {
              it.copy(
                hzActual = hz,
                backgroundColor = Color(r, g, b),
                isDarkText = hz >= 8.0,
                colorLabel = "$shortPhase - ${"%.1f".format(hz)} Hz",
                rgbLabel = "RGB $r,$g,$b",
              )
            }
          }
          delay(16L)
        }
      }
  }

  fun pauseTherapySession() {
    val state = _therapyState.value
    if (!state.isActive || state.isPaused) return
    binauralEngine.pause()
    sessionExtraPlayer.pause()
    _therapyState.update { it.copy(isPaused = true, phaseName = "⏸ PAUSADO") }
  }

  fun resumeTherapySession() {
    val state = _therapyState.value
    if (!state.isActive || !state.isPaused) return
    val elapsedAlready = state.totalSeconds - state.remainingSeconds
    therapyStartMs = System.currentTimeMillis() - (elapsedAlready * 1000L)
    therapyLastFrameMs = System.currentTimeMillis()
    binauralEngine.resume()
    if (state.mode == PlaybackMode.MUSIC) {
      sessionExtraPlayer.resume()
    }
    val hz = state.hzActual
    val phaseName =
      when {
        hz >= 12.0 -> "BETA - Despierto"
        hz >= 8.0 -> "ALFA - Relajado"
        hz >= 4.0 -> "THETA - Soñando"
        else -> "DELTA - Dormido"
      }
    _therapyState.update { it.copy(isPaused = false, phaseName = phaseName) }
  }

  fun stopTherapySession() {
    therapySecondsJob?.cancel()
    therapyFlickerJob?.cancel()
    voiceRepeatJob?.cancel()
    therapySecondsJob = null
    therapyFlickerJob = null
    voiceRepeatJob = null
    binauralEngine.stop()
    sessionExtraPlayer.stop()
    _therapyState.update { it.copy(isActive = false, isPaused = false) }
  }

  private fun calculateHz(type: SessionType, prog: Double): Double =
    when (type) {
      SessionType.SUENIO ->
        when {
          prog < 0.25 -> 14.0 - (4.0 * prog / 0.25)
          prog < 0.55 -> 10.0 - (4.0 * (prog - 0.25) / 0.30)
          prog < 0.85 -> 6.0 - (4.0 * (prog - 0.55) / 0.30)
          else -> 2.0
        }
      SessionType.ESTRES ->
        when {
          prog < 0.25 -> 14.0 - (2.0 * prog / 0.25)
          prog < 0.50 -> 12.0 - (3.0 * (prog - 0.25) / 0.25)
          prog < 0.75 -> 9.0 - (3.0 * (prog - 0.50) / 0.25)
          else -> 6.0 + (4.0 * (prog - 0.75) / 0.25)
        }
      SessionType.BIENESTAR ->
        if (prog < 0.7) 12.0 - (3.0 * prog / 0.7) else 9.0 + (1.0 * (prog - 0.7) / 0.3)
    }

  private fun colorForHz(hz: Double): IntArray {
    val puntos =
      listOf(
        14.0 to intArrayOf(255, 248, 214),
        12.0 to intArrayOf(255, 205, 100),
        10.0 to intArrayOf(64, 224, 208),
        8.0 to intArrayOf(102, 187, 106),
        6.0 to intArrayOf(63, 81, 181),
        4.0 to intArrayOf(26, 35, 126),
        2.0 to intArrayOf(5, 8, 40),
      )
    if (hz >= 14.0) return puntos.first().second
    if (hz <= 2.0) return puntos.last().second
    for (i in 0 until puntos.size - 1) {
      val (hzA, colA) = puntos[i]
      val (hzB, colB) = puntos[i + 1]
      if (hz <= hzA && hz >= hzB) {
        val f = (hzA - hz) / (hzA - hzB)
        return intArrayOf(
          (colA[0] + (colB[0] - colA[0]) * f).roundToInt(),
          (colA[1] + (colB[1] - colA[1]) * f).roundToInt(),
          (colA[2] + (colB[2] - colA[2]) * f).roundToInt(),
        )
      }
    }
    return puntos.first().second
  }

  override fun onCleared() {
    super.onCleared()
    recordingTickerJob?.cancel()
    previewTickerJob?.cancel()
    therapySecondsJob?.cancel()
    therapyFlickerJob?.cancel()
    voiceRepeatJob?.cancel()
    recorder.stopAndRelease()
    previewPlayer.stop()
    sessionExtraPlayer.stop()
    binauralEngine.release()
  }
}
