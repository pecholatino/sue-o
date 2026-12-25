package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.licensing.LicensePlan
import com.example.model.PlaybackMode
import com.example.ui.AudioKind
import com.example.ui.TutaKillaViewModel
import com.example.ui.components.FloatingBackTab
import com.example.ui.screens.ActiveSessionScreen
import com.example.ui.screens.DayDetailRecordingScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.InicioFinScreen
import com.example.ui.screens.LicenseScreen
import com.example.ui.screens.PortadaScreen
import com.example.ui.screens.QrTestScreen
import com.example.ui.screens.RecordingScreen
import com.example.ui.screens.SessionSelectScreen
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.TutaKillaTheme
import kotlinx.coroutines.delay

object TutaKillaRoutes {
  const val PORTADA = "portada"
  const val SESSION_SELECT = "session_select"
  const val RECORDING = "recording"
  const val DAY_RECORDING = "day_recording"
  const val INFO = "info"
  const val INICIO_FIN = "inicio_fin"
  const val QR_TEST = "qr_test"
  const val QUICK_TESTS = "quick_tests"
  const val ACTIVE_SESSION = "active_session"
  const val LICENSE = "license"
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
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
  val voiceDays by viewModel.voiceDays.collectAsStateWithLifecycle()
  val musicDays by viewModel.musicDays.collectAsStateWithLifecycle()
  val previewState by viewModel.previewState.collectAsStateWithLifecycle()
  val studioState by viewModel.studioState.collectAsStateWithLifecycle()
  val therapyState by viewModel.therapyState.collectAsStateWithLifecycle()
  val qrTestUrl by viewModel.qrTestUrl.collectAsStateWithLifecycle()
  val voiceIntervalSeconds by viewModel.voiceIntervalSeconds.collectAsStateWithLifecycle()
  val licenseStatus by viewModel.licenseStatus.collectAsStateWithLifecycle()
  val remoteConfig by viewModel.remoteConfig.collectAsStateWithLifecycle()
  val remoteConfigFeedback by viewModel.remoteConfigFeedback.collectAsStateWithLifecycle()
  val activationFeedback by viewModel.activationFeedback.collectAsStateWithLifecycle()
  val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()
  val userBanner by viewModel.userBanner.collectAsStateWithLifecycle()
  var initialLicensePlan by remember { mutableStateOf(LicensePlan.PRO) }

  LaunchedEffect(Unit) {
    viewModel.refreshLicenseStatus()
    viewModel.refreshRemoteConfig(silent = true)
  }

