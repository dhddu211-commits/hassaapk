package com.hassa.shared.network

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.hassa.shared.core.ApprovalStatus
import com.hassa.shared.core.CustomRequestStatus
import com.hassa.shared.core.HassaPricingEngine
import com.hassa.shared.core.HassaRbacEngine
import com.hassa.shared.core.HassaRole
import com.hassa.shared.core.HassaSubscriptionConfig
import com.hassa.shared.core.HassaSubscriptionEngine
import com.hassa.shared.core.HassaValidation
import com.hassa.shared.core.MerchantSubscriptionStatus
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OperationType
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.core.PaymentMethod
import com.hassa.shared.core.VehicleType
import com.hassa.shared.core.handleFirestoreError
import com.hassa.shared.models.AdminMember
import com.hassa.shared.models.AuditLogEntry
import com.hassa.shared.models.CaptainProfile
import com.hassa.shared.models.CustomRequest
import com.hassa.shared.models.HassaOrder
import com.hassa.shared.models.MerchantOffer
import com.hassa.shared.models.MerchantStore
import com.hassa.shared.models.MerchantSubscriptionPayment
import com.hassa.shared.models.PlatformSettings
import com.hassa.shared.models.ProductItem
import com.hassa.shared.models.SettlementRecord
import com.hassa.shared.models.SupportTicket
import com.hassa.shared.models.UserAccount
import com.hassa.shared.models.UserAddress
import com.hassa.shared.models.ZoneConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HassaRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context, databaseId: String) : this(
    FirebaseFirestore.getInstance(databaseId),
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("يرجى تسجيل الدخول أولاً")
  }

  private fun currentEmail(): String = auth.currentUser?.email.orEmpty()
  private fun currentDisplayName(): String = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم هسّه"

  private fun <T> Flow<T>.guardFirestoreErrors(
    operationType: OperationType,
    path: String,
    expectedUid: String? = null,
  ): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
      handleFirestoreError(ex, operationType, path)
    }
    throw error
  }

  // --- User Profile & Addresses ---
  suspend fun ensureUserProfile(role: String = "CUSTOMER"): Result<UserAccount> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
    val docRef = db.collection("users").document(uid)
    return try {
      val snap = docRef.get().await()
      if (snap.exists()) {
        val existing = snap.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE)
          ?: UserAccount(userId = uid, displayName = currentDisplayName(), email = currentEmail(), role = role)
        Result.success(existing)
      } else {
        val safeRole = if (role in listOf("CUSTOMER", "CAPTAIN", "MERCHANT")) role else "CUSTOMER"
        val account = UserAccount(
          userId = uid,
          displayName = currentDisplayName().take(100),
          email = currentEmail().take(120),
          photoUrl = auth.currentUser?.photoUrl?.toString().orEmpty().take(500),
          defaultZoneId = NinevehZone.QAYYARAH.id,
          preferredLanguage = "ar",
          role = safeRole,
        )
        docRef.set(account.toCreateMap()).await()
        Result.success(account)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(uid: String): Flow<UserAccount?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    db.collection("users").document(uid)
      .snapshots()
      .map { it.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.GET, "users/$uid", uid)
      .collect { emit(it) }
  }

  suspend fun updateUserProfile(displayName: String, phone: String, defaultZoneId: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(displayName.trim().length in 1..100) { "الاسم غير صالح" }
      val docRef = db.collection("users").document(uid)
      docRef.update(
        mapOf(
          "displayName" to displayName.trim(),
          "phone" to phone.trim(),
          "defaultZoneId" to defaultZoneId,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
      Result.failure(e)
    }
  }

  fun observeUserAddresses(uid: String): Flow<List<UserAddress>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    db.collection("users").document(uid).collection("addresses")
      .snapshots()
      .map { snap -> snap.toObjects(UserAddress::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "users/$uid/addresses", uid)
      .collect { emit(it) }
  }

  suspend fun addAddress(address: UserAddress): Result<Unit> {
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("addresses").document()
      docRef.set(address.copy(userId = uid).toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/addresses")
      Result.failure(e)
    }
  }

  // --- Zones & Platform Config ---
  fun observeActiveZones(): Flow<List<ZoneConfig>> =
    db.collection("zones")
      .whereEqualTo("active", true)
      .snapshots()
      .map { it.toObjects(ZoneConfig::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "zones")

  fun observeAllZonesForStaff(): Flow<List<ZoneConfig>> =
    db.collection("zones")
      .snapshots()
      .map { it.toObjects(ZoneConfig::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "zones")

  fun observePlatformConfig(): Flow<PlatformSettings?> =
    db.collection("platform_config").document("global")
      .snapshots()
      .map { it.toObject(PlatformSettings::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.GET, "platform_config/global")

  suspend fun saveZone(zoneId: String, nameAr: String, nameEn: String, deliveryFeeIqd: Long, perKmFeeIqd: Long, active: Boolean, launchZone: Boolean): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(HassaValidation.isValidId(zoneId)) { "رمز المنطقة غير صالح" }
      val docRef = db.collection("zones").document(zoneId)
      val snap = docRef.get().await()
      if (snap.exists()) {
        docRef.update(
          mapOf(
            "nameAr" to nameAr.trim(),
            "nameEn" to nameEn.trim(),
            "deliveryFeeIqd" to deliveryFeeIqd,
            "perKmFeeIqd" to perKmFeeIqd,
            "active" to active,
            "launchZone" to launchZone,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          ZoneConfig(
            nameAr = nameAr.trim(),
            nameEn = nameEn.trim(),
            deliveryFeeIqd = deliveryFeeIqd,
            perKmFeeIqd = perKmFeeIqd,
            launchZone = launchZone,
            active = active,
          ).toCreateMap(),
        ).await()
      }
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "UPSERT_ZONE",
        targetCollection = "zones",
        targetId = zoneId,
        afterSummary = "$nameAr — أجرة التوصيل: $deliveryFeeIqd د.ع",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "zones/$zoneId")
      Result.failure(e)
    }
  }

  // --- Merchants & Products ---
  fun observeApprovedMerchants(): Flow<List<MerchantStore>> =
    db.collection("merchants")
      .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
      .snapshots()
      .map { it.toObjects(MerchantStore::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants")

  fun observeOwnerMerchants(ownerUid: String): Flow<List<MerchantStore>> =
    db.collection("merchants")
      .whereEqualTo("ownerUid", ownerUid)
      .snapshots()
      .map { it.toObjects(MerchantStore::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants", ownerUid)

  fun observeAllMerchantsForStaff(): Flow<List<MerchantStore>> =
    db.collection("merchants")
      .snapshots()
      .map { it.toObjects(MerchantStore::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants")

  fun observeAvailableProducts(merchantId: String): Flow<List<ProductItem>> =
    db.collection("merchants").document(merchantId).collection("products")
      .whereEqualTo("available", true)
      .snapshots()
      .map { it.toObjects(ProductItem::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants/$merchantId/products")

  fun observeOwnerProducts(merchantId: String, ownerUid: String): Flow<List<ProductItem>> =
    db.collection("merchants").document(merchantId).collection("products")
      .whereEqualTo("ownerUid", ownerUid)
      .snapshots()
      .map { it.toObjects(ProductItem::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants/$merchantId/products", ownerUid)

  fun observeActiveOffers(merchantId: String): Flow<List<MerchantOffer>> =
    db.collection("merchants").document(merchantId).collection("offers")
      .whereEqualTo("active", true)
      .snapshots()
      .map { it.toObjects(MerchantOffer::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants/$merchantId/offers")

  fun observeOwnerOffers(merchantId: String, ownerUid: String): Flow<List<MerchantOffer>> =
    db.collection("merchants").document(merchantId).collection("offers")
      .whereEqualTo("ownerUid", ownerUid)
      .snapshots()
      .map { it.toObjects(MerchantOffer::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "merchants/$merchantId/offers", ownerUid)

  suspend fun registerMerchantStore(store: MerchantStore, forceApproved: Boolean = false): Result<String> {
    return try {
      val uid = requireUserId()
      val err = HassaValidation.validateStoreInput(store.storeName, store.ownerName, store.phone, store.address)
      if (err != null) return Result.failure(IllegalArgumentException(err))
      val docRef = db.collection("merchants").document()
      val payload = store.copy(
        ownerUid = uid,
        logoUrl = store.logoUrl.trim().take(120_000),
        openNow = false,
        approvalStatus = if (forceApproved) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name,
        subscriptionStatus = MerchantSubscriptionStatus.UNPAID.name,
        subscriptionFeeIqd = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
      ).toCreateMap()
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "merchants")
      Result.failure(e)
    }
  }

  suspend fun registerMerchantStoreWithSubscription(
    store: MerchantStore,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String = "",
  ): Result<String> {
    return try {
      val uid = requireUserId()
      val storeErr = HassaValidation.validateStoreInput(store.storeName, store.ownerName, store.phone, store.address)
      if (storeErr != null) return Result.failure(IllegalArgumentException(storeErr))
      val payErr = HassaValidation.validateManualSubscriptionReceipt(transferReference, receiptImageUrl)
      if (payErr != null) return Result.failure(IllegalArgumentException(payErr))

      val storeRef = db.collection("merchants").document()
      val payRef = db.collection("merchant_subscriptions").document()
      val cleanRef = transferReference.trim().take(80)
      val cleanReceipt = receiptImageUrl.trim().take(120_000)
      val payCode = HassaSubscriptionEngine.generatePaymentCode()

      val storeMap = store.copy(
        ownerUid = uid,
        logoUrl = store.logoUrl.trim().take(120_000),
        openNow = false,
        approvalStatus = ApprovalStatus.PENDING.name,
        subscriptionStatus = MerchantSubscriptionStatus.PENDING_VERIFICATION.name,
        subscriptionFeeIqd = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
        subscriptionExpiresAtMs = 0L,
        subscriptionPaidMonths = 0,
        subscriptionLastRef = cleanRef,
        subscriptionLastReceiptUrl = cleanReceipt,
        subscriptionLastPaymentId = payRef.id,
        subscriptionRequestCode = payCode,
        subscriptionConfirmationCode = "",
        subscriptionConfirmedByMerchant = false,
        subscriptionAdminReceiptUrl = "",
        subscriptionVerifiedAtMs = 0L,
        subscriptionNote = "تم رفع صورة دليل الوصل يدويّاً ($payCode) بقيمة 10,000 د.ع للمراجعة وتفعيل المتجر من الإدارة",
      ).toCreateMap()

      val paymentMap = MerchantSubscriptionPayment(
        merchantId = storeRef.id,
        ownerUid = uid,
        storeName = store.storeName.trim().take(120),
        ownerName = store.ownerName.trim().take(100),
        amountIqd = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
        targetCardNumber = HassaSubscriptionConfig.MASTERCARD_NUMBER,
        targetCardHolder = HassaSubscriptionConfig.MASTERCARD_HOLDER,
        senderName = senderName.trim().take(100),
        senderCardOrPhone = senderCardOrPhone.trim().take(60),
        transferReference = cleanRef,
        receiptImageUrl = cleanReceipt,
        paymentCode = payCode,
        billingMonthLabel = HassaSubscriptionEngine.currentBillingMonthLabel(),
        status = "PENDING_VERIFICATION",
      ).toCreateMap()

      val batch = db.batch()
      batch.set(storeRef, storeMap)
      batch.set(payRef, paymentMap)
      batch.commit().await()
      Result.success(storeRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "merchants")
      Result.failure(e)
    }
  }

  fun observeMyMerchantSubscriptions(ownerUid: String): Flow<List<MerchantSubscriptionPayment>> =
    db.collection("merchant_subscriptions")
      .whereEqualTo("ownerUid", ownerUid)
      .snapshots()
      .map { snap ->
        snap.toObjects(MerchantSubscriptionPayment::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "merchant_subscriptions", ownerUid)

  fun observeAllMerchantSubscriptionsForStaff(): Flow<List<MerchantSubscriptionPayment>> =
    db.collection("merchant_subscriptions")
      .snapshots()
      .map { snap ->
        snap.toObjects(MerchantSubscriptionPayment::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "merchant_subscriptions")

  suspend fun submitMerchantSubscriptionPayment(
    merchantId: String,
    storeName: String,
    ownerName: String,
    senderName: String,
    senderCardOrPhone: String,
    transferReference: String,
    receiptImageUrl: String = "",
    keepActiveIfValid: Boolean = false,
  ): Result<String> {
    return try {
      val uid = requireUserId()
      val payErr = HassaValidation.validateManualSubscriptionReceipt(transferReference, receiptImageUrl)
      if (payErr != null) return Result.failure(IllegalArgumentException(payErr))
      require(HassaValidation.isValidId(merchantId)) { "معرّف المتجر غير صالح" }

      val payRef = db.collection("merchant_subscriptions").document()
      val storeRef = db.collection("merchants").document(merchantId)
      val cleanRef = transferReference.trim().take(80)
      val cleanReceipt = receiptImageUrl.trim().take(120_000)
      val payCode = HassaSubscriptionEngine.generatePaymentCode()

      val paymentMap = MerchantSubscriptionPayment(
        merchantId = merchantId,
        ownerUid = uid,
        storeName = storeName.trim().take(120),
        ownerName = ownerName.trim().take(100),
        amountIqd = HassaSubscriptionConfig.MONTHLY_FEE_IQD,
        targetCardNumber = HassaSubscriptionConfig.MASTERCARD_NUMBER,
        targetCardHolder = HassaSubscriptionConfig.MASTERCARD_HOLDER,
        senderName = senderName.trim().take(100),
        senderCardOrPhone = senderCardOrPhone.trim().take(60),
        transferReference = cleanRef,
        receiptImageUrl = cleanReceipt,
        paymentCode = payCode,
        billingMonthLabel = HassaSubscriptionEngine.currentBillingMonthLabel(),
        status = "PENDING_VERIFICATION",
      ).toCreateMap()

      val storeUpdates = mutableMapOf<String, Any>(
        "subscriptionLastPaymentId" to payRef.id,
        "subscriptionRequestCode" to payCode,
        "subscriptionLastRef" to cleanRef,
        "subscriptionLastReceiptUrl" to cleanReceipt,
        "subscriptionConfirmedByMerchant" to false,
        "subscriptionNote" to "تم إرسال صورة دليل الوصل يدوياً ($payCode) بقيمة 10,000 د.ع للمراجعة من الإدارة",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!keepActiveIfValid) {
        storeUpdates["subscriptionStatus"] = MerchantSubscriptionStatus.PENDING_VERIFICATION.name
        storeUpdates["openNow"] = false
      }

      val batch = db.batch()
      batch.set(payRef, paymentMap)
      batch.update(storeRef, storeUpdates)
      batch.commit().await()
      Result.success(payRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "merchant_subscriptions")
      Result.failure(e)
    }
  }

  suspend fun reviewMerchantSubscriptionPayment(
    paymentId: String,
    merchantId: String,
    approved: Boolean,
    adminNote: String = "",
    confirmationCode: String = "",
    adminReceiptImageUrl: String = "",
    activateStoreNow: Boolean = true,
    commissionPercent: Double? = null,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val reviewerEmail = currentEmail().trim().take(120)
      val storeRef = db.collection("merchants").document(merchantId)
      val payRef = db.collection("merchant_subscriptions").document(paymentId)
      val storeSnap = storeRef.get().await()
      val existingExpires = storeSnap.getLong("subscriptionExpiresAtMs") ?: 0L
      val existingMonths = (storeSnap.getLong("subscriptionPaidMonths") ?: 0L).toInt()
      val existingApproval = storeSnap.getString("approvalStatus") ?: ApprovalStatus.PENDING.name
      val now = System.currentTimeMillis()
      val nextExpires = HassaSubscriptionEngine.nextExpiryAfterPayment(existingExpires, now)

      val cleanCode = if (approved) {
        confirmationCode.trim().take(40).ifBlank { HassaSubscriptionEngine.generateConfirmationCode() }
      } else {
        ""
      }
      val cleanAdminReceipt = adminReceiptImageUrl.trim().take(120_000)
      val cleanNote = adminNote.trim().take(400)

      val batch = db.batch()
      batch.update(
        payRef,
        mapOf(
          "status" to if (approved) "APPROVED" else "REJECTED",
          "confirmationCode" to cleanCode,
          "adminReceiptImageUrl" to cleanAdminReceipt,
          "adminNote" to cleanNote,
          "reviewedByUid" to uid,
          "reviewedByEmail" to reviewerEmail,
          "reviewedAtMs" to now,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val storeUpdates = if (approved) {
        mutableMapOf<String, Any>(
          "subscriptionStatus" to MerchantSubscriptionStatus.ACTIVE.name,
          "subscriptionFeeIqd" to HassaSubscriptionConfig.MONTHLY_FEE_IQD,
          "subscriptionExpiresAtMs" to nextExpires,
          "subscriptionPaidMonths" to (existingMonths + 1),
          "subscriptionLastPaymentId" to paymentId,
          "subscriptionConfirmationCode" to cleanCode,
          "subscriptionConfirmedByMerchant" to false,
          "subscriptionAdminReceiptUrl" to cleanAdminReceipt,
          "subscriptionVerifiedAtMs" to now,
          "subscriptionNote" to cleanNote.ifBlank {
            "تم تأكيد اشتراك 10,000 د.ع وتفعيل المتجر 30 يوماً • كود التفعيل: $cleanCode"
          },
          "updatedAt" to FieldValue.serverTimestamp(),
        ).apply {
          if (activateStoreNow || existingApproval == ApprovalStatus.PENDING.name) {
            put("approvalStatus", ApprovalStatus.APPROVED.name)
            put("openNow", true)
          }
          if (commissionPercent != null) {
            put("commissionPercent", commissionPercent.coerceIn(0.0, 50.0))
          }
        }
      } else {
        mutableMapOf<String, Any>(
          "subscriptionStatus" to MerchantSubscriptionStatus.REJECTED.name,
          "openNow" to false,
          "subscriptionLastPaymentId" to paymentId,
          "subscriptionConfirmationCode" to "",
          "subscriptionConfirmedByMerchant" to false,
          "subscriptionAdminReceiptUrl" to cleanAdminReceipt,
          "subscriptionVerifiedAtMs" to now,
          "subscriptionNote" to cleanNote.ifBlank { "لم يتم التحقق من حوالة الماستركارد (10,000 د.ع)" },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      }
      batch.update(storeRef, storeUpdates)
      batch.commit().await()

      writeAuditLog(
        actorUid = uid,
        actorRole = "FINANCE_MANAGER",
        action = "REVIEW_MERCHANT_SUBSCRIPTION",
        targetCollection = "merchant_subscriptions",
        targetId = paymentId,
        afterSummary = if (approved) {
          "تفعيل اشتراك شهري 10,000 د.ع لمتجر $merchantId • كود التفعيل: $cleanCode"
        } else {
          "رفض حوالة اشتراك $merchantId: ${cleanNote.ifBlank { "بدون سبب" }}"
        },
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchant_subscriptions/$paymentId")
      Result.failure(e)
    }
  }

  suspend fun confirmMerchantActivationCode(
    merchantId: String,
    enteredCode: String,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(HassaValidation.isValidId(merchantId)) { "معرّف المتجر غير صالح" }
      val codeErr = HassaValidation.validateConfirmationCode(enteredCode)
      if (codeErr != null) return Result.failure(IllegalArgumentException(codeErr))

      val storeRef = db.collection("merchants").document(merchantId)
      val snap = storeRef.get().await()
      val ownerUid = snap.getString("ownerUid").orEmpty()
      if (ownerUid != uid) {
        return Result.failure(IllegalStateException("لا تملك صلاحية تأكيد هذا المتجر"))
      }
      val expectedCode = snap.getString("subscriptionConfirmationCode").orEmpty().trim()
      if (expectedCode.isBlank()) {
        return Result.failure(IllegalStateException("لم يصدر كود تفعيل من الإدارة بعد"))
      }
      if (!expectedCode.equals(enteredCode.trim(), ignoreCase = true)) {
        return Result.failure(IllegalArgumentException("كود التفعيل المدخل غير مطابق لكود الإدارة"))
      }
      storeRef.update(
        mapOf(
          "subscriptionConfirmedByMerchant" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId")
      Result.failure(e)
    }
  }

  suspend fun deleteMerchantSubscriptionPayment(
    paymentId: String,
    storeName: String = "",
    status: String = "",
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(HassaValidation.isValidId(paymentId)) { "معرّف حالة الاشتراك غير صالح" }
      val ref = db.collection("merchant_subscriptions").document(paymentId)
      val snap = ref.get().await()
      if (!snap.exists()) {
        return Result.success(Unit)
      }
      val currentStatus = snap.getString("status").orEmpty()
      if (currentStatus != "APPROVED" && currentStatus != "REJECTED") {
        return Result.failure(IllegalStateException("يمكن حذف الحالات المؤكدة أو المرفوضة فقط بعد المراجعة"))
      }
      ref.delete().await()
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "DELETE_MERCHANT_SUBSCRIPTION",
        targetCollection = "merchant_subscriptions",
        targetId = paymentId,
        beforeSummary = "${storeName.ifBlank { snap.getString("storeName").orEmpty() }} ($currentStatus)",
        afterSummary = "تم حذف الحالة لتفادي التراكم",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "merchant_subscriptions/$paymentId")
      Result.failure(e)
    }
  }

  suspend fun clearReviewedMerchantSubscriptions(
    payments: List<MerchantSubscriptionPayment>,
  ): Result<Int> {
    return try {
      val uid = requireUserId()
      val reviewed = payments.filter {
        HassaValidation.isValidId(it.id) && (it.status == "APPROVED" || it.status == "REJECTED")
      }
      if (reviewed.isEmpty()) {
        return Result.success(0)
      }
      reviewed.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { item ->
          batch.delete(db.collection("merchant_subscriptions").document(item.id))
        }
        batch.commit().await()
      }
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "CLEAR_REVIEWED_SUBSCRIPTIONS",
        targetCollection = "merchant_subscriptions",
        targetId = "batch_${reviewed.size}",
        afterSummary = "تم حذف ${reviewed.size} حالة مؤكدة/مرفوضة من السجل",
      )
      Result.success(reviewed.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "merchant_subscriptions")
      Result.failure(e)
    }
  }

  suspend fun deleteMerchantStoreCase(
    merchantId: String,
    storeName: String = "",
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(HassaValidation.isValidId(merchantId)) { "معرّف المتجر غير صالح" }
      val ref = db.collection("merchants").document(merchantId)
      val snap = ref.get().await()
      if (!snap.exists()) {
        return Result.success(Unit)
      }
      val resolvedName = storeName.ifBlank { snap.getString("storeName").orEmpty() }
      val prevStatus = snap.getString("approvalStatus").orEmpty()
      val prevSub = snap.getString("subscriptionStatus").orEmpty()
      ref.delete().await()
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "DELETE_MERCHANT_STORE",
        targetCollection = "merchants",
        targetId = merchantId,
        beforeSummary = "$resolvedName • $prevStatus / $prevSub",
        afterSummary = "تم حذف سجل المتجر من لوحة الإدارة",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "merchants/$merchantId")
      Result.failure(e)
    }
  }

  suspend fun updateMerchantLogo(merchantId: String, logoUrl: String): Result<Unit> {
    return try {
      requireUserId()
      db.collection("merchants").document(merchantId).update(
        mapOf(
          "logoUrl" to logoUrl.trim().take(120_000),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId")
      Result.failure(e)
    }
  }

  suspend fun updateMerchantOpenState(merchantId: String, openNow: Boolean): Result<Unit> {
    return try {
      requireUserId()
      db.collection("merchants").document(merchantId).update(
        mapOf("openNow" to openNow, "updatedAt" to FieldValue.serverTimestamp()),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId")
      Result.failure(e)
    }
  }

  suspend fun updateMerchantApproval(
    merchantId: String,
    status: ApprovalStatus,
    commissionPercent: Double? = null,
    reasonNote: String = "",
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val updateMap = mutableMapOf<String, Any>(
        "approvalStatus" to status.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (status == ApprovalStatus.SUSPENDED || status == ApprovalStatus.REJECTED) {
        updateMap["openNow"] = false
      }
      if (commissionPercent != null) {
        updateMap["commissionPercent"] = commissionPercent.coerceIn(0.0, 50.0)
      }
      if (reasonNote.isNotBlank()) {
        updateMap["subscriptionNote"] = reasonNote.trim().take(400)
      }
      db.collection("merchants").document(merchantId).update(updateMap).await()
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "UPDATE_MERCHANT_STATUS",
        targetCollection = "merchants",
        targetId = merchantId,
        afterSummary = "${status.labelAr}${if (reasonNote.isNotBlank()) " • ${reasonNote.trim()}" else ""}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId")
      Result.failure(e)
    }
  }

  suspend fun addProduct(merchantId: String, product: ProductItem): Result<String> {
    return try {
      val uid = requireUserId()
      require(product.name.trim().length in 1..120) { "اسم المنتج مطلوب" }
      val docRef = db.collection("merchants").document(merchantId).collection("products").document()
      docRef.set(
        product.copy(
          merchantId = merchantId,
          ownerUid = uid,
          name = product.name.trim().take(120),
          imageUrl = product.imageUrl.trim().take(120_000),
        ).toCreateMap(),
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "merchants/$merchantId/products")
      Result.failure(e)
    }
  }

  suspend fun updateProduct(
    merchantId: String,
    productId: String,
    name: String,
    description: String,
    priceIqd: Long,
    stockQty: Long,
    categoryId: String,
    imageUrl: String,
    optionsSummary: String,
  ): Result<Unit> {
    return try {
      requireUserId()
      require(name.trim().length in 1..120) { "اسم المنتج مطلوب" }
      db.collection("merchants").document(merchantId).collection("products").document(productId)
        .update(
          mapOf(
            "name" to name.trim().take(120),
            "description" to description.trim(),
            "priceIqd" to priceIqd.coerceIn(0L, 100_000_000L),
            "stockQty" to stockQty.coerceIn(0L, 100_000L),
            "categoryId" to categoryId,
            "imageUrl" to imageUrl.trim().take(120_000),
            "optionsSummary" to optionsSummary.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId/products/$productId")
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(merchantId: String, productId: String): Result<Unit> {
    return try {
      requireUserId()
      db.collection("merchants").document(merchantId).collection("products").document(productId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "merchants/$merchantId/products/$productId")
      Result.failure(e)
    }
  }

  suspend fun toggleProductAvailability(merchantId: String, productId: String, available: Boolean): Result<Unit> {
    return try {
      requireUserId()
      db.collection("merchants").document(merchantId).collection("products").document(productId)
        .update(mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "merchants/$merchantId/products/$productId")
      Result.failure(e)
    }
  }

  suspend fun createOffer(merchantId: String, code: String, title: String, discountPercent: Long, minOrderIqd: Long): Result<Unit> {
    return try {
      val uid = requireUserId()
      val docRef = db.collection("merchants").document(merchantId).collection("offers").document()
      docRef.set(
        MerchantOffer(
          merchantId = merchantId,
          ownerUid = uid,
          code = code.trim().uppercase(),
          title = title.trim(),
          discountPercent = discountPercent.coerceIn(1L, 90L),
          minOrderIqd = minOrderIqd.coerceAtLeast(0L),
          active = true,
        ).toCreateMap(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "merchants/$merchantId/offers")
      Result.failure(e)
    }
  }

  // --- Orders & Tracking ---
  fun observeCustomerOrders(uid: String): Flow<List<HassaOrder>> =
    db.collection("orders")
      .whereEqualTo("customerUid", uid)
      .snapshots()
      .map { snap ->
        snap.toObjects(HassaOrder::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "orders", uid)

  fun observeMerchantOrders(ownerUid: String): Flow<List<HassaOrder>> =
    db.collection("orders")
      .whereEqualTo("merchantOwnerUid", ownerUid)
      .snapshots()
      .map { snap ->
        snap.toObjects(HassaOrder::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "orders", ownerUid)

  fun observeCaptainAssignedOrders(captainUid: String): Flow<List<HassaOrder>> =
    db.collection("orders")
      .whereEqualTo("captainUid", captainUid)
      .snapshots()
      .map { snap ->
        snap.toObjects(HassaOrder::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "orders", captainUid)

  fun observeOpenDispatchOrders(): Flow<List<HassaOrder>> =
    db.collection("orders")
      .whereEqualTo("dispatchOpen", true)
      .snapshots()
      .map { snap ->
        snap.toObjects(HassaOrder::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "orders")

  fun observeAllOrdersForStaff(): Flow<List<HassaOrder>> =
    db.collection("orders")
      .snapshots()
      .map { snap ->
        snap.toObjects(HassaOrder::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "orders")

  suspend fun placeOrder(
    merchant: MerchantStore,
    items: List<Pair<ProductItem, Int>>,
    zone: NinevehZone,
    deliveryAddress: String,
    paymentMethod: PaymentMethod,
    couponCode: String,
    couponDiscountPercent: Int,
    notes: String,
    customerLat: Double? = null,
    customerLng: Double? = null,
    customDeliveryFeeIqd: Long? = null,
    commissionPercentOverride: Double? = null,
    captainSharePercentOverride: Double? = null,
    customerDisplayNameOverride: String = "",
    transferReference: String = "",
    paymentReceiptUrl: String = "",
  ): Result<String> {
    return try {
      val uid = requireUserId()
      require(items.isNotEmpty()) { "السلة فارغة" }
      require(deliveryAddress.isNotBlank()) { "يرجى تحديد عنوان التوصيل" }
      require(paymentMethod == PaymentMethod.CASH_ON_DELIVERY) {
        "طريقة الدفع المتاحة للزبون هي الدفع نقداً عند الاستلام فقط"
      }

      // Authoritative pricing verification from Firestore product prices + live zone/platform config
      val verifiedSubtotal = items.sumOf { (product, qty) ->
        product.priceIqd.coerceAtLeast(0L) * qty.coerceAtLeast(1)
      }
      val pricing = HassaPricingEngine.calculateOrderPricing(
        subtotalIqd = verifiedSubtotal,
        zone = zone,
        couponDiscountPercent = couponDiscountPercent,
        commissionPercent = commissionPercentOverride ?: merchant.commissionPercent,
        captainSharePercent = captainSharePercentOverride ?: 80.0,
        customDeliveryFeeIqd = customDeliveryFeeIqd,
      )
      val summary = items.joinToString(" • ") { (product, qty) -> "${product.name} × $qty" }
      val totalCount = items.sumOf { it.second }.toLong().coerceAtLeast(1L)
      val safeCustomerName = customerDisplayNameOverride.ifBlank { currentDisplayName() }.trim().take(100).ifBlank { "زبون هسّه" }

      val docRef = db.collection("orders").document()
      val order = HassaOrder(
        customerUid = uid,
        customerName = safeCustomerName,
        merchantId = merchant.id,
        merchantName = merchant.storeName,
        merchantOwnerUid = merchant.ownerUid,
        zoneId = zone.id,
        categoryId = merchant.categoryId,
        deliveryAddress = deliveryAddress.trim().take(300),
        customerLat = customerLat?.takeIf { it in -90.0..90.0 },
        customerLng = customerLng?.takeIf { it in -180.0..180.0 },
        notes = notes.trim().take(400),
        paymentMethod = PaymentMethod.CASH_ON_DELIVERY.name,
        transferReference = "",
        paymentReceiptUrl = "",
        paymentConfirmedByAdmin = false,
        paymentConfirmedAtMs = 0L,
        couponCode = couponCode.trim().uppercase(),
        itemsSummary = summary.take(1000),
        itemCount = totalCount,
        subtotalIqd = pricing.subtotalIqd,
        discountIqd = pricing.discountIqd,
        deliveryFeeIqd = pricing.deliveryFeeIqd,
        commissionIqd = pricing.commissionIqd,
        captainEarningIqd = pricing.captainEarningIqd,
        totalIqd = pricing.totalIqd,
        dispatchOpen = false,
        status = OrderStatus.CREATED.name,
      )
      docRef.set(order.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "orders")
      Result.failure(e)
    }
  }

  suspend fun updateOrderStatusByMerchant(orderId: String, newStatus: OrderStatus, openDispatch: Boolean): Result<Unit> {
    return try {
      requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to newStatus.name,
          "dispatchOpen" to openDispatch,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun claimDispatchOrder(
    orderId: String,
    captainLat: Double? = null,
    captainLng: Double? = null,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val payload = mutableMapOf<String, Any>(
        "captainUid" to uid,
        "status" to OrderStatus.CAPTAIN_ASSIGNED.name,
        "dispatchOpen" to false,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (captainLat != null && captainLng != null && captainLat in -90.0..90.0 && captainLng in -180.0..180.0) {
        payload["captainLat"] = captainLat
        payload["captainLng"] = captainLng
        payload["captainLocationUpdatedAt"] = FieldValue.serverTimestamp()
      }
      db.collection("orders").document(orderId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun updateCaptainOrderLocation(
    orderId: String,
    captainLat: Double,
    captainLng: Double,
  ): Result<Unit> {
    return try {
      requireUserId()
      require(captainLat in -90.0..90.0 && captainLng in -180.0..180.0) { "إحداثيات غير صالحة" }
      db.collection("orders").document(orderId).update(
        mapOf(
          "captainLat" to captainLat,
          "captainLng" to captainLng,
          "captainLocationUpdatedAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun advanceOrderStatusByCaptain(
    orderId: String,
    nextStatus: OrderStatus,
    captainLat: Double? = null,
    captainLng: Double? = null,
  ): Result<Unit> {
    return try {
      requireUserId()
      val payload = mutableMapOf<String, Any>(
        "status" to nextStatus.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (nextStatus != OrderStatus.DELIVERED && captainLat != null && captainLng != null && captainLat in -90.0..90.0 && captainLng in -180.0..180.0) {
        payload["captainLat"] = captainLat
        payload["captainLng"] = captainLng
        payload["captainLocationUpdatedAt"] = FieldValue.serverTimestamp()
      }
      db.collection("orders").document(orderId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun rateDeliveredOrder(orderId: String, rating: Int, reviewText: String): Result<Unit> {
    return try {
      requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "rating" to rating.coerceIn(1, 5),
          "reviewText" to reviewText.trim().take(500),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
    return try {
      requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to OrderStatus.CANCELLED.name,
          "dispatchOpen" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun adminUpdateOrderDispatch(
    orderId: String,
    status: OrderStatus,
    dispatchOpen: Boolean,
    captainUid: String,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to status.name,
          "dispatchOpen" to dispatchOpen,
          "captainUid" to captainUid.trim(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(
        actorUid = uid,
        actorRole = "ADMIN",
        action = "UPDATE_ORDER_DISPATCH",
        targetCollection = "orders",
        targetId = orderId,
        afterSummary = "${status.labelAr}${if (captainUid.isNotBlank()) " • الكابتن: $captainUid" else ""}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  suspend fun adminConfirmOrderManualPayment(
    orderId: String,
    confirmed: Boolean,
    adminNote: String = "",
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val now = System.currentTimeMillis()
      val cleanNote = adminNote.trim().take(400)
      val effectiveNote = cleanNote.ifBlank {
        if (confirmed) "تم التحقق من وصل الحوالة اليدوية يدوياً من الإدارة" else "بانتظار إعادة التحقق من الحوالة اليدوية"
      }
      db.collection("orders").document(orderId).update(
        mapOf(
          "paymentConfirmedByAdmin" to confirmed,
          "paymentAdminNote" to effectiveNote,
          "paymentConfirmedByUid" to if (confirmed) uid else "",
          "paymentConfirmedAtMs" to if (confirmed) now else 0L,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(
        actorUid = uid,
        actorRole = "FINANCE_MANAGER",
        action = "CONFIRM_ORDER_MANUAL_PAYMENT",
        targetCollection = "orders",
        targetId = orderId,
        afterSummary = if (confirmed) {
          "تأكيد استلام الحوالة اليدوية للطلب $orderId"
        } else {
          "إلغاء تأكيد الحوالة للطلب $orderId: ${cleanNote.ifBlank { "مراجعة يدوية" }}"
        },
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
      Result.failure(e)
    }
  }

  // --- HASSA Custom Requests ---
  fun observeCustomerCustomRequests(uid: String): Flow<List<CustomRequest>> =
    db.collection("custom_requests")
      .whereEqualTo("customerUid", uid)
      .snapshots()
      .map { snap ->
        snap.toObjects(CustomRequest::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "custom_requests", uid)

  fun observeAllCustomRequestsForStaff(): Flow<List<CustomRequest>> =
    db.collection("custom_requests")
      .snapshots()
      .map { snap ->
        snap.toObjects(CustomRequest::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "custom_requests")

  suspend fun submitCustomRequest(request: CustomRequest): Result<String> {
    return try {
      val uid = requireUserId()
      val err = HassaValidation.validateCustomRequest(request.description, request.dropoffAddress, request.quantity.toInt())
      if (err != null) return Result.failure(IllegalArgumentException(err))
      val docRef = db.collection("custom_requests").document()
      docRef.set(
        request.copy(
          customerUid = uid,
          customerName = currentDisplayName().take(100),
          description = request.description.trim().take(1000),
          photoUrl = request.photoUrl.trim().take(120_000),
          knownMerchantName = request.knownMerchantName.trim().take(120),
          dropoffAddress = request.dropoffAddress.trim().take(300),
          notes = request.notes.trim().take(500),
          status = CustomRequestStatus.SUBMITTED.name,
        ).toCreateMap(),
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "custom_requests")
      Result.failure(e)
    }
  }

  suspend fun respondToCustomQuote(requestId: String, accept: Boolean): Result<Unit> {
    return try {
      requireUserId()
      val nextStatus = if (accept) CustomRequestStatus.ACCEPTED.name else CustomRequestStatus.REJECTED.name
      db.collection("custom_requests").document(requestId).update(
        mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp()),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "custom_requests/$requestId")
      Result.failure(e)
    }
  }

  suspend fun sendCustomRequestQuote(requestId: String, priceIqd: Long, deliveryFeeIqd: Long, adminNotes: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      db.collection("custom_requests").document(requestId).update(
        mapOf(
          "status" to CustomRequestStatus.QUOTED.name,
          "quotedPriceIqd" to priceIqd,
          "quotedDeliveryFeeIqd" to deliveryFeeIqd,
          "adminNotes" to adminNotes.trim(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(uid, "ADMIN", "QUOTE_CUSTOM_REQUEST", "custom_requests", requestId, afterSummary = "السعر: $priceIqd د.ع • التوصيل: $deliveryFeeIqd د.ع")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "custom_requests/$requestId")
      Result.failure(e)
    }
  }

  // --- Captains & Vehicles ---
  fun observeCaptainProfile(uid: String): Flow<CaptainProfile?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    db.collection("captains").document(uid)
      .snapshots()
      .map { it.toObject(CaptainProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.GET, "captains/$uid", uid)
      .collect { emit(it) }
  }

  fun observeAllCaptainsForStaff(): Flow<List<CaptainProfile>> =
    db.collection("captains")
      .snapshots()
      .map { it.toObjects(CaptainProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "captains")

  suspend fun registerCaptain(fullName: String, phone: String, zoneId: String, vehicleType: VehicleType, vehiclePlate: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      val err = HassaValidation.validateCaptainInput(fullName, phone, vehiclePlate)
      if (err != null) return Result.failure(IllegalArgumentException(err))
      val profile = CaptainProfile(
        uid = uid,
        fullName = fullName.trim(),
        phone = phone.trim(),
        email = currentEmail(),
        zoneId = zoneId,
        vehicleType = vehicleType.name,
        vehiclePlate = vehiclePlate.trim(),
        maxWeightKg = vehicleType.defaultMaxWeightKg,
        maxVolumeLabel = vehicleType.volumeLabelAr,
        vehicleApproved = false,
        approvalStatus = ApprovalStatus.PENDING.name,
        available = false,
      )
      db.collection("captains").document(uid).set(profile.toCreateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "captains/${auth.currentUser?.uid}")
      Result.failure(e)
    }
  }

  suspend fun setCaptainAvailabilityAndLocation(available: Boolean, lat: Double?, lng: Double?): Result<Unit> {
    return try {
      val uid = requireUserId()
      val updates = mutableMapOf<String, Any>(
        "available" to available,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      // Respect GPS consent: only send coordinates while online/available
      if (available && lat != null && lng != null) {
        updates["lat"] = lat
        updates["lng"] = lng
      }
      db.collection("captains").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "captains/${auth.currentUser?.uid}")
      Result.failure(e)
    }
  }

  suspend fun updateCaptainApproval(captainUid: String, status: ApprovalStatus, vehicleApproved: Boolean): Result<Unit> {
    return try {
      val uid = requireUserId()
      db.collection("captains").document(captainUid).update(
        mapOf(
          "approvalStatus" to status.name,
          "vehicleApproved" to vehicleApproved,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(uid, "ADMIN", "UPDATE_CAPTAIN_APPROVAL", "captains", captainUid, afterSummary = status.labelAr)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "captains/$captainUid")
      Result.failure(e)
    }
  }

  // --- Support Tickets & Settlements ---
  fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> =
    db.collection("support_tickets")
      .whereEqualTo("authorUid", uid)
      .snapshots()
      .map { it.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "support_tickets", uid)

  fun observeAllSupportTicketsForStaff(): Flow<List<SupportTicket>> =
    db.collection("support_tickets")
      .snapshots()
      .map { it.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "support_tickets")

  suspend fun submitSupportTicket(authorRole: String, orderId: String, subject: String, message: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      require(subject.trim().isNotEmpty() && message.trim().isNotEmpty()) { "يرجى ملء الموضوع والرسالة" }
      val docRef = db.collection("support_tickets").document()
      docRef.set(
        SupportTicket(
          authorUid = uid,
          authorName = currentDisplayName(),
          authorRole = authorRole,
          orderId = orderId.trim(),
          subject = subject.trim(),
          message = message.trim(),
          status = "OPEN",
        ).toCreateMap(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "support_tickets")
      Result.failure(e)
    }
  }

  suspend fun resolveSupportTicket(ticketId: String, status: String, resolutionNote: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      db.collection("support_tickets").document(ticketId).update(
        mapOf(
          "status" to status,
          "resolutionNote" to resolutionNote.trim(),
          "assignedAgentUid" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(uid, "SUPPORT_AGENT", "RESOLVE_TICKET", "support_tickets", ticketId, afterSummary = "تمت المعالجة")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
      Result.failure(e)
    }
  }

  fun observeMySettlements(uid: String): Flow<List<SettlementRecord>> =
    db.collection("settlements")
      .whereEqualTo("targetUid", uid)
      .snapshots()
      .map { it.toObjects(SettlementRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "settlements", uid)

  fun observeAllSettlementsForStaff(): Flow<List<SettlementRecord>> =
    db.collection("settlements")
      .snapshots()
      .map { it.toObjects(SettlementRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "settlements")

  suspend fun createSettlement(targetUid: String, targetName: String, targetRole: String, zoneId: String, grossIqd: Long, commissionIqd: Long, notes: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      val net = (grossIqd - commissionIqd).coerceAtLeast(0L)
      val docRef = db.collection("settlements").document()
      docRef.set(
        SettlementRecord(
          targetUid = targetUid,
          targetName = targetName,
          targetRole = targetRole,
          zoneId = zoneId,
          grossAmountIqd = grossIqd,
          commissionIqd = commissionIqd,
          netPayoutIqd = net,
          status = "PENDING",
          notes = notes.trim(),
          processedByUid = uid,
        ).toCreateMap(),
      ).await()
      writeAuditLog(uid, "FINANCE_MANAGER", "CREATE_SETTLEMENT", "settlements", docRef.id, afterSummary = "الصافي: $net د.ع")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "settlements")
      Result.failure(e)
    }
  }

  suspend fun updateSettlementStatus(settlementId: String, status: String): Result<Unit> {
    return try {
      val uid = requireUserId()
      db.collection("settlements").document(settlementId).update(
        mapOf(
          "status" to status,
          "processedByUid" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      writeAuditLog(uid, "FINANCE_MANAGER", "UPDATE_SETTLEMENT", "settlements", settlementId, afterSummary = status)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "settlements/$settlementId")
      Result.failure(e)
    }
  }

  // --- Super Admin & Staff RBAC ---
  fun observeAdminMember(uid: String): Flow<AdminMember?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    db.collection("admins").document(uid)
      .snapshots()
      .map { it.toObject(AdminMember::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.GET, "admins/$uid", uid)
      .collect { emit(it) }
  }

  fun observeAllAdminsForStaff(): Flow<List<AdminMember>> =
    db.collection("admins")
      .snapshots()
      .map { it.toObjects(AdminMember::class.java, ServerTimestampBehavior.ESTIMATE) }
      .guardFirestoreErrors(OperationType.LIST, "admins")

  fun observeAuditLogsForStaff(): Flow<List<AuditLogEntry>> =
    db.collection("audit_logs")
      .snapshots()
      .map { snap ->
        snap.toObjects(AuditLogEntry::class.java, ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .guardFirestoreErrors(OperationType.LIST, "audit_logs")

  suspend fun initializeSuperAdminOnce(): Result<Unit> {
    return try {
      val uid = requireUserId()
      val email = currentEmail()
      require(email.equals(HassaRbacEngine.BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)) {
        "تفعيل الإدارة الأولى محصور بحساب المالك المعتمد"
      }
      val adminRef = db.collection("admins").document(uid)
      if (!adminRef.get().await().exists()) {
        val superAdmin = AdminMember(
          uid = uid,
          email = email,
          displayName = currentDisplayName(),
          role = HassaRole.SUPER_ADMIN.name,
          allowedZones = NinevehZone.entries.map { it.id },
          permissions = HassaRbacEngine.defaultPermissionsForRole(HassaRole.SUPER_ADMIN).map { it.name },
          active = true,
          mfaVerified = true,
          createdByUid = uid,
        )
        adminRef.set(superAdmin.toCreateMap()).await()
      }
      seedDefaultZonesAndPlatform(uid, email)
      writeAuditLog(uid, "SUPER_ADMIN", "INITIALIZE_SUPER_ADMIN_AND_ECOSYSTEM", "admins", uid, afterSummary = "تم تفعيل إدارة هسّه ومناطق نينوى")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "admins/${auth.currentUser?.uid}")
      Result.failure(e)
    }
  }

  suspend fun upsertStaffAccount(
    targetUid: String,
    email: String,
    displayName: String,
    role: HassaRole,
    allowedZones: List<String>,
    permissions: List<String>,
    active: Boolean,
  ): Result<Unit> {
    return try {
      val actorUid = requireUserId()
      require(HassaValidation.isValidId(targetUid)) { "رمز الموظف غير صالح" }
      require(role != HassaRole.SUPER_ADMIN) { "لا يمكن إضافة حساب مدير عام إضافي من هنا" }
      val docRef = db.collection("admins").document(targetUid)
      val snap = docRef.get().await()
      if (snap.exists()) {
        docRef.update(
          mapOf(
            "email" to email.trim(),
            "displayName" to displayName.trim(),
            "role" to role.name,
            "allowedZones" to allowedZones,
            "permissions" to permissions,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          AdminMember(
            uid = targetUid.trim(),
            email = email.trim(),
            displayName = displayName.trim(),
            role = role.name,
            allowedZones = allowedZones,
            permissions = permissions,
            active = active,
            mfaVerified = false,
            createdByUid = actorUid,
          ).toCreateMap(),
        ).await()
      }
      writeAuditLog(actorUid, "SUPER_ADMIN", "UPSERT_STAFF_ACCOUNT", "admins", targetUid, afterSummary = "${role.labelAr} • ${if (active) "نشط" else "مجمّد"}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "admins/$targetUid")
      Result.failure(e)
    }
  }

  suspend fun updatePlatformSettings(
    serviceEnabled: Boolean,
    maintenanceMessageAr: String,
    minCustomerVersion: String,
    minCaptainVersion: String,
    minMerchantVersion: String,
    minAdminVersion: String,
    commissionPercent: Double,
    captainSharePercent: Double,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "serviceEnabled" to serviceEnabled,
        "maintenanceMessageAr" to maintenanceMessageAr.trim(),
        "minCustomerVersion" to minCustomerVersion.trim(),
        "minCaptainVersion" to minCaptainVersion.trim(),
        "minMerchantVersion" to minMerchantVersion.trim(),
        "minAdminVersion" to minAdminVersion.trim(),
        "defaultCommissionPercent" to commissionPercent,
        "captainSharePercent" to captainSharePercent,
        "superAdminUid" to uid,
        "superAdminEmail" to currentEmail(),
        "updatedByUid" to uid,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("platform_config").document("global").set(payload).await()
      writeAuditLog(uid, "SUPER_ADMIN", "UPDATE_PLATFORM_CONFIG", "platform_config", "global", afterSummary = "${if (serviceEnabled) "الخدمة نشطة" else "وضع الصيانة"} • العمولة: $commissionPercent%")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "platform_config/global")
      Result.failure(e)
    }
  }

  private suspend fun seedDefaultZonesAndPlatform(actorUid: String, actorEmail: String) {
    val batch = db.batch()
    NinevehZone.entries.forEach { z ->
      val ref = db.collection("zones").document(z.id)
      batch.set(
        ref,
        ZoneConfig(
          nameAr = z.nameAr,
          nameEn = z.nameEn,
          deliveryFeeIqd = z.defaultFeeIqd,
          perKmFeeIqd = z.perKmIqd,
          launchZone = z.isLaunchZone,
          active = z.isLaunchZone,
        ).toCreateMap(),
      )
    }
    val configRef = db.collection("platform_config").document("global")
    batch.set(
      configRef,
      mapOf(
        "serviceEnabled" to true,
        "maintenanceMessageAr" to "",
        "minCustomerVersion" to "1.0.0",
        "minCaptainVersion" to "1.0.0",
        "minMerchantVersion" to "1.0.0",
        "minAdminVersion" to "1.0.0",
        "defaultCommissionPercent" to 12.0,
        "captainSharePercent" to 80.0,
        "superAdminUid" to actorUid,
        "superAdminEmail" to actorEmail,
        "updatedByUid" to actorUid,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    )
    batch.commit().await()
  }

  private suspend fun writeAuditLog(
    actorUid: String,
    actorRole: String,
    action: String,
    targetCollection: String,
    targetId: String,
    beforeSummary: String = "",
    afterSummary: String = "",
    result: String = "SUCCESS",
  ) {
    try {
      val logRef = db.collection("audit_logs").document()
      logRef.set(
        AuditLogEntry(
          actorUid = actorUid,
          actorEmail = currentEmail(),
          actorRole = actorRole,
          action = action,
          targetCollection = targetCollection,
          targetId = targetId,
          beforeSummary = beforeSummary,
          afterSummary = afterSummary,
          result = result,
        ).toCreateMap(),
      ).await()
    } catch (_: Exception) {
      // Audit log failure should never crash an already-completed operation if non-staff triggers it
    }
  }
}
