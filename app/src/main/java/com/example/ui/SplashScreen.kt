package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralInk
import com.example.ui.theme.ElectricCobalt
import com.example.ui.theme.MidnightNavy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
  val logoScale = remember { Animatable(0.82f) }
  val contentAlpha = remember { Animatable(0f) }
  val badgeOffset = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
      )
    }
    launch {
      contentAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      )
    }
    launch {
      badgeOffset.animateTo(1f, animationSpec = tween(durationMillis = 900))
    }
    delay(1650L)
    onFinished()
  }

  Box(
    modifier = Modifier.fillMaxSize().background(MidnightNavy).testTag("splash_screen")
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_splash_studio_1796918967571),
      contentDescription = "Folio PDF editorial studio splash backdrop",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MidnightNavy.copy(alpha = 0.45f),
                  MidnightNavy.copy(alpha = 0.25f),
                  MidnightNavy.copy(alpha = 0.90f),
                )
            )
          )
    )

    Column(
      modifier =
        Modifier.align(Alignment.BottomStart)
          .padding(horizontal = 32.dp, vertical = 64.dp)
          .alpha(contentAlpha.value)
          .scale(logoScale.value),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier =
          Modifier.size(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(ElectricCobalt, CoralInk)))
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.EditNote,
          contentDescription = "Folio PDF emblem",
          tint = Color.White,
          modifier = Modifier.size(36.dp),
        )
      }

      Text(
        text = "Folio PDF",
        style = MaterialTheme.typography.displayLarge,
        color = Color.White,
      )
    }
  }
}