  LaunchedEffect(userBanner) {
    if (userBanner != null) {
      delay(3000L)
      viewModel.clearBanner()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    NavHost(
      navController = navController,
      startDestination = TutaKillaRoutes.PORTADA,
    ) {
    composable(TutaKillaRoutes.PORTADA) {
      PortadaScreen(
        licenseStatus = licenseStatus,
        remoteConfig = remoteConfig,
        onSelectSession = { session ->
          viewModel.refreshLicenseStatus()
          if (viewModel.licenseStatus.value.canUseSessions) {
            viewModel.selectSession(session)
            navController.navigate(TutaKillaRoutes.SESSION_SELECT)
          } else {
            initialLicensePlan = LicensePlan.PRO
            navController.navigate(TutaKillaRoutes.LICENSE)
          }
        },
        onOpenInfo = {
          navController.navigate(TutaKillaRoutes.INFO)
        },
        onOpenInicioFin = {
          navController.navigate(TutaKillaRoutes.INICIO_FIN)
        },
        onOpenTests = {
          navController.navigate(TutaKillaRoutes.QUICK_TESTS)
        },
        onOpenQrTest = {
          navController.navigate(TutaKillaRoutes.QR_TEST)
        },
        onOpenLicense = {
          viewModel.refreshLicenseStatus()
          initialLicensePlan = LicensePlan.PRO
          navController.navigate(TutaKillaRoutes.LICENSE)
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
        canUseVoice = licenseStatus.canUseVoice,
        hasTodayVoice = hasTodayVoice,
        hasAvailableMusic = hasAvailableMusic,
        isPlayingVoicePreview = isPlayingVoicePreview,
        isPlayingMusicPreview = isPlayingMusicPreview,
        previewProgress = previewState.progress,
        voiceIntervalSeconds = voiceIntervalSeconds,
        onVoiceIntervalChange = { viewModel.setVoiceIntervalSeconds(it) },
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
        onUpgradeToPro = {
          viewModel.stopPreviewPlayback()
          initialLicensePlan = LicensePlan.PRO
          navController.navigate(TutaKillaRoutes.LICENSE)
        },
        onToggleVoicePreview = { viewModel.toggleTodayVoicePreview() },
        onToggleMusicPreview = { viewModel.toggleAvailableMusicPreview() },
        onStartSession = { mode ->
          viewModel.refreshLicenseStatus()
          if (!viewModel.licenseStatus.value.canUseSessions) {
            navController.navigate(TutaKillaRoutes.LICENSE)
          } else {
            viewModel.startTherapySession(activeSession, mode, isTestMode = false)
            navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
          }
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

    composable(TutaKillaRoutes.INICIO_FIN) {
      val activity = LocalContext.current as? ComponentActivity
      InicioFinScreen(
        onOpenInfo = {
          navController.navigate(TutaKillaRoutes.INFO)
        },
        onOpenTests = {
          navController.navigate(TutaKillaRoutes.QUICK_TESTS)
        },
        onBack = {
          navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
        },
        onExitApp = {
          viewModel.stopTherapySession()
          viewModel.stopPreviewPlayback()
          activity?.finish()
        },
      )
    }

    composable(TutaKillaRoutes.QR_TEST) {
      QrTestScreen(
        qrUrl = qrTestUrl,
        onUrlChange = { viewModel.updateQrTestUrl(it) },
        onStartQuickSessionTest = { sessionType ->
          viewModel.refreshLicenseStatus()
          if (viewModel.licenseStatus.value.canUseSessions) {
            viewModel.startTherapySession(sessionType, PlaybackMode.SCREEN_ONLY, isTestMode = true)
            navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
          } else {
            navController.navigate(TutaKillaRoutes.LICENSE)
          }
        },
        onBack = { navController.popBackStack() },
        initialFocusTests = false,
      )
    }

    composable(TutaKillaRoutes.QUICK_TESTS) {
      QrTestScreen(
        qrUrl = qrTestUrl,
        onUrlChange = { viewModel.updateQrTestUrl(it) },
        onStartQuickSessionTest = { sessionType ->
          viewModel.refreshLicenseStatus()
          if (viewModel.licenseStatus.value.canUseSessions) {
            viewModel.startTherapySession(sessionType, PlaybackMode.SCREEN_ONLY, isTestMode = true)
            navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
          } else {
            navController.navigate(TutaKillaRoutes.LICENSE)
          }
        },
        onBack = { navController.popBackStack() },
        initialFocusTests = true,
      )
    }

    composable(TutaKillaRoutes.LICENSE) {
      LicenseScreen(
        licenseStatus = licenseStatus,
        remoteConfig = remoteConfig,
        remoteConfigFeedback = remoteConfigFeedback,
        activationFeedback = activationFeedback,
        updateResult = updateResult,
        initialSelectedPlan = initialLicensePlan,
        onActivateCode = { viewModel.activateLicenseCode(it) },
        onCheckUpdates = { viewModel.checkForUpdates() },
        onClearFeedback = { viewModel.clearActivationFeedback() },
        onBack = {
          viewModel.clearActivationFeedback()
          navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
        },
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

    val canNavigateBack =
      currentRoute != null &&
        currentRoute != TutaKillaRoutes.PORTADA &&
        navController.previousBackStackEntry != null

    FloatingBackTab(
      visible = canNavigateBack,
      isSubtle = currentRoute == TutaKillaRoutes.ACTIVE_SESSION,
      onClick = {
        when (currentRoute) {
          TutaKillaRoutes.ACTIVE_SESSION -> {
            viewModel.stopTherapySession()
            navController.popBackStack()
          }
          TutaKillaRoutes.DAY_RECORDING -> {
            viewModel.closeRecordingStudio()
            navController.popBackStack()
          }
          TutaKillaRoutes.SESSION_SELECT -> {
            viewModel.stopPreviewPlayback()
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          }
          TutaKillaRoutes.RECORDING -> {
            viewModel.stopPreviewPlayback()
            navController.popBackStack()
          }
          TutaKillaRoutes.LICENSE -> {
            viewModel.clearActivationFeedback()
            navController.popBackStack()
          }
          TutaKillaRoutes.INICIO_FIN -> {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          }
          else -> {
            navController.popBackStack()
          }
        }
      },
      modifier = Modifier.align(Alignment.TopStart),
    )

    AnimatedVisibility(
      visible = userBanner != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      userBanner?.let { msg ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = DeepNightCard.copy(alpha = 0.96f),
          border = androidx.compose.foundation.BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.65f)),
          shadowElevation = 6.dp,
        ) {
          Text(
            text = msg,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
          )
        }
      }
    }
  }
}
