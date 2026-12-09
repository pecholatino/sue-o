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
import com.example.ui.TutaKillaViewModel
import com.example.ui.screens.ActiveSessionScreen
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
  val userBanner by viewModel.userBanner.collectAsStateWithLifecycle()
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
      SessionSelectScreen(
        sessionType = activeSession,
        hasTodayVoice = hasTodayVoice,
        hasAvailableMusic = hasAvailableMusic,
        onBackToPortada = {
          viewModel.stopPreviewPlayback()
          navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
        },
        onOpenRecording = {
          viewModel.refreshWeekStatus()
          navController.navigate(TutaKillaRoutes.RECORDING)
        },
        onOpenQrTest = {
          navController.navigate(TutaKillaRoutes.QR_TEST)
        },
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
        previewState = previewState,
        studioState = studioState,
        bannerMessage = userBanner,
        onDismissBanner = { viewModel.clearBanner() },
        onBack = {
          viewModel.closeRecordingStudio()
          navController.popBackStack()
        },
        onOpenStudioForDay = { dayIndex -> viewModel.openRecordingStudio(dayIndex) },
        onToggleCardPreview = { dayIndex, kind -> viewModel.toggleCardPreview(dayIndex, kind) },
        onImportAudioForDay = { dayIndex, kind, uri ->
          viewModel.importAudioForDay(dayIndex, kind, uri)
        },
        onDeleteAudioForDay = { dayIndex, kind -> viewModel.deleteAudioForDay(dayIndex, kind) },
        onStartRecording = { viewModel.startInAppRecording() },
        onStopAndSaveRecording = { viewModel.stopAndSaveInAppRecording() },
        onCancelRecording = { viewModel.cancelActiveRecording() },
        onToggleStudioPreview = { viewModel.toggleStudioPreview() },
        onPermissionResult = { granted, permanentlyDenied ->
          if (!granted) {
            viewModel.showMicrophonePermissionHelp(permanentlyDenied)
          }
        },
        onPermissionGrantedOnResume = {
          viewModel.dismissPermissionHelp()
          viewModel.startInAppRecording()
        },
        onCloseStudio = { viewModel.closeRecordingStudio() },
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
