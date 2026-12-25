package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.AmberPhraseBorder
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.WarningYellowBg
import com.example.ui.theme.WarningYellowBorder

@Composable
fun InfoScreen(onBackToPortada: () -> Unit) {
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TutaKillaCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onBackToPortada)
            .testTag("btn_info_volver"),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "← REGRESAR A LA PANTALLA PRINCIPAL",
            color = MoonGoldWarm,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "VOLVER A LA PORTADA • LUNA + TÍTULO",
            color = MoonGoldWarm.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center,
          )
        }
      }

      InfoCard(title = "✅ Cómo utilizarlo (Paso a paso)") {
        InfoParagraph(
          "1. En la portada elige tu sesión: Sueño Profundo, Antiestrés o Bienestar (opcional: graba tus frases en Grabar mi voz o añade tu música).\n2. Ponte audífonos (indispensables para el efecto binaural).\n3. Apaga la luz del cuarto y coloca el teléfono boca arriba cerca de ti, con la pantalla hacia ti.\n4. Cierra los ojos o déjalos entreabiertos y respira lento.\n5. No mires el celular; déjalo trabajar solo hasta terminar."
        )
        InfoMini(
          "Úsalo 1 vez al día, de preferencia en la noche. Desde los primeros días ya se siente la calma y con 7 días seguidos se nota mucho más."
        )
      }

      InfoCard(title = "🎙️ Cómo grabar tu propia voz (y música)") {
        InfoParagraph(
          "1. En la portada entra al tratamiento que desees (Sueño Profundo, Antiestrés o Bienestar) y toca el botón 🎙️ Grabar arriba a la derecha.\n2. Elige el día de la semana que quieres grabar (el día de hoy aparece resaltado).\n3. Verás la frase sugerida en pantalla: presiona grabar, léela despacio con voz calma y detén al terminar (o sube un audio que ya tengas).\n4. En esa misma pantalla también puedes cargar tu música suave favorita.\n5. Al iniciar tu sesión, elige 🔊 Ejecutar con voz (tu grabación sonará cada 45 segundos sobre el tono binaural), 🎵 Ejecutar con música o ✨ solo pantalla."
        )
        InfoMini(
          "Tu voz grabada está disponible en los 7 días de prueba y en el Plan PRO. En el Plan Básico puedes usar música suave o solo pantalla."
        )
      }

      InfoCard(title = "🧠 Tu cerebro funciona por ondas") {
        InfoParagraph(
          "Tu cerebro no está siempre igual. Cambia de ritmo según lo que haces: cuando estás alerta, cuando te relajas, cuando meditas y cuando duermes profundo."
        )
        InfoParagraph(
          "Esos ritmos se miden en Hz (veces por segundo). TUTA KILLA te guía suavemente de un ritmo a otro, como bajar las escaleras del día hacia el sueño."
        )
        InfoMini(
          "Esto se llama arrastre cerebral o entrainment: si le das al cerebro un ritmo constante y suave, tiende a seguirlo. Es el mismo principio por el que te da sueño con el sonido de la lluvia."
        )
      }

      InfoCard(title = "🌊 Los 4 estados de tu cerebro") {
        ColorDotRow(
          dotColor = Color(0xFFFFF8D6),
          title = "⚡ BETA 12 - 14 Hz - Alerta",
          description =
            "Atención, concentración, pensamiento. Es el estado en el que empiezas la sesión.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF40E0D0),
          title = "☁️ ALFA 8 - 12 Hz - Relajación despierta",
          description =
            "Calma mental, sin tensión. El puente entre estar despierto y dormirse. Aquí baja el estrés.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF3F51B5),
          title = "💜 THETA 4 - 8 Hz - Meditación profunda",
          description = "Ensoñación, intuición, creatividad. El cerebro ya suelta el día.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF050828),
          title = "🌙 DELTA 0.5 - 4 Hz - Sueño profundo",
          description = "Recuperación, sanación, descanso real. Aquí el cuerpo se repara.",
        )
        Spacer(modifier = Modifier.height(6.dp))
        InfoMini("Regla fácil: frecuencia alta = más alerta, frecuencia baja = más descanso.")
      }

      InfoCard(title = "⏱️ ¿Por qué estos tiempos?") {
        InfoParagraph(
          "🌙 Sueño 30 min: Tu cerebro empieza a seguir el ritmo a los 6-10 min. Con 30 min tienes tiempo de bajar Beta → Alfa → Theta → Delta y quedarte en Delta. Con 20 min te corta justo cuando por fin entras en sueño profundo."
        )
        InfoParagraph(
          "💙 Antiestrés 15 min: 10 min apenas te calma, 15 min te deja en la meseta de Alfa/Theta donde baja la tensión, sin dejarte dormido."
        )
        InfoParagraph(
          "🌿 Bienestar 10 min: Calma sin somnolencia, para concentrarte. Más tiempo te daría sueño y ya no es bienestar."
        )
      }

      InfoCard(title = "🎧 ¿Cómo lo hace el sonido?") {
        StepBox(
          title = "1. Sonido binaural",
          body =
            "Tu oído izquierdo escucha 200 Hz y el derecho 214 Hz. Tu cerebro escucha la diferencia: 14 Hz. Esa diferencia es la que te guía.",
        )
        StepBox(
          title = "2. La frecuencia baja poco a poco",
          body =
            "No es un salto. En Sueño Profundo baja de 14 Hz a 2 Hz en 30 minutos, para que tu cerebro la siga sin darse cuenta.",
        )
        StepBox(
          title = "3. Necesitas audífonos",
          body =
            "Sin audífonos no funciona el efecto binaural. Con audífonos, en 5 minutos ya se siente la calma.",
        )
      }

      InfoCard(title = "💡 ¿Por qué cambia el color y parpadea la luz?") {
        InfoParagraph("La luz no es decoración. Es la segunda señal para tu cerebro.")
        ColorDotRow(
          dotColor = Color(0xFFFFD164),
          title = "Colores cálidos = alerta",
          description = "Amarillo / naranja en BETA te mantienen despierto al inicio.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF40E0D0),
          title = "Colores fríos = calma",
          description = "Turquesa / verde en ALFA equilibran el sistema nervioso.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF1A237E),
          title = "Colores oscuros = sueño",
          description =
            "Índigo / azul oscuro en THETA y DELTA bajan el ritmo cardíaco y favorecen la melatonina.",
        )
        Spacer(modifier = Modifier.height(6.dp))
        InfoParagraph(
          "El parpadeo (flicker) va a la misma frecuencia que el sonido. Si estás en 10 Hz, la luz parpadea 10 veces por segundo. Oído + vista reciben el mismo mensaje, por eso el efecto es más fuerte que solo escuchar."
        )
        InfoMini("Principio: colores cálidos → mayor alerta. Colores fríos → mayor relajación.")
      }

      InfoCard(title = "🎙️ ¿Por qué MI VOZ funciona más?") {
        InfoParagraph(
          "Tu cerebro reconoce tu voz como tuya y confía más en ella. Por eso una frase dicha por ti te calma más que la misma frase dicha por otra persona."
        )
        InfoParagraph(
          "Son 7 frases, una por día. Cada día cambias de frase para que tu cerebro no se aburra y vuelva a escucharla. A los 7 días completas tu ritual."
        )
        InfoMini("Lunes Soltar • Martes Descanso • Miércoles Cuerpo • Jueves Mente • Viernes Gratitud • Sábado Profundo • Domingo Nuevo")
      }

      InfoCard(title = "🌿 ¿Qué hace por tu bienestar?") {
        InfoParagraph(
          "🌙 TUTA KILLA - Sueño Profundo 30 min: Te baja de BETA a DELTA para que te duermas más rápido y descanses de verdad."
        )
        InfoParagraph(
          "💙 SAMAY - Antiestrés 15 min: Te baja de BETA a THETA y te sube a ALFA turquesa. Suelta la tensión y te deja tranquilo, sin dejarte dormido. Ideal después del trabajo."
        )
        InfoParagraph(
          "🌿 ALLI KAWSAY - Bienestar 10 min: Te mantiene en ALFA suave, calma sin somnolencia, para concentrarte tranquilo."
        )
        InfoParagraph(
          "En resumen: menos vueltas en la cama, menos mente acelerada, más calma, mejor sueño y mejor descanso."
        )
      }


      InfoCard(title = "💬 Lo que dicen quienes ya lo usan") {
        TestimonialBox(
          quote =
            "\"Antes me demoraba casi una hora en dormirme dando vueltas. Con TUTA KILLA me quedo dormida antes de que termine la sesión. Ahora es mi ritual de cada noche.\"",
          author = "María C. - Quito",
          session = "🌙 TUTA KILLA - Sueño Profundo",
        )
        TestimonialBox(
          quote =
            "\"Llego del trabajo con la cabeza a mil. Pongo SAMAY 15 minutos con audífonos y siento como se me baja la tensión del cuello. Me deja tranquilo, sin darme sueño.\"",
          author = "Carlos V. - Guayaquil",
          session = "💙 SAMAY - Antiestrés",
        )
        TestimonialBox(
          quote =
            "\"Yo no creía en estas cosas, pero ALLI KAWSAY me ayuda a concentrarme sin sentirme acelerada. Lo uso en la mañana antes de estudiar y me rinde mucho más.\"",
          author = "Daniela P. - Cuenca",
          session = "🌿 ALLI KAWSAY - Bienestar",
        )
        InfoMini("⭐ 4.9 / 5 - Basado en las primeras personas que probaron TUTA KILLA.")
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WarningYellowBg,
        border = BorderStroke(1.dp, WarningYellowBorder),
      ) {
        Text(
          text =
            "⚠️ Importante: Es una herramienta de bienestar y relajación, no es tratamiento médico. Si tienes epilepsia fotosensible, migraña con aura, o usas marcapasos, no uses la luz parpadeante. Si te marea, detén la sesión.",
          color = Color(0xFF333333),
          fontSize = 13.sp,
          lineHeight = 19.sp,
          modifier = Modifier.padding(14.dp),
        )
      }

      Text(
        text = "TUTA KILLA • Noche de Luna • Luz + Audio sincronizados",
        fontSize = 12.5.sp,
        color = Color(0xFF888888),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      )
    }
  }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = Color.White,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      content()
    }
  }
}

