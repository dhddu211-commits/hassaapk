package com.hassa.shared.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.utilities.HassaAsyncOrDataImage
import kotlinx.coroutines.delay

@Composable
fun HassaMasterCardTransferCard(
  isAr: Boolean = true,
  amountIqd: Long = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
  title: String = if (isAr) {
    "الدفع والتحويل اليدوي — مصرف الرافدين (ماستركارد)"
  } else {
    "Manual Bank Transfer — Rafidain MasterCard"
  },
  subtitle: String = if (isAr) {
    "الدفع يدوي بالكامل على رقم البطاقة أدناه (بدون بوابة دفع مباشر)، ثم رفع صورة دليل الوصل لكي تراجعها الإدارة وتفعل المتجر."
  } else {
    "Manual transfer directly to the card below (no direct payment gateway), then upload receipt proof for Admin manual activation."
  },
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(2000L)
      copied = false
    }
  }

  Surface(
    color = Color(0xFF0F6B3E),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, HassaPalette.PrimaryYellow),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Default.CreditCard,
            contentDescription = title,
            tint = HassaPalette.PrimaryYellow,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              color = Color.White,
            )
            Text(
              text = if (isAr) HassaSubscriptionConfig.BANK_NAME_AR else HassaSubscriptionConfig.BANK_NAME_EN,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        }
        Surface(
          color = HassaPalette.PrimaryYellow,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = HassaPricingEngine.formatIqd(amountIqd, isAr),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = HassaPalette.Navy,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.92f),
      )

      Surface(
        color = Color(0xFF0A4D2C),
        shape = RoundedCornerShape(12.dp),
        onClick = {
          clipboard.setText(AnnotatedString(HassaSubscriptionConfig.MASTERCARD_NUMBER))
          copied = true
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("copy_mastercard_number_button"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = if (isAr) "رقم بطاقة الماستركارد (اضغط للنسخ)" else "MasterCard Number (Tap to copy)",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
            Text(
              text = HassaSubscriptionConfig.MASTERCARD_NUMBER,
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
              ),
              color = HassaPalette.PrimaryYellow,
            )
          }
          Surface(
            color = if (copied) Color(0xFF16A34A) else HassaPalette.PrimaryYellow,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = if (isAr) "نسخ رقم البطاقة" else "Copy card number",
                tint = if (copied) Color.White else HassaPalette.Navy,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = if (copied) (if (isAr) "تم النسخ" else "Copied") else (if (isAr) "نسخ" else "Copy"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (copied) Color.White else HassaPalette.Navy,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isAr) "اسم صاحب البطاقة: ${HassaSubscriptionConfig.MASTERCARD_HOLDER}" else "Holder: ${HassaSubscriptionConfig.MASTERCARD_HOLDER}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
        Text(
          text = if (isAr) "تأكيد يدوي من الإدارة" else "Manual Admin Verification",
          style = MaterialTheme.typography.labelSmall,
          color = HassaPalette.PrimaryYellow,
        )
      }
    }
  }
}

data class HassaZoomedImageSpec(
  val imageSource: String,
  val title: String,
  val subtitle: String = "",
  val copyableCodes: List<Pair<String, String>> = emptyList(),
)

