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
import androidx.compose.foundation.shape.CircleShape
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
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.licensing.EffectiveTier
import com.example.licensing.LicenseStatus
import com.example.licensing.RemoteConfig
import com.example.model.SessionType
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.LicenseCardEmeraldBorder
import com.example.ui.theme.LicenseCardEmeraldText
import com.example.ui.theme.LicenseCardTealBg
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.PortadaPillBlueBg
import com.example.ui.theme.PortadaPillBlueBorder
import com.example.ui.theme.PortadaPillBlueText
import com.example.ui.theme.PortadaPillWarmBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface

@Composable
fun PortadaScreen(
  licenseStatus: LicenseStatus,
  remoteConfig: RemoteConfig = RemoteConfig(),
  onSelectSession: (SessionType) -> Unit,
  onOpenInfo: () -> Unit,
  onOpenInicioFin: () -> Unit,
  onOpenTests: () -> Unit,
  onOpenQrTest: () -> Unit,
  onOpenLicense: () -> Unit,
) {
  val context = LocalContext.current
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
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(bottom = 2.dp),
      ) {
        Text(
          text = "🎧 Audífonos para binaural · 🌑 Luz baja · 🌬️ Respira lento",
          fontSize = 11.5.sp,
          lineHeight = 15.sp,
          color = CreamText.copy(alpha = 0.88f),
          textAlign = TextAlign.Center,
        )

        if (remoteConfig.homeNotice.isNotBlank()) {
          val noticeUrl = remoteConfig.safeNoticeUrlOrNull()
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            modifier =
              Modifier
                .fillMaxWidth()
                .then(
                  if (noticeUrl != null) {
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(noticeUrl)))
                      }
                  } else {
                    Modifier
                  }
                )
                .testTag("card_aviso_remoto"),
            shape = RoundedCornerShape(12.dp),
            color = DeepNightCard,
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.7f)),
          ) {
            Text(
              text = remoteConfig.homeNotice,
              color = MoonGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val (licenseBg, licenseBorder, licenseTitleColor) =
          when (licenseStatus.tier) {
            EffectiveTier.PAID_PRO, EffectiveTier.PAID_BASIC ->
              Triple(LicenseCardTealBg, LicenseCardEmeraldBorder, LicenseCardEmeraldText)
            EffectiveTier.TRIAL_PRO ->
              Triple(DeepNightCard, MoonGold.copy(alpha = 0.8f), MoonGold)
            EffectiveTier.EXPIRED ->
              Triple(DeepNightCard, RecordCoral.copy(alpha = 0.85f), RecordCoral)
          }

        val licenseHeadline =
          when (licenseStatus.tier) {
            EffectiveTier.PAID_PRO ->
              if (licenseStatus.isLifetime) "👑 Plan PRO · Permanente"
              else "👑 Plan PRO · Quedan ${licenseStatus.daysRemaining} día${if (licenseStatus.daysRemaining == 1) "" else "s"}"
            EffectiveTier.PAID_BASIC ->
              if (licenseStatus.isLifetime) "✅ Plan Básico · Permanente"
              else "✅ Plan Básico · Quedan ${licenseStatus.daysRemaining} día${if (licenseStatus.daysRemaining == 1) "" else "s"}"
            EffectiveTier.TRIAL_PRO ->
              if (licenseStatus.daysRemaining <= 1) "⏳ Prueba gratis · Último día"
              else "⏳ Prueba gratis · Quedan ${licenseStatus.daysRemaining} días"
            EffectiveTier.EXPIRED -> "🔒 Prueba vencida · Activar plan"
          }

        val licenseSummary =
          when (licenseStatus.tier) {
            EffectiveTier.PAID_PRO -> "Acceso completo a terapias, voz y música"
            EffectiveTier.PAID_BASIC -> "Terapias con luz, binaural y música"
            EffectiveTier.TRIAL_PRO -> "Todas las terapias y tu voz desbloqueadas"
            EffectiveTier.EXPIRED -> "Activa un plan para continuar tus sesiones"
          }

        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(18.dp))
              .clickable(onClick = onOpenLicense)
              .testTag("btn_portada_licencia"),
          shape = RoundedCornerShape(18.dp),
          color = licenseBg,
          border = BorderStroke(1.5.dp, licenseBorder),
          shadowElevation = 4.dp,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = licenseHeadline,
              fontSize = 15.5.sp,
              fontWeight = FontWeight.Black,
              color = licenseTitleColor,
              textAlign = TextAlign.Center,
            )
            Text(
              text = licenseSummary,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "✨ Adquirir planes y activar código",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = CreamText,
              textAlign = TextAlign.Center,
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PortadaBottomPill(
            text = "🌅 Inicio/Fin",
            backgroundColor = PortadaPillWarmBg,
            borderColor = MoonAmber.copy(alpha = 0.72f),
            textColor = MoonGold,
            testTag = "btn_portada_inicio_fin",
            onClick = onOpenInicioFin,
          )
          PortadaBottomPill(
            text = "🧪 Pruebas",
            backgroundColor = PortadaPillBlueBg,
            borderColor = PortadaPillBlueBorder,
            textColor = PortadaPillBlueText,
            testTag = "btn_portada_pruebas",
            onClick = onOpenTests,
          )
          PortadaBottomPill(
            text = "📲 Compartir QR",
            backgroundColor = PortadaPillWarmBg,
            borderColor = MoonAmber.copy(alpha = 0.72f),
            textColor = MoonGold,
            testTag = "btn_portada_qr_test",
            onClick = onOpenQrTest,
          )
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
                .height(28.dp)
                .testTag("img_logo_omar"),
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaBottomPill(
  text: String,
  backgroundColor: Color,
  borderColor: Color,
  textColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = CircleShape,
    color = backgroundColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Text(
      text = text,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      color = textColor,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
    )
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
