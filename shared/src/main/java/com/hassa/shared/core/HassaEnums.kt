package com.hassa.shared.core

enum class HassaAppTarget(val titleAr: String, val titleEn: String, val appId: String) {
  CUSTOMER("هسّه | الزبون", "HASSA Customer", "com.hassa.customer"),
  CAPTAIN("هسّه كابتن", "HASSA Captain", "com.hassa.captain"),
  MERCHANT("هسّه للتجار", "HASSA Merchant", "com.hassa.merchant"),
  ADMIN("هسّه | الإدارة", "HASSA Management", "com.hassa.admin");
}

enum class HassaRole(val labelAr: String, val labelEn: String) {
  SUPER_ADMIN("المدير العام للمنظومة", "Executive Director"),
  ADMIN("مدير عام", "Manager"),
  OPERATIONS_MANAGER("مدير العمليات والتشغيل", "Operations Manager"),
  FINANCE_MANAGER("المدير المالي", "Finance Manager"),
  MERCHANT_MANAGER("مدير المتاجر والتجار", "Merchant Manager"),
  CAPTAIN_MANAGER("مدير الكباتن", "Captain Manager"),
  SUPPORT_AGENT("موظف الدعم والشكاوى", "Support Agent"),
  AREA_MANAGER("مدير منطقة", "Area Manager"),
  AUDITOR("مدقق التقارير والسجلات", "Auditor"),
  CUSTOMER("زبون", "Customer"),
  CAPTAIN("كابتن", "Captain"),
  MERCHANT("تاجر", "Merchant");

  companion object {
    fun fromRaw(raw: String?): HassaRole =
      entries.firstOrNull { it.name == raw } ?: CUSTOMER

    fun staffRoles(): List<HassaRole> = listOf(
      SUPER_ADMIN,
      ADMIN,
      OPERATIONS_MANAGER,
      FINANCE_MANAGER,
      MERCHANT_MANAGER,
      CAPTAIN_MANAGER,
      SUPPORT_AGENT,
      AREA_MANAGER,
      AUDITOR,
    )
  }
}

enum class HassaPermission(val labelAr: String, val labelEn: String) {
  MANAGE_USERS("إدارة المستخدمين", "Manage Users"),
  MANAGE_STAFF("إدارة الموظفين والمديرين", "Manage Staff"),
  MANAGE_CAPTAINS("إدارة الكباتن", "Manage Captains"),
  MANAGE_MERCHANTS("إدارة المتاجر والتجار", "Manage Merchants"),
  MANAGE_ORDERS("إدارة الطلبات والتشغيل", "Manage Orders"),
  MANAGE_ZONES("إدارة المناطق والأسعار", "Manage Zones & Pricing"),
  MANAGE_FINANCE("إدارة المالية والتسويات", "Manage Finance & Settlements"),
  MANAGE_SUPPORT("إدارة الدعم والشكاوى", "Manage Support & Disputes"),
  VIEW_AUDIT_LOGS("مراجعة سجل النشاطات", "View Activity Logs"),
  MANAGE_PLATFORM_CONFIG("إدارة إعدادات المنصة والأمان", "Manage Platform Settings"),
}

enum class NinevehZone(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val isLaunchZone: Boolean,
  val defaultFeeIqd: Long,
  val perKmIqd: Long,
) {
  QAYYARAH("qayyarah", "القيارة", "Al-Qayyarah", true, 2500L, 500L),
  JADAA("jadaa", "الجدعة", "Al-Jada'a", true, 2500L, 500L),
  SOUTH_MOSUL("south_mosul", "جنوب الموصل", "South Mosul", true, 3500L, 600L),
  NEARBY_VILLAGES("nearby_villages", "القرى والمناطق القريبة", "Nearby Villages", true, 4000L, 700L),
  HAMMAM_AL_ALIL("hammam_al_alil", "حمام العليل (توسع)", "Hammam Al-Alil (Expansion)", false, 4500L, 750L),
  AL_SHURA("al_shura", "الشورة (توسع)", "Al-Shura (Expansion)", false, 4500L, 750L),
  NINEVEH_OTHER("nineveh_other", "بقية مناطق نينوى", "Rest of Nineveh", false, 6000L, 900L);

  companion object {
    fun fromId(id: String?): NinevehZone =
      entries.firstOrNull { it.id == id } ?: QAYYARAH
  }
}