@Composable
fun HassaZoomableImageDialog(
  spec: HassaZoomedImageSpec,
  isAr: Boolean = true,
  onDismiss: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var scale by remember(spec.imageSource) { mutableFloatStateOf(1f) }
  var offset by remember(spec.imageSource) { mutableStateOf(Offset.Zero) }
  var copiedCode by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(copiedCode) {
    if (copiedCode != null) {
      delay(1800L)
      copiedCode = null
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color(0xFF0A101E),
      modifier = Modifier.fillMaxSize(),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(HassaPalette.Navy)
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = spec.title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (spec.subtitle.isNotBlank()) {
              Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HassaPalette.PrimaryYellow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale == 1f) offset = Offset.Zero },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Remove, contentDescription = if (isAr) "تصغير" else "Zoom out", tint = Color.White)
            }
            IconButton(
              onClick = { scale = 1f; offset = Offset.Zero },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = if (isAr) "إعادة ضبط" else "Reset zoom", tint = HassaPalette.PrimaryYellow)
            }
            IconButton(
              onClick = { scale = (scale + 0.5f).coerceAtMost(5f) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Default.Add, contentDescription = if (isAr) "تكبير" else "Zoom in", tint = Color.White)
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("close_zoom_image_button"),
            ) {
              Icon(Icons.Default.Close, contentDescription = if (isAr) "إغلاق" else "Close", tint = Color.White)
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .pointerInput(spec.imageSource) {
              detectTransformGestures { _, pan, zoom, _ ->
                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                scale = nextScale
                if (nextScale > 1f) {
                  val maxOffsetX = (size.width * (nextScale - 1f)) / 2f
                  val maxOffsetY = (size.height * (nextScale - 1f)) / 2f
                  offset = Offset(
                    x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                    y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY),
                  )
                } else {
                  offset = Offset.Zero
                }
              }
            },
          contentAlignment = Alignment.Center,
        ) {
          HassaAsyncOrDataImage(
            imageSource = spec.imageSource,
            contentDescription = spec.title,
            fallbackIcon = Icons.Default.PhotoLibrary,
            contentScale = ContentScale.Fit,
            placeholderBg = Color(0xFF141C2F),
            placeholderTint = HassaPalette.PrimaryYellow,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
              },
          )
        }

        if (spec.copyableCodes.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(HassaPalette.Navy)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = if (isAr) "الرموز والمراجع المرتبطة (اضغط للنسخ)" else "Related Codes (Tap to Copy)",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.75f),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(spec.copyableCodes.filter { it.second.isNotBlank() }) { (label, code) ->
                val isCopied = copiedCode == code
                Surface(
                  onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copiedCode = code
                  },
                  color = if (isCopied) Color(0xFF16A34A) else Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                      contentDescription = label,
                      tint = HassaPalette.PrimaryYellow,
                      modifier = Modifier.size(15.dp),
                    )
                    Text(
                      text = "$label: $code",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                      ),
                      color = Color.White,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun HassaCopyableCodeRow(
  label: String,
  code: String,
  modifier: Modifier = Modifier,
  isAr: Boolean = true,
  highlighted: Boolean = false,
  testTag: String? = null,
) {
  if (code.isBlank()) return
  val colors = LocalHassaColors.current
  val clipboard = LocalClipboardManager.current
  var copied by remember(code) { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(1800L)
      copied = false
    }
  }

  Surface(
    onClick = {
      clipboard.setText(AnnotatedString(code))
      copied = true
    },
    color = if (highlighted) HassaPalette.PrimaryYellow.copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.75f),
    border = BorderStroke(
      width = 1.dp,
      color = if (highlighted) HassaPalette.PrimaryYellow.copy(alpha = 0.65f) else colors.outline.copy(alpha = 0.55f),
    ),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .let { if (testTag != null) it.testTag(testTag) else it },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = colors.textSecondary,
        )
        Text(
          text = code,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
          ),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      Surface(
        color = if (copied) colors.success.copy(alpha = 0.16f) else colors.surface,
        shape = RoundedCornerShape(8.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
            contentDescription = if (isAr) "نسخ $label" else "Copy $label",
            tint = if (copied) colors.success else colors.secondaryTextAccessible,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = if (copied) (if (isAr) "تم النسخ" else "Copied") else (if (isAr) "نسخ" else "Copy"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (copied) colors.success else colors.secondaryTextAccessible,
          )
        }
      }
    }
  }
}

@Composable
fun HassaReceiptPreviewTile(
  imageSource: String,
  title: String,
  emptyHint: String = "",
  isAr: Boolean = true,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val colors = LocalHassaColors.current
  if (imageSource.isNotBlank()) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
      color = colors.surfaceVariant.copy(alpha = 0.45f),
      modifier = modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it }
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
    ) {
      Column {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(145.dp),
        ) {
          HassaAsyncOrDataImage(
            imageSource = imageSource,
            contentDescription = title,
            fallbackIcon = Icons.Default.ReceiptLong,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          if (onClick != null) {
            Surface(
              color = HassaPalette.Navy.copy(alpha = 0.85f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ZoomIn,
                  contentDescription = if (isAr) "تكبير الصورة" else "Zoom image",
                  tint = HassaPalette.PrimaryYellow,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = if (isAr) "تكبير المعاينة" else "Zoom",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (onClick != null) {
            Text(
              text = if (isAr) "اضغط للعرض الكامل" else "Tap to expand",
              style = MaterialTheme.typography.labelSmall,
              color = colors.info,
            )
          }
        }
      }
    }
  } else if (emptyHint.isNotBlank()) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f)),
      color = colors.surfaceVariant.copy(alpha = 0.35f),
      modifier = modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.PhotoLibrary,
          contentDescription = null,
          tint = colors.textSecondary,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
          Text(emptyHint, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
      }
    }
  }
}

