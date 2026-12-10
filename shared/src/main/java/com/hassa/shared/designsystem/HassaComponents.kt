package com.hassa.shared.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hassa.shared.R

@Composable
fun HassaPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  loading: Boolean = false,
  icon: ImageVector? = null,
  testTag: String? = null,
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalHassaColors.current
  Button(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      onClick()
    },
    enabled = enabled && !loading,
    modifier = modifier
      .heightIn(min = 48.dp)
      .minimumInteractiveComponentSize()
      .let { if (testTag != null) it.testTag(testTag) else it },
    shape = RoundedCornerShape(10.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = colors.primary,
      contentColor = colors.onPrimary,
      disabledContainerColor = colors.surfaceVariant,
      disabledContentColor = colors.disabled,
    ),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
  ) {
    if (loading) {
      CircularProgressIndicator(
        modifier = Modifier.size(20.dp),
        strokeWidth = 2.dp,
        color = colors.onPrimary,
      )
    } else {
      if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
      }
      Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun HassaSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  testTag: String? = null,
) {
  val colors = LocalHassaColors.current
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier
      .heightIn(min = 48.dp)
      .minimumInteractiveComponentSize()
      .let { if (testTag != null) it.testTag(testTag) else it },
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.5.dp, if (enabled) colors.secondaryTextAccessible else colors.outline),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.secondaryTextAccessible),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
fun HassaDestructiveButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  testTag: String? = null,
) {
  val colors = LocalHassaColors.current
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier
      .heightIn(min = 48.dp)
      .minimumInteractiveComponentSize()
      .let { if (testTag != null) it.testTag(testTag) else it },
    shape = RoundedCornerShape(10.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = colors.error,
      contentColor = Color.White,
    ),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
fun HassaTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  leadingIcon: ImageVector? = null,
  keyboardType: KeyboardType = KeyboardType.Text,
  isPassword: Boolean = false,
  errorText: String? = null,
  singleLine: Boolean = true,
  maxLines: Int = if (singleLine) 1 else 4,
  enabled: Boolean = true,
  testTag: String? = null,
) {
  val colors = LocalHassaColors.current
  var passwordVisible by remember { mutableStateOf(false) }

  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = colors.textPrimary,
      modifier = Modifier.padding(bottom = 4.dp),
    )
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      enabled = enabled,
      singleLine = singleLine,
      maxLines = maxLines,
      isError = !errorText.isNullOrBlank(),
      placeholder = if (placeholder.isNotBlank()) {
        { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary) }
      } else null,
      leadingIcon = leadingIcon?.let {
        { Icon(it, contentDescription = null, tint = colors.textSecondary) }
      },
      trailingIcon = if (isPassword) {
        {
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (passwordVisible) "إخفاء" else "إظهار",
            )
          }
        }
      } else null,
      visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
      keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
      shape = RoundedCornerShape(10.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.secondaryTextAccessible,
        unfocusedBorderColor = colors.outline,
        errorBorderColor = colors.error,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it },
    )
    if (!errorText.isNullOrBlank()) {
      Text(
        text = errorText,
        style = MaterialTheme.typography.bodySmall,
        color = colors.error,
        modifier = Modifier.padding(top = 4.dp),
      )
    }
  }
}

@Composable
fun HassaSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val colors = LocalHassaColors.current
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = { Text(placeholder, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium) },
    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary) },
    trailingIcon = if (query.isNotEmpty()) {
      {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Default.Close, contentDescription = "مسح البحث")
        }
      }
    } else null,
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = colors.secondaryTextAccessible,
      unfocusedBorderColor = colors.outline,
      focusedContainerColor = colors.surface,
      unfocusedContainerColor = colors.surface,
    ),
    modifier = modifier
      .fillMaxWidth()
      .let { if (testTag != null) it.testTag(testTag) else it },
  )
}

enum class BadgeTone { NEUTRAL, SUCCESS, WARNING, ERROR, INFO, PRIMARY }

@Composable
fun HassaStatusBadge(
  text: String,
  tone: BadgeTone = BadgeTone.NEUTRAL,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHassaColors.current
  val (bg, fg) = when (tone) {
    BadgeTone.PRIMARY -> colors.primary to colors.onPrimary
    BadgeTone.SUCCESS -> colors.success.copy(alpha = 0.14f) to colors.success
    BadgeTone.WARNING -> colors.warning.copy(alpha = 0.14f) to colors.warning
    BadgeTone.ERROR -> colors.error.copy(alpha = 0.14f) to colors.error
    BadgeTone.INFO -> colors.info.copy(alpha = 0.14f) to colors.info
    BadgeTone.NEUTRAL -> colors.surfaceVariant to colors.textSecondary
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
fun HassaCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = LocalHassaColors.current.surface,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = LocalHassaColors.current
  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier,
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(modifier = Modifier.padding(HassaSpacing.lg), content = content)
    }
  } else {
    Card(
      modifier = modifier,
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(modifier = Modifier.padding(HassaSpacing.lg), content = content)
    }
  }
}

