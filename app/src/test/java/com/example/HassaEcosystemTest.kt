package com.example

import com.hassa.shared.core.HassaPermission
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.HassaValidation
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.models.AdminMember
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
}
