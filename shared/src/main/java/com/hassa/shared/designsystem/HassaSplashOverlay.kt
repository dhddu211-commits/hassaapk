package com.hassa.shared.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hassa.shared.R
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.HassaAppTarget
import kotlin.math.pow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HassaLaunchSplashOverlay(
  visible: Boolean,
  appTarget: HassaAppTarget,
  language: AppLanguage,
) {
  val isAr = language == AppLanguage.ARABIC

  val emblemProgress = remember { Animatable(0f) }
  val textProgress = remember { Animatable(0f) }

  LaunchedEffect(visible) {
    if (visible) {
      launch {
        emblemProgress.animateTo(
          targetValue = 1f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )
      }
      launch {
        delay(120L)
        textProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
      }
    }
  }

  val infinite = rememberInfiniteTransition(label = "hassa_splash_motion")
  val halo1 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart),
    label = "halo1",
  )
  val halo2 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      tween(1800, delayMillis = 700, easing = FastOutSlowInEasing),
      RepeatMode.Restart,
    ),
    label = "halo2",
  )
  val sweepPhase by infinite.animateFloat(
    initialValue = -0.45f,
    targetValue = 1.15f,
    animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
    label = "sweep_phase",
  )

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(160)),
    exit = fadeOut(tween(340, easing = FastOutSlowInEasing)) +
      scaleOut(targetScale = 1.03f, animationSpec = tween(340, easing = FastOutSlowInEasing)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              HassaPalette.Navy,
              Color(0xFF142242),
              Color(0xFF0B1326),
            ),
          ),
        ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = HassaSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        // Concentric pulse rings live inside the exact emblem Box so they always align around the logo center
        Box(
          modifier = Modifier.size(216.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val startRadius = 62.dp.toPx()
            val expandRange = 42.dp.toPx()

            val alpha1 = (1f - halo1).pow(1.4f) * 0.44f * emblemProgress.value
            val alpha2 = (1f - halo2).pow(1.4f) * 0.34f * emblemProgress.value

            drawCircle(
              color = HassaPalette.PrimaryYellow.copy(alpha = alpha1),
              radius = startRadius + expandRange * halo1,
              center = center,
              style = Stroke(width = 2.5.dp.toPx()),
            )
            drawCircle(
              color = HassaPalette.SecondaryTurquoise.copy(alpha = alpha2),
              radius = startRadius + expandRange * halo2,
              center = center,
              style = Stroke(width = 2.dp.toPx()),
            )
          }

          Surface(
            shape = CircleShape,
            color = Color(0xFF1A2B52),
            shadowElevation = 14.dp,
            modifier = Modifier
              .size(126.dp)
              .graphicsLayer {
                val scale = 0.80f + (0.20f * emblemProgress.value)
                scaleX = scale
                scaleY = scale
                alpha = emblemProgress.value.coerceIn(0f, 1f)
              }
              .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                  listOf(
                    HassaPalette.PrimaryYellow.copy(alpha = 0.85f),
                    HassaPalette.SecondaryTurquoise.copy(alpha = 0.65f),
                  ),
                ),
                shape = CircleShape,
              ),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
              Image(
                painter = painterResource(id = R.drawable.img_hassa_brand_logo),
                contentDescription = "هسّه",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(CircleShape),
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.graphicsLayer {
            alpha = textProgress.value.coerceIn(0f, 1f)
            translationY = (1f - textProgress.value) * 24f
          },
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

          Spacer(Modifier.height(26.dp))

          // Clean directional sweeping shimmer loader
          Canvas(
            modifier = Modifier
              .width(188.dp)
              .height(5.dp)
              .clip(RoundedCornerShape(999.dp)),
          ) {
            drawRoundRect(
              color = HassaPalette.White.copy(alpha = 0.14f),
              cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
            val indicatorWidth = size.width * 0.42f
            val leftX = size.width * sweepPhase
            drawRoundRect(
              brush = Brush.horizontalGradient(
                colors = listOf(
                  HassaPalette.SecondaryTurquoise.copy(alpha = 0.25f),
                  HassaPalette.SecondaryTurquoise,
                  HassaPalette.PrimaryYellow,
                  HassaPalette.PrimaryYellow.copy(alpha = 0.25f),
                ),
                startX = leftX,
                endX = leftX + indicatorWidth,
              ),
              topLeft = Offset(leftX, 0f),
              size = Size(indicatorWidth, size.height),
              cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
          }
        }
      }
    }
  }
}