@Composable
private fun InfoParagraph(text: String) {
  Text(
    text = text,
    fontSize = 14.5.sp,
    lineHeight = 22.sp,
    color = Color(0xFF333333),
  )
}

@Composable
private fun InfoMini(text: String) {
  Text(
    text = text,
    fontSize = 12.5.sp,
    lineHeight = 19.sp,
    color = Color(0xFF666666),
  )
}

@Composable
private fun ColorDotRow(dotColor: Color, title: String, description: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Surface(
      modifier = Modifier.size(36.dp),
      shape = CircleShape,
      color = dotColor,
      border = BorderStroke(1.dp, Color(0xFFDDDDDD)),
    ) {}
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      Text(
        text = description,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color(0xFF555555),
      )
    }
  }
}

@Composable
private fun StepBox(title: String, body: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFFF2F2F7),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = body,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = Color(0xFF444444),
      )
    }
  }
}

@Composable
private fun TestimonialBox(quote: String, author: String, session: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFFF8F8FF),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier =
          Modifier
            .width(4.dp)
            .height(120.dp)
            .background(AmberPhraseBorder)
      )
      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = "★★★★★",
          color = AmberPhraseBorder,
          fontSize = 14.sp,
          letterSpacing = 2.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = quote,
          fontSize = 14.sp,
          lineHeight = 20.sp,
          fontStyle = FontStyle.Italic,
          color = Color(0xFF333333),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = author,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color.Black,
        )
        Text(
          text = session,
          fontSize = 12.5.sp,
          color = Color(0xFF777777),
        )
      }
    }
  }
}
