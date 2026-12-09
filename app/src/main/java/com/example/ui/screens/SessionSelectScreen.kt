package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlaybackMode
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.HealingMintEnd
import com.example.ui.theme.HealingMintStart
import com.example.ui.theme.HealingMintText
import com.example.ui.theme.HealingSageEnd
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.RecordCoralSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSelectScreen(
  sessionType: SessionType,
  hasTodayVoice: Boolean,
  hasAvailableMusic: Boolean,
  onBackToPortada: () -> Unit,
  onOpenRecording: () -> Unit,
  onOpenQrTest: () -> Unit,
  onStartSession: (PlaybackMode) -> Unit,
) {
  val todayAffirmation = TutaKillaAffirmations.forToday(sessionType)

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 400.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top sticky-style pill bar matching .barraSticky
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1.3f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBackToPortada)
              .testTag("btn_back_portada"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← retorno pantalla principal",
              color = MoonGoldWarm,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .weight(0.75f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onOpenRecording)
              .testTag("btn_open_grabar"),
          shape = CircleShape,
          color = RecordCoral.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.40f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "🎙️ Grabar",
              color = RecordCoralSoft,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .weight(0.55f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onOpenQrTest)
              .testTag("btn_open_qr"),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "📲 QR",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Colored session card matching .btnPrincipal
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = sessionType.cardColor,
        shadowElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
          ) {
            Text(
              text = "${sessionType.emoji} ${sessionType.title} • ${sessionType.subtitle}",
              fontSize = 19.sp,
              fontWeight = FontWeight.Black,
              color = Color.Black,
              textAlign = TextAlign.Center,
            )
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.18f),
            ) {
              Text(
                text = "${sessionType.durationMinutes} MIN",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = Color.Black.copy(alpha = 0.18f), thickness = 1.dp)
          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text =
              "HOY ${todayAffirmation.dayName.uppercase()} • ${sessionType.labelShort} • ${todayAffirmation.theme.uppercase()}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            color = sessionType.phraseTitleColor,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "\"${todayAffirmation.text}\"",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            lineHeight = 19.sp,
            color = sessionType.phraseTextColor,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 3 stacked healing green launch buttons matching V91/V92/V102
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SessionActionButton(
          title = "🔊 con voz",
          subtitle =
            if (hasTodayVoice) null
            else "Falta grabar hoy (${todayAffirmation.dayName}) • Toca para grabar",
          gradient = Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)),
          textColor = HealingGreenText,
          enabledStyle = hasTodayVoice,
          border = null,
          testTag = "btn_iniciar_con_voz",
          onClick = {
            if (hasTodayVoice) {
              onStartSession(PlaybackMode.VOICE)
            } else {
              onOpenRecording()
            }
          },
        )

        SessionActionButton(
          title = "🎵 con música",
          subtitle =
            if (hasAvailableMusic) "con tu música subida"
            else "Falta subir música • Toca para subir",
          gradient = Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)),
          textColor = HealingSageText,
          enabledStyle = hasAvailableMusic,
          border = null,
          testTag = "btn_iniciar_con_musica",
          onClick = {
            if (hasAvailableMusic) {
              onStartSession(PlaybackMode.MUSIC)
            } else {
              onOpenRecording()
            }
          },
        )

        SessionActionButton(
          title = "✨ solo pantalla",
          subtitle = null,
          gradient = Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)),
          textColor = HealingMintText,
          enabledStyle = true,
          border = BorderStroke(1.dp, HealingSageEnd),
          testTag = "btn_iniciar_solo_pantalla",
          onClick = { onStartSession(PlaybackMode.SCREEN_ONLY) },
        )
      }
    }
  }
}

@Composable
private fun SessionActionButton(
  title: String,
  subtitle: String?,
  gradient: Brush,
  textColor: Color,
  enabledStyle: Boolean,
  border: BorderStroke?,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .alpha(if (enabledStyle) 1f else 0.48f)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    shadowElevation = if (enabledStyle) 4.dp else 0.dp,
    border = border,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(gradient)
          .padding(horizontal = 14.dp, vertical = 15.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          fontSize = 15.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 0.3.sp,
          color = textColor,
          textAlign = TextAlign.Center,
        )
        if (subtitle != null) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
