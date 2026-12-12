package com.hassa.shared.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val phone: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val defaultZoneId: String = "qayyarah",
  val preferredLanguage: String = "ar",
  val role: String = "CUSTOMER",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "displayName" to displayName,
    "phone" to phone.takeIf { it.isNotBlank() },
    "email" to email.takeIf { it.isNotBlank() },
    "photoUrl" to photoUrl.takeIf { it.isNotBlank() },
    "defaultZoneId" to defaultZoneId,
    "preferredLanguage" to preferredLanguage,
    "role" to role,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class UserAddress(
  @DocumentId val id: String = "",
  val userId: String = "",
  val label: String = "",
  val zoneId: String = "qayyarah",
  val areaName: String = "",
  val streetDetails: String = "",
  val landmark: String = "",
  val lat: Double? = null,
  val lng: Double? = null,
  val defaultAddress: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "label" to label,
    "zoneId" to zoneId,
    "areaName" to areaName,
    "streetDetails" to streetDetails.takeIf { it.isNotBlank() },
    "landmark" to landmark.takeIf { it.isNotBlank() },
    "lat" to lat,
    "lng" to lng,
    "defaultAddress" to defaultAddress,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AdminMember(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val role: String = "ADMIN",
  val allowedZones: List<String> = emptyList(),
  val permissions: List<String> = emptyList(),
  val active: Boolean = true,
  val mfaVerified: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "uid" to uid,
    "email" to email,
    "displayName" to displayName,
    "role" to role,
    "allowedZones" to allowedZones,
    "permissions" to permissions,
    "active" to active,
    "mfaVerified" to mfaVerified,
    "createdByUid" to createdByUid,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class ZoneConfig(
  @DocumentId val id: String = "",
  val nameAr: String = "",
  val nameEn: String = "",
  val deliveryFeeIqd: Long = 2500L,
  val perKmFeeIqd: Long = 500L,
  val launchZone: Boolean = true,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "nameAr" to nameAr,
    "nameEn" to nameEn,
    "deliveryFeeIqd" to deliveryFeeIqd,
    "perKmFeeIqd" to perKmFeeIqd,
    "launchZone" to launchZone,
    "active" to active,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class MerchantStore(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val ownerName: String = "",
  val storeName: String = "",
  val categoryId: String = "restaurants",
  val zoneId: String = "qayyarah",
  val address: String = "",
  val phone: String = "",
  val description: String = "",
  val workingHours: String = "08:00 - 23:30",
  val logoUrl: String = "",
  val openNow: Boolean = false,
  val approvalStatus: String = "PENDING",
  val ratingAvg: Double = 4.8,
  val ratingCount: Long = 0L,
  val commissionPercent: Double = 12.0,
  val subscriptionStatus: String = "UNPAID",
  val subscriptionFeeIqd: Long = 10_000L,
  val subscriptionExpiresAtMs: Long = 0L,
  val subscriptionPaidMonths: Int = 0,
  val subscriptionLastRef: String = "",
  val subscriptionLastReceiptUrl: String = "",
  val subscriptionLastPaymentId: String = "",
  val subscriptionRequestCode: String = "",
  val subscriptionConfirmationCode: String = "",
  val subscriptionConfirmedByMerchant: Boolean = false,
  val subscriptionAdminReceiptUrl: String = "",
  val subscriptionVerifiedAtMs: Long = 0L,
  val subscriptionNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "ownerUid" to ownerUid,
    "ownerName" to ownerName,
    "storeName" to storeName,
    "categoryId" to categoryId,
    "zoneId" to zoneId,
    "address" to address,
    "phone" to phone,
    "description" to description.takeIf { it.isNotBlank() },
    "workingHours" to workingHours.takeIf { it.isNotBlank() },
    "logoUrl" to logoUrl.takeIf { it.isNotBlank() },
    "openNow" to openNow,
    "approvalStatus" to approvalStatus,
    "ratingAvg" to ratingAvg,
    "ratingCount" to ratingCount,
    "commissionPercent" to commissionPercent,
    "subscriptionStatus" to subscriptionStatus,
    "subscriptionFeeIqd" to subscriptionFeeIqd,
    "subscriptionExpiresAtMs" to subscriptionExpiresAtMs,
    "subscriptionPaidMonths" to subscriptionPaidMonths,
    "subscriptionLastRef" to subscriptionLastRef.takeIf { it.isNotBlank() },
    "subscriptionLastReceiptUrl" to subscriptionLastReceiptUrl.takeIf { it.isNotBlank() },
    "subscriptionLastPaymentId" to subscriptionLastPaymentId.takeIf { it.isNotBlank() },
    "subscriptionRequestCode" to subscriptionRequestCode.takeIf { it.isNotBlank() },
    "subscriptionConfirmationCode" to subscriptionConfirmationCode.takeIf { it.isNotBlank() },
    "subscriptionConfirmedByMerchant" to subscriptionConfirmedByMerchant,
    "subscriptionAdminReceiptUrl" to subscriptionAdminReceiptUrl.takeIf { it.isNotBlank() },
    "subscriptionVerifiedAtMs" to subscriptionVerifiedAtMs,
    "subscriptionNote" to subscriptionNote.takeIf { it.isNotBlank() },
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ProductItem(
  @DocumentId val id: String = "",
  val merchantId: String = "",
  val ownerUid: String = "",
  val name: String = "",
  val description: String = "",
  val priceIqd: Long = 0L,
  val categoryId: String = "restaurants",
  val imageUrl: String = "",
  val optionsSummary: String = "",
  val stockQty: Long = 10L,
  val available: Boolean = true,
  val featured: Boolean = false,
  val discountPercent: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "merchantId" to merchantId,
    "ownerUid" to ownerUid,
    "name" to name,
    "description" to description.takeIf { it.isNotBlank() },
    "priceIqd" to priceIqd,
    "categoryId" to categoryId,
    "imageUrl" to imageUrl.takeIf { it.isNotBlank() },
    "optionsSummary" to optionsSummary.takeIf { it.isNotBlank() },
    "stockQty" to stockQty,
    "available" to available,
    "featured" to featured,
    "discountPercent" to discountPercent,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class MerchantOffer(
  @DocumentId val id: String = "",
  val merchantId: String = "",
  val ownerUid: String = "",
  val code: String = "",
  val title: String = "",
  val discountPercent: Long = 10L,
  val minOrderIqd: Long = 10000L,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "merchantId" to merchantId,
    "ownerUid" to ownerUid,
    "code" to code,
    "title" to title,
    "discountPercent" to discountPercent,
    "minOrderIqd" to minOrderIqd,
    "active" to active,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class CaptainProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val fullName: String = "",
  val phone: String = "",
  val email: String = "",
  val zoneId: String = "qayyarah",
  val vehicleType: String = "MOTORCYCLE",
  val vehiclePlate: String = "",
  val maxWeightKg: Long = 25L,
  val maxVolumeLabel: String = "صندوق خلفي متوسط",
  val vehicleApproved: Boolean = false,
  val approvalStatus: String = "PENDING",
  val available: Boolean = false,
  val activeOrderId: String = "",
  val lat: Double? = null,
  val lng: Double? = null,
  val ratingAvg: Double = 5.0,
  val totalDeliveries: Long = 0L,
  val totalEarningsIqd: Long = 0L,
  val pendingSettlementIqd: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "uid" to uid,
    "fullName" to fullName,
    "phone" to phone,
    "email" to email.takeIf { it.isNotBlank() },
    "zoneId" to zoneId,
    "vehicleType" to vehicleType,
    "vehiclePlate" to vehiclePlate,
    "maxWeightKg" to maxWeightKg,
    "maxVolumeLabel" to maxVolumeLabel.takeIf { it.isNotBlank() },
    "vehicleApproved" to vehicleApproved,
    "approvalStatus" to approvalStatus,
    "available" to available,
    "activeOrderId" to activeOrderId.takeIf { it.isNotBlank() },
    "ratingAvg" to ratingAvg,
    "totalDeliveries" to totalDeliveries,
    "totalEarningsIqd" to totalEarningsIqd,
    "pendingSettlementIqd" to pendingSettlementIqd,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class HassaOrder(
  @DocumentId val id: String = "",
  val customerUid: String = "",
  val customerName: String = "",
  val merchantId: String = "",
  val merchantName: String = "",
  val merchantOwnerUid: String = "",
  val captainUid: String = "",
  val zoneId: String = "qayyarah",
  val categoryId: String = "restaurants",
  val deliveryAddress: String = "",
  val customerLat: Double? = null,
  val customerLng: Double? = null,
  val captainLat: Double? = null,
  val captainLng: Double? = null,
  @ServerTimestamp val captainLocationUpdatedAt: Timestamp? = null,
  val notes: String = "",
  val paymentMethod: String = "CASH_ON_DELIVERY",
  val transferReference: String = "",
  val paymentReceiptUrl: String = "",
  val paymentConfirmedByAdmin: Boolean = false,
  val paymentAdminNote: String = "",
  val paymentConfirmedByUid: String = "",
  val paymentConfirmedAtMs: Long = 0L,
  val couponCode: String = "",
  val itemsSummary: String = "",
  val itemCount: Long = 1L,
  val subtotalIqd: Long = 0L,
  val discountIqd: Long = 0L,
  val deliveryFeeIqd: Long = 0L,
  val commissionIqd: Long = 0L,
  val captainEarningIqd: Long = 0L,
  val totalIqd: Long = 0L,
  val dispatchOpen: Boolean = false,
  val status: String = "CREATED",
  val rating: Long? = null,
  val reviewText: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "customerUid" to customerUid,
    "customerName" to customerName,
    "merchantId" to merchantId,
    "merchantName" to merchantName,
    "merchantOwnerUid" to merchantOwnerUid,
    "captainUid" to captainUid.takeIf { it.isNotBlank() },
    "zoneId" to zoneId,
    "categoryId" to categoryId,
    "deliveryAddress" to deliveryAddress,
    "customerLat" to customerLat?.takeIf { it in -90.0..90.0 },
    "customerLng" to customerLng?.takeIf { it in -180.0..180.0 },
    "notes" to notes.takeIf { it.isNotBlank() },
    "paymentMethod" to paymentMethod,
    "transferReference" to transferReference.takeIf { it.isNotBlank() },
    "paymentReceiptUrl" to paymentReceiptUrl.takeIf { it.isNotBlank() },
    "paymentConfirmedByAdmin" to paymentConfirmedByAdmin,
    "paymentAdminNote" to paymentAdminNote.takeIf { it.isNotBlank() },
    "paymentConfirmedByUid" to paymentConfirmedByUid.takeIf { it.isNotBlank() },
    "paymentConfirmedAtMs" to paymentConfirmedAtMs,
    "couponCode" to couponCode.takeIf { it.isNotBlank() },
    "itemsSummary" to itemsSummary,
    "itemCount" to itemCount,
    "subtotalIqd" to subtotalIqd,
    "discountIqd" to discountIqd,
    "deliveryFeeIqd" to deliveryFeeIqd,
    "commissionIqd" to commissionIqd,
    "captainEarningIqd" to captainEarningIqd,
    "totalIqd" to totalIqd,
    "dispatchOpen" to dispatchOpen,
    "status" to status,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CustomRequest(
  @DocumentId val id: String = "",
  val customerUid: String = "",
  val customerName: String = "",
  val description: String = "",
  val photoUrl: String = "",
  val knownMerchantName: String = "",
  val pickupZoneId: String = "qayyarah",
  val dropoffAddress: String = "",
  val quantity: Long = 1L,
  val approxWeightKg: Double = 1.0,
  val notes: String = "",
  val status: String = "SUBMITTED",
  val quotedPriceIqd: Long? = null,
  val quotedDeliveryFeeIqd: Long? = null,
  val adminNotes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "customerUid" to customerUid,
    "customerName" to customerName,
    "description" to description,
    "photoUrl" to photoUrl.takeIf { it.isNotBlank() },
    "knownMerchantName" to knownMerchantName.takeIf { it.isNotBlank() },
    "pickupZoneId" to pickupZoneId,
    "dropoffAddress" to dropoffAddress,
    "quantity" to quantity,
    "approxWeightKg" to approxWeightKg,
    "notes" to notes.takeIf { it.isNotBlank() },
    "status" to status,
    "adminNotes" to adminNotes.takeIf { it.isNotBlank() },
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class SettlementRecord(
  @DocumentId val id: String = "",
  val targetUid: String = "",
  val targetName: String = "",
  val targetRole: String = "CAPTAIN",
  val zoneId: String = "qayyarah",
  val grossAmountIqd: Long = 0L,
  val commissionIqd: Long = 0L,
  val netPayoutIqd: Long = 0L,
  val status: String = "PENDING",
  val notes: String = "",
  val processedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "targetUid" to targetUid,
    "targetName" to targetName,
    "targetRole" to targetRole,
    "zoneId" to zoneId,
    "grossAmountIqd" to grossAmountIqd,
    "commissionIqd" to commissionIqd,
    "netPayoutIqd" to netPayoutIqd,
    "status" to status,
    "notes" to notes.takeIf { it.isNotBlank() },
    "processedByUid" to processedByUid,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorName: String = "",
  val authorRole: String = "CUSTOMER",
  val orderId: String = "",
  val subject: String = "",
  val message: String = "",
  val status: String = "OPEN",
  val resolutionNote: String = "",
  val assignedAgentUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "authorUid" to authorUid,
    "authorName" to authorName,
    "authorRole" to authorRole,
    "orderId" to orderId.takeIf { it.isNotBlank() },
    "subject" to subject,
    "message" to message,
    "status" to status,
    "resolutionNote" to resolutionNote.takeIf { it.isNotBlank() },
    "assignedAgentUid" to assignedAgentUid.takeIf { it.isNotBlank() },
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorEmail: String = "",
  val actorRole: String = "",
  val action: String = "",
  val targetCollection: String = "",
  val targetId: String = "",
  val beforeSummary: String = "",
  val afterSummary: String = "",
  val result: String = "SUCCESS",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "actorUid" to actorUid,
    "actorEmail" to actorEmail.takeIf { it.isNotBlank() },
    "actorRole" to actorRole,
    "action" to action,
    "targetCollection" to targetCollection,
    "targetId" to targetId,
    "beforeSummary" to beforeSummary.takeIf { it.isNotBlank() },
    "afterSummary" to afterSummary.takeIf { it.isNotBlank() },
    "result" to result,
    "createdAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
  @DocumentId val id: String = "",
  val serviceEnabled: Boolean = true,
  val maintenanceMessageAr: String = "",
  val minCustomerVersion: String = "1.0.0",
  val minCaptainVersion: String = "1.0.0",
  val minMerchantVersion: String = "1.0.0",
  val minAdminVersion: String = "1.0.0",
  val defaultCommissionPercent: Double = 12.0,
  val captainSharePercent: Double = 80.0,
  val superAdminUid: String = "",
  val superAdminEmail: String = "",
  val updatedByUid: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MerchantSubscriptionPayment(
  @DocumentId val id: String = "",
  val merchantId: String = "",
  val ownerUid: String = "",
  val storeName: String = "",
  val ownerName: String = "",
  val amountIqd: Long = 10_000L,
  val targetCardNumber: String = "9227751154",
  val targetCardHolder: String = "ALI HASAN ABD",
  val senderName: String = "",
  val senderCardOrPhone: String = "",
  val transferReference: String = "",
  val receiptImageUrl: String = "",
  val paymentCode: String = "",
  val confirmationCode: String = "",
  val adminReceiptImageUrl: String = "",
  val billingMonthLabel: String = "",
  val status: String = "PENDING_VERIFICATION",
  val adminNote: String = "",
  val reviewedByUid: String = "",
  val reviewedByEmail: String = "",
  val reviewedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "merchantId" to merchantId,
    "ownerUid" to ownerUid,
    "storeName" to storeName,
    "ownerName" to ownerName,
    "amountIqd" to amountIqd,
    "targetCardNumber" to targetCardNumber,
    "targetCardHolder" to targetCardHolder,
    "senderName" to senderName.takeIf { it.isNotBlank() },
    "senderCardOrPhone" to senderCardOrPhone.takeIf { it.isNotBlank() },
    "transferReference" to transferReference,
    "receiptImageUrl" to receiptImageUrl.takeIf { it.isNotBlank() },
    "paymentCode" to paymentCode.takeIf { it.isNotBlank() },
    "confirmationCode" to confirmationCode.takeIf { it.isNotBlank() },
    "adminReceiptImageUrl" to adminReceiptImageUrl.takeIf { it.isNotBlank() },
    "billingMonthLabel" to billingMonthLabel.takeIf { it.isNotBlank() },
    "status" to status,
    "adminNote" to adminNote.takeIf { it.isNotBlank() },
    "reviewedByUid" to reviewedByUid.takeIf { it.isNotBlank() },
    "reviewedByEmail" to reviewedByEmail.takeIf { it.isNotBlank() },
    "reviewedAtMs" to reviewedAtMs,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null } as Map<String, Any>
}

data class CartItem(
  val product: ProductItem,
  val quantity: Int,
)