enum class HassaCategory(val id: String, val nameAr: String, val nameEn: String) {
  RESTAURANTS("restaurants", "مطاعم ومأكولات", "Restaurants & Food"),
  GROCERY("grocery", "بقالة", "Grocery"),
  FOOD_SUPPLIES("food_supplies", "مواد غذائية", "Food Supplies"),
  FRUITS_VEG("fruits_veg", "خضروات وفواكه", "Fruits & Vegetables"),
  MEAT_POULTRY("meat_poultry", "لحوم ودواجن", "Meat & Poultry"),
  CLOTHING("clothing", "ملابس وأحذية", "Clothing & Footwear"),
  ELECTRONICS("electronics", "إلكترونيات", "Electronics"),
  PHARMACY("pharmacy", "أدوية ومستلزمات مرخصة", "Licensed Pharmacy"),
  HOME_SUPPLIES("home_supplies", "مستلزمات منزلية", "Home Supplies"),
  FURNITURE("furniture", "أثاث", "Furniture"),
  MARKETS("markets", "أسواق ومحلات", "Markets & Shops"),
  PARCELS("parcels", "طرود", "Parcels"),
  PRIVATE_DELIVERY("private_delivery", "توصيل خاص", "Private Delivery"),
  MISC_REQUESTS("misc_requests", "طلبات متنوعة", "Misc Requests");

  companion object {
    fun fromId(id: String?): HassaCategory =
      entries.firstOrNull { it.id == id } ?: RESTAURANTS
  }
}

enum class VehicleType(
  val labelAr: String,
  val labelEn: String,
  val defaultMaxWeightKg: Long,
  val volumeLabelAr: String,
  val suitableOrdersAr: String,
) {
  MOTORCYCLE("دراجة نارية", "Motorcycle", 25L, "صندوق خلفي متوسط", "طعام، بقالة، أدوية، طرود خفيفة"),
  STOUTA("ستوتة", "Stouta (3-Wheeler)", 350L, "حوض تحميل خفيف", "مواد غذائية، خضروات، مستلزمات منزلية"),
  KIA_TRUCK("كيا حمل", "Kia Cargo Truck", 1500L, "حوض كبير", "أثاث، أجهزة كهربائية، طلبيات جملة"),
  SMALL_CARGO("سيارة حمل صغيرة", "Small Cargo Van", 800L, "مقصورة مغلقة متوسطة", "إلكترونيات، طرود متوسطة، بضائع حساسة"),
  PRIVATE_CAR("سيارة خاصة", "Private Car", 120L, "صندوق خلفي مغلق", "طرود خاصة، ملابس، هدايا، طلبات سريعة"),
  OTHER_APPROVED("مركبة معتمدة أخرى", "Other Approved Vehicle", 500L, "حسب اعتماد الإدارة", "طلبات مخصصة وفق موافقة الإدارة");

  companion object {
    fun fromRaw(raw: String?): VehicleType =
      entries.firstOrNull { it.name == raw } ?: MOTORCYCLE
  }
}

enum class OrderStatus(val stepIndex: Int, val labelAr: String, val labelEn: String) {
  CREATED(0, "تم إنشاء الطلب", "Order Created"),
  MERCHANT_ACCEPTED(1, "المتجر وافق على الطلب", "Merchant Accepted"),
  MERCHANT_PREPARING(2, "المتجر يجهز الطلب", "Merchant Preparing"),
  CAPTAIN_ASSIGNED(3, "تم تعيين الكابتن", "Captain Assigned"),
  CAPTAIN_TO_PICKUP(4, "الكابتن في طريقه للاستلام", "Captain Heading to Pickup"),
  CAPTAIN_PICKED_UP(5, "الكابتن استلم الطلب", "Captain Picked Up"),
  CAPTAIN_ON_THE_WAY(6, "الكابتن في الطريق إليك", "Captain On The Way"),
  DELIVERED(7, "تم التسليم بنجاح", "Delivered"),
  CANCELLED(-1, "تم الإلغاء", "Cancelled"),
  REJECTED(-2, "مرفوض من المتجر", "Rejected");

