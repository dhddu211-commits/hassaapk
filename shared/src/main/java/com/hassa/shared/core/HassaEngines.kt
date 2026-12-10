package com.hassa.shared.core

import com.hassa.shared.models.AdminMember
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

data class OrderPricingBreakdown(
  val subtotalIqd: Long,
  val discountIqd: Long,
  val deliveryFeeIqd: Long,
  val commissionIqd: Long,
  val captainEarningIqd: Long,
  val totalIqd: Long,
)

object HassaPricingEngine {
  fun calculateOrderPricing(
    subtotalIqd: Long,
    zone: NinevehZone,
    distanceKm: Double = 3.0,
    couponDiscountPercent: Int = 0,
    commissionPercent: Double = 12.0,
    captainSharePercent: Double = 80.0,
    customDeliveryFeeIqd: Long? = null,
  ): OrderPricingBreakdown {
    val safeSubtotal = subtotalIqd.coerceAtLeast(0L)
    val clampedCoupon = couponDiscountPercent.coerceIn(0, 90)
    val discount = ((safeSubtotal * clampedCoupon) / 100.0).roundToLong()
    val deliveryFee = customDeliveryFeeIqd ?: (zone.defaultFeeIqd + ((distanceKm - 2.0).coerceAtLeast(0.0) * zone.perKmIqd).roundToLong())
    val commission = ((safeSubtotal * commissionPercent.coerceIn(0.0, 50.0)) / 100.0).roundToLong()
    val captainEarning = ((deliveryFee * captainSharePercent.coerceIn(10.0, 100.0)) / 100.0).roundToLong()
    val total = (safeSubtotal - discount + deliveryFee).coerceAtLeast(0L)
    return OrderPricingBreakdown(
      subtotalIqd = safeSubtotal,
      discountIqd = discount,
      deliveryFeeIqd = deliveryFee,
      commissionIqd = commission,
      captainEarningIqd = captainEarning,
      totalIqd = total,
    )
  }

  fun formatIqd(amount: Long, isArabic: Boolean = true): String {
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
    return if (isArabic) "$formatted د.ع" else "$formatted IQD"
  }
}

object HassaRbacEngine {
  const val BOOTSTRAP_SUPER_ADMIN_EMAIL = "dhddu211@gmail.com"

  fun defaultPermissionsForRole(role: HassaRole): Set<HassaPermission> = when (role) {
    HassaRole.SUPER_ADMIN -> HassaPermission.entries.toSet()
    HassaRole.ADMIN -> setOf(
      HassaPermission.MANAGE_USERS,
      HassaPermission.MANAGE_CAPTAINS,
      HassaPermission.MANAGE_MERCHANTS,
      HassaPermission.MANAGE_ORDERS,
      HassaPermission.MANAGE_ZONES,
      HassaPermission.MANAGE_SUPPORT,
      HassaPermission.VIEW_AUDIT_LOGS,
    )
    HassaRole.OPERATIONS_MANAGER -> setOf(
      HassaPermission.MANAGE_ORDERS,
      HassaPermission.MANAGE_CAPTAINS,
      HassaPermission.MANAGE_ZONES,
    )
    HassaRole.FINANCE_MANAGER -> setOf(HassaPermission.MANAGE_FINANCE)
    HassaRole.MERCHANT_MANAGER -> setOf(HassaPermission.MANAGE_MERCHANTS)
    HassaRole.CAPTAIN_MANAGER -> setOf(HassaPermission.MANAGE_CAPTAINS)
    HassaRole.SUPPORT_AGENT -> setOf(HassaPermission.MANAGE_SUPPORT, HassaPermission.MANAGE_ORDERS)
    HassaRole.AREA_MANAGER -> setOf(HassaPermission.MANAGE_ZONES, HassaPermission.MANAGE_ORDERS)
    HassaRole.AUDITOR -> setOf(HassaPermission.VIEW_AUDIT_LOGS)
    HassaRole.CUSTOMER, HassaRole.CAPTAIN, HassaRole.MERCHANT -> emptySet()
  }

  fun effectivePermissions(member: AdminMember?): Set<HassaPermission> {
    if (member == null || !member.active) return emptySet()
    val role = HassaRole.fromRaw(member.role)
    if (role == HassaRole.SUPER_ADMIN) return HassaPermission.entries.toSet()
    val explicit = member.permissions.mapNotNull { raw ->
      HassaPermission.entries.firstOrNull { it.name == raw }
    }.toSet()
    return explicit.ifEmpty { defaultPermissionsForRole(role) }
  }

  fun hasPermission(member: AdminMember?, email: String?, permission: HassaPermission): Boolean {
    if (email?.equals(BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true) == true) return true
    return permission in effectivePermissions(member)
  }

  fun isSuperAdmin(member: AdminMember?, email: String?): Boolean {
    if (email?.equals(BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true) == true) return true
    return member != null && member.active && member.role == HassaRole.SUPER_ADMIN.name
  }
}

object HassaValidation {
  private val idRegex = Regex("^[a-zA-Z0-9_\\-]+$")
  private val prohibitedTerms = listOf("ممنوع", "مخدر", "سلاح", "متفجر", "weapons", "drugs", "explosive")

  fun isValidId(id: String): Boolean = id.length in 1..128 && idRegex.matches(id)

  fun containsProhibitedContent(text: String): Boolean {
    val lowered = text.lowercase()
    return prohibitedTerms.any { lowered.contains(it) }
  }

  fun validateStoreInput(storeName: String, ownerName: String, phone: String, address: String): String? = when {
    storeName.trim().length !in 1..120 -> "اسم المتجر مطلوب (1 إلى 120 حرفاً)"
    ownerName.trim().length !in 1..100 -> "اسم صاحب النشاط مطلوب"
    phone.trim().length !in 5..30 -> "رقم الهاتف غير صالح"
    address.trim().length !in 1..200 -> "عنوان المتجر مطلوب"
    else -> null
  }

  fun validateCaptainInput(fullName: String, phone: String, vehiclePlate: String): String? = when {
    fullName.trim().length !in 1..100 -> "الاسم الكامل مطلوب"
    phone.trim().length !in 5..30 -> "رقم الهاتف غير صالح"
    vehiclePlate.trim().length !in 1..30 -> "رقم المركبة مطلوب"
    else -> null
  }

  fun validateCustomRequest(description: String, dropoffAddress: String, quantity: Int): String? = when {
    description.trim().length !in 3..1000 -> "يرجى كتابة وصف واضح للطلب (3 أحرف على الأقل)"
    containsProhibitedContent(description) -> "عذراً، لا يُسمح بطلب منتجات أو خدمات محظورة قانونياً"
    dropoffAddress.trim().length !in 1..300 -> "يرجى تحديد عنوان التسليم"
    quantity !in 1..500 -> "الكمية يجب أن تكون بين 1 و 500"
    else -> null
  }
}
