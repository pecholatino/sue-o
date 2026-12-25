package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlaybackMode
import com.example.ui.TherapySessionState
import com.example.ui.theme.AmberPhraseBorder

@Composable
fun ActiveSessionScreen(
  state: TherapySessionState,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onExit: () -> Unit,
) {
  val context = LocalContext.current

  // Keep screen awake during synchronized light + audio therapy
  DisposableEffect(Unit) {
    val window = (context as? Activity)?.window
    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  BackHandler {
    onExit()
  }

  val textColor = if (state.isDarkText) Color.Black else Color.White
  val minutes = state.remainingSeconds / 60
  val secs = state.remainingSeconds % 60
  val formattedTime = "$minutes:${secs.toString().padStart(2, '0')}"

  val modeLabel =
    when (state.mode) {
      PlaybackMode.VOICE ->
        "🔊 Ejecutar con voz - Tu voz de ${state.todayAffirmation.dayName} cada ${state.voiceIntervalSeconds} seg (1.ª en 3 s)"
      PlaybackMode.MUSIC -> "🎵 Ejecutar con música - Tu música suave + tono binaural"
      PlaybackMode.SCREEN_ONLY -> "✨ solo pantalla - Solo luz + sonido"
    }

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(state.backgroundColor)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .heightIn(min = maxHeight)
          .verticalScroll(rememberScrollState())
          .padding(start = 20.dp, end = 20.dp, top = 60.dp, bottom = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top indicator showing which treatment is currently running
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("session_active_header"),
        shape = RoundedCornerShape(16.dp),
        color = textColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.22f)),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = state.sessionType.title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.8.sp,
            color = textColor,
            textAlign = TextAlign.Center,
          )
          Text(
            text = state.sessionType.subtitle,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(text = state.sessionType.emoji, fontSize = 52.sp)

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = state.phaseName,
          fontSize = 16.sp,
          letterSpacing = 3.sp,
          color = textColor.copy(alpha = 0.9f),
          textAlign = TextAlign.Center,
        )

      Text(
        text = formattedTime,
        fontSize = 84.sp,
        fontWeight = FontWeight.Black,
        color = textColor,
        lineHeight = 90.sp,
      )

      Text(
        text = "${"%.1f".format(state.hzActual)} Hz",
        fontSize = 18.sp,
        color = textColor.copy(alpha = 0.9f),
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Izq: 200.0 Hz | Der: ${"%.1f".format(200.0 + state.hzActual)} Hz",
        fontSize = 12.sp,
        color = textColor.copy(alpha = 0.65f),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = state.colorLabel,
        fontSize = 13.sp,
        color = textColor.copy(alpha = 0.85f),
      )
      Text(
        text = state.rgbLabel,
        fontSize = 12.sp,
        color = textColor.copy(alpha = 0.6f),
      )

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "\"${state.todayAffirmation.text}\"",
        fontSize = 15.sp,
        fontStyle = FontStyle.Italic,
        lineHeight = 22.sp,
        color = textColor.copy(alpha = 0.9f),
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 320.dp),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = CircleShape,
        color = textColor.copy(alpha = 0.14f),
      ) {
        Text(
          text = modeLabel,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = textColor,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
      }

      if (state.isPaused) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "⏸ PAUSADO",
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 2.sp,
          color = textColor,
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!state.isPaused) {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onPause)
                .testTag("btn_sesion_pausar"),
            shape = CircleShape,
            color = Color.White,
          ) {
            Box(
              modifier = Modifier.padding(vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "⏸ Pausar",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        } else {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onResume)
                .testTag("btn_sesion_continuar"),
            shape = CircleShape,
            color = AmberPhraseBorder,
          ) {
            Box(
              modifier = Modifier.padding(vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "▶ Continuar",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Surface(
          modifier =
            Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onExit)
              .testTag("btn_sesion_salir"),
          shape = CircleShape,
          color = textColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.35f)),
        ) {
          Box(
            modifier = Modifier.padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "✕ Salir",
              color = textColor,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      }

      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}