  companion object {
    fun fromRaw(raw: String?): OrderStatus =
      entries.firstOrNull { it.name == raw } ?: CREATED

    fun trackingTimeline(): List<OrderStatus> = listOf(
      CREATED,
      MERCHANT_ACCEPTED,
      MERCHANT_PREPARING,
      CAPTAIN_ASSIGNED,
      CAPTAIN_TO_PICKUP,
      CAPTAIN_PICKED_UP,
      CAPTAIN_ON_THE_WAY,
      DELIVERED,
    )
  }
}

enum class CustomRequestStatus(val labelAr: String, val labelEn: String) {
  SUBMITTED("قيد مراجعة الإدارة", "Submitted"),
  QUOTED("تم إرسال عرض السعر", "Price Quoted"),
  ACCEPTED("تم قبول السعر", "Accepted"),
  REJECTED("مرفوض", "Rejected"),
  IN_PROGRESS("قيد التنفيذ والتوصيل", "In Progress"),
  COMPLETED("مكتمل", "Completed"),
  CANCELLED("ملغى", "Cancelled");

  companion object {
    fun fromRaw(raw: String?): CustomRequestStatus =
      entries.firstOrNull { it.name == raw } ?: SUBMITTED
  }
}

enum class ApprovalStatus(val labelAr: String, val labelEn: String) {
  PENDING("بانتظار الموافقة", "Pending Review"),
  APPROVED("معتمد ونشط", "Approved"),
  SUSPENDED("موقوف مؤقتاً", "Suspended"),
  REJECTED("مرفوض", "Rejected");

