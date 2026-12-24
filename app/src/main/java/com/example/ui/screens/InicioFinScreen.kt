package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.LicenseCardEmeraldBorder
import com.example.ui.theme.LicenseCardTealBg
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface

@Composable
fun InicioFinScreen(
  onOpenInfo: () -> Unit,
  onOpenTests: () -> Unit,
  onBack: () -> Unit,
  onExitApp: () -> Unit,
) {
  BackHandler { onBack() }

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
          .widthIn(max = 420.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      TutaKillaCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onBack)
            .testTag("btn_inicio_fin_volver"),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "← VOLVER A LA PORTADA",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
      }

      // Opening card: Inicio
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = LicenseCardTealBg,
        border = BorderStroke(1.5.dp, LicenseCardEmeraldBorder.copy(alpha = 0.8f)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "🌅 INICIO — Antes de empezar",
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            color = MoonGold,
          )
          Text(
            text = "Prepara tu cuerpo y tu mente en 30 segundos para aprovechar mejor tu sesión:",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = CreamText,
          )
          PreparationStepRow(
            number = "1",
            text = "Conecta tus audífonos (indispensables para el tono binaural).",
          )
          PreparationStepRow(
            number = "2",
            text = "Baja la luz del cuarto y pon el teléfono boca arriba cerca de ti.",
          )
          PreparationStepRow(
            number = "3",
            text = "Haz 3 respiraciones lentas: inhala 4 seg, sostén 4 seg, exhala 6 seg.",
          )

          Spacer(modifier = Modifier.height(4.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onOpenInfo,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_inicio_ver_guia"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = HealingGreenDarkEnd),
            ) {
              Text(
                text = "💡 Ver guía",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            OutlinedButton(
              onClick = onOpenTests,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_inicio_probar"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "🧪 Pruebas",
                color = MoonGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Closing card: Fin
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "🌙 FIN — Al terminar tu sesión",
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            color = MoonGoldWarm,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "\"Duerme con la luna, despierta con el sol.\"",
            fontSize = 14.5.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.SemiBold,
            color = MoonAmber,
            textAlign = TextAlign.Center,
          )
          Text(
            text =
              "Quédate unos momentos con los ojos cerrados sintiendo la calma antes de levantarte. Cuando termines, puedes regresar a la portada o cerrar la aplicación.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MutedLavender,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(6.dp))

          Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_fin_portada"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SlateCardSurface),
          ) {
            Text(
              text = "🌙 Ir al inicio (Portada)",
              color = MoonGold,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onExitApp,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_fin_salir_app"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.65f)),
          ) {
            Text(
              text = "✕ Cerrar Tuta Killa",
              color = RecordCoral,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PreparationStepRow(number: String, text: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MoonGold.copy(alpha = 0.18f),
      border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.5f)),
    ) {
      Text(
        text = number,
        color = MoonGold,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
      )
    }
    Text(
      text = text,
      color = Color.White,
      fontSize = 13.sp,
      lineHeight = 19.sp,
      modifier = Modifier.weight(1f),
    )
  }
}
