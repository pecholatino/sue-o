package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.PlaybackMode
import com.example.ui.AudioKind
import com.example.ui.TutaKillaViewModel
import com.example.ui.screens.ActiveSessionScreen
import com.example.ui.screens.DayDetailRecordingScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.PortadaScreen
import com.example.ui.screens.QrTestScreen
import com.example.ui.screens.RecordingScreen
import com.example.ui.screens.SessionSelectScreen
import com.example.ui.theme.TutaKillaTheme

object TutaKillaRoutes {
  const val PORTADA = "portada"
  const val SESSION_SELECT = "session_select"
  const val RECORDING = "recording"
  const val DAY_RECORDING = "day_recording"
  const val INFO = "info"
  const val QR_TEST = "qr_test"
  const val ACTIVE_SESSION = "active_session"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      TutaKillaTheme {
        TutaKillaApp()
      }
    }
  }
}

@Composable
fun TutaKillaApp(viewModel: TutaKillaViewModel = viewModel()) {
  val navController = rememberNavController()

  val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
  val voiceDays by viewModel.voiceDays.collectAsStateWithLifecycle()
  val musicDays by viewModel.musicDays.collectAsStateWithLifecycle()
  val previewState by viewModel.previewState.collectAsStateWithLifecycle()
  val studioState by viewModel.studioState.collectAsStateWithLifecycle()
  val therapyState by viewModel.therapyState.collectAsStateWithLifecycle()
  val qrTestUrl by viewModel.qrTestUrl.collectAsStateWithLifecycle()

  NavHost(
    navController = navController,
    startDestination = TutaKillaRoutes.PORTADA,
  ) {
    composable(TutaKillaRoutes.PORTADA) {
      PortadaScreen(
        onSelectSession = { session ->
          viewModel.selectSession(session)
          navController.navigate(TutaKillaRoutes.SESSION_SELECT)
        },
        onOpenInfo = {
          navController.navigate(TutaKillaRoutes.INFO)
        },
        onOpenQrTest = {
          navController.navigate(TutaKillaRoutes.QR_TEST)
        },
      )
    }

    composable(TutaKillaRoutes.SESSION_SELECT) {
      val todayIndex = com.example.model.TutaKillaAffirmations.todayDayIndex()
      val hasTodayVoice = voiceDays.getOrNull(todayIndex) == true
      val hasAvailableMusic = musicDays.any { it }
      val isPlayingVoicePreview =
        previewState.playingKind == com.example.ui.AudioKind.VOICE &&
          previewState.playingDayIndex != null
      val isPlayingMusicPreview =
        previewState.playingKind == com.example.ui.AudioKind.MUSIC &&
          previewState.playingDayIndex != null
      SessionSelectScreen(
        sessionType = activeSession,
        hasTodayVoice = hasTodayVoice,
        hasAvailableMusic = hasAvailableMusic,
        isPlayingVoicePreview = isPlayingVoicePreview,
        isPlayingMusicPreview = isPlayingMusicPreview,
        previewProgress = previewState.progress,
        onBackToPortada = {
          viewModel.stopPreviewPlayback()
          navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
        },
        onOpenRecording = {
          viewModel.stopPreviewPlayback()
          viewModel.refreshWeekStatus()
          navController.navigate(TutaKillaRoutes.RECORDING)
        },
        onOpenQrTest = {
          viewModel.stopPreviewPlayback()
          navController.navigate(TutaKillaRoutes.QR_TEST)
        },
        onToggleVoicePreview = { viewModel.toggleTodayVoicePreview() },
        onToggleMusicPreview = { viewModel.toggleAvailableMusicPreview() },
        onStartSession = { mode ->
          viewModel.startTherapySession(activeSession, mode, isTestMode = false)
          navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
        },
      )
    }

    composable(TutaKillaRoutes.RECORDING) {
      RecordingScreen(
        sessionType = activeSession,
        voiceDays = voiceDays,
        musicDays = musicDays,
        onBack = {
          navController.popBackStack()
        },
        onSelectDay = { dayIndex ->
          viewModel.openRecordingStudio(dayIndex)
          navController.navigate(TutaKillaRoutes.DAY_RECORDING)
        },
      )
    }

    composable(TutaKillaRoutes.DAY_RECORDING) {
      val dayIdx = studioState.dayIndex.coerceIn(0, 6)
      DayDetailRecordingScreen(
        sessionType = activeSession,
        studioState = studioState,
        hasVoice = voiceDays.getOrNull(dayIdx) == true,
        hasMusic = musicDays.getOrNull(dayIdx) == true,
        previewState = previewState,
        onBackToDays = {
          viewModel.closeRecordingStudio()
          navController.popBackStack()
        },
        onSwitchDay = { newDay -> viewModel.openRecordingStudio(newDay) },
        onStartRecording = { viewModel.startInAppRecording() },
        onStopAndSaveRecording = { viewModel.stopAndSaveInAppRecording() },
        onCancelRecording = { viewModel.cancelActiveRecording() },
        onToggleVoicePreview = { viewModel.toggleStudioPreview() },
        onImportAudio = { kind, uri -> viewModel.importAudioForDay(dayIdx, kind, uri) },
        onDeleteAudio = { kind -> viewModel.deleteAudioForDay(dayIdx, kind) },
        onToggleMusicPreview = { viewModel.toggleCardPreview(dayIdx, AudioKind.MUSIC) },
        onPermissionResult = { granted, permanentlyDenied ->
          if (!granted) {
            viewModel.showMicrophonePermissionHelp(permanentlyDenied)
          }
        },
        onPermissionGrantedOnResume = {
          viewModel.dismissPermissionHelp()
          viewModel.startInAppRecording()
        },
      )
    }

    composable(TutaKillaRoutes.INFO) {
      InfoScreen(
        onBackToPortada = {
          navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
        }
      )
    }

    composable(TutaKillaRoutes.QR_TEST) {
      QrTestScreen(
        qrUrl = qrTestUrl,
        onUrlChange = { viewModel.updateQrTestUrl(it) },
        onStartQuickSessionTest = { sessionType ->
          viewModel.startTherapySession(sessionType, PlaybackMode.SCREEN_ONLY, isTestMode = true)
          navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
        },
        onBack = { navController.popBackStack() },
      )
    }

    composable(TutaKillaRoutes.ACTIVE_SESSION) {
      ActiveSessionScreen(
        state = therapyState,
        onPause = { viewModel.pauseTherapySession() },
        onResume = { viewModel.resumeTherapySession() },
        onExit = {
          viewModel.stopTherapySession()
          navController.popBackStack()
        },
      )
    }
  }
}
