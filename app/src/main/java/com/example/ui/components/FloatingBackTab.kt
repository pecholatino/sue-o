package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGoldWarm

@Composable
fun FloatingBackTab(
  visible: Boolean,
  isSubtle: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tabShape =
    RoundedCornerShape(
      topStart = 0.dp,
      bottomStart = 0.dp,
      topEnd = 22.dp,
      bottomEnd = 22.dp,
    )
  val bgAlpha = if (isSubtle) 0.72f else 0.90f
  val borderAlpha = if (isSubtle) 0.48f else 0.75f

  AnimatedVisibility(
    visible = visible,
    enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
    exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
    modifier =
      modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(top = 8.dp),
  ) {
    Surface(
      shape = tabShape,
      color = DeepNightCard.copy(alpha = bgAlpha),
      border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = borderAlpha)),
      shadowElevation = if (isSubtle) 3.dp else 8.dp,
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .clip(tabShape)
          .clickable(onClick = onClick)
          .semantics { contentDescription = "Regresar atrás" }
          .testTag("floating_back_tab"),
    ) {
      Row(
        modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = null,
          tint = MoonGoldWarm,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Atrás",
          color = MoonGoldWarm,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}
