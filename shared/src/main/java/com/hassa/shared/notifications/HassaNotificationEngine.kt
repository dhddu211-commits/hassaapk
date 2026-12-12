package com.hassa.shared.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hassa.shared.R
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.CustomRequestStatus
import com.hassa.shared.core.HassaAppTarget
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.formatSettlementStatus
import com.hassa.shared.core.formatTicketStatus
import com.hassa.shared.designsystem.BadgeTone
import com.hassa.shared.designsystem.HassaCard
import com.hassa.shared.designsystem.HassaPalette
import com.hassa.shared.designsystem.HassaPrimaryButton
import com.hassa.shared.designsystem.HassaSpacing
import com.hassa.shared.designsystem.HassaStatusBadge
import com.hassa.shared.designsystem.LocalHassaColors
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NotificationCategory {
  ORDER,
  DISPATCH,
  CUSTOM_REQUEST,
  APPROVAL,
  SUPPORT,
  FINANCE,
}

data class HassaInAppNotification(
  val id: String,
  val title: String,
  val body: String,
  val category: NotificationCategory,
  val timestampMs: Long = System.currentTimeMillis(),
  val read: Boolean = false,
)

object HassaAndroidNotificationBridge {
  const val CHANNEL_ORDERS = "hassa_orders"
  const val CHANNEL_APPROVALS = "hassa_approvals"
  const val CHANNEL_SUPPORT = "hassa_support"

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channels = listOf(
      NotificationChannel(
        CHANNEL_ORDERS,
        "تحديثات الطلبات والتوصيل",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "إشعارات مباشرة لحالة الطلبات وحركة الكابتن في نينوى"
        enableVibration(true)
      },
      NotificationChannel(
        CHANNEL_APPROVALS,
        "الاعتمادات والتسويات",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "إشعارات اعتماد المتاجر والكباتن والتسويات المالية"
      },
      NotificationChannel(
        CHANNEL_SUPPORT,
        "الدعم والطلبات الخاصة",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "تحديثات عروض الأسعار وتذاكر الدعم الفني"
      },
    )
    manager.createNotificationChannels(channels)
  }

  private fun channelIdFor(category: NotificationCategory): String = when (category) {
    NotificationCategory.ORDER, NotificationCategory.DISPATCH -> CHANNEL_ORDERS
    NotificationCategory.APPROVAL, NotificationCategory.FINANCE -> CHANNEL_APPROVALS
    NotificationCategory.CUSTOM_REQUEST, NotificationCategory.SUPPORT -> CHANNEL_SUPPORT
  }

  fun postSystemNotification(context: Context, notification: HassaInAppNotification) {
    if (!hasNotificationPermission(context)) return
    runCatching {
      ensureChannels(context)
      val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
      val pendingIntent = if (launchIntent != null) {
        PendingIntent.getActivity(
          context,
          notification.id.hashCode(),
          launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      } else null

      val largeBitmap = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.img_hassa_brand_logo)
      }.getOrNull()

      val builder = NotificationCompat.Builder(context, channelIdFor(notification.category))
        .setSmallIcon(R.drawable.ic_hassa_notif)
        .setContentTitle(notification.title)
        .setContentText(notification.body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
        .setColor(0xFFFFC801.toInt())
        .setAutoCancel(true)
        .setPriority(
          if (notification.category == NotificationCategory.ORDER || notification.category == NotificationCategory.DISPATCH) {
            NotificationCompat.PRIORITY_HIGH
          } else {
            NotificationCompat.PRIORITY_DEFAULT
          },
        )
      if (largeBitmap != null) {
        builder.setLargeIcon(largeBitmap)
      }
      if (pendingIntent != null) {
        builder.setContentIntent(pendingIntent)
      }
      @Suppress("MissingPermission")
      NotificationManagerCompat.from(context).notify(notification.id.hashCode(), builder.build())
    }
  }
}

