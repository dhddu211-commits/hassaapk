package com.hassa.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaPermission
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaCopyableCodeRow
import com.hassa.shared.designsystem.HassaDestructiveButton
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaReceiptPreviewTile
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.HassaZoomedImageSpec
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.PlatformSettings
import com.hassa.shared.utilities.HassaAsyncOrDataImage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffEditorDialog(
  existing: AdminMember?,
  isAr: Boolean,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    targetUid: String,
    email: String,
    displayName: String,
    role: HassaRole,
    allowedZones: List<String>,
    permissions: List<String>,
    active: Boolean,
  ) -> Unit,
) {
  var uid by remember { mutableStateOf(existing?.uid.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var displayName by remember { mutableStateOf(existing?.displayName.orEmpty()) }
  var selectedRole by remember {
    mutableStateOf(
      existing?.let { HassaRole.fromRaw(it.role) }?.takeIf { it != HassaRole.SUPER_ADMIN }
        ?: HassaRole.OPERATIONS_MANAGER,
    )
  }
  var selectedZones by remember {
    mutableStateOf(existing?.allowedZones?.toSet() ?: setOf(NinevehZone.QAYYARAH.id, NinevehZone.JADAA.id))
  }
  var selectedPerms by remember {
    mutableStateOf(
      existing?.permissions?.mapNotNull { raw -> HassaPermission.entries.firstOrNull { it.name == raw } }?.toSet()
        ?: HassaRbacEngine.defaultPermissionsForRole(selectedRole),
    )
  }
  var active by remember { mutableStateOf(existing?.active ?: true) }
  val editableRoles = remember { HassaRole.staffRoles().filter { it != HassaRole.SUPER_ADMIN } }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "إضافة موظف إداري جديد" else "تعديل صلاحيات الموظف") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
      ) {
        HassaTextField(
          value = uid,
          onValueChange = { uid = it },
          label = "رمز حساب الموظف",
          enabled = existing == null,
          placeholder = "أدخل رمز الحساب المعتمد للموظف",
          testTag = "staff_uid_input",
        )
        HassaTextField(
          value = email,
          onValueChange = { email = it },
          label = "البريد الإلكتروني",
          keyboardType = KeyboardType.Email,
          testTag = "staff_email_input",
        )
        HassaTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = "الاسم الكامل",
          testTag = "staff_name_input",
        )
        Text("الدور الوظيفي", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          editableRoles.forEach { role ->
            FilterChip(
              selected = selectedRole == role,
              onClick = {
                selectedRole = role
                selectedPerms = HassaRbacEngine.defaultPermissionsForRole(role)
              },
              label = { Text(if (isAr) role.labelAr else role.labelEn) },
            )
          }
        }
        Text("نطاق مناطق نينوى المسموح بها", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          NinevehZone.entries.forEach { z ->
            val checked = z.id in selectedZones
            FilterChip(
              selected = checked,
              onClick = {
                selectedZones = if (checked) selectedZones - z.id else selectedZones + z.id
              },
              label = { Text(if (isAr) z.nameAr else z.nameEn) },
            )
          }
        }
        Text("الصلاحيات الدقيقة", style = MaterialTheme.typography.labelLarge)
        HassaPermission.entries.forEach { perm ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = perm in selectedPerms,
              onCheckedChange = { checked ->
                selectedPerms = if (checked) selectedPerms + perm else selectedPerms - perm
              },
            )
            Text(
              text = if (isAr) perm.labelAr else perm.labelEn,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("الحساب نشط ومفعّل", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "حفظ الموظف",
        loading = isBusy,
        enabled = uid.isNotBlank() && email.isNotBlank() && displayName.isNotBlank(),
        testTag = "save_staff_button",
        onClick = {
          onSave(
            uid.trim(),
            email.trim(),
            displayName.trim(),
            selectedRole,
            selectedZones.toList(),
            selectedPerms.map { it.name },
            active,
          )
        },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
fun QuoteCustomRequestDialog(
  request: CustomRequest,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSendQuote: (priceIqd: Long, feeIqd: Long, notes: String) -> Unit,
) {
  var priceStr by remember { mutableStateOf((request.quotedPriceIqd ?: 15000L).toString()) }
  var feeStr by remember { mutableStateOf((request.quotedDeliveryFeeIqd ?: 3000L).toString()) }
  var notes by remember { mutableStateOf(request.adminNotes) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تسعير الطلب الخاص") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
      ) {
        if (request.photoUrl.isNotBlank()) {
          HassaAsyncOrDataImage(
            imageSource = request.photoUrl,
            contentDescription = request.description,
            fallbackIcon = Icons.Default.PhotoLibrary,
            modifier = Modifier
              .fillMaxWidth()
              .height(150.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
        }
        Text(request.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text("من: ${NinevehZone.fromId(request.pickupZoneId).nameAr} -> إلى: ${request.dropoffAddress}", style = MaterialTheme.typography.bodySmall)
        HassaTextField(
          value = priceStr,
          onValueChange = { priceStr = it.filter(Char::isDigit) },
          label = "سعر الأغراض التقديري (د.ع)",
          keyboardType = KeyboardType.Number,
          testTag = "quote_price_input",
        )
        HassaTextField(
          value = feeStr,
          onValueChange = { feeStr = it.filter(Char::isDigit) },
          label = "أجرة التوصيل (د.ع)",
          keyboardType = KeyboardType.Number,
          testTag = "quote_fee_input",
        )
        HassaTextField(
          value = notes,
          onValueChange = { notes = it },
          label = "ملاحظات الإدارة للزبون",
          singleLine = false,
          testTag = "quote_notes_input",
        )
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "إرسال التسعيرة للزبون",
        loading = isBusy,
        testTag = "confirm_send_quote_button",
        onClick = {
          onSendQuote(
            priceStr.toLongOrNull() ?: 0L,
            feeStr.toLongOrNull() ?: 2500L,
            notes,
          )
        },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageOrderDispatchDialog(
  order: HassaOrder,
  captains: List<CaptainProfile>,
  isBusy: Boolean,
  isAr: Boolean = true,
  onZoomImage: (HassaZoomedImageSpec) -> Unit = {},
  onConfirmManualPayment: (confirmed: Boolean, adminNote: String) -> Unit = { _, _ -> },
  onDismiss: () -> Unit,
  onSave: (status: OrderStatus, dispatchOpen: Boolean, captainUid: String) -> Unit,
) {
  var selectedStatus by remember { mutableStateOf(OrderStatus.fromRaw(order.status)) }
  var dispatchOpen by remember { mutableStateOf(order.dispatchOpen) }
  var selectedCaptainUid by remember { mutableStateOf(order.captainUid) }
  var paymentAdminNote by remember(order.id, order.paymentAdminNote) {
    mutableStateOf(
      order.paymentAdminNote.ifBlank {
        "تمت مراجعة صورة الوصل وتأكيد وصول الحوالة يدوياً"
      },
    )
  }
  val paymentMethod = PaymentMethod.fromRaw(order.paymentMethod)

  val approvedCaptains = remember(captains) {
    captains.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }
  }
  val editableStatuses = remember {
    listOf(
      OrderStatus.CREATED,
      OrderStatus.MERCHANT_ACCEPTED,
      OrderStatus.MERCHANT_PREPARING,
      OrderStatus.CAPTAIN_ASSIGNED,
      OrderStatus.CAPTAIN_ON_THE_WAY,
      OrderStatus.DELIVERED,
      OrderStatus.CANCELLED,
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إدارة وتوجيه الطلب") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
      ) {
        Text("${order.merchantName} • ${order.customerName}", fontWeight = FontWeight.Bold)
        Text("العنوان: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
        Text("طريقة الدفع: ${if (isAr) paymentMethod.labelAr else paymentMethod.labelEn}", style = MaterialTheme.typography.bodySmall)
        if (paymentMethod.isManualTransfer()) {
          HorizontalDivider()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("التحويل اليدوي بالماستركارد", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            HassaStatusBadge(
              text = if (order.paymentConfirmedByAdmin) "مؤكد من الإدارة ✓" else "بانتظار التأكيد",
              tone = if (order.paymentConfirmedByAdmin) BadgeTone.SUCCESS else BadgeTone.WARNING,
            )
          }
          if (order.transferReference.isNotBlank()) {
            HassaCopyableCodeRow(
              label = "مرجع الحوالة (من الزبون)",
              code = order.transferReference,
              isAr = isAr,
            )
          }
          HassaReceiptPreviewTile(
            imageSource = order.paymentReceiptUrl,
            title = "صورة دليل الوصل المرفقة",
            emptyHint = "لم يتم إرفاق صورة وصل لهذا الطلب",
            isAr = isAr,
            onClick = if (order.paymentReceiptUrl.isNotBlank()) {
              {
                onZoomImage(
                  HassaZoomedImageSpec(
                    imageSource = order.paymentReceiptUrl,
                    title = "وصل الطلب • ${order.customerName}",
                    subtitle = "${order.merchantName} • ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}",
                    copyableCodes = listOfNotNull(
                      order.transferReference.takeIf { it.isNotBlank() }?.let { "مرجع الحوالة" to it },
                    ),
                  ),
                )
              }
            } else null,
          )
          HassaTextField(
            value = paymentAdminNote,
            onValueChange = { paymentAdminNote = it },
            label = "ملاحظة تأكيد الدفع اليدوي",
            singleLine = false,
            testTag = "order_payment_admin_note_input",
          )
          if (!order.paymentConfirmedByAdmin) {
            HassaPrimaryButton(
              text = "تأكيد استلام الحوالة يدوياً",
              icon = Icons.Default.Verified,
              loading = isBusy,
              enabled = !isBusy,
              testTag = "confirm_order_manual_payment_button",
              onClick = { onConfirmManualPayment(true, paymentAdminNote.trim()) },
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            HassaDestructiveButton(
              text = "إلغاء تأكيد الحوالة وإعادتها للمراجعة",
              enabled = !isBusy,
              testTag = "revoke_order_manual_payment_button",
              onClick = { onConfirmManualPayment(false, paymentAdminNote.trim()) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
          HorizontalDivider()
        }
        Text("حالة الطلب", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          editableStatuses.forEach { st ->
            FilterChip(
              selected = selectedStatus == st,
              onClick = { selectedStatus = st },
              label = { Text(st.labelAr) },
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("متاح في لوحة الكباتن", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = dispatchOpen, onCheckedChange = { dispatchOpen = it })
        }
        Text("تعيين كابتن مباشر (${approvedCaptains.size})", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedCaptainUid.isBlank(),
            onClick = { selectedCaptainUid = "" },
            label = { Text("بدون تحديد") },
          )
          approvedCaptains.forEach { cap ->
            FilterChip(
              selected = selectedCaptainUid == cap.uid,
              onClick = {
                selectedCaptainUid = cap.uid
                if (selectedStatus.stepIndex < OrderStatus.CAPTAIN_ASSIGNED.stepIndex) {
                  selectedStatus = OrderStatus.CAPTAIN_ASSIGNED
                }
                dispatchOpen = false
              },
              label = { Text("${cap.fullName} (${NinevehZone.fromId(cap.zoneId).nameAr})") },
            )
          }
        }
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "حفظ التغييرات",
        loading = isBusy,
        onClick = { onSave(selectedStatus, dispatchOpen, selectedCaptainUid) },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
fun ZoneEditorDialog(
  existing: NinevehZone?,
  currentConfig: com.hassa.shared.models.ZoneConfig?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (zoneId: String, nameAr: String, nameEn: String, feeIqd: Long, perKmIqd: Long, active: Boolean, launchZone: Boolean) -> Unit,
) {
  var zoneId by remember { mutableStateOf(currentConfig?.id?.ifBlank { null } ?: existing?.id.orEmpty()) }
  var nameAr by remember { mutableStateOf(currentConfig?.nameAr ?: existing?.nameAr.orEmpty()) }
  var nameEn by remember { mutableStateOf(currentConfig?.nameEn ?: existing?.nameEn.orEmpty()) }
  var feeStr by remember { mutableStateOf((currentConfig?.deliveryFeeIqd ?: existing?.defaultFeeIqd ?: 2500L).toString()) }
  var perKmStr by remember { mutableStateOf((currentConfig?.perKmFeeIqd ?: existing?.perKmIqd ?: 500L).toString()) }
  var active by remember { mutableStateOf(currentConfig?.active ?: true) }
  var launchZone by remember { mutableStateOf(currentConfig?.launchZone ?: (existing?.isLaunchZone ?: false)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إدارة منطقة جغرافية في نينوى") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
      ) {
        HassaTextField(
          value = zoneId,
          onValueChange = { zoneId = it },
          label = "رمز المنطقة المختصر",
          enabled = existing == null && currentConfig == null,
          placeholder = "مثال: hammam_al_alil",
        )
        HassaTextField(value = nameAr, onValueChange = { nameAr = it }, label = "الاسم بالعربية")
        HassaTextField(value = nameEn, onValueChange = { nameEn = it }, label = "الاسم بالإنجليزية")
        HassaTextField(
          value = feeStr,
          onValueChange = { feeStr = it.filter(Char::isDigit) },
          label = "أجرة التوصيل الأساسية (د.ع)",
          keyboardType = KeyboardType.Number,
        )
        HassaTextField(
          value = perKmStr,
          onValueChange = { perKmStr = it.filter(Char::isDigit) },
          label = "سعر الكيلومتر الإضافي (د.ع)",
          keyboardType = KeyboardType.Number,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("المنطقة مفعّلة لاستقبال الطلبات")
          Switch(checked = active, onCheckedChange = { active = it })
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("ضمن مناطق الانطلاق الأساسية")
          Switch(checked = launchZone, onCheckedChange = { launchZone = it })
        }
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "حفظ المنطقة",
        loading = isBusy,
        enabled = zoneId.isNotBlank() && nameAr.isNotBlank() && nameEn.isNotBlank(),
        onClick = {
          onSave(
            zoneId.trim(),
            nameAr.trim(),
            nameEn.trim(),
            feeStr.toLongOrNull() ?: 2500L,
            perKmStr.toLongOrNull() ?: 500L,
            active,
            launchZone,
          )
        },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
fun CreateSettlementDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onCreate: (targetUid: String, targetName: String, targetRole: String, zoneId: String, grossIqd: Long, commissionIqd: Long, notes: String) -> Unit,
) {
  var targetUid by remember { mutableStateOf("") }
  var targetName by remember { mutableStateOf("") }
  var targetRole by remember { mutableStateOf("CAPTAIN") }
  var zoneId by remember { mutableStateOf(NinevehZone.QAYYARAH.id) }
  var grossStr by remember { mutableStateOf("50000") }
  var commStr by remember { mutableStateOf("6000") }
  var notes by remember { mutableStateOf("") }

  val gross = grossStr.toLongOrNull() ?: 0L
  val comm = commStr.toLongOrNull() ?: 0L
  val net = (gross - comm).coerceAtLeast(0L)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إنشاء تسوية مالية") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
      ) {
        HassaTextField(value = targetUid, onValueChange = { targetUid = it }, label = "رمز حساب المستفيد")
        HassaTextField(value = targetName, onValueChange = { targetName = it }, label = "اسم الكابتن أو التاجر")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = targetRole == "CAPTAIN",
            onClick = { targetRole = "CAPTAIN" },
            label = { Text("كابتن") },
          )
          FilterChip(
            selected = targetRole == "MERCHANT",
            onClick = { targetRole = "MERCHANT" },
            label = { Text("تاجر") },
          )
        }
        HassaTextField(
          value = grossStr,
          onValueChange = { grossStr = it.filter(Char::isDigit) },
          label = "إجمالي المبلغ (د.ع)",
          keyboardType = KeyboardType.Number,
        )
        HassaTextField(
          value = commStr,
          onValueChange = { commStr = it.filter(Char::isDigit) },
          label = "عمولة هسّه (د.ع)",
          keyboardType = KeyboardType.Number,
        )
        Text(
          text = "صافي المستحق للصرف: ${HassaPricingEngine.formatIqd(net)}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        HassaTextField(value = notes, onValueChange = { notes = it }, label = "ملاحظات الدفع / الحوالة")
      }
    },
    confirmButton = {
      HassaPrimaryButton(
        text = "اعتماد التسوية",
        loading = isBusy,
        enabled = targetUid.isNotBlank() && targetName.isNotBlank(),
        onClick = { onCreate(targetUid.trim(), targetName.trim(), targetRole, zoneId, gross, comm, notes) },
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
fun SuperAdminControlSection(
  platformConfig: PlatformSettings?,
  isBusy: Boolean,
  onSaveConfig: (
    serviceEnabled: Boolean,
    maintenanceMessageAr: String,
    minCustomerVersion: String,
    minCaptainVersion: String,
    minMerchantVersion: String,
    minAdminVersion: String,
    commissionPercent: Double,
    captainSharePercent: Double,
  ) -> Unit,
) {
  val colors = LocalHassaColors.current
  var serviceEnabled by remember(platformConfig) { mutableStateOf(platformConfig?.serviceEnabled ?: true) }
  var maintenanceMsg by remember(platformConfig) { mutableStateOf(platformConfig?.maintenanceMessageAr.orEmpty()) }
  var commStr by remember(platformConfig) { mutableStateOf((platformConfig?.defaultCommissionPercent ?: 12.0).toString()) }
  var captainShareStr by remember(platformConfig) { mutableStateOf((platformConfig?.captainSharePercent ?: 80.0).toString()) }
  var minCust by remember(platformConfig) { mutableStateOf(platformConfig?.minCustomerVersion ?: "1.0.0") }
  var minCapt by remember(platformConfig) { mutableStateOf(platformConfig?.minCaptainVersion ?: "1.0.0") }
  var minMerch by remember(platformConfig) { mutableStateOf(platformConfig?.minMerchantVersion ?: "1.0.0") }
  var minAdm by remember(platformConfig) { mutableStateOf(platformConfig?.minAdminVersion ?: "1.0.0") }
  var showConfirmKillSwitch by remember { mutableStateOf(false) }

  HassaCard(modifier = Modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = colors.secondaryTextAccessible)
      Spacer(Modifier.width(8.dp))
      Text(
        text = "إعدادات هسّه المركزية",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }
    Spacer(Modifier.height(HassaSpacing.sm))
    HassaStatusBadge(
      text = if (serviceEnabled) "تشغيل المنصة: نشط في نينوى" else "تحذير: وضع الصيانة / الإيقاف المؤقت",
      tone = if (serviceEnabled) BadgeTone.SUCCESS else BadgeTone.ERROR,
    )
    Spacer(Modifier.height(HassaSpacing.md))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("إيقاف أو تشغيل الخدمة في نينوى", style = MaterialTheme.typography.titleMedium)
        Text("إيقاف أو تشغيل استقبال الطلبات عبر جميع خدمات هسّه", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
      }
      Switch(
        checked = serviceEnabled,
        onCheckedChange = { next ->
          if (!next) {
            showConfirmKillSwitch = true
          } else {
            serviceEnabled = true
          }
        },
        modifier = Modifier.padding(start = 8.dp),
      )
    }

    Spacer(Modifier.height(HassaSpacing.sm))
    HassaTextField(
      value = maintenanceMsg,
      onValueChange = { maintenanceMsg = it },
      label = "رسالة وضع الصيانة للزبائن",
      placeholder = "مثال: نقوم بتحديث خدمات هسّه في نينوى وسنعود خلال دقائق",
    )
    Spacer(Modifier.height(HassaSpacing.sm))
    Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm)) {
      HassaTextField(
        value = commStr,
        onValueChange = { commStr = it },
        label = "عمولة المنصة %",
        keyboardType = KeyboardType.Decimal,
        modifier = Modifier.weight(1f),
      )
      HassaTextField(
        value = captainShareStr,
        onValueChange = { captainShareStr = it },
        label = "حصة الكابتن %",
        keyboardType = KeyboardType.Decimal,
        modifier = Modifier.weight(1f),
      )
    }
    Spacer(Modifier.height(HassaSpacing.sm))
    Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm)) {
      HassaTextField(value = minCust, onValueChange = { minCust = it }, label = "أدنى إصدار الزبون", modifier = Modifier.weight(1f))
      HassaTextField(value = minCapt, onValueChange = { minCapt = it }, label = "أدنى إصدار الكابتن", modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(HassaSpacing.sm))
    Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.sm)) {
      HassaTextField(value = minMerch, onValueChange = { minMerch = it }, label = "أدنى إصدار التاجر", modifier = Modifier.weight(1f))
      HassaTextField(value = minAdm, onValueChange = { minAdm = it }, label = "أدنى إصدار الإدارة", modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(HassaSpacing.lg))
    HassaPrimaryButton(
      text = "حفظ إعدادات المنصة",
      icon = Icons.Default.GppGood,
      loading = isBusy,
      modifier = Modifier.fillMaxWidth(),
      testTag = "save_super_admin_config_button",
      onClick = {
        onSaveConfig(
          serviceEnabled,
          maintenanceMsg,
          minCust,
          minCapt,
          minMerch,
          minAdm,
          commStr.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 12.0,
          captainShareStr.toDoubleOrNull()?.coerceIn(10.0, 100.0) ?: 80.0,
        )
      },
    )
  }

  if (showConfirmKillSwitch) {
    AlertDialog(
      onDismissRequest = { showConfirmKillSwitch = false },
      icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = colors.error) },
      title = { Text("تأكيد إيقاف الخدمة العام؟") },
      text = {
        Text("تفعيل وضع الصيانة سيمنع الزبائن والكباتن والتجار من إجراء طلبات جديدة حتى إعادة التشغيل.")
      },
      confirmButton = {
        HassaDestructiveButton(
          text = "تأكيد الإيقاف الطارئ",
          icon = Icons.Default.PowerSettingsNew,
          onClick = {
            serviceEnabled = false
            showConfirmKillSwitch = false
          },
        )
      },
      dismissButton = {
        HassaSecondaryButton(text = "تراجع", onClick = { showConfirmKillSwitch = false })
      },
    )
  }
}
