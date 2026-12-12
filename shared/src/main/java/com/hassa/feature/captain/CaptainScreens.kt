package com.hassa.feature.captain

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.ThemeModePreference
import com.hassa.shared.core.UiState
import com.hassa.shared.core.VehicleType
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaAdaptiveScaffold
import com.hassa.shared.designsystem.HassaAnimatedEntrance
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaEmptyState
import com.hassa.shared.designsystem.HassaErrorState
import com.hassa.shared.designsystem.HassaLivePulseBadge
import com.hassa.shared.designsystem.HassaMaintenanceBanner
import com.hassa.shared.designsystem.HassaNavItem
import com.hassa.shared.designsystem.HassaOrderTimelineStepper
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
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.designsystem.HassaLiveDeliveryMapCard
import com.hassa.shared.network.HassaRepository
import com.hassa.shared.notifications.HassaNotificationBellButton
import com.hassa.shared.notifications.HassaNotificationCenterSheet
import com.hassa.shared.notifications.HassaNotificationFeedTracker
import com.hassa.shared.notifications.HassaNotificationPermissionEffect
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
  val platformConfig by vm.platformConfigState.collectAsStateWithLifecycle()
  val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()
  val liveCoords by vm.liveCoords.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val notifTracker = remember(currentUserId, isAr) { HassaNotificationFeedTracker(HassaAppTarget.CAPTAIN, isAr) }
  val notifications by notifTracker.notifications.collectAsStateWithLifecycle()
  val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
  var showNotificationsSheet by remember { mutableStateOf(false) }

  HassaNotificationPermissionEffect()

  var selectedTab by rememberSaveable { mutableStateOf("dispatch") }
  val navigateToTab: (String) -> Unit = { selectedTab = it }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(profileState, openOrdersState, myOrdersState, settlementsState) {
    notifTracker.onCaptainStateUpdated(
      context = context,
      profile = (profileState as? UiState.Success)?.data,
      openOrders = (openOrdersState as? UiState.Success)?.data.orEmpty(),
      myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty(),
      settlements = (settlementsState as? UiState.Success)?.data.orEmpty(),
    )
  }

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

  val activeProfile = (profileState as? UiState.Success)?.data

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
      HassaNotificationBellButton(
        unreadCount = unreadNotifCount,
        isAr = isAr,
        onClick = { showNotificationsSheet = true },
      )
      IconButton(onClick = vm::retry) {
        Icon(Icons.Default.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { _ ->
    Column(modifier = Modifier.fillMaxSize()) {
      HassaMaintenanceBanner(
        visible = platformConfig?.serviceEnabled == false,
        message = platformConfig?.maintenanceMessageAr.orEmpty(),
      )
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = {
            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(140))
          },
          label = "captain_tab_transition",
        ) { selectedTab ->
          when (selectedTab) {
      "dispatch" -> {
        when (val state = profileState) {
          is UiState.Loading -> HassaSkeletonList()
          is UiState.Error -> HassaErrorState(
            title = if (isAr) "خطأ في ملف الكابتن" else "Captain Profile Error",
            message = state.message,
            onRetry = vm::retry,
            modifier = Modifier.fillMaxSize(),
          )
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
              CaptainDispatchTab(
                profile = profile,
                openOrdersState = openOrdersState,
                myOrdersState = myOrdersState,
                liveCoords = liveCoords,
                isBusy = isBusy,
                isAr = isAr,
                onToggleAvailable = vm::setAvailability,
                onPublishLiveLocation = vm::publishLiveCaptainLocation,
                onClaimOrder = { orderId -> vm.claimOrder(orderId) },
                onAdvanceOrder = { orderId, st -> vm.advanceDelivery(orderId, st) },
                onRetry = vm::retry,
              )
            }
          }
        }
      }

      "history" -> {
        when (val state = profileState) {
          is UiState.Loading -> HassaSkeletonList()
          is UiState.Error -> HassaErrorState(
            title = if (isAr) "خطأ في ملف الكابتن" else "Captain Profile Error",
            message = state.message,
            onRetry = vm::retry,
            modifier = Modifier.fillMaxSize(),
          )
          is UiState.Success -> {
            if (state.data == null) {
              HassaEmptyState(
                title = if (isAr) "أكمل تسجيل الكابتن أولاً" else "Complete Captain Registration",
                message = if (isAr) "سجّل بياناتك ومركبتك من تبويب الطلبات ليبدأ احتساب سجل التوصيلات." else "Register your vehicle on the Orders tab to view delivery history.",
                ctaText = if (isAr) "الانتقال لتسجيل الكابتن" else "Go to Registration",
                onCtaClick = { navigateToTab("dispatch") },
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              CaptainHistoryTab(
                myOrdersState = myOrdersState,
                isAr = isAr,
                onRetry = vm::retry,
              )
            }
          }
        }
      }

      "earnings" -> CaptainEarningsTab(
        profile = activeProfile,
        myOrdersState = myOrdersState,
        settlementsState = settlementsState,
        isAr = isAr,
        onGoRegister = { navigateToTab("dispatch") },
        onRetry = vm::retry,
      )

      else -> CaptainVehicleAndSupportTab(
        profile = activeProfile,
        ticketsState = ticketsState,
        themeMode = themeMode,
        language = language,
        onGoRegister = { navigateToTab("dispatch") },
        onSubmitTicket = vm::submitSupportTicket,
        onCycleThemeMode = onCycleThemeMode,
        onToggleLanguage = onToggleLanguage,
        onSignOut = onSignOut,
        onRetry = vm::retry,
      )
          }
        }
      }
    }
  }

  if (showNotificationsSheet) {
    HassaNotificationCenterSheet(
      notifications = notifications,
      isAr = isAr,
      onMarkAllRead = notifTracker::markAllRead,
      onClearAll = notifTracker::clearAll,
      onDismiss = { showNotificationsSheet = false },
    )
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
  liveCoords: Pair<Double, Double>?,
  isBusy: Boolean,
  isAr: Boolean,
  onToggleAvailable: (Boolean, Double?, Double?) -> Unit,
  onPublishLiveLocation: (List<String>, Double, Double, Boolean) -> Unit,
  onClaimOrder: (String) -> Unit,
  onAdvanceOrder: (String, OrderStatus) -> Unit,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalHassaColors.current
  val approval = ApprovalStatus.fromRaw(profile.approvalStatus)
  var hasLocationPermission by remember { mutableStateOf(HassaLocationHelper.hasLocationPermission(context)) }

  val activeOrders = remember(myOrdersState) {
    (myOrdersState as? UiState.Success)?.data.orEmpty().filter {
      OrderStatus.fromRaw(it.status) !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REJECTED)
    }
  }
  val activeOrderIds = remember(activeOrders) { activeOrders.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } } }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { perms ->
    val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    hasLocationPermission = granted
    if (granted) {
      scope.launch {
        val coords = HassaLocationHelper.fetchCurrentCoordinates(context)
        if (coords != null) {
          onPublishLiveLocation(activeOrderIds, coords.first, coords.second, true)
        }
        onToggleAvailable(true, coords?.first, coords?.second)
      }
    } else {
      onToggleAvailable(true, null, null)
    }
  }

  LaunchedEffect(profile.available, activeOrderIds, hasLocationPermission) {
    if ((profile.available || activeOrderIds.isNotEmpty()) && hasLocationPermission) {
      HassaLocationHelper.observeLocationUpdates(context, intervalMs = 5_000L).collect { (lat, lng) ->
        onPublishLiveLocation(activeOrderIds, lat, lng, false)
      }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              HassaStatusBadge(
                text = approval.labelAr,
                tone = when (approval) {
                  ApprovalStatus.APPROVED -> BadgeTone.SUCCESS
                  ApprovalStatus.PENDING -> BadgeTone.WARNING
                  else -> BadgeTone.ERROR
                },
              )
              if (profile.available) {
                HassaLivePulseBadge(text = if (isAr) "متصل للطلبات" else "Online", isLive = true)
              }
            }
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

    if (activeOrders.isNotEmpty()) {
      item {
        Text("مهمتك الحالية النشطة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
      }
      if (!hasLocationPermission) {
        item {
          HassaCard(containerColor = colors.warning.copy(alpha = 0.14f)) {
            Text(
              text = if (isAr) "فعّل مشاركة GPS ليتمكن الزبون من متابعتك على خرائط جوجل" else "Enable GPS to share live route with the customer",
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(HassaSpacing.sm))
            HassaPrimaryButton(
              text = if (isAr) "تفعيل الموقع المباشر" else "Enable GPS",
              modifier = Modifier.fillMaxWidth(),
              onClick = {
                locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
              },
            )
          }
        }
      }
      itemsIndexed(activeOrders, key = { idx, order -> order.id.ifBlank { "active_$idx" } }) { idx, order ->
        val st = OrderStatus.fromRaw(order.status)
        val payment = PaymentMethod.fromRaw(order.paymentMethod)
        val nextStep = when (st) {
          OrderStatus.CAPTAIN_ASSIGNED -> OrderStatus.CAPTAIN_TO_PICKUP
          OrderStatus.CAPTAIN_TO_PICKUP -> OrderStatus.CAPTAIN_PICKED_UP
          OrderStatus.CAPTAIN_PICKED_UP -> OrderStatus.CAPTAIN_ON_THE_WAY
          OrderStatus.CAPTAIN_ON_THE_WAY -> OrderStatus.DELIVERED
          else -> null
        }
        HassaAnimatedEntrance(index = idx) {
          HassaCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
              HassaStatusBadge(text = st.labelAr, tone = BadgeTone.PRIMARY)
            }
            Spacer(Modifier.height(6.dp))
            Text("الزبون: ${order.customerName}", style = MaterialTheme.typography.bodySmall)
            Text("الطلبات: ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text("عنوان التسليم: ${order.deliveryAddress} (${NinevehZone.fromId(order.zoneId).nameAr})", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            if (order.notes.isNotBlank()) {
              Text("ملاحظات: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = colors.warning)
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              HassaStatusBadge(
                text = when {
                  payment == PaymentMethod.CASH_ON_DELIVERY -> "تحصيل نقدي: ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}"
                  payment.isManualTransfer() && order.paymentConfirmedByAdmin -> "تحويل يدوي (مؤكد من الإدارة ✓ — لا تحصيل)"
                  payment.isManualTransfer() -> "تحويل يدوي (قيد تأكيد الإدارة — لا تحصيل نقدي)"
                  else -> if (isAr) payment.labelAr else payment.labelEn
                },
                tone = when {
                  payment == PaymentMethod.CASH_ON_DELIVERY -> BadgeTone.WARNING
                  payment.isManualTransfer() && order.paymentConfirmedByAdmin -> BadgeTone.SUCCESS
                  payment.isManualTransfer() -> BadgeTone.INFO
                  else -> BadgeTone.INFO
                },
              )
              Text("أجرتك: ${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)}", style = MaterialTheme.typography.labelLarge, color = colors.success)
            }
            Spacer(Modifier.height(HassaSpacing.md))
            HassaLiveDeliveryMapCard(
              captainLat = liveCoords?.first ?: order.captainLat ?: profile.lat,
              captainLng = liveCoords?.second ?: order.captainLng ?: profile.lng,
              customerLat = order.customerLat,
              customerLng = order.customerLng,
              zone = NinevehZone.fromId(order.zoneId),
              orderStatus = st,
              customerLabel = "${order.customerName} — ${order.deliveryAddress}",
              captainLabel = profile.fullName,
              isCaptainMode = true,
              isAr = isAr,
              hasLocationPermission = hasLocationPermission,
              onRefreshCaptainGps = {
                if (hasLocationPermission) {
                  scope.launch {
                    val fresh = HassaLocationHelper.fetchCurrentCoordinates(context)
                    if (fresh != null) {
                      onPublishLiveLocation(activeOrderIds, fresh.first, fresh.second, true)
                    }
                  }
                } else {
                  locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
              },
            )
            Spacer(Modifier.height(HassaSpacing.md))
            HassaOrderTimelineStepper(currentStatus = st, isAr = isAr)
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
      is UiState.Error -> item { HassaErrorState("خطأ في تحميل الطلبات", openOrdersState.message, onRetry = onRetry) }
      is UiState.Success -> {
        if (openOrdersState.data.isEmpty()) {
          item {
            HassaEmptyState(
              title = "لا توجد طلبات متاحة حالياً",
              message = "عند جاهزية طلبات التجار ستظهر هنا فوراً لاستلامها.",
            )
          }
        } else {
          itemsIndexed(openOrdersState.data, key = { idx, order -> order.id.ifBlank { "open_$idx" } }) { idx, order ->
            val payment = PaymentMethod.fromRaw(order.paymentMethod)
            val zoneCenter = remember(order.zoneId) { HassaLocationHelper.zoneCenterCoordinates(order.zoneId) }
            val hasCustomerPin = order.customerLat != null && order.customerLng != null
            HassaAnimatedEntrance(index = idx) {
              HassaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(order.merchantName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  HassaStatusBadge(text = NinevehZone.fromId(order.zoneId).nameAr, tone = BadgeTone.INFO)
                }
                Spacer(Modifier.height(6.dp))
                Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("التسليم: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                HassaStatusBadge(
                  text = if (hasCustomerPin) "موقع الزبون محدد على الخريطة ✓" else "موقع الزبون وفق المنطقة",
                  tone = if (hasCustomerPin) BadgeTone.SUCCESS else BadgeTone.NEUTRAL,
                )
                Spacer(Modifier.height(4.dp))
                val paymentSuffix = when {
                  payment.isManualTransfer() && order.paymentConfirmedByAdmin -> " • مؤكد من الإدارة ✓"
                  payment.isManualTransfer() -> " • بانتظار تأكيد الإدارة"
                  else -> ""
                }
                Text(
                  text = "الدفع: ${if (isAr) payment.labelAr else payment.labelEn} (${HassaPricingEngine.formatIqd(order.totalIqd, isAr)})$paymentSuffix",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (payment.isManualTransfer() && order.paymentConfirmedByAdmin) colors.success else colors.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  HassaSecondaryButton(
                    text = if (isAr) "موقع الزبون" else "Map",
                    onClick = {
                      HassaLocationHelper.openExternalGoogleMaps(
                        context = context,
                        lat = order.customerLat ?: zoneCenter.first,
                        lng = order.customerLng ?: zoneCenter.second,
                        label = "${order.customerName} — ${order.deliveryAddress}",
                        navigationMode = false,
                      )
                    },
                  )
                  Spacer(Modifier.weight(1f))
                  HassaPrimaryButton(
                    text = "قبول التوصيل (${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)})",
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
}

@Composable
private fun CaptainHistoryTab(
  myOrdersState: UiState<List<HassaOrder>>,
  isAr: Boolean,
  onRetry: () -> Unit,
) {
  when (myOrdersState) {
    is UiState.Loading -> HassaSkeletonList()
    is UiState.Error -> HassaErrorState("خطأ في سجل التوصيلات", myOrdersState.message, onRetry = onRetry, modifier = Modifier.fillMaxSize())
    is UiState.Success -> {
      if (myOrdersState.data.isEmpty()) {
        HassaEmptyState(
          title = "لا يوجد سجل توصيلات بعد",
          message = "ابدأ بقبول الطلبات المتاحة لبناء سجل أرباحك.",
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(HassaSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
        ) {
          itemsIndexed(myOrdersState.data, key = { idx, order -> order.id.ifBlank { "hist_$idx" } }) { _, order ->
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
  profile: CaptainProfile?,
  myOrdersState: UiState<List<HassaOrder>>,
  settlementsState: UiState<List<SettlementRecord>>,
  isAr: Boolean,
  onGoRegister: () -> Unit,
  onRetry: () -> Unit,
) {
  val completed = (myOrdersState as? UiState.Success)?.data?.filter { it.status == OrderStatus.DELIVERED.name } ?: emptyList()
  val totalEarned = completed.sumOf { it.captainEarningIqd }.coerceAtLeast(profile?.totalEarningsIqd ?: 0L)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    if (profile == null) {
      item {
        HassaEmptyState(
          title = if (isAr) "سجّل ككابتن لتفعيل الأرباح" else "Register as Captain",
          message = if (isAr) "أكمل بيانات مركبتك من تبويب الطلبات ليتم احتساب أرباحك وتسوياتك." else "Complete registration on the Orders tab to track earnings.",
          ctaText = if (isAr) "الانتقال لتسجيل الكابتن" else "Register Now",
          onCtaClick = onGoRegister,
        )
      }
    }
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
      is UiState.Error -> item { HassaErrorState("خطأ في المستحقات", settlementsState.message, onRetry = onRetry) }
      is UiState.Success -> {
        if (settlementsState.data.isEmpty()) {
          item { HassaEmptyState("لا توجد تسويات مالية مسجلة بعد", "ستظهر هنا التسويات الصادرة من الإدارة المالية.") }
        } else {
          itemsIndexed(settlementsState.data, key = { idx, s -> s.id.ifBlank { "settle_$idx" } }) { _, s ->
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
  profile: CaptainProfile?,
  ticketsState: UiState<List<SupportTicket>>,
  themeMode: ThemeModePreference,
  language: AppLanguage,
  onGoRegister: () -> Unit,
  onSubmitTicket: (String, String, String) -> Unit,
  onCycleThemeMode: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSignOut: () -> Unit,
  onRetry: () -> Unit,
) {
  var subject by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  val isAr = language == AppLanguage.ARABIC

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(HassaSpacing.lg),
    verticalArrangement = Arrangement.spacedBy(HassaSpacing.md),
  ) {
    item {
      if (profile == null) {
        HassaCard {
          Text("ملف المركبة", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isAr) "لم تُسجّل مركبة بعد. يمكنك إدخال بياناتك ومركبتك من تبويب الطلبات." else "No vehicle registered yet. Complete registration from the Orders tab.",
            style = MaterialTheme.typography.bodySmall,
            color = LocalHassaColors.current.textSecondary,
          )
          Spacer(Modifier.height(HassaSpacing.md))
          HassaPrimaryButton(
            text = if (isAr) "الذهاب لتسجيل المركبة" else "Register Vehicle",
            onClick = onGoRegister,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      } else {
        val vt = VehicleType.fromRaw(profile.vehicleType)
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
        when (ticketsState) {
          is UiState.Loading -> {
            Spacer(Modifier.height(8.dp))
            HassaSkeletonList(count = 1)
          }
          is UiState.Error -> {
            Spacer(Modifier.height(8.dp))
            HassaErrorState("تعذر تحميل التذاكر", ticketsState.message, onRetry = onRetry)
          }
          is UiState.Success -> {
            if (ticketsState.data.isNotEmpty()) {
              Spacer(Modifier.height(8.dp))
              ticketsState.data.forEach { t ->
                Text("• ${t.subject} (${formatTicketStatus(t.status, isAr)})", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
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
