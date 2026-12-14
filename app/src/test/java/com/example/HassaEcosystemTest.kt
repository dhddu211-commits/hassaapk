package com.example

import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.HassaPermission
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.HassaValidation
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.MerchantStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HassaEcosystemTest {

  @Test
  fun ninevehPricingEngineCalculatesTotalsAndSharesAccurately() {
    val pricing = HassaPricingEngine.calculateOrderPricing(
      subtotalIqd = 20_000L,
      zone = NinevehZone.QAYYARAH,
      distanceKm = 4.0,
      couponDiscountPercent = 10,
      commissionPercent = 12.0,
      captainSharePercent = 80.0,
    )
    assertEquals(20_000L, pricing.subtotalIqd)
    assertEquals(2_000L, pricing.discountIqd)
    assertEquals(3_500L, pricing.deliveryFeeIqd) // 2500 base + (4-2)*500
    assertEquals(2_400L, pricing.commissionIqd)
    assertEquals(2_800L, pricing.captainEarningIqd)
    assertEquals(21_500L, pricing.totalIqd)
  }

  @Test
  fun rbacGrantsBootstrapSuperAdminAllPermissionsAndIsolatesRoles() {
    assertEquals("fiprely@gmail.com", HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL)
    assertTrue(
      HassaRbacEngine.hasPermission(
        member = null,
        email = HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL,
        permission = HassaPermission.MANAGE_PLATFORM_CONFIG,
      ),
    )
    val financeStaff = AdminMember(
      uid = "fin_1",
      email = "finance@hassa.iq",
      displayName = "المدير المالي",
      role = HassaRole.FINANCE_MANAGER.name,
      active = true,
    )
    assertTrue(HassaRbacEngine.hasPermission(financeStaff, financeStaff.email, HassaPermission.MANAGE_FINANCE))
    assertFalse(HassaRbacEngine.hasPermission(financeStaff, financeStaff.email, HassaPermission.MANAGE_STAFF))
    assertFalse(HassaRbacEngine.isSuperAdmin(financeStaff, financeStaff.email))
  }

  @Test
  fun validationRejectsProhibitedCustomRequestsAndAcceptsValidOnes() {
    val rejected = HassaValidation.validateCustomRequest("شراء سلاح غير مرخص", "القيارة - المركز", 1)
    assertNotNull(rejected)

    val accepted = HassaValidation.validateCustomRequest("شراء اسطوانة غاز ومواد غذائية", "الجدعة - قرب المدرسة", 2)
    assertNull(accepted)
  }

  @Test
  fun subscriptionEngineEnforcesMonthlyCycleLockoutAndRenewal() {
    val now = 1_700_000_000_000L
    val unpaidStore = MerchantStore(
      id = "s1",
      approvalStatus = ApprovalStatus.APPROVED.name,
      subscriptionStatus = MerchantSubscriptionStatus.UNPAID.name,
    )
    assertFalse(HassaSubscriptionEngine.isSubscriptionActive(unpaidStore, now))
    assertFalse(HassaSubscriptionEngine.canStoreOperate(unpaidStore, now))

    val nextExp = HassaSubscriptionEngine.nextExpiryAfterPayment(0L, now)
    assertEquals(now + HassaSubscriptionConfig.CYCLE_DURATION_MS, nextExp)

    val activeStore = unpaidStore.copy(
      subscriptionStatus = MerchantSubscriptionStatus.ACTIVE.name,
      subscriptionExpiresAtMs = nextExp,
    )
    assertTrue(HassaSubscriptionEngine.isSubscriptionActive(activeStore, now))
    assertTrue(HassaSubscriptionEngine.canStoreOperate(activeStore, now))
    assertEquals(30, HassaSubscriptionEngine.daysRemaining(activeStore, now))
    assertFalse(HassaSubscriptionEngine.isRenewalDueSoon(activeStore, now))

    val almostExpired = activeStore.copy(subscriptionExpiresAtMs = now + 3 * HassaSubscriptionConfig.DAY_MS)
    assertTrue(HassaSubscriptionEngine.isRenewalDueSoon(almostExpired, now))

    val expiredTime = nextExp + 1_000L
    assertEquals(MerchantSubscriptionStatus.EXPIRED, HassaSubscriptionEngine.effectiveStatus(activeStore, expiredTime))
    assertFalse(HassaSubscriptionEngine.canStoreOperate(activeStore, expiredTime))

    assertNotNull(HassaValidation.validateSubscriptionPaymentInput("12"))
    assertNull(HassaValidation.validateSubscriptionPaymentInput("MC-9227751154"))
  }

  @Test
  fun subscriptionCodeGenerationMatchingAndNotificationTrackingWorkEndToEnd() {
    val payCode = HassaSubscriptionEngine.generatePaymentCode()
    assertTrue("Expected PAY- prefix, got $payCode", payCode.startsWith("PAY-"))
    assertTrue(payCode.length >= 8)

    val confCode = HassaSubscriptionEngine.generateConfirmationCode()
    assertTrue("Expected HSA- prefix, got $confCode", confCode.startsWith("HSA-"))
    assertTrue(confCode.length >= 8)

    assertNotNull(HassaValidation.validateConfirmationCode("AB"))
    assertNull(HassaValidation.validateConfirmationCode(confCode))

    val emptyStore = MerchantStore(id = "s_empty")
    assertFalse(HassaSubscriptionEngine.matchesConfirmationCode(emptyStore, confCode))

    val pendingStore = MerchantStore(
      id = "s_code",
      storeName = "أفران القيارة",
      subscriptionStatus = MerchantSubscriptionStatus.PENDING_VERIFICATION.name,
    )
    val pendingSub = com.hassa.shared.models.MerchantSubscriptionPayment(
      id = "pay_sub_test",
      merchantId = "s_code",
      storeName = "أفران القيارة",
      paymentCode = payCode,
      receiptImageUrl = "data:image/jpeg;base64,rec",
      status = "PENDING_VERIFICATION",
    )

    val merchantTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.MERCHANT,
      isAr = true,
    )
    merchantTracker.onMerchantStateUpdated(
      context = null,
      stores = listOf(pendingStore),
      orders = emptyList(),
      settlements = emptyList(),
      subscriptions = listOf(pendingSub),
    )

    val activeStore = pendingStore.copy(
      subscriptionStatus = MerchantSubscriptionStatus.ACTIVE.name,
      subscriptionExpiresAtMs = System.currentTimeMillis() + HassaSubscriptionConfig.CYCLE_DURATION_MS,
      subscriptionConfirmationCode = confCode,
      subscriptionAdminReceiptUrl = "data:image/jpeg;base64,proof",
    )
    assertTrue(HassaSubscriptionEngine.matchesConfirmationCode(activeStore, "  ${confCode.lowercase()}  "))
    assertFalse(HassaSubscriptionEngine.matchesConfirmationCode(activeStore, "HSA-000000"))
    val approvedSub = pendingSub.copy(
      status = "APPROVED",
      confirmationCode = confCode,
      adminReceiptImageUrl = "data:image/jpeg;base64,proof",
    )
    merchantTracker.onMerchantStateUpdated(
      context = null,
      stores = listOf(activeStore),
      orders = emptyList(),
      settlements = emptyList(),
      subscriptions = listOf(approvedSub),
    )

    val activePayNotif = merchantTracker.notifications.value.firstOrNull { it.id == "mer_sub_pay_pay_sub_test_APPROVED" }
    assertNotNull(activePayNotif)
    assertTrue(activePayNotif!!.body.contains(confCode))
    assertTrue(activePayNotif.body.contains("صورة التأكيد"))

    val storeStatusNotif = merchantTracker.notifications.value.firstOrNull { it.id == "mer_sub_status_s_code_ACTIVE" }
    assertNotNull(storeStatusNotif)
    assertTrue(storeStatusNotif!!.body.contains(confCode))

    val adminTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.ADMIN,
      isAr = true,
    )
    adminTracker.onAdminStateUpdated(
      context = null,
      orders = emptyList(),
      merchants = emptyList(),
      captains = emptyList(),
      customRequests = emptyList(),
      tickets = emptyList(),
      subscriptions = emptyList(),
    )
    val adminPendingSub = com.hassa.shared.models.MerchantSubscriptionPayment(
      id = "pay_sub_test",
      merchantId = "s_code",
      storeName = "أفران القيارة",
      paymentCode = payCode,
      receiptImageUrl = "data:image/jpeg;base64,rec",
      status = "PENDING_VERIFICATION",
    )
    adminTracker.onAdminStateUpdated(
      context = null,
      orders = emptyList(),
      merchants = emptyList(),
      captains = emptyList(),
      customRequests = emptyList(),
      tickets = emptyList(),
      subscriptions = listOf(adminPendingSub),
    )
    val adminSubNotif = adminTracker.notifications.value.firstOrNull { it.id == "adm_sub_pay_sub_test" }
    assertNotNull(adminSubNotif)
    assertTrue(adminSubNotif!!.body.contains(payCode))
    assertTrue(adminSubNotif.body.contains("صورة الوصل"))
  }

  @Test
  fun manualCardPaymentAndCustomerReceiptVerificationWorkEndToEnd() {
    val checkoutMethods = com.hassa.shared.core.PaymentMethod.checkoutOptions()
    assertEquals(
      listOf(com.hassa.shared.core.PaymentMethod.CASH_ON_DELIVERY),
      checkoutMethods,
    )
    assertFalse(com.hassa.shared.core.PaymentMethod.CASH_ON_DELIVERY.isManualTransfer())
    assertTrue(com.hassa.shared.core.PaymentMethod.MASTERCARD_MANUAL.isManualTransfer())

    assertNotNull(HassaValidation.validateManualSubscriptionReceipt("12", "data:image/jpeg;base64,ok"))
    assertNotNull(HassaValidation.validateManualSubscriptionReceipt("MC-1234", ""))
    assertNull(HassaValidation.validateManualSubscriptionReceipt("MC-1234", "data:image/jpeg;base64,ok"))

    assertNull(
      HassaValidation.validateOrderManualPayment(
        com.hassa.shared.core.PaymentMethod.CASH_ON_DELIVERY,
        "",
        "",
      ),
    )
    assertNotNull(
      HassaValidation.validateOrderManualPayment(
        com.hassa.shared.core.PaymentMethod.MASTERCARD_MANUAL,
        "MC-5566",
        "",
      ),
    )
    assertNull(
      HassaValidation.validateOrderManualPayment(
        com.hassa.shared.core.PaymentMethod.MASTERCARD_MANUAL,
        "MC-5566",
        "data:image/jpeg;base64,receipt",
      ),
    )

    val manualOrder = com.hassa.shared.models.HassaOrder(
      id = "ord_manual_1",
      customerUid = "cust_1",
      customerName = "زينب الموصل",
      merchantId = "mer_1",
      merchantName = "مطعم القيارة",
      merchantOwnerUid = "own_1",
      deliveryAddress = "القيارة",
      paymentMethod = com.hassa.shared.core.PaymentMethod.MASTERCARD_MANUAL.name,
      transferReference = "MC-889900",
      paymentReceiptUrl = "data:image/jpeg;base64,receipt",
      itemsSummary = "مندي × 1",
      subtotalIqd = 15000L,
      totalIqd = 17500L,
    )
    val orderMap = manualOrder.toCreateMap()
    assertEquals("MC-889900", orderMap["transferReference"])
    assertEquals("data:image/jpeg;base64,receipt", orderMap["paymentReceiptUrl"])
    assertEquals(false, orderMap["paymentConfirmedByAdmin"])

    val adminTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.ADMIN,
      isAr = true,
    )
    adminTracker.onAdminStateUpdated(
      context = null,
      orders = emptyList(),
      merchants = emptyList(),
      captains = emptyList(),
      customRequests = emptyList(),
      tickets = emptyList(),
    )
    adminTracker.onAdminStateUpdated(
      context = null,
      orders = listOf(manualOrder),
      merchants = emptyList(),
      captains = emptyList(),
      customRequests = emptyList(),
      tickets = emptyList(),
    )
    assertTrue(adminTracker.notifications.value.any { it.id == "adm_order_pay_ord_manual_1" })

    val customerTracker = com.hassa.shared.notifications.HassaNotificationFeedTracker(
      com.hassa.shared.core.HassaAppTarget.CUSTOMER,
      isAr = true,
    )
    customerTracker.onCustomerStateUpdated(null, listOf(manualOrder), emptyList(), emptyList())
    customerTracker.onCustomerStateUpdated(
      null,
      listOf(manualOrder.copy(paymentConfirmedByAdmin = true)),
      emptyList(),
      emptyList(),
    )
    assertTrue(customerTracker.notifications.value.any { it.id == "cust_order_pay_ord_manual_1" })
  }
}