@Composable
fun HassaVerificationStepsCard(
  store: MerchantStore,
  isAr: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val colors = LocalHassaColors.current
  val effSub = HassaSubscriptionEngine.effectiveStatus(store)
  val hasPaidInfo = store.subscriptionLastRef.isNotBlank() ||
    store.subscriptionRequestCode.isNotBlank() ||
    effSub != MerchantSubscriptionStatus.UNPAID
  val hasSentToAdmin = effSub in listOf(
    MerchantSubscriptionStatus.PENDING_VERIFICATION,
    MerchantSubscriptionStatus.ACTIVE,
    MerchantSubscriptionStatus.REJECTED,
  )
  val hasAdminConfirmed = store.subscriptionConfirmationCode.isNotBlank() ||
    effSub == MerchantSubscriptionStatus.ACTIVE
  val isOperational = HassaSubscriptionEngine.canStoreOperate(store)

  val steps = listOf(
    Triple(
      if (isAr) "تحويل 10,000 د.ع لماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER}" else "Transfer 10,000 IQD",
      hasPaidInfo,
      false,
    ),
    Triple(
      if (isAr) "إرسال رمز الطلب وصورة الوصل للإدارة" else "Submit payment code & receipt",
      hasSentToAdmin,
      effSub == MerchantSubscriptionStatus.PENDING_VERIFICATION,
    ),
    Triple(
      if (isAr) "تأكيد الإدارة وإصدار كود التفعيل" else "Admin verifies & issues code",
      hasAdminConfirmed,
      effSub == MerchantSubscriptionStatus.PENDING_VERIFICATION,
    ),
    Triple(
      if (isAr) "المتجر نشط ومفتوح لمدة 30 يوماً" else "Store live for 30 days",
      isOperational,
      hasAdminConfirmed && !isOperational,
    ),
  )

  HassaCard(modifier = modifier.fillMaxWidth()) {
    Text(
      text = if (isAr) "مسار التأكيد والتفعيل الشهري" else "Monthly Verification Flow",
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
    )
    Spacer(Modifier.height(HassaSpacing.sm))
    steps.forEachIndexed { idx, (label, completed, inProgress) ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = when {
            completed -> colors.success
            inProgress -> HassaPalette.PrimaryYellow
            else -> colors.surfaceVariant
          },
          shape = CircleShape,
          modifier = Modifier.size(24.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            if (completed) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
            } else {
              Text(
                text = "${idx + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (inProgress) HassaPalette.Navy else colors.textSecondary,
              )
            }
          }
        }
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (completed || inProgress) FontWeight.SemiBold else FontWeight.Normal,
          ),
          color = if (completed || inProgress) colors.textPrimary else colors.textSecondary,
        )
      }
    }
  }
}

@Composable
fun HassaMerchantCodeConfirmSection(
  store: MerchantStore,
  isBusy: Boolean,
  isAr: Boolean = true,
  onConfirmCode: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (store.subscriptionConfirmationCode.isBlank()) return
  val colors = LocalHassaColors.current
  var enteredCode by remember(store.subscriptionConfirmationCode) { mutableStateOf("") }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    HassaCopyableCodeRow(
      label = if (isAr) "كود التفعيل الصادر من الإدارة" else "Admin Activation Code",
      code = store.subscriptionConfirmationCode,
      highlighted = true,
      isAr = isAr,
      testTag = "merchant_issued_confirmation_code",
    )

    if (store.subscriptionConfirmedByMerchant) {
      Surface(
        color = colors.success.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Default.Verified, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp))
          Text(
            text = if (isAr) "تمت مطابقة وتأكيد كود التفعيل من التاجر بنجاح ✓" else "Activation code verified by merchant ✓",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = colors.success,
          )
        }
      }
    } else {
      Surface(
        color = colors.info.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, colors.info.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.Key, contentDescription = null, tint = colors.info, modifier = Modifier.size(18.dp))
            Text(
              text = if (isAr) "أدخل كود التفعيل أعلاه لتوثيق الاستلام بين التاجر والإدارة" else "Enter activation code to confirm receipt",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = colors.textPrimary,
            )
          }
          HassaTextField(
            value = enteredCode,
            onValueChange = { enteredCode = it },
            label = if (isAr) "كود التأكيد (مثال: ${store.subscriptionConfirmationCode})" else "Confirmation Code",
            placeholder = store.subscriptionConfirmationCode,
            testTag = "activation_code_input",
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HassaSecondaryButton(
              text = if (isAr) "ملء تلقائي" else "Auto-fill",
              icon = Icons.Default.ContentPaste,
              enabled = !isBusy,
              onClick = { enteredCode = store.subscriptionConfirmationCode },
              testTag = "autofill_activation_code_button",
              modifier = Modifier.weight(1f),
            )
            HassaPrimaryButton(
              text = if (isAr) "تأكيد الكود" else "Confirm Code",
              icon = Icons.Default.CheckCircle,
              loading = isBusy,
              enabled = !isBusy && enteredCode.trim().length >= 4,
              onClick = { onConfirmCode(enteredCode.trim()) },
              testTag = "verify_activation_code_button",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}