class HassaNotificationFeedTracker(
  private val appTarget: HassaAppTarget,
  private val isAr: Boolean = true,
) {
  private val _notifications = MutableStateFlow<List<HassaInAppNotification>>(emptyList())
  val notifications: StateFlow<List<HassaInAppNotification>> = _notifications.asStateFlow()

  private var customerOrdersSeeded = false
  private val customerOrderStatuses = mutableMapOf<String, String>()
  private val customerOrderPaymentConfirmed = mutableMapOf<String, Boolean>()
  private var customerCustomSeeded = false
  private val customerCustomStatuses = mutableMapOf<String, String>()
  private var customerTicketsSeeded = false
  private val customerTicketStatuses = mutableMapOf<String, String>()
  private var customerStoresSeeded = false
  private val customerStoreSubStatuses = mutableMapOf<String, String>()
  private var customerSubsSeeded = false
  private val customerSubStatuses = mutableMapOf<String, String>()

  private var captainApprovalBaseline: String? = null
  private var captainOpenSeeded = false
  private val captainOpenIds = mutableSetOf<String>()
  private var captainOrdersSeeded = false
  private val captainOrderStatuses = mutableMapOf<String, String>()
  private var captainSettlementsSeeded = false
  private val captainSettlementStatuses = mutableMapOf<String, String>()

  private var merchantStoresSeeded = false
  private val merchantStoreApprovals = mutableMapOf<String, String>()
  private val merchantStoreSubStatuses = mutableMapOf<String, String>()
  private var merchantSubsSeeded = false
  private val merchantSubStatuses = mutableMapOf<String, String>()
  private var merchantOrdersSeeded = false
  private val merchantOrderStatuses = mutableMapOf<String, String>()
  private var merchantSettlementsSeeded = false
  private val merchantSettlementStatuses = mutableMapOf<String, String>()

  private var adminOrdersSeeded = false
  private val adminOrderIds = mutableSetOf<String>()
  private var adminManualOrdersSeeded = false
  private val adminManualOrderPayIds = mutableSetOf<String>()
  private var adminMerchantsSeeded = false
  private val adminPendingMerchantIds = mutableSetOf<String>()
  private var adminSubsSeeded = false
  private val adminPendingSubIds = mutableSetOf<String>()
  private var adminCaptainsSeeded = false
  private val adminPendingCaptainIds = mutableSetOf<String>()
  private var adminCustomSeeded = false
  private val adminSubmittedCustomIds = mutableSetOf<String>()
  private var adminTicketsSeeded = false
  private val adminOpenTicketIds = mutableSetOf<String>()

  private fun appendNotification(
    context: Context?,
    notification: HassaInAppNotification,
    postToOs: Boolean,
  ) {
    val current = _notifications.value
    if (current.any { it.id == notification.id && it.body == notification.body }) return
    val nextList = (listOf(notification) + current.filterNot { it.id == notification.id }).take(40)
    _notifications.value = nextList
    if (postToOs && context != null) {
      HassaAndroidNotificationBridge.postSystemNotification(context, notification)
    }
  }

  fun markAllRead() {
    _notifications.value = _notifications.value.map { it.copy(read = true) }
  }

  fun clearAll() {
    _notifications.value = emptyList()
  }

  fun onCustomerStateUpdated(
    context: Context?,
    orders: List<HassaOrder>,
    customRequests: List<CustomRequest>,
    tickets: List<SupportTicket>,
    myStores: List<MerchantStore> = emptyList(),
    mySubscriptions: List<MerchantSubscriptionPayment> = emptyList(),
  ) {
    if (!customerOrdersSeeded) {
      orders.forEach { order ->
        if (order.id.isNotBlank()) {
          customerOrderStatuses[order.id] = order.status
          customerOrderPaymentConfirmed[order.id] = order.paymentConfirmedByAdmin
        }
      }
      val activeOrder = orders.firstOrNull {
        OrderStatus.fromRaw(it.status) !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REJECTED)
      }
      if (activeOrder != null) {
        val st = OrderStatus.fromRaw(activeOrder.status)
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "cust_active_${activeOrder.id}",
            title = if (isAr) "طلبك قيد المتابعة — ${activeOrder.merchantName}" else "Active Order — ${activeOrder.merchantName}",
            body = if (isAr) "الحالة الحالية: ${st.labelAr}" else "Status: ${st.labelEn}",
            category = NotificationCategory.ORDER,
          ),
          postToOs = false,
        )
      }
      customerOrdersSeeded = true
    } else {
      orders.forEach { order ->
        val id = order.id
        if (id.isBlank()) return@forEach
        val prev = customerOrderStatuses[id]
        if (prev != order.status) {
          customerOrderStatuses[id] = order.status
          val st = OrderStatus.fromRaw(order.status)
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_order_${id}_${order.status}",
              title = if (isAr) "تحديث الطلب • ${order.merchantName}" else "Order Update • ${order.merchantName}",
              body = if (isAr) st.labelAr else st.labelEn,
              category = NotificationCategory.ORDER,
            ),
            postToOs = prev != null || order.status != OrderStatus.CREATED.name,
          )
        }
        val prevPayConfirmed = customerOrderPaymentConfirmed[id] ?: false
        if (!prevPayConfirmed && order.paymentConfirmedByAdmin) {
          customerOrderPaymentConfirmed[id] = true
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_order_pay_$id",
              title = if (isAr) "تم تأكيد الحوالة اليدوية • ${order.merchantName}" else "Manual Transfer Confirmed • ${order.merchantName}",
              body = order.paymentAdminNote.ifBlank {
                if (isAr) "الإدارة راجعت صورة الوصل وأكدت استلام المبلغ يدوياً" else "Admin verified your transfer receipt manually"
              },
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        } else {
          customerOrderPaymentConfirmed[id] = order.paymentConfirmedByAdmin
        }
      }
    }

    if (!customerCustomSeeded) {
      customRequests.forEach { req ->
        if (req.id.isNotBlank()) customerCustomStatuses[req.id] = req.status
      }
      customRequests.firstOrNull { it.status == CustomRequestStatus.QUOTED.name }?.let { quoted ->
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "cust_quote_${quoted.id}",
            title = if (isAr) "عرض سعر جاهز لطلبك الخاص" else "Custom Request Quote Ready",
            body = quoted.description.take(90),
            category = NotificationCategory.CUSTOM_REQUEST,
          ),
          postToOs = false,
        )
      }
      customerCustomSeeded = true
    } else {
      customRequests.forEach { req ->
        if (req.id.isBlank()) return@forEach
        val prev = customerCustomStatuses[req.id]
        if (prev != req.status) {
          customerCustomStatuses[req.id] = req.status
          val st = CustomRequestStatus.fromRaw(req.status)
          val priceNote = if (req.status == CustomRequestStatus.QUOTED.name && req.quotedPriceIqd != null) {
            " • ${HassaPricingEngine.formatIqd(req.quotedPriceIqd + (req.quotedDeliveryFeeIqd ?: 0L), isAr)}"
          } else ""
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_req_${req.id}_${req.status}",
              title = if (isAr) "الطلب الخاص: ${st.labelAr}" else "Custom Request: ${st.labelEn}",
              body = "${req.description.take(70)}$priceNote",
              category = NotificationCategory.CUSTOM_REQUEST,
            ),
            postToOs = prev != null,
          )
        }
      }
    }

    if (!customerTicketsSeeded) {
      tickets.forEach { t -> if (t.id.isNotBlank()) customerTicketStatuses[t.id] = t.status }
      customerTicketsSeeded = true
    } else {
      tickets.forEach { t ->
        if (t.id.isBlank()) return@forEach
        val prev = customerTicketStatuses[t.id]
        if (prev != null && prev != t.status) {
          customerTicketStatuses[t.id] = t.status
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_ticket_${t.id}_${t.status}",
              title = if (isAr) "رد الدعم الفني: ${t.subject}" else "Support Update: ${t.subject}",
              body = t.resolutionNote.ifBlank { formatTicketStatus(t.status, isAr) },
              category = NotificationCategory.SUPPORT,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!customerStoresSeeded) {
      myStores.forEach { s ->
        if (s.id.isNotBlank()) customerStoreSubStatuses[s.id] = HassaSubscriptionEngine.effectiveStatus(s).name
      }
      customerStoresSeeded = true
    } else {
      myStores.forEach { store ->
        if (store.id.isBlank()) return@forEach
        val effSub = HassaSubscriptionEngine.effectiveStatus(store).name
        val prevSub = customerStoreSubStatuses[store.id]
        if (prevSub != null && prevSub != effSub) {
          customerStoreSubStatuses[store.id] = effSub
          val codePart = store.subscriptionConfirmationCode.takeIf { it.isNotBlank() && effSub == MerchantSubscriptionStatus.ACTIVE.name }
            ?.let { if (isAr) " • كود التفعيل: $it" else " • Code: $it" }.orEmpty()
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_store_${store.id}_$effSub",
              title = if (isAr) "تحديث تفعيل متجرك (${store.storeName})" else "Store Activation Update (${store.storeName})",
              body = (if (isAr) MerchantSubscriptionStatus.fromRaw(effSub).labelAr else MerchantSubscriptionStatus.fromRaw(effSub).labelEn) + codePart,
              category = NotificationCategory.APPROVAL,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!customerSubsSeeded) {
      mySubscriptions.forEach { if (it.id.isNotBlank()) customerSubStatuses[it.id] = it.status }
      customerSubsSeeded = true
    } else {
      mySubscriptions.forEach { sub ->
        if (sub.id.isBlank()) return@forEach
        val prev = customerSubStatuses[sub.id]
        if (prev != sub.status && (sub.status == "APPROVED" || sub.status == "REJECTED")) {
          customerSubStatuses[sub.id] = sub.status
          val codePart = sub.confirmationCode.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cust_sub_${sub.id}_${sub.status}",
              title = if (sub.status == "APPROVED") {
                if (isAr) "الإدارة فعّلت متجرك بناءً على صورة الوصل!" else "Admin Activated Your Store!"
              } else {
                if (isAr) "يرجى مراجعة صورة وصل تفعيل المتجر" else "Store Activation Receipt Needs Review"
              },
              body = if (sub.status == "APPROVED") {
                "${sub.storeName}$codePart"
              } else {
                sub.adminNote.ifBlank { if (isAr) "أعد رفع صورة واضحة للوصل" else "Please re-upload receipt proof" }
              },
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }
  }

  fun onCaptainStateUpdated(
    context: Context?,
    profile: CaptainProfile?,
    openOrders: List<HassaOrder>,
    myOrders: List<HassaOrder>,
    settlements: List<SettlementRecord>,
  ) {
    if (profile != null) {
      val prevApproval = captainApprovalBaseline
      if (prevApproval == null) {
        captainApprovalBaseline = profile.approvalStatus
      } else if (prevApproval != profile.approvalStatus) {
        captainApprovalBaseline = profile.approvalStatus
        val st = ApprovalStatus.fromRaw(profile.approvalStatus)
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "cap_approval_${profile.approvalStatus}",
            title = if (isAr) "تحديث حالة حساب الكابتن" else "Captain Account Status",
            body = st.labelAr,
            category = NotificationCategory.APPROVAL,
          ),
          postToOs = true,
        )
      }
    }

    if (!captainOpenSeeded) {
      openOrders.forEach { if (it.id.isNotBlank()) captainOpenIds.add(it.id) }
      if (openOrders.isNotEmpty()) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "cap_open_initial_${openOrders.size}",
            title = if (isAr) "${openOrders.size} طلب متاح للتوصيل الآن" else "${openOrders.size} Open Dispatch Orders",
            body = if (isAr) "افتح تبويب الطلبات لقبول التوصيلات في نينوى" else "Open Orders tab to claim deliveries",
            category = NotificationCategory.DISPATCH,
          ),
          postToOs = false,
        )
      }
      captainOpenSeeded = true
    } else {
      openOrders.forEach { order ->
        if (order.id.isNotBlank() && captainOpenIds.add(order.id)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cap_dispatch_${order.id}",
              title = if (isAr) "طلب توصيل جديد متاح!" else "New Delivery Available!",
              body = "${order.merchantName} • ${NinevehZone.fromId(order.zoneId).nameAr} • ${HassaPricingEngine.formatIqd(order.captainEarningIqd, isAr)}",
              category = NotificationCategory.DISPATCH,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!captainOrdersSeeded) {
      myOrders.forEach { if (it.id.isNotBlank()) captainOrderStatuses[it.id] = it.status }
      captainOrdersSeeded = true
    } else {
      myOrders.forEach { order ->
        if (order.id.isBlank()) return@forEach
        val prev = captainOrderStatuses[order.id]
        if (prev != order.status) {
          captainOrderStatuses[order.id] = order.status
          val st = OrderStatus.fromRaw(order.status)
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cap_my_order_${order.id}_${order.status}",
              title = if (isAr) "مهمة التوصيل • ${order.merchantName}" else "Delivery Task • ${order.merchantName}",
              body = if (isAr) st.labelAr else st.labelEn,
              category = NotificationCategory.ORDER,
            ),
            postToOs = prev == null || order.status == OrderStatus.CANCELLED.name,
          )
        }
      }
    }

    if (!captainSettlementsSeeded) {
      settlements.forEach { if (it.id.isNotBlank()) captainSettlementStatuses[it.id] = it.status }
      captainSettlementsSeeded = true
    } else {
      settlements.forEach { s ->
        if (s.id.isBlank()) return@forEach
        val prev = captainSettlementStatuses[s.id]
        if (prev != s.status) {
          captainSettlementStatuses[s.id] = s.status
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "cap_settle_${s.id}_${s.status}",
              title = if (isAr) "تحديث المستحقات المالية" else "Settlement Update",
              body = "${HassaPricingEngine.formatIqd(s.netPayoutIqd, isAr)} • ${formatSettlementStatus(s.status, isAr)}",
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }
  }

  fun onMerchantStateUpdated(
    context: Context?,
    stores: List<MerchantStore>,
    orders: List<HassaOrder>,
    settlements: List<SettlementRecord>,
    subscriptions: List<MerchantSubscriptionPayment> = emptyList(),
  ) {
    if (!merchantStoresSeeded) {
      stores.forEach {
        if (it.id.isNotBlank()) {
          merchantStoreApprovals[it.id] = it.approvalStatus
          val effSub = HassaSubscriptionEngine.effectiveStatus(it)
          merchantStoreSubStatuses[it.id] = effSub.name
          if (effSub == MerchantSubscriptionStatus.EXPIRED || effSub == MerchantSubscriptionStatus.UNPAID || effSub == MerchantSubscriptionStatus.REJECTED) {
            appendNotification(
              context = context,
              notification = HassaInAppNotification(
                id = "mer_sub_due_${it.id}_${effSub.name}",
                title = if (isAr) "تنبيه الاشتراك الشهري (${it.storeName})" else "Monthly Subscription Required",
                body = if (isAr) "يرجى تحويل ${HassaPricingEngine.formatIqd(HassaSubscriptionConfig.MONTHLY_FEE_IQD, true)} إلى ماستركارد ${HassaSubscriptionConfig.MASTERCARD_NUMBER} لتفعيل أو تجديد المتجر" else "Transfer 10,000 IQD to MasterCard ${HassaSubscriptionConfig.MASTERCARD_NUMBER} to activate",
                category = NotificationCategory.FINANCE,
              ),
              postToOs = false,
            )
          } else if (HassaSubscriptionEngine.isRenewalDueSoon(it)) {
            val days = HassaSubscriptionEngine.daysRemaining(it)
            appendNotification(
              context = context,
              notification = HassaInAppNotification(
                id = "mer_sub_soon_${it.id}_$days",
                title = if (isAr) "قرب موعد تجديد الاشتراك الشهري" else "Subscription Renewal Soon",
                body = if (isAr) "متبقي $days أيام على انتهاء اشتراك ${it.storeName} (10,000 د.ع)" else "$days days left for monthly renewal",
                category = NotificationCategory.FINANCE,
              ),
              postToOs = true,
            )
          }
        }
      }
      merchantStoresSeeded = true
    } else {
      stores.forEach { store ->
        if (store.id.isBlank()) return@forEach
        val prev = merchantStoreApprovals[store.id]
        if (prev != null && prev != store.approvalStatus) {
          merchantStoreApprovals[store.id] = store.approvalStatus
          val st = ApprovalStatus.fromRaw(store.approvalStatus)
          val extraNote = store.subscriptionNote.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "mer_approval_${store.id}_${store.approvalStatus}",
              title = if (isAr) "حالة اعتماد المتجر (${store.storeName})" else "Store Status (${store.storeName})",
              body = "${st.labelAr}$extraNote",
              category = NotificationCategory.APPROVAL,
            ),
            postToOs = true,
          )
        }
        val effSub = HassaSubscriptionEngine.effectiveStatus(store)
        val prevSub = merchantStoreSubStatuses[store.id]
        if (prevSub != null && prevSub != effSub.name) {
          merchantStoreSubStatuses[store.id] = effSub.name
          val codePart = store.subscriptionConfirmationCode.takeIf { it.isNotBlank() && effSub == MerchantSubscriptionStatus.ACTIVE }
            ?.let { if (isAr) " • كود التفعيل: $it" else " • Code: $it" }.orEmpty()
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "mer_sub_status_${store.id}_${effSub.name}",
              title = if (isAr) "تحديث اشتراك المتجر (${store.storeName})" else "Subscription Update",
              body = (if (isAr) effSub.labelAr else effSub.labelEn) + codePart,
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!merchantSubsSeeded) {
      subscriptions.forEach { if (it.id.isNotBlank()) merchantSubStatuses[it.id] = it.status }
      merchantSubsSeeded = true
    } else {
      subscriptions.forEach { sub ->
        if (sub.id.isBlank()) return@forEach
        val prev = merchantSubStatuses[sub.id]
        if (prev != sub.status && (sub.status == "APPROVED" || sub.status == "REJECTED")) {
          merchantSubStatuses[sub.id] = sub.status
          val codeBadge = sub.confirmationCode.takeIf { it.isNotBlank() }
            ?.let { if (isAr) " • كود التفعيل: $it" else " • Code: $it" }.orEmpty()
          val imgNote = if (sub.adminReceiptImageUrl.isNotBlank()) {
            if (isAr) " (مرفقة صورة التأكيد)" else " (Confirmation receipt attached)"
          } else ""
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "mer_sub_pay_${sub.id}_${sub.status}",
              title = if (sub.status == "APPROVED") {
                if (isAr) "تم تأكيد الدفع وتفعيل المتجر (30 يوماً)" else "Monthly Subscription Activated"
              } else {
                if (isAr) "تعذر توثيق حوالة الاشتراك" else "Subscription Payment Rejected"
              },
              body = if (sub.status == "APPROVED") {
                if (isAr) {
                  "تم تأكيد ${HassaPricingEngine.formatIqd(sub.amountIqd, true)} (${sub.storeName})$codeBadge$imgNote"
                } else {
                  "10,000 IQD confirmed$codeBadge$imgNote"
                }
              } else {
                sub.adminNote.ifBlank { if (isAr) "يرجى إعادة التحقق من رقم المرجع وصورة الوصل" else "Please recheck transfer reference and receipt" }
              },
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!merchantOrdersSeeded) {
      orders.forEach { if (it.id.isNotBlank()) merchantOrderStatuses[it.id] = it.status }
      val pendingNew = orders.count { it.status == OrderStatus.CREATED.name }
      if (pendingNew > 0) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "mer_pending_init_$pendingNew",
            title = if (isAr) "$pendingNew طلب بانتظار موافقتك" else "$pendingNew Pending Orders",
            body = if (isAr) "راجع تبويب الطلبات لتأكيد الطلبات الجديدة" else "Review incoming orders",
            category = NotificationCategory.ORDER,
          ),
          postToOs = false,
        )
      }
      merchantOrdersSeeded = true
    } else {
      orders.forEach { order ->
        if (order.id.isBlank()) return@forEach
        val prev = merchantOrderStatuses[order.id]
        if (prev != order.status) {
          merchantOrderStatuses[order.id] = order.status
          val st = OrderStatus.fromRaw(order.status)
          val isNewOrder = prev == null && order.status == OrderStatus.CREATED.name
          val isDispatchOrDeliveryEvent = order.status in listOf(
            OrderStatus.CAPTAIN_ASSIGNED.name,
            OrderStatus.CAPTAIN_PICKED_UP.name,
            OrderStatus.DELIVERED.name,
            OrderStatus.CANCELLED.name,
          )
          if (isNewOrder || isDispatchOrDeliveryEvent) {
            appendNotification(
              context = context,
              notification = HassaInAppNotification(
                id = "mer_order_${order.id}_${order.status}",
                title = if (isNewOrder) {
                  if (isAr) "طلب جديد من ${order.customerName}!" else "New order from ${order.customerName}!"
                } else {
                  if (isAr) "تحديث توصيل الطلب" else "Order Delivery Update"
                },
                body = if (isNewOrder) {
                  "${order.itemsSummary.take(65)} • ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}"
                } else {
                  "${order.customerName} • ${st.labelAr}"
                },
                category = NotificationCategory.ORDER,
              ),
              postToOs = true,
            )
          }
        }
      }
    }

    if (!merchantSettlementsSeeded) {
      settlements.forEach { if (it.id.isNotBlank()) merchantSettlementStatuses[it.id] = it.status }
      merchantSettlementsSeeded = true
    } else {
      settlements.forEach { s ->
        if (s.id.isBlank()) return@forEach
        val prev = merchantSettlementStatuses[s.id]
        if (prev != s.status) {
          merchantSettlementStatuses[s.id] = s.status
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "mer_settle_${s.id}_${s.status}",
              title = if (isAr) "إشعار تسوية مالية للمتجر" else "Store Settlement Update",
              body = "${HassaPricingEngine.formatIqd(s.netPayoutIqd, isAr)} • ${formatSettlementStatus(s.status, isAr)}",
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }
  }

  fun onAdminStateUpdated(
    context: Context?,
    orders: List<HassaOrder>,
    merchants: List<MerchantStore>,
    captains: List<CaptainProfile>,
    customRequests: List<CustomRequest>,
    tickets: List<SupportTicket>,
    subscriptions: List<MerchantSubscriptionPayment> = emptyList(),
  ) {
    if (!adminOrdersSeeded) {
      orders.forEach { if (it.id.isNotBlank()) adminOrderIds.add(it.id) }
      adminOrdersSeeded = true
    } else {
      orders.forEach { order ->
        if (order.id.isNotBlank() && adminOrderIds.add(order.id)) {
          val manualSuffix = if (PaymentMethod.fromRaw(order.paymentMethod).isManualTransfer() && order.paymentReceiptUrl.isNotBlank()) {
            if (isAr) " • مرفق وصل تحويل يدوي" else " • Manual receipt attached"
          } else ""
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_order_${order.id}",
              title = if (isAr) "طلب جديد في المنظومة" else "New Platform Order",
              body = "${order.merchantName} ← ${order.customerName} (${HassaPricingEngine.formatIqd(order.totalIqd, isAr)})$manualSuffix",
              category = NotificationCategory.ORDER,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminManualOrdersSeeded) {
      orders.filter {
        PaymentMethod.fromRaw(it.paymentMethod).isManualTransfer() && !it.paymentConfirmedByAdmin && it.paymentReceiptUrl.isNotBlank()
      }.forEach { if (it.id.isNotBlank()) adminManualOrderPayIds.add(it.id) }
      if (adminManualOrderPayIds.isNotEmpty()) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "adm_order_pay_init_${adminManualOrderPayIds.size}",
            title = if (isAr) "${adminManualOrderPayIds.size} طلبات بدفع يدوي بانتظار التأكيد" else "${adminManualOrderPayIds.size} Manual Transfer Orders Pending",
            body = if (isAr) "راجع صور وصولات الزبائن في تبويب الطلبات للتأكيد اليدوي" else "Review customer transfer receipts in Orders tab",
            category = NotificationCategory.FINANCE,
          ),
          postToOs = false,
        )
      }
      adminManualOrdersSeeded = true
    } else {
      orders.filter {
        PaymentMethod.fromRaw(it.paymentMethod).isManualTransfer() && !it.paymentConfirmedByAdmin && it.paymentReceiptUrl.isNotBlank()
      }.forEach { order ->
        if (order.id.isNotBlank() && adminManualOrderPayIds.add(order.id)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_order_pay_${order.id}",
              title = if (isAr) "وصل دفع يدوي جديد من الزبون" else "New Manual Payment Receipt",
              body = "${order.customerName} • ${order.merchantName} • ${HassaPricingEngine.formatIqd(order.totalIqd, isAr)}",
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminMerchantsSeeded) {
      merchants.filter { it.approvalStatus == ApprovalStatus.PENDING.name }
        .forEach { if (it.id.isNotBlank()) adminPendingMerchantIds.add(it.id) }
      if (adminPendingMerchantIds.isNotEmpty()) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "adm_mer_pending_init",
            title = if (isAr) "${adminPendingMerchantIds.size} متاجر بانتظار الاعتماد" else "${adminPendingMerchantIds.size} Pending Stores",
            body = if (isAr) "راجع قسم العمليات لاعتماد المتاجر الجديدة" else "Review pending merchant stores",
            category = NotificationCategory.APPROVAL,
          ),
          postToOs = false,
        )
      }
      adminMerchantsSeeded = true
    } else {
      merchants.filter { it.approvalStatus == ApprovalStatus.PENDING.name }.forEach { store ->
        if (store.id.isNotBlank() && adminPendingMerchantIds.add(store.id)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_mer_${store.id}",
              title = if (isAr) "طلب تسجيل متجر جديد" else "New Store Registration",
              body = "${store.storeName} • ${NinevehZone.fromId(store.zoneId).nameAr}",
              category = NotificationCategory.APPROVAL,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminSubsSeeded) {
      subscriptions.filter { it.status == "PENDING_VERIFICATION" }
        .forEach { if (it.id.isNotBlank()) adminPendingSubIds.add(it.id) }
      if (adminPendingSubIds.isNotEmpty()) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "adm_sub_pending_init",
            title = if (isAr) "${adminPendingSubIds.size} اشتراكات تجار بانتظار التأكيد" else "${adminPendingSubIds.size} Pending Subscriptions",
            body = if (isAr) "راجع حوالات الماستركارد (${HassaSubscriptionConfig.MASTERCARD_NUMBER}) بقيمة 10,000 د.ع" else "Verify MasterCard 10,000 IQD transfers",
            category = NotificationCategory.FINANCE,
          ),
          postToOs = false,
        )
      }
      adminSubsSeeded = true
    } else {
      subscriptions.filter { it.status == "PENDING_VERIFICATION" }.forEach { sub ->
        if (sub.id.isNotBlank() && adminPendingSubIds.add(sub.id)) {
          val codePart = sub.paymentCode.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
          val receiptTag = if (sub.receiptImageUrl.isNotBlank()) {
            if (isAr) " • صورة الوصل مرفقة" else " • Receipt photo attached"
          } else ""
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_sub_${sub.id}",
              title = if (isAr) "حوالة اشتراك تاجر جديدة (10,000 د.ع)" else "New Merchant Subscription Payment",
              body = "${sub.storeName}$codePart • مرجع: ${sub.transferReference}$receiptTag",
              category = NotificationCategory.FINANCE,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminCaptainsSeeded) {
      captains.filter { it.approvalStatus == ApprovalStatus.PENDING.name }
        .forEach { if (it.uid.isNotBlank()) adminPendingCaptainIds.add(it.uid) }
      if (adminPendingCaptainIds.isNotEmpty()) {
        appendNotification(
          context = context,
          notification = HassaInAppNotification(
            id = "adm_cap_pending_init",
            title = if (isAr) "${adminPendingCaptainIds.size} كباتن بانتظار الاعتماد" else "${adminPendingCaptainIds.size} Pending Captains",
            body = if (isAr) "راجع قسم الكباتن لاعتماد المركبات" else "Review pending captains",
            category = NotificationCategory.APPROVAL,
          ),
          postToOs = false,
        )
      }
      adminCaptainsSeeded = true
    } else {
      captains.filter { it.approvalStatus == ApprovalStatus.PENDING.name }.forEach { cap ->
        if (cap.uid.isNotBlank() && adminPendingCaptainIds.add(cap.uid)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_cap_${cap.uid}",
              title = if (isAr) "طلب انضمام كابتن جديد" else "New Captain Registration",
              body = "${cap.fullName} • ${NinevehZone.fromId(cap.zoneId).nameAr}",
              category = NotificationCategory.APPROVAL,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminCustomSeeded) {
      customRequests.filter { it.status == CustomRequestStatus.SUBMITTED.name }
        .forEach { if (it.id.isNotBlank()) adminSubmittedCustomIds.add(it.id) }
      adminCustomSeeded = true
    } else {
      customRequests.filter { it.status == CustomRequestStatus.SUBMITTED.name }.forEach { req ->
        if (req.id.isNotBlank() && adminSubmittedCustomIds.add(req.id)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_custom_${req.id}",
              title = if (isAr) "طلب خاص جديد بانتظار التسعير" else "New Custom Request",
              body = "${req.customerName}: ${req.description.take(75)}",
              category = NotificationCategory.CUSTOM_REQUEST,
            ),
            postToOs = true,
          )
        }
      }
    }

    if (!adminTicketsSeeded) {
      tickets.filter { it.status == "OPEN" }
        .forEach { if (it.id.isNotBlank()) adminOpenTicketIds.add(it.id) }
      adminTicketsSeeded = true
    } else {
      tickets.filter { it.status == "OPEN" }.forEach { t ->
        if (t.id.isNotBlank() && adminOpenTicketIds.add(t.id)) {
          appendNotification(
            context = context,
            notification = HassaInAppNotification(
              id = "adm_ticket_${t.id}",
              title = if (isAr) "تذكرة دعم فني جديدة" else "New Support Ticket",
              body = "${t.authorName}: ${t.subject}",
              category = NotificationCategory.SUPPORT,
            ),
            postToOs = true,
          )
        }
      }
    }
  }

  val targetName: String get() = appTarget.titleAr
}

@Composable
fun HassaNotificationPermissionEffect() {
  val context = LocalContext.current
  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { /* handled smoothly; UI sheet also reflects current permission */ }

  LaunchedEffect(Unit) {
    HassaAndroidNotificationBridge.ensureChannels(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !HassaAndroidNotificationBridge.hasNotificationPermission(context)
    ) {
      launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }
}

@Composable
fun HassaNotificationBellButton(
  unreadCount: Int,
  isAr: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier.testTag("notifications_bell_button"),
  ) {
    BadgedBox(
      badge = {
        if (unreadCount > 0) {
          Badge(containerColor = HassaPalette.PrimaryYellow, contentColor = HassaPalette.Navy) {
            Text(if (unreadCount > 99) "99+" else "$unreadCount")
          }
        }
      },
    ) {
      Icon(
        imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
        contentDescription = if (isAr) "الإشعارات" else "Notifications",
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HassaNotificationCenterSheet(
  notifications: List<HassaInAppNotification>,
  isAr: Boolean,
  onMarkAllRead: () -> Unit,
  onClearAll: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val colors = LocalHassaColors.current
  var hasPermission by remember { mutableStateOf(HassaAndroidNotificationBridge.hasNotificationPermission(context)) }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = HassaSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Notifications, contentDescription = null, tint = colors.secondaryTextAccessible)
          Text(
            text = if (isAr) "مركز الإشعارات" else "Notifications",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (notifications.any { !it.read }) {
            TextButton(onClick = onMarkAllRead) {
              Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isAr) "قرأت الكل" else "Read All")
            }
          }
          if (notifications.isNotEmpty()) {
            TextButton(onClick = onClearAll) {
              Text(if (isAr) "مسح" else "Clear", color = colors.textSecondary)
            }
          }
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
        HassaCard(containerColor = HassaPalette.PrimaryYellow.copy(alpha = 0.14f)) {
          Text(
            text = if (isAr) "فعّل إشعارات الجهاز لاستلام تنبيهات الطلبات والكابتن فوراً" else "Enable device notifications for instant order updates",
            style = MaterialTheme.typography.bodySmall,
          )
          Spacer(Modifier.height(HassaSpacing.sm))
          HassaPrimaryButton(
            text = if (isAr) "تفعيل الإشعارات" else "Enable Notifications",
            modifier = Modifier.fillMaxWidth(),
            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          )
        }
      }

      HorizontalDivider()

      if (notifications.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HassaSpacing.xl),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            Icons.Default.NotificationsNone,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(44.dp),
          )
          Spacer(Modifier.height(HassaSpacing.sm))
          Text(
            text = if (isAr) "لا توجد إشعارات جديدة حالياً" else "No notifications yet",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
          )
          Text(
            text = if (isAr) "ستصلك التنبيهات المباشرة فور تغير حالة الطلبات أو العروض." else "Live updates appear here automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(vertical = HassaSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(HassaSpacing.sm),
          modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
        ) {
          items(notifications, key = { it.id }) { item ->
            val icon = when (item.category) {
              NotificationCategory.ORDER -> Icons.Default.ReceiptLong
              NotificationCategory.DISPATCH -> Icons.Default.DeliveryDining
              NotificationCategory.CUSTOM_REQUEST -> Icons.Default.ShoppingBag
              NotificationCategory.APPROVAL -> Icons.Default.Verified
              NotificationCategory.SUPPORT -> Icons.Default.SupportAgent
              NotificationCategory.FINANCE -> Icons.Default.AccountBalanceWallet
            }
            HassaCard(
              containerColor = if (!item.read) HassaPalette.PrimaryYellow.copy(alpha = 0.08f) else colors.surface,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  color = HassaPalette.PrimaryYellow.copy(alpha = 0.22f),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondaryTextAccessible,
                    modifier = Modifier.padding(8.dp).size(20.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (!item.read) {
                      Surface(
                        color = colors.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(8.dp),
                      ) {}
                    }
                  }
                  Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(4.dp))
                  HassaStatusBadge(
                    text = formatRelativeTimestamp(item.timestampMs, isAr),
                    tone = BadgeTone.NEUTRAL,
                  )
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(HassaSpacing.lg))
    }
  }
}

private fun formatRelativeTimestamp(timestampMs: Long, isAr: Boolean): String {
  val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
  return when {
    diffSec < 60L -> if (isAr) "الآن" else "Just now"
    diffSec < 3600L -> {
      val mins = diffSec / 60L
      if (isAr) "منذ $mins دقيقة" else "${mins}m ago"
    }
    diffSec < 86_400L -> {
      val hrs = diffSec / 3600L
      if (isAr) "منذ $hrs ساعة" else "${hrs}h ago"
    }
    else -> {
      val days = diffSec / 86_400L
      if (isAr) "منذ $days يوم" else "${days}d ago"
    }
  }
}