  companion object {
    fun fromRaw(raw: String?): ApprovalStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class MerchantSubscriptionStatus(val labelAr: String, val labelEn: String) {
  UNPAID("غير مدفوع — مطلوب اشتراك", "Unpaid — Subscription Required"),
  PENDING_VERIFICATION("بانتظار تأكيد الدفع", "Pending Verification"),
  ACTIVE("نشط (مجدد شهرياً)", "Active (Monthly)"),
  EXPIRED("منتهي — يتطلب التجديد الشهري", "Expired — Renewal Required"),
  REJECTED("مرفوض — أعد إرسال الحوالة", "Rejected — Resubmit Payment");

  companion object {
    fun fromRaw(raw: String?): MerchantSubscriptionStatus =
      entries.firstOrNull { it.name == raw } ?: UNPAID
  }
}

enum class PaymentMethod(val labelAr: String, val labelEn: String) {
  CASH_ON_DELIVERY("الدفع عند الاستلام (نقداً)", "Cash on Delivery"),
  MASTERCARD_MANUAL("تحويل يدوي على الماستركارد (9227751154)", "Manual MasterCard Transfer"),
  ZAIN_CASH("تحويل يدوي عبر الماستركارد", "Manual Card Transfer"),
  ASIA_HAWALA("تحويل يدوي عبر الماستركارد", "Manual Card Transfer"),
  WALLET("تحويل يدوي عبر الماستركارد", "Manual Card Transfer");

  fun isManualTransfer(): Boolean = this != CASH_ON_DELIVERY

  companion object {
    fun fromRaw(raw: String?): PaymentMethod =
      entries.firstOrNull { it.name == raw } ?: CASH_ON_DELIVERY

    fun checkoutOptions(): List<PaymentMethod> =
      listOf(CASH_ON_DELIVERY)
  }
}

enum class ThemeModePreference(val labelAr: String, val labelEn: String) {
  SYSTEM("تلقائي", "Auto"),
  LIGHT("فاتح", "Light"),
  DARK("داكن", "Dark");

  fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn
}

fun formatSettlementStatus(raw: String, isAr: Boolean): String = when (raw) {
  "PAID" -> if (isAr) "تم الصرف" else "Paid"
  "APPROVED" -> if (isAr) "معتمد للصرف" else "Approved"
  "CANCELLED" -> if (isAr) "ملغى" else "Cancelled"
  else -> if (isAr) "قيد المراجعة" else "Pending"
}

fun formatTicketStatus(raw: String, isAr: Boolean): String = when (raw) {
  "OPEN" -> if (isAr) "مفتوحة" else "Open"
  "IN_REVIEW" -> if (isAr) "قيد المراجعة" else "In Review"
  "RESOLVED" -> if (isAr) "تمت المعالجة" else "Resolved"
  "CLOSED" -> if (isAr) "مغلقة" else "Closed"
  else -> if (isAr) "قيد المتابعة" else "Pending"
}

fun formatPartnerRole(raw: String, isAr: Boolean): String = when (raw) {
  "CAPTAIN" -> if (isAr) "كابتن" else "Captain"
  "MERCHANT" -> if (isAr) "تاجر" else "Merchant"
  "CUSTOMER" -> if (isAr) "زبون" else "Customer"
  else -> HassaRole.fromRaw(raw).let { if (isAr) it.labelAr else it.labelEn }
}

fun formatAuditAction(raw: String, isAr: Boolean): String = when (raw) {
  "UPSERT_ZONE" -> if (isAr) "تحديث منطقة والتسعيرة" else "Zone Updated"
  "UPDATE_MERCHANT_STATUS" -> if (isAr) "تحديث حالة متجر" else "Store Status Updated"
  "REVIEW_MERCHANT_SUBSCRIPTION" -> if (isAr) "مراجعة اشتراك تاجر شهري" else "Merchant Subscription Reviewed"
  "DELETE_MERCHANT_SUBSCRIPTION" -> if (isAr) "حذف حالة اشتراك متجر" else "Merchant Subscription Case Deleted"
  "CLEAR_REVIEWED_SUBSCRIPTIONS" -> if (isAr) "حذف الحالات المؤكدة والمرفوضة للمتاجر" else "Cleared Reviewed Store Subscriptions"
  "DELETE_MERCHANT_STORE" -> if (isAr) "حذف سجل متجر من الإدارة" else "Merchant Store Case Deleted"
  "CONFIRM_ORDER_MANUAL_PAYMENT" -> if (isAr) "تأكيد استلام الحوالة اليدوية للطلب" else "Manual Order Payment Confirmed"
  "QUOTE_CUSTOM_REQUEST" -> if (isAr) "تسعير طلب خاص" else "Custom Request Quoted"
  "UPDATE_CAPTAIN_APPROVAL" -> if (isAr) "تحديث اعتماد كابتن" else "Captain Approval Updated"
  "RESOLVE_TICKET" -> if (isAr) "معالجة تذكرة دعم" else "Ticket Resolved"
  "CREATE_SETTLEMENT" -> if (isAr) "إنشاء تسوية مالية" else "Settlement Created"
  "UPDATE_SETTLEMENT" -> if (isAr) "تحديث تسوية مالية" else "Settlement Updated"
  "INITIALIZE_SUPER_ADMIN_AND_ECOSYSTEM" -> if (isAr) "تفعيل إدارة هسّه ومناطق نينوى" else "HASSA Management Activated"
  "UPSERT_STAFF_ACCOUNT" -> if (isAr) "تحديث حساب موظف" else "Staff Account Updated"
  "UPDATE_PLATFORM_CONFIG" -> if (isAr) "تحديث إعدادات هسّه" else "Platform Settings Updated"
  "UPDATE_ORDER_DISPATCH" -> if (isAr) "تحديث حالة وتوجيه طلب" else "Order Dispatch Updated"
  else -> if (isAr) "إجراء إداري" else "Administrative Action"
}

fun formatCollectionName(raw: String, isAr: Boolean): String = when (raw) {
  "zones" -> if (isAr) "مناطق نينوى" else "Zones"
  "merchants" -> if (isAr) "المتاجر" else "Stores"
  "merchant_subscriptions" -> if (isAr) "اشتراكات التجار" else "Merchant Subscriptions"
  "orders" -> if (isAr) "الطلبات" else "Orders"
  "custom_requests" -> if (isAr) "الطلبات الخاصة" else "Custom Requests"
  "captains" -> if (isAr) "الكباتن" else "Captains"
  "support_tickets" -> if (isAr) "الدعم والشكاوى" else "Support"
  "settlements" -> if (isAr) "التسويات المالية" else "Settlements"
  "admins" -> if (isAr) "فريق الإدارة" else "Management Team"
  "platform_config" -> if (isAr) "إعدادات المنصة" else "Platform Settings"
  else -> if (isAr) "السجلات" else "Records"
}

enum class AppLanguage(val code: String, val labelAr: String, val labelEn: String) {
  ARABIC("ar", "العربية", "Arabic"),
  ENGLISH("en", "English", "English");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: ARABIC
  }
}
