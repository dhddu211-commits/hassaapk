package com.hassa.shared.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hassa.shared.R
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.HassaAppTarget

@Composable
fun HassaLaunchSplashOverlay(
  visible: Boolean,
  appTarget: HassaAppTarget,
  language: AppLanguage,
) {
  val isAr = language == AppLanguage.ARABIC
  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val logoScale by animateFloatAsState(
    targetValue = if (entered) 1f else 0.72f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessLow,
    ),
    label = "splash_logo_scale",
  )
  val textAlpha by animateFloatAsState(
    targetValue = if (entered) 1f else 0f,
    animationSpec = tween(550, delayMillis = 160, easing = FastOutSlowInEasing),
    label = "splash_text_alpha",
  )

  val infinite = rememberInfiniteTransition(label = "hassa_splash_pulse")
  val ring1 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Restart),
    label = "ring1",
  )
  val ring2 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      tween(1700, delayMillis = 600, easing = FastOutSlowInEasing),
      RepeatMode.Restart,
    ),
    label = "ring2",
  )
  val barProgress by infinite.animateFloat(
    initialValue = 0.12f,
    targetValue = 0.94f,
    animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Reverse),
    label = "bar_progress",
  )

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(180)),
    exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.06f, animationSpec = tween(420)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              HassaPalette.Navy,
              Color(0xFF152447),
              Color(0xFF0C152B),
            ),
          ),
        ),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.44f)
        val baseRadius = size.minDimension * 0.17f
        val maxExpand = size.minDimension * 0.28f

        drawCircle(
          color = HassaPalette.PrimaryYellow.copy(alpha = (1f - ring1) * 0.36f),
          radius = baseRadius + maxExpand * ring1,
          center = center,
          style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(
          color = HassaPalette.SecondaryTurquoise.copy(alpha = (1f - ring2) * 0.32f),
          radius = baseRadius + maxExpand * ring2,
          center = center,
          style = Stroke(width = 2.dp.toPx()),
        )
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = HassaSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Surface(
          shape = CircleShape,
          color = HassaPalette.PrimaryYellow.copy(alpha = 0.14f),
          shadowElevation = 12.dp,
          modifier = Modifier
            .size(132.dp)
            .scale(logoScale),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_hassa_hero),
              contentDescription = "هسّه",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            )
          }
        }

        Spacer(Modifier.height(24.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.alpha(textAlpha),
        ) {
          Text(
            text = if (isAr) appTarget.titleAr else appTarget.titleEn,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = HassaPalette.PrimaryYellow,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isAr) "هسّه.. طلبك ببابك!" else "HASSA.. Your order at your door!",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = HassaPalette.White,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isAr) "نينوى • القيارة • الجدعة • جنوب الموصل" else "Nineveh • Al-Qayyarah • Al-Jada'a • South Mosul",
            style = MaterialTheme.typography.bodySmall,
            color = HassaPalette.SecondaryTurquoise,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(28.dp))

          Box(
            modifier = Modifier
              .width(180.dp)
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(HassaPalette.White.copy(alpha = 0.14f)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(barProgress)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(
                  Brush.horizontalGradient(
                    listOf(HassaPalette.SecondaryTurquoise, HassaPalette.PrimaryYellow),
                  ),
                ),
            )
          }
        }
      }
    }
  }
}
