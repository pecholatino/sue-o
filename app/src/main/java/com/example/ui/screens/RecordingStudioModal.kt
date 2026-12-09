package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.DailyAffirmation
import com.example.ui.RecordingStudioState
import com.example.ui.StudioPhase
import com.example.ui.theme.AmberPhraseBg
import com.example.ui.theme.AmberPhraseBorder
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingStudioModal(
  state: RecordingStudioState,
  affirmation: DailyAffirmation,
  onStartRecording: () -> Unit,
  onStopAndSave: () -> Unit,
  onCancelRecording: () -> Unit,
  onTogglePreview: () -> Unit,
  onImportVoiceUri: (Uri) -> Unit,
  onPermissionResult: (granted: Boolean, permanentlyDenied: Boolean) -> Unit,
  onPermissionGrantedOnResume: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!state.isVisible) return

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var hasRequestedOnce by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
      if (isGranted) {
        onStartRecording()
      } else {
        val activity = context.findActivity()
        val canAskAgain =
          activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.RECORD_AUDIO,
            )
        onPermissionResult(false, hasRequestedOnce && !canAskAgain)
      }
    }

  val audioFilePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        onImportVoiceUri(uri)
      }
    }

  // Automatically recover if user went to Settings and granted microphone permission
  DisposableEffect(lifecycleOwner, state.phase) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && state.phase == StudioPhase.PERMISSION_NEEDED) {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
          onPermissionGrantedOnResume()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  fun requestMicOrStart() {
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (granted) {
      onStartRecording()
    } else {
      hasRequestedOnce = true
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepNightCard,
    contentColor = Color.White,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top status bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StudioStatusChip(phase = state.phase)

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_cerrar_estudio"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cerrar grabadora",
            tint = MutedLavender,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Día ${affirmation.dayIndex + 1} - ${affirmation.dayName} • ${affirmation.theme}",
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = MoonGold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Teleprompter phrase card — large high contrast text for easy reading
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AmberPhraseBg,
        border = BorderStroke(2.dp, AmberPhraseBorder),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "Lee esta frase lento y con voz suave:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF7A5620),
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "“${affirmation.text}”",
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = FontStyle.Italic,
            color = Color(0xFF111111),
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      if (state.phase == StudioPhase.PERMISSION_NEEDED) {
        PermissionFriendlyCard(
          permanentlyDenied = state.isPermissionPermanentlyDenied,
          onRequestAgain = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
          onOpenAppSettings = {
            val intent =
              Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
              )
            context.startActivity(intent)
          },
          onPickExistingAudio = { audioFilePickerLauncher.launch(arrayOf("audio/*")) },
        )
      } else {
        // Live Compose Canvas Waveform + Timer
        LiveAudioWaveform(
          amplitudes = state.amplitudes,
          isRecording = state.phase == StudioPhase.RECORDING,
          isSaved = state.phase == StudioPhase.SAVED,
        )

        Spacer(modifier = Modifier.height(8.dp))

        val totalSecs = (state.elapsedMs / 1000L).toInt()
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        val timerText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

        if (state.phase == StudioPhase.RECORDING || state.elapsedMs > 0L) {
          Text(
            text = timerText,
            style =
              TextStyle(
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                fontFeatureSettings = "tnum",
                color = if (state.phase == StudioPhase.RECORDING) Color.White else MoonGoldWarm,
              ),
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        state.errorMessage?.let { err ->
          Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            shape = RoundedCornerShape(12.dp),
            color = RecordCoral.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.5f)),
          ) {
            Text(
              text = err,
              color = Color(0xFFFFD5DC),
              fontSize = 13.sp,
              lineHeight = 18.sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        if (state.phase == StudioPhase.SAVED && state.statusMessage != null) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            color = SuccessEmerald.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.6f)),
          ) {
            Text(
              text = state.statusMessage,
              color = Color(0xFFA7F3D0),
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        when (state.phase) {
          StudioPhase.READY -> {
            Button(
              onClick = { requestMicOrStart() },
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(60.dp)
                  .testTag("btn_estudio_grabar"),
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = RecordCoral,
                  contentColor = Color.White,
                ),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "TOCAR PARA GRABAR",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
              onClick = { audioFilePickerLauncher.launch(arrayOf("audio/*")) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_estudio_subir_audio"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MutedLavender,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "O subir un audio que ya tengas",
                color = MutedLavender,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          StudioPhase.RECORDING -> {
            Button(
              onClick = onStopAndSave,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(60.dp)
                  .testTag("btn_estudio_detener"),
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color.White,
                  contentColor = Color.Black,
                ),
            ) {
              Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                tint = RecordCoral,
                modifier = Modifier.size(26.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "DETENER Y GUARDAR",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
              onClick = onCancelRecording,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_estudio_cancelar"),
            ) {
              Text(
                text = "Cancelar grabación",
                color = MutedLavender,
                fontSize = 13.sp,
              )
            }
          }

          StudioPhase.SAVED -> {
            // Audio Preview Card
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = NightIndigoBg,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = onTogglePreview,
                    modifier =
                      Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_estudio_escuchar"),
                    shape = RoundedCornerShape(12.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = if (state.isPlayingPreview) RecordCoral else SuccessEmerald,
                        contentColor = Color.White,
                      ),
                  ) {
                    Icon(
                      imageVector =
                        if (state.isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                      contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (state.isPlayingPreview) "Detener" else "Escuchar mi voz",
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }

                  OutlinedButton(
                    onClick = { requestMicOrStart() },
                    modifier = Modifier.height(48.dp).testTag("btn_estudio_regrabar"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.5f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = "Volver a grabar",
                      tint = MoonGoldWarm,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Regrabar",
                      color = MoonGoldWarm,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }

                if (state.isPlayingPreview) {
                  Spacer(modifier = Modifier.height(10.dp))
                  LinearProgressIndicator(
                    progress = { state.previewProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = MoonGold,
                    trackColor = Color.White.copy(alpha = 0.15f),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
              onClick = onDismiss,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(54.dp)
                  .testTag("btn_estudio_listo"),
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MoonGoldWarm,
                  contentColor = DeepNightCard,
                ),
            ) {
              Text(
                text = "👍 LISTO, CERRAR",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
              )
            }
          }

          StudioPhase.PERMISSION_NEEDED -> Unit
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
    }
  }
}

@Composable
private fun StudioStatusChip(phase: StudioPhase) {
  val infinite = rememberInfiniteTransition(label = "rec_pulse")
  val pulseAlpha by
    infinite.animateFloat(
      initialValue = 1f,
      targetValue = 0.3f,
      animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
      label = "dot_alpha",
    )

  val bgColor by
    animateColorAsState(
      targetValue =
        when (phase) {
          StudioPhase.RECORDING -> RecordCoral.copy(alpha = 0.2f)
          StudioPhase.SAVED -> SuccessEmerald.copy(alpha = 0.2f)
          else -> Color.White.copy(alpha = 0.1f)
        },
      label = "chip_bg",
    )

  val dotColor =
    when (phase) {
      StudioPhase.RECORDING -> RecordCoral
      StudioPhase.SAVED -> SuccessEmerald
      StudioPhase.PERMISSION_NEEDED -> AmberPhraseBorder
      StudioPhase.READY -> MutedLavender
    }

  val text =
    when (phase) {
      StudioPhase.READY -> "Listo para grabar"
      StudioPhase.PERMISSION_NEEDED -> "Permiso necesario"
      StudioPhase.RECORDING -> "GRABANDO AHORA"
      StudioPhase.SAVED -> "GUARDADO"
    }

  Surface(
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(9.dp)
            .alpha(if (phase == StudioPhase.RECORDING) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(dotColor)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun LiveAudioWaveform(
  amplitudes: List<Float>,
  isRecording: Boolean,
  isSaved: Boolean,
) {
  val barColor =
    when {
      isRecording -> RecordCoral
      isSaved -> SuccessEmerald
      else -> MoonGold.copy(alpha = 0.45f)
    }

  Surface(
    modifier = Modifier.fillMaxWidth().height(64.dp),
    shape = RoundedCornerShape(14.dp),
    color = NightIndigoBg,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
      val count = amplitudes.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.55f).coerceAtLeast(3.dp.toPx())
      val centerY = size.height / 2f

      amplitudes.forEachIndexed { index, rawAmp ->
        val amp = if (isRecording) rawAmp else if (isSaved) 0.25f else 0.12f
        val barHeight = (size.height * amp).coerceAtLeast(6.dp.toPx())
        val x = index * slotWidth + (slotWidth - barWidth) / 2f
        val y = centerY - barHeight / 2f
        drawRoundRect(
          color = barColor,
          topLeft = Offset(x, y),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
      }
    }
  }
}

@Composable
private fun PermissionFriendlyCard(
  permanentlyDenied: Boolean,
  onRequestAgain: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onPickExistingAudio: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = NightIndigoBg,
    border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text =
          if (permanentlyDenied) "El micrófono está bloqueado en tu teléfono"
          else "Necesitamos permiso para escucharte",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MoonGold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text =
          if (permanentlyDenied) {
            "Toca el botón de abajo, entra a \"Permisos\" → \"Micrófono\" y elige \"Permitir\". Al regresar ya podrás grabar."
          } else {
            "Tu voz se guarda solo en tu teléfono y nadie más la escucha. Toca abajo para activar el micrófono."
          },
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = Color(0xFFE8EAF6),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(14.dp))

      if (permanentlyDenied) {
        Button(
          onClick = onOpenAppSettings,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_permiso_ajustes"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MoonGoldWarm,
              contentColor = DeepNightCard,
            ),
        ) {
          Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "ABRIR AJUSTES PARA ACTIVAR",
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
          )
        }
      } else {
        Button(
          onClick = onRequestAgain,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_permiso_permitir"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = RecordCoral,
              contentColor = Color.White,
            ),
        ) {
          Icon(imageVector = Icons.Rounded.Mic, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "PERMITIR MICRÓFONO",
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onPickExistingAudio,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_permiso_subir_audio"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.FolderOpen,
          contentDescription = null,
          tint = Color.White,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Subir audio ya grabado (sin permiso)",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
