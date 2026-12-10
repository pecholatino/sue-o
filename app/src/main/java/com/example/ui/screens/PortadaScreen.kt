package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.licensing.EffectiveTier
import com.example.licensing.LicenseStatus
import com.example.model.SessionType
import com.example.ui.theme.CreamText
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@Composable
fun PortadaScreen(
  licenseStatus: LicenseStatus,
  onSelectSession: (SessionType) -> Unit,
  onOpenInfo: () -> Unit,
  onOpenQrTest: () -> Unit,
  onOpenLicense: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg)
  ) {
    // Subtle nocturnal star dots matching original .bg-pattern
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = MoonGold.copy(alpha = 0.08f),
        radius = 6.dp.toPx(),
        center = Offset(size.width * 0.12f, size.height * 0.18f),
      )
      drawCircle(
        color = MoonGold.copy(alpha = 0.08f),
        radius = 4.5.dp.toPx(),
        center = Offset(size.width * 0.85f, size.height * 0.22f),
      )
      drawCircle(
        color = MoonGold.copy(alpha = 0.06f),
        radius = 3.dp.toPx(),
        center = Offset(size.width * 0.50f, size.height * 0.08f),
      )
    }

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Glowing moon icon
        Box(
          modifier =
            Modifier
              .size(56.dp)
              .background(
                brush =
                  Brush.radialGradient(
                    colors = listOf(MoonGold.copy(alpha = 0.36f), Color.Transparent)
                  )
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = "🌙", fontSize = 36.sp)
        }

        Text(
          text = "KICHWA • NOCHE DE LUNA",
          fontSize = 10.5.sp,
          letterSpacing = 1.2.sp,
          color = MoonAmber,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "TUTA KILLA",
          fontSize = 26.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 3.sp,
          color = MoonGold,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = "Noche de Luna",
          fontSize = 14.5.sp,
          color = MoonAmber,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "✨ Duerme con la luna, despierta con el sol ✨",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = MoonGold,
          letterSpacing = 0.4.sp,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
          text =
            "Luz + sonido + tu voz, en sincronía para calmar tu mente y llevarte al sueño profundo.",
          fontSize = 12.5.sp,
          lineHeight = 17.sp,
          color = CreamText,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PortadaCategoryCard(
            emoji = SessionType.SUENIO.emoji,
            title = SessionType.SUENIO.title,
            subtitle = "${SessionType.SUENIO.subtitle} — ${SessionType.SUENIO.durationMinutes} min",
            accentColor = SessionType.SUENIO.portAccentColor,
            testTag = "card_suenio",
            onClick = { onSelectSession(SessionType.SUENIO) },
          )

          PortadaCategoryCard(
            emoji = SessionType.ESTRES.emoji,
            title = SessionType.ESTRES.title,
            subtitle = "${SessionType.ESTRES.subtitle} — ${SessionType.ESTRES.durationMinutes} min",
            accentColor = SessionType.ESTRES.portAccentColor,
            testTag = "card_estres",
            onClick = { onSelectSession(SessionType.ESTRES) },
          )

          PortadaCategoryCard(
            emoji = SessionType.BIENESTAR.emoji,
            title = SessionType.BIENESTAR.title,
            subtitle =
              "${SessionType.BIENESTAR.subtitle} — ${SessionType.BIENESTAR.durationMinutes} min",
            accentColor = SessionType.BIENESTAR.portAccentColor,
            testTag = "card_bienestar",
            onClick = { onSelectSession(SessionType.BIENESTAR) },
          )

          PortadaInfoCard(
            onClick = onOpenInfo,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 2.dp),
      ) {
        Text(
          text = "🎧 Ponte audífonos · 🌑 Apaga la luz · 🌬️ Respira lento",
          fontSize = 11.sp,
          lineHeight = 15.sp,
          color = CreamText.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        val licenseAccent =
          when (licenseStatus.tier) {
            EffectiveTier.EXPIRED -> RecordCoral
            EffectiveTier.PAID_PRO, EffectiveTier.PAID_BASIC -> SuccessEmerald
            EffectiveTier.TRIAL_PRO -> MoonGold
          }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(androidx.compose.foundation.shape.CircleShape)
                .clickable(onClick = onOpenLicense)
                .testTag("btn_portada_licencia"),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = licenseAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, licenseAccent.copy(alpha = 0.5f)),
          ) {
            Text(
              text = licenseStatus.shortBadgeText,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = if (licenseStatus.tier == EffectiveTier.EXPIRED) Color(0xFFFFD5DC) else licenseAccent,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }

          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(androidx.compose.foundation.shape.CircleShape)
                .clickable(onClick = onOpenQrTest)
                .testTag("btn_portada_qr_test"),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
          ) {
            Text(
              text = "📲 Compartir QR",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = MoonGold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Strategic subtle brand signature badge in high-contrast soft cream so dark logo text is crisp
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFFF6F4EE).copy(alpha = 0.94f),
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
          shadowElevation = 2.dp,
        ) {
          Image(
            painter = painterResource(id = R.drawable.omar_logo_electronica),
            contentDescription = "Logo OMAR Ingeniería Electrónica",
            contentScale = ContentScale.Fit,
            modifier =
              Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .height(30.dp)
                .testTag("img_logo_omar"),
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaCategoryCard(
  emoji: String,
  title: String,
  subtitle: String,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = SlateCardSurface,
    shadowElevation = 4.dp,
    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(4.dp)
            .height(54.dp)
            .background(accentColor)
      )
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = emoji, fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = title,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = subtitle,
            fontSize = 11.5.sp,
            color = Color(0xFFE0D8C8),
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaInfoCard(onClick: () -> Unit) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_por_que_funciona"),
    shape = RoundedCornerShape(14.dp),
    color = SlateCardSurface,
    shadowElevation = 4.dp,
    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(4.dp)
            .height(54.dp)
            .background(MoonGold)
      )
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "💡", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "GUÍA DE USO • ¿POR QUÉ FUNCIONA?",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MoonGold,
          )
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = "Cómo utilizarlo paso a paso • Toca aquí",
            fontSize = 11.5.sp,
            color = CreamText,
          )
        }
      }
    }
  }
}
