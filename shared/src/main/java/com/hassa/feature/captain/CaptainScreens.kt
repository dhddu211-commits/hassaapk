package com.hassa.feature.captain

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.VehicleType
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaSecondaryButton
import com.hassa.shared.designsystem.HassaSkeletonList
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatCard
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.HassaTextField
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.utilities.HassaLocationHelper
import kotlinx.coroutines.launch

@Composable
fun CaptainAppRoot(
  currentUserId: String,
  databaseId: String,
  isOnline: Boolean,
  language: AppLanguage,
  themeMode: ThemeModePreference,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onSwitchPortal: (() -> Unit)? = null,
) {
  val vm: CaptainViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val db = FirebaseFirestore.getInstance(databaseId)
        CaptainViewModel(HassaRepository(db), currentUserId)
      }
    },
  )

  val isAr = language == AppLanguage.ARABIC
  val profileState by vm.captainProfileState.collectAsStateWithLifecycle()
  val openOrdersState by vm.openDispatchOrders.collectAsStateWithLifecycle()
  val myOrdersState by vm.myOrdersState.collectAsStateWithLifecycle()
  val settlementsState by vm.settlementsState.collectAsStateWithLifecycle()
  val ticketsState by vm.ticketsState.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableStateOf("dispatch") }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(actionMessage) {
    actionMessage?.let {
      snackbarHostState.showSnackbar(it)
      vm.clearMessage()
    }
  }

  if (selectedTab != "dispatch") {
    BackHandler { selectedTab = "dispatch" }
  }

  val navItems = listOf(
    HassaNavItem("dispatch", if (isAr) "الطلبات" else "Orders", Icons.Filled.DeliveryDining, Icons.Outlined.DeliveryDining),
    HassaNavItem("history", if (isAr) "سجلّي" else "History", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    HassaNavItem("earnings", if (isAr) "الأرباح" else "Earnings", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    HassaNavItem("vehicle", if (isAr) "المركبة" else "Vehicle", Icons.Filled.DirectionsBike, Icons.Outlined.DirectionsBike),
  )

  HassaAdaptiveScaffold(
    title = if (isAr) "هسّه كابتن | نينوى" else "HASSA Captain",
    navItems = navItems,
    selectedNavId = selectedTab,
    onSelectNav = { selectedTab = it },
    isOnline = isOnline,
    topBarActions = {
      if (onSwitchPortal != null) {
        TextButton(onClick = onSwitchPortal) {
          Text(if (isAr) "البوابة" else "Portal")
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { _ ->
    when (val state = profileState) {
      is UiState.Loading -> HassaSkeletonList()
      is UiState.Error -> HassaErrorState("خطأ في ملف الكابتن", state.message, {})
      is UiState.Success -> {
        val profile = state.data
        if (profile == null) {
          CaptainOnboardingScreen(
            isBusy = isBusy,
            isAr = isAr,
            onRegister = vm::registerCaptain,
            onSignOut = onSignOut,
          )
        } else {
          when (selectedTab) {
            "dispatch" -> CaptainDispatchTab(
              profile = profile,
              openOrdersState = openOrdersState,
              myOrdersState = myOrdersState,
              isBusy = isBusy,
              isAr = isAr,
              onToggleAvailable = vm::setAvailability,
              onClaimOrder = vm::claimOrder,
              onAdvanceOrder = vm::advanceDelivery,
            )
            "history" -> CaptainHistoryTab(myOrdersState = myOrdersState, isAr = isAr)
            "earnings" -> CaptainEarningsTab(
              profile = profile,
              myOrdersState = myOrdersState,
              settlementsState = settlementsState,
              isAr = isAr,
            )
            else -> CaptainVehicleAndSupportTab(
              profile = profile,
              ticketsState = ticketsState,
              themeMode = themeMode,
              language = language,
              onSubmitTicket = vm::submitSupportTicket,
              onCycleThemeMode = onCycleThemeMode,
              onToggleLanguage = onToggleLanguage,
              onSignOut = onSignOut,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CaptainOnboardingScreen(
  isBusy: Boolean,
  isAr: Boolean,
  onRegister: (String, String, NinevehZone, VehicleType, String) -> Unit,
  onSignOut: () -> Unit,
) {
  val colors = LocalHassaColors.current
  var fullName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var plate by remember { mutableStateOf("") }
  var selectedZone by remember { mutableStateOf(NinevehZone.QAYYARAH) }
  var selectedVehicle by remember { mutableStateOf(VehicleType.MOTORCYCLE) }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Text(
          text = if (isAr) "تسجيل كابتن هسّه — ملف المركبة والمستمسكات" else "HASSA Captain Registration",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = if (isAr) "اختر نوع مركبتك ومنطقة عملك في نينوى ليتم اعتماد حسابك من الإدارة." else "Select your vehicle type and Nineveh work zone for approval.",
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
        )
        Spacer(Modifier.height(HassaSpacing.md))
        HassaTextField(value = fullName, onValueChange = { fullName = it }, label = "الاسم الكامل *")
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف *", keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaTextField(value = plate, onValueChange = { plate = it }, label = "رقم المركبة / اللوحة *")
        Spacer(Modifier.height(HassaSpacing.md))
        Text("منطقة العمل", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NinevehZone.entries) { zone ->
            FilterChip(
              selected = selectedZone == zone,
              onClick = { selectedZone = zone },
              label = { Text(if (isAr) zone.nameAr else zone.nameEn) },
            )
          }
        }
        Spacer(Modifier.height(HassaSpacing.md))
        Text("نوع المركبة", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(VehicleType.entries) { vt ->
            FilterChip(
              selected = selectedVehicle == vt,
              onClick = { selectedVehicle = vt },
              label = { Text(if (isAr) vt.labelAr else vt.labelEn) },
            )
          }
        }
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaCard(containerColor = colors.surfaceVariant) {
          Text("ملف المركبة التلقائي: ${selectedVehicle.labelAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
          Text("الوزن الأقصى: ${selectedVehicle.defaultMaxWeightKg} كغم • الحجم: ${selectedVehicle.volumeLabelAr}", style = MaterialTheme.typography.bodySmall)
          Text("الطلبات المناسبة: ${selectedVehicle.suitableOrdersAr}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.height(HassaSpacing.lg))
        HassaPrimaryButton(
          text = "إرسال طلب الانضمام ككابتن",
          loading = isBusy,
          modifier = Modifier.fillMaxWidth().testTag("register_captain_button"),
          onClick = { onRegister(fullName, phone, selectedZone, selectedVehicle, plate) },
        )
        Spacer(Modifier.height(HassaSpacing.sm))
        HassaSecondaryButton(
          text = "تسجيل الخروج",
          icon = Icons.Default.Logout,
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun CaptainDispatchTab(
  profile: CaptainProfile,
  openOrdersState: UiState<List<HassaOrder>>,
  myOrdersState: UiState<List<HassaOrder>>,
  isBusy: Boolean,
  isAr: Boolean,
  onToggleAvailable: (Boolean, Double?, Double?) -> Unit,
  onClaimOrder: (String) -> Unit,
  onAdvanceOrder: (String, OrderStatus) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val approval = ApprovalStatus.fromRaw(profile.approvalStatus)

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { perms ->
    val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    scope.launch {
      val coords = if (granted) HassaLocationHelper.fetchCurrentCoordinates(context) else null
      onToggleAvailable(true, coords?.first, coords?.second)
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.lg),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      HassaCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(profile.fullName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text("${NinevehZone.fromId(profile.zoneId).nameAr} • ${VehicleType.fromRaw(profile.vehicleType).labelAr}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            HassaStatusBadge(
              text = approval.labelAr,
              tone = when (approval) {
                ApprovalStatus.APPROVED -> BadgeTone.SUCCESS
                ApprovalStatus.PENDING -> BadgeTone.WARNING
                else -> BadgeTone.ERROR
              },
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Switch(
              checked = profile.available,
              enabled = approval == ApprovalStatus.APPROVED,
              onCheckedChange = { wantOnline ->
                if (!wantOnline) {
                  onToggleAvailable(false, null, null)
                } else if (HassaLocationHelper.hasLocationPermission(context)) {
                  scope.launch {
                    val coords = HassaLocationHelper.fetchCurrentCoordinates(context)
                    onToggleAvailable(true, coords?.first, coords?.second)
                  }
                } else {
                  locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
              },
            )
            Text(
              text = if (profile.available) {
                if (isAr) "متاح لاستلام الطلبات" else "Available for Orders"
              } else {
                if (isAr) "غير متاح" else "Unavailable"
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (profile.available) colors.success else colors.textSecondary,
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.GpsFixed, contentDescription = null, tint = colors.secondaryTextAccessible, modifier = Modifier.width(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isAr) "تُشارك منطقة تواجدك فقط أثناء تفعيل حالة الاستعداد للتوصيل." else "Your location is shared only while online for deliveries.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
          )
        }
      }
    }

    if (approval == ApprovalStatus.PENDING) {
      item {
        HassaCard(containerColor = colors.warning.copy(alpha = 0.12f)) {
          Text("حسابك بانتظار اعتماد الإدارة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
          Text("يقوم مدير الكباتن بمراجعة بياناتك ومركبتك. بمجرد الاعتماد ستتمكن من تفعيل وضع التواجد واستلام الطلبات.", style = MaterialTheme.typography.bodySmall)
        }
      }
    }

    if (myOrdersState is UiState.Success) {
      val activeOrders = myOrdersState.data.filter {
        OrderStatus.fromRaw(it.status) !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REJECTED)
      }
      if (activeOrders.isNotEmpty()) {
        item {
          Text("مهمتك الحالية النشطة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        items(activeOrders, key = { it.id }) { order ->
          val st = OrderStatus.fromRaw(order.status)
          val nextStep = when (st) {
            OrderStatus.CAPTAIN_ASSIGNED -> OrderStatus.CAPTAIN_TO_PICKUP
            OrderStatus.CAPTAIN_TO_PICKUP -> OrderStatus.CAPTAIN_PICKED_UP
            OrderStatus.CAPTAIN_PICKED_UP -> OrderStatus.CAPTAIN_ON_THE_WAY
            OrderStatus.CAPTAIN_ON_THE_WAY -> OrderStatus.DELIVERED
            else -> null
          }
          HassaCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
              HassaStatusBadge(text = st.labelAr, tone = BadgeTone.PRIMARY)
            }
            Spacer(Modifier.height(6.dp))
            Text("الزبون: ${order.customerName}", style = MaterialTheme.typography.bodySmall)
            Text("عنوان التسليم: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text("أجرتك: ${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)}", style = MaterialTheme.typography.labelLarge, color = colors.success)
            if (nextStep != null) {
              Spacer(Modifier.height(HassaSpacing.md))
              HassaPrimaryButton(
                text = "تحديث إلى: ${nextStep.labelAr}",
                icon = Icons.Default.CheckCircle,
                loading = isBusy,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onAdvanceOrder(order.id, nextStep) },
              )
            }
          }
        }
      }
    }

    item {
      Text("الطلبات المتاحة للتوصيل في منطقتك", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }

    when (openOrdersState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 2) }
      is UiState.Error -> item { HassaErrorState("خطأ", openOrdersState.message, {}) }
      is UiState.Success -> {
        if (openOrdersState.data.isEmpty()) {
          item {
            HassaEmptyState(
              title = "لا توجد طلبات متاحة حالياً",
              message = "عند جاهزية طلبات التجار ستظهر هنا فوراً لاستلامها.",
            )
          }
        } else {
          items(openOrdersState.data, key = { it.id }) { order ->
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                HassaStatusBadge(text = NinevehZone.fromId(order.zoneId).nameAr, tone = BadgeTone.INFO)
              }
              Spacer(Modifier.height(6.dp))
              Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
              Text("التسليم: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
              Spacer(Modifier.height(8.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("أجرة التوصيل: ${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.success)
                HassaPrimaryButton(
                  text = "قبول التوصيل",
                  enabled = approval == ApprovalStatus.APPROVED && profile.available && !isBusy,
                  onClick = { onClaimOrder(order.id) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CaptainHistoryTab(myOrdersState: UiState<List<HassaOrder>>, isAr: Boolean) {
  when (myOrdersState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("خطأ", myOrdersState.message, {})
    is UiState.Success -> {
      if (myOrdersState.data.isEmpty()) {
        HassaEmptyState("لا يوجد سجل توصيلات بعد", "ابدأ بقبول الطلبات المتاحة لبناء سجل أرباحك.")
      } else {
        LazyColumn(
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          items(myOrdersState.data, key = { it.id }) { order ->
            val st = OrderStatus.fromRaw(order.status)
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                HassaStatusBadge(text = st.labelAr, tone = if (st == OrderStatus.DELIVERED) BadgeTone.SUCCESS else BadgeTone.INFO)
              }
              Text("التسليم: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
              Text("الأجرة: ${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)}", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CaptainEarningsTab(
  profile: CaptainProfile,
  myOrdersState: UiState<List<HassaOrder>>,
  settlementsState: UiState<List<SettlementRecord>>,
  isAr: Boolean,
) {
  val completed = (myOrdersState as? UiState.Success)?.data?.filter { it.status == OrderStatus.DELIVERED.name } ?: emptyList()
  val totalEarned = completed.sumOf { it.captainEarningIqd }.coerceAtLeast(profile.totalEarningsIqd)

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(HassaSpacing.md)) {
        HassaStatCard(
          title = "إجمالي الأرباح",
          value = HassaPricingEngine.formatIqd(totalEarned, isAr),
          icon = Icons.Default.AccountBalanceWallet,
          tone = BadgeTone.SUCCESS,
          modifier = Modifier.weight(1f),
        )
        HassaStatCard(
          title = "التوصيلات المكتملة",
          value = "${completed.size}",
          icon = Icons.Default.LocalShipping,
          tone = BadgeTone.PRIMARY,
          modifier = Modifier.weight(1f),
        )
      }
    }
    item {
      Text("التسويات والمستحقات المالية", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
    when (settlementsState) {
      is UiState.Loading -> item { HassaSkeletonList(count = 2) }
      is UiState.Error -> item { HassaErrorState("خطأ", settlementsState.message, {}) }
      is UiState.Success -> {
        if (settlementsState.data.isEmpty()) {
          item { HassaEmptyState("لا توجد تسويات مالية مسجلة بعد", "ستظهر هنا التسويات الصادرة من الإدارة المالية.") }
        } else {
          items(settlementsState.data, key = { it.id }) { s ->
            HassaCard {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("صافي المستحق: ${HassaPricingEngine.formatIqd(s.netPayoutIqd, isAr)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                HassaStatusBadge(text = formatSettlementStatus(s.status, isAr), tone = if (s.status == "PAID") BadgeTone.SUCCESS else BadgeTone.WARNING)
              }
              if (s.notes.isNotBlank()) Text(s.notes, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CaptainVehicleAndSupportTab(
  profile: CaptainProfile,
  ticketsState: UiState<List<SupportTicket>>,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onSubmitTicket: (String, String, String) -> Unit,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
) {
  val vt = VehicleType.fromRaw(profile.vehicleType)
  var subject by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  val isAr = language == AppLanguage.ARABIC

  LazyColumn(
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      HassaCard {
        Text("ملف المركبة المعتمد", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(8.dp))
        Text("النوع: ${vt.labelAr} (${profile.vehiclePlate})", style = MaterialTheme.typography.bodyMedium)
        Text("سعة الحمولة والوزن الأقصى: ${profile.maxWeightKg} كغم — ${profile.maxVolumeLabel}", style = MaterialTheme.typography.bodySmall)
        Text("الطلبات المناسبة: ${vt.suitableOrdersAr}", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        HassaStatusBadge(
          text = if (profile.vehicleApproved) "المركبة معتمدة من الإدارة" else "بانتظار اعتماد المركبة",
          tone = if (profile.vehicleApproved) BadgeTone.SUCCESS else BadgeTone.WARNING,
        )
      }
    }
    item {
      HassaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.SupportAgent, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("التواصل مع الدعم", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = subject, onValueChange = { subject = it }, label = "الموضوع")
        Spacer(Modifier.height(8.dp))
        HassaTextField(value = message, onValueChange = { message = it }, label = "الرسالة", singleLine = false)
        Spacer(Modifier.height(8.dp))
        HassaPrimaryButton(
          text = "إرسال للدعم",
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            if (subject.isNotBlank() && message.isNotBlank()) {
              onSubmitTicket("", subject, message)
              subject = ""
              message = ""
            }
          },
        )
        if (ticketsState is UiState.Success && ticketsState.data.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          ticketsState.data.forEach { t -> Text("• ${t.subject} (${formatTicketStatus(t.status, isAr)})", style = MaterialTheme.typography.bodySmall) }
        }
      }
    }
    item {
      HassaCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HassaSecondaryButton(text = if (isAr) "المظهر: ${themeMode.label(isAr)}" else "Theme: ${themeMode.label(isAr)}", icon = Icons.Default.DarkMode, onClick = onCycleThemeMode, modifier = Modifier.weight(1f))
          HassaSecondaryButton(text = if (isAr) "English" else "العربية", icon = Icons.Default.Language, onClick = onToggleLanguage, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        HassaSecondaryButton(text = "تسجيل الخروج", icon = Icons.Default.Logout, onClick = onSignOut, modifier = Modifier.fillMaxWidth())
      }
    }
  }
}
