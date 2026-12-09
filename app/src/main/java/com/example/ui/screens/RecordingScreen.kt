package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyAffirmation
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import com.example.ui.AudioKind
import com.example.ui.PreviewPlaybackState
import com.example.ui.RecordingStudioState
import com.example.ui.theme.AmberPhraseBg
import com.example.ui.theme.AmberPhraseBorder
import com.example.ui.theme.DeepNightCard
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
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

private data class DeleteConfirmTarget(
  val dayIndex: Int,
  val dayName: String,
  val kind: AudioKind,
)

@Composable
fun RecordingScreen(
  sessionType: SessionType,
  voiceDays: List<Boolean>,
  musicDays: List<Boolean>,
  previewState: PreviewPlaybackState,
  studioState: RecordingStudioState,
  bannerMessage: String?,
  onDismissBanner: () -> Unit,
  onBack: () -> Unit,
  onOpenStudioForDay: (Int) -> Unit,
  onToggleCardPreview: (Int, AudioKind) -> Unit,
  onImportAudioForDay: (Int, AudioKind, Uri) -> Unit,
  onDeleteAudioForDay: (Int, AudioKind) -> Unit,
  onStartRecording: () -> Unit,
  onStopAndSaveRecording: () -> Unit,
  onCancelRecording: () -> Unit,
  onToggleStudioPreview: () -> Unit,
  onPermissionResult: (Boolean, Boolean) -> Unit,
  onPermissionGrantedOnResume: () -> Unit,
  onCloseStudio: () -> Unit,
) {
  val affirmations = remember(sessionType) { TutaKillaAffirmations.forSession(sessionType) }
  val todayIndex = remember { TutaKillaAffirmations.todayDayIndex() }
  val todayName = affirmations[todayIndex].dayName
  val totalRecorded = voiceDays.count { it }

  var pendingMusicDay by remember { mutableStateOf<Int?>(null) }
  var deleteTarget by remember { mutableStateOf<DeleteConfirmTarget?>(null) }

  val musicPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      val targetDay = pendingMusicDay
      pendingMusicDay = null
      if (uri != null && targetDay != null) {
        onImportAudioForDay(targetDay, AudioKind.MUSIC, uri)
      }
    }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBack)
              .testTag("btn_grabar_retornar"),
          shape = CircleShape,
          color = Color.Transparent,
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← RETORNAR",
              color = MoonGoldWarm,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = Color.White,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "🎙️ GRABAR MENSAJES",
              fontSize = 17.sp,
              fontWeight = FontWeight.Black,
              color = Color(0xFF111111),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                "Estos mensajes son para ${sessionType.labelShort}. Elige un día, graba su frase aquí mismo, y queda guardada en ese día.\nHoy es $todayName. En la sesión con voz sonará el mensaje del día que marque tu teléfono.",
              fontSize = 13.sp,
              lineHeight = 19.sp,
              color = Color(0xFF555555),
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text =
                if (totalRecorded == 0) "Aún no tienes ningún día grabado. Empieza por hoy ($todayName)."
                else "Llevas $totalRecorded de 7 días grabados.",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = SuccessEmerald,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { totalRecorded / 7f },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
              color = SuccessEmerald,
              trackColor = Color(0xFFE5E7EB),
            )
          }
        }
      }

      if (bannerMessage != null) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onDismissBanner),
            shape = RoundedCornerShape(14.dp),
            color = SuccessEmerald.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, SuccessEmerald),
          ) {
            Text(
              text = bannerMessage,
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      item {
        Text(
          text = "Toca 🎙️ Grabar en cualquier día para grabar con tu voz directamente aquí.",
          fontSize = 12.sp,
          color = MutedLavender,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        )
      }

      items(affirmations, key = { it.dayIndex }) { affirmation ->
        val dayIdx = affirmation.dayIndex
        val hasVoice = voiceDays.getOrNull(dayIdx) == true
        val hasMusic = musicDays.getOrNull(dayIdx) == true
        val isToday = dayIdx == todayIndex
        val isPlayingVoice =
          previewState.playingDayIndex == dayIdx && previewState.playingKind == AudioKind.VOICE
        val isPlayingMusic =
          previewState.playingDayIndex == dayIdx && previewState.playingKind == AudioKind.MUSIC

        DayRecordingCard(
          affirmation = affirmation,
          isToday = isToday,
          hasVoice = hasVoice,
          hasMusic = hasMusic,
          isPlayingVoice = isPlayingVoice,
          isPlayingMusic = isPlayingMusic,
          playProgress = if (isPlayingVoice || isPlayingMusic) previewState.progress else 0f,
          onOpenStudio = { onOpenStudioForDay(dayIdx) },
          onToggleVoicePlay = { onToggleCardPreview(dayIdx, AudioKind.VOICE) },
          onDeleteVoice = {
            deleteTarget = DeleteConfirmTarget(dayIdx, affirmation.dayName, AudioKind.VOICE)
          },
          onPickMusic = {
            pendingMusicDay = dayIdx
            musicPickerLauncher.launch(arrayOf("audio/*"))
          },
          onToggleMusicPlay = { onToggleCardPreview(dayIdx, AudioKind.MUSIC) },
          onDeleteMusic = {
            deleteTarget = DeleteConfirmTarget(dayIdx, affirmation.dayName, AudioKind.MUSIC)
          },
        )
      }

      item { Spacer(modifier = Modifier.height(24.dp)) }
    }
  }

  // Modern Compose Recording Studio Bottom Sheet
  if (studioState.isVisible) {
    val studioAffirmation = affirmations[studioState.dayIndex.coerceIn(0, 6)]
    RecordingStudioModal(
      state = studioState,
      affirmation = studioAffirmation,
      onStartRecording = onStartRecording,
      onStopAndSave = onStopAndSaveRecording,
      onCancelRecording = onCancelRecording,
      onTogglePreview = onToggleStudioPreview,
      onImportVoiceUri = { uri -> onImportAudioForDay(studioState.dayIndex, AudioKind.VOICE, uri) },
      onPermissionResult = onPermissionResult,
      onPermissionGrantedOnResume = onPermissionGrantedOnResume,
      onDismiss = onCloseStudio,
    )
  }

  // Friendly confirmation dialog before deleting voice or music
  deleteTarget?.let { target ->
    val isVoice = target.kind == AudioKind.VOICE
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      containerColor = DeepNightCard,
      titleContentColor = Color.White,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(
          text =
            if (isVoice) "¿Borrar tu voz del ${target.dayName}?"
            else "¿Borrar la música del ${target.dayName}?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (isVoice) "Podrás volver a grabarla cuando quieras."
            else "Podrás subir otra música después.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAudioForDay(target.dayIndex, target.kind)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Sí, borrar", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayRecordingCard(
  affirmation: DailyAffirmation,
  isToday: Boolean,
  hasVoice: Boolean,
  hasMusic: Boolean,
  isPlayingVoice: Boolean,
  isPlayingMusic: Boolean,
  playProgress: Float,
  onOpenStudio: () -> Unit,
  onToggleVoicePlay: () -> Unit,
  onDeleteVoice: () -> Unit,
  onPickMusic: () -> Unit,
  onToggleMusicPlay: () -> Unit,
  onDeleteMusic: () -> Unit,
) {
  val borderStroke =
    when {
      isToday -> BorderStroke(3.dp, RecordCoral)
      hasVoice -> BorderStroke(2.dp, SuccessEmerald)
      else -> null
    }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = Color.White,
    border = borderStroke,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Día ${affirmation.dayIndex + 1} - ${affirmation.dayName} • ${affirmation.theme}",
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF111111),
        )
        if (isToday) {
          StatusPill(text = "HOY", bg = RecordCoral, fg = Color.White)
        }
        if (hasVoice) {
          StatusPill(text = "✅ GRABADO", bg = SuccessEmerald, fg = Color.White)
        } else {
          StatusPill(text = "⚠️ FALTA", bg = Color(0xFFEEEEEE), fg = Color(0xFF666666))
        }
        if (hasMusic) {
          StatusPill(text = "🎵 MÚSICA", bg = HealingGreenDarkEnd, fg = Color.White)
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Warm amber quote box
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = AmberPhraseBg,
      ) {
        Row(modifier = Modifier.fillMaxWidth()) {
          Box(
            modifier =
              Modifier
                .width(4.dp)
                .height(64.dp)
                .background(AmberPhraseBorder)
          )
          Text(
            text = "\"${affirmation.text}\"",
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            fontStyle = FontStyle.Italic,
            color = Color(0xFF333333),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // VOZ section
      Text(
        text = "🎙️ VOZ",
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp,
        color = HealingGreenDarkStart,
      )
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenStudio)
              .testTag("btn_dia_grabar_${affirmation.dayIndex}"),
          shape = RoundedCornerShape(10.dp),
          color = RecordCoral,
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (hasVoice) "🎙️ Regrabar" else "🎙️ Grabar",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }

        if (hasVoice) {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleVoicePlay)
                .testTag("btn_dia_escuchar_voz_${affirmation.dayIndex}"),
            shape = RoundedCornerShape(10.dp),
            color = DeepNightCard,
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (isPlayingVoice) "⏹️ Detener" else "🔊 Escuchar",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }

          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onDeleteVoice)
                .testTag("btn_dia_borrar_voz_${affirmation.dayIndex}"),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "🗑️",
                color = Color(0xFFB91C1C),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }

      if (isPlayingVoice) {
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { playProgress },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
          color = RecordCoral,
          trackColor = Color(0xFFE5E7EB),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // MÚSICA section (3 healing green buttons matching V97)
      Text(
        text = "🎵 MÚSICA",
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp,
        color = HealingGreenDarkEnd,
      )
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onPickMusic)
              .testTag("btn_dia_subir_musica_${affirmation.dayIndex}"),
          shape = RoundedCornerShape(10.dp),
          color = Color.Transparent,
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                .padding(horizontal = 6.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (hasMusic) "🎵 Cambiar" else "🎵 Subir",
              color = HealingGreenText,
              fontSize = 13.sp,
              fontWeight = FontWeight.Black,
            )
          }
        }

        if (hasMusic) {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleMusicPlay)
                .testTag("btn_dia_escuchar_musica_${affirmation.dayIndex}"),
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .background(Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)))
                  .padding(horizontal = 6.dp, vertical = 11.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (isPlayingMusic) "⏹️ Detener" else "🔊 Escuchar",
                color = HealingSageText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
              )
            }
          }

          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onDeleteMusic)
                .testTag("btn_dia_borrar_musica_${affirmation.dayIndex}"),
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, HealingSageEnd),
          ) {
            Box(
              modifier =
                Modifier
                  .background(Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)))
                  .padding(horizontal = 10.dp, vertical = 11.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "🗑️",
                color = HealingMintText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
              )
            }
          }
        }
      }

      if (isPlayingMusic) {
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { playProgress },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
          color = HealingGreenDarkEnd,
          trackColor = Color(0xFFE5E7EB),
        )
      }
    }
  }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
  Surface(
    shape = CircleShape,
    color = bg,
  ) {
    Text(
      text = text,
      color = fg,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.Black,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}
