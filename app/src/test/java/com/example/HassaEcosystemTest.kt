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
}