@Composable
fun HassaStatCard(
  title: String,
  value: String,
  icon: ImageVector,
  tone: BadgeTone = BadgeTone.INFO,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  val colors = LocalHassaColors.current
  val accent = when (tone) {
    BadgeTone.PRIMARY -> colors.primary
    BadgeTone.SUCCESS -> colors.success
    BadgeTone.WARNING -> colors.warning
    BadgeTone.ERROR -> colors.error
    BadgeTone.INFO -> colors.info
    BadgeTone.NEUTRAL -> colors.secondaryTextAccessible
  }
  HassaCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.padding(6.dp).size(18.dp),
        )
      }
    }
    Spacer(Modifier.height(HassaSpacing.sm))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
      color = colors.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSecondary,
      )
    }
  }
}

@Composable
fun HassaSkeletonList(
  count: Int = 4,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHassaColors.current
  val transition = rememberInfiniteTransition(label = "skeleton")
  val alpha by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.75f,
    animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
    label = "skeleton_alpha",
  )
  Column(
    modifier = modifier.fillMaxWidth().padding(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    repeat(count) {
      Surface(
        color = colors.surfaceVariant.copy(alpha = alpha),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(92.dp),
      ) {}
    }
  }
}

@Composable
fun HassaEmptyState(
  title: String,
  message: String,
  ctaText: String? = null,
  onCtaClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHassaColors.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(HassaSpacing.xl),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_empty_state),
      contentDescription = title,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(160.dp)
        .clip(RoundedCornerShape(20.dp)),
    )
    Spacer(Modifier.height(HassaSpacing.lg))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = colors.textPrimary,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(HassaSpacing.sm))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textSecondary,
      textAlign = TextAlign.Center,
    )
    if (!ctaText.isNullOrBlank() && onCtaClick != null) {
      Spacer(Modifier.height(HassaSpacing.lg))
      HassaPrimaryButton(text = ctaText, onClick = onCtaClick)
    }
  }
}

@Composable
fun HassaErrorState(
  title: String,
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHassaColors.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(HassaSpacing.xl),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      color = colors.error.copy(alpha = 0.14f),
      shape = RoundedCornerShape(16.dp),
    ) {
      Icon(
        Icons.Default.ErrorOutline,
        contentDescription = null,
        tint = colors.error,
        modifier = Modifier.padding(16.dp).size(40.dp),
      )
    }
    Spacer(Modifier.height(HassaSpacing.lg))
    Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(HassaSpacing.sm))
    Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(HassaSpacing.lg))
    HassaSecondaryButton(text = "إعادة المحاولة", onClick = onRetry, icon = Icons.Default.Refresh)
  }
}

@Composable
fun HassaOfflineBanner(
  visible: Boolean,
  text: String,
  onRetry: (() -> Unit)? = null,
) {
  val colors = LocalHassaColors.current
  AnimatedVisibility(visible = visible) {
    Surface(
      color = colors.warning.copy(alpha = 0.18f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = HassaSpacing.lg, vertical = HassaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.CloudOff, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
        }
        if (onRetry != null) {
          TextButton(onClick = onRetry) {
            Text("تحديث", color = colors.warning, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

data class HassaNavItem(
  val id: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HassaAdaptiveScaffold(
  title: String,
  navItems: List<HassaNavItem>,
  selectedNavId: String,
  onSelectNav: (String) -> Unit,
  isOnline: Boolean = true,
  onBackClick: (() -> Unit)? = null,
  topBarActions: @Composable () -> Unit = {},
  floatingActionButton: @Composable () -> Unit = {},
  snackbarHost: @Composable () -> Unit = {},
  content: @Composable (PaddingValues) -> Unit,
) {
  val colors = LocalHassaColors.current
  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.background)) {
    val useRail = maxWidth >= 680.dp
    Scaffold(
      containerColor = colors.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = snackbarHost,
      floatingActionButton = floatingActionButton,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          navigationIcon = {
            if (onBackClick != null) {
              IconButton(
                onClick = onBackClick,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
              }
            }
          },
          actions = { topBarActions() },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
          ),
        )
      },
      bottomBar = {
        if (!useRail && navItems.isNotEmpty()) {
          NavigationBar(
            containerColor = colors.surface,
            modifier = Modifier.navigationBarsPadding(),
          ) {
            navItems.forEach { item ->
              val selected = item.id == selectedNavId
              NavigationBarItem(
                selected = selected,
                onClick = { onSelectNav(item.id) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = {
                  Text(
                    text = item.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = colors.onPrimary,
                  selectedTextColor = colors.textPrimary,
                  indicatorColor = colors.primary,
                  unselectedIconColor = colors.textSecondary,
                  unselectedTextColor = colors.textSecondary,
                ),
                modifier = Modifier.testTag("nav_${item.id}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail && navItems.isNotEmpty()) {
          NavigationRail(
            containerColor = colors.surface,
          ) {
            navItems.forEach { item ->
              val selected = item.id == selectedNavId
              NavigationRailItem(
                selected = selected,
                onClick = { onSelectNav(item.id) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label, maxLines = 1) },
                modifier = Modifier.testTag("nav_${item.id}"),
              )
            }
          }
        }
        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
          HassaOfflineBanner(
            visible = !isOnline,
            text = "لا يوجد اتصال بالإنترنت — يتم عرض البيانات المخزنة مؤقتاً",
          )
          Box(
            modifier = Modifier
              .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
              content(PaddingValues(0.dp))
            }
          }
        }
      }
    }
  }
}
