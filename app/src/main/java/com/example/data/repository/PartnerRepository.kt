package com.example.data.repository

import com.example.data.model.ApprovalStatus
import com.example.data.model.DeliveryPartner
import com.example.data.model.OrderRecord
import com.example.data.model.PayoutRequest
import com.example.data.model.PlatformSettings
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PartnerRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

  fun observeMySellerProfile(userId: String): Flow<SellerProfile?> =
    db.collection("sellers").document(userId).snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
      }
      .catch { error ->
        logListenerError(error, OperationType.GET, "sellers/$userId")
        throw error
      }

  fun observeAllSellersForAdmin(): Flow<List<SellerProfile>> =
    db.collection("sellers").snapshots()
      .map { snap ->
        snap.toObjects(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "sellers")
        throw error
      }

  suspend fun registerOrUpdateSeller(profile: SellerProfile, isNew: Boolean): Result<Unit> {
    var path = "sellers"
    return try {
      val uid = requireUserId()
      require(profile.storeName.trim().length in 2..80) { "Store name must be 2-80 chars" }
      require(profile.ownerName.trim().length in 2..80) { "Owner name must be 2-80 chars" }
      require(profile.phone.filter { it.isDigit() }.length in 10..15) { "Valid phone required" }
      require(profile.city.trim().length in 2..60) { "City required" }
      require(profile.state.trim().length in 2..60) { "State required" }

      val docRef = db.collection("sellers").document(uid)
      path = docRef.path
      if (isNew) {
        docRef.set(
          mapOf(
            "ownerId" to uid,
            "storeName" to profile.storeName.trim().take(80),
            "ownerName" to profile.ownerName.trim().take(80),
            "phone" to profile.phone.trim().take(15),
            "city" to profile.city.trim().take(60),
            "state" to profile.state.trim().take(60),
            "gstOrPan" to profile.gstOrPan.trim().take(30),
            "bankAccountName" to profile.bankAccountName.trim().take(80),
            "bankAccountNumber" to profile.bankAccountNumber.trim().take(30),
            "ifscCode" to profile.ifscCode.trim().take(20),
            "upiId" to profile.upiId.trim().take(80),
            "status" to "pending",
            "totalSales" to 0.0,
            "totalCommission" to 0.0,
            "totalEarnings" to 0.0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "storeName" to profile.storeName.trim().take(80),
            "ownerName" to profile.ownerName.trim().take(80),
            "phone" to profile.phone.trim().take(15),
            "city" to profile.city.trim().take(60),
            "state" to profile.state.trim().take(60),
            "gstOrPan" to profile.gstOrPan.trim().take(30),
            "bankAccountName" to profile.bankAccountName.trim().take(80),
            "bankAccountNumber" to profile.bankAccountNumber.trim().take(30),
            "ifscCode" to profile.ifscCode.trim().take(20),
            "upiId" to profile.upiId.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateSellerStatus(sellerId: String, status: ApprovalStatus): Result<Unit> {
    val path = "sellers/$sellerId"
    return try {
      db.collection("sellers").document(sellerId).update(
        mapOf(
          "status" to status.wireValue,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeMyDeliveryProfile(userId: String): Flow<DeliveryPartner?> =
    db.collection("delivery_partners").document(userId).snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(DeliveryPartner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
      }
      .catch { error ->
        logListenerError(error, OperationType.GET, "delivery_partners/$userId")
        throw error
      }

  fun observeAllDeliveryPartnersForAdmin(): Flow<List<DeliveryPartner>> =
    db.collection("delivery_partners").snapshots()
      .map { snap ->
        snap.toObjects(DeliveryPartner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "delivery_partners")
        throw error
      }

  suspend fun registerOrUpdateDeliveryPartner(
    partner: DeliveryPartner,
    isNew: Boolean,
  ): Result<Unit> {
    var path = "delivery_partners"
    return try {
      val uid = requireUserId()
      require(partner.fullName.trim().length in 2..80) { "Full name required" }
      require(partner.phone.filter { it.isDigit() }.length in 10..15) { "Valid phone required" }
      require(Regex("^[0-9]{6}$").matches(partner.servicePinCode.trim())) { "6-digit PIN code required" }
      require(partner.city.trim().length in 2..60) { "City required" }
      val vehicle = partner.vehicleType.takeIf { it in listOf("Bike", "Scooter", "Bicycle", "Van") } ?: "Bike"

      val docRef = db.collection("delivery_partners").document(uid)
      path = docRef.path
      if (isNew) {
        docRef.set(
          mapOf(
            "ownerId" to uid,
            "fullName" to partner.fullName.trim().take(80),
            "phone" to partner.phone.trim().take(15),
            "vehicleType" to vehicle,
            "vehicleNumber" to partner.vehicleNumber.trim().take(30),
            "servicePinCode" to partner.servicePinCode.trim(),
            "city" to partner.city.trim().take(60),
            "status" to "pending",
            "available" to partner.available,
            "completedDeliveries" to 0L,
            "totalEarnings" to 0.0,
            "codCashInHand" to 0.0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "fullName" to partner.fullName.trim().take(80),
            "phone" to partner.phone.trim().take(15),
            "vehicleType" to vehicle,
            "vehicleNumber" to partner.vehicleNumber.trim().take(30),
            "servicePinCode" to partner.servicePinCode.trim(),
            "city" to partner.city.trim().take(60),
            "available" to partner.available,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleDeliveryAvailability(available: Boolean): Result<Unit> {
    var path = "delivery_partners"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("delivery_partners").document(uid)
      path = docRef.path
      docRef.update(
        mapOf(
          "available" to available,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateDeliveryPartnerStatus(
    partnerId: String,
    status: ApprovalStatus,
  ): Result<Unit> {
    val path = "delivery_partners/$partnerId"
    return try {
      db.collection("delivery_partners").document(partnerId).update(
        mapOf(
          "status" to status.wireValue,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeSellerPayouts(sellerId: String): Flow<List<PayoutRequest>> =
    db.collection("payout_requests")
      .whereEqualTo("sellerId", sellerId)
      .snapshots()
      .map { snap ->
        snap.toObjects(PayoutRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "payout_requests")
        throw error
      }

  fun observeAllPayoutsForAdmin(): Flow<List<PayoutRequest>> =
    db.collection("payout_requests").snapshots()
      .map { snap ->
        snap.toObjects(PayoutRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "payout_requests")
        throw error
      }

  suspend fun requestSellerPayout(
    order: OrderRecord,
    seller: SellerProfile,
  ): Result<Unit> {
    var path = "payout_requests"
    return try {
      val uid = requireUserId()
      require(order.sellerId == uid) { "Order does not belong to this seller" }
      require(order.status == "DELIVERED") { "Order must be delivered before payout" }
      require(order.paymentVerified) { "Payment verification & settlement required before payout" }
      val payoutSummary = seller.upiId.ifBlank {
        "${seller.bankAccountName} (${seller.bankAccountNumber})"
      }.ifBlank { "Bank/UPI Pending" }.take(120)

      val docRef = db.collection("payout_requests").document("pay_${order.id}")
      path = docRef.path
      docRef.set(
        mapOf(
          "sellerId" to uid,
          "sellerName" to seller.storeName.take(80),
          "orderId" to order.id,
          "orderNumber" to order.orderNumber,
          "grossAmount" to order.subtotal,
          "commissionAmount" to order.platformCommission,
          "netPayoutAmount" to order.sellerShare,
          "upiOrBankSummary" to payoutSummary,
          "status" to "requested",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminProcessPayout(
    payout: PayoutRequest,
    nextStatus: String,
    linkedOrder: OrderRecord?,
  ): Result<Unit> {
    val path = "payout_requests/${payout.id}"
    return try {
      if (nextStatus == "paid") {
        require(linkedOrder != null && linkedOrder.paymentVerified && linkedOrder.status == "DELIVERED") {
          "Settlement check failed: Order must be DELIVERED and paymentVerified before releasing payout."
        }
      }
      val batch = db.batch()
      batch.update(
        db.collection("payout_requests").document(payout.id),
        mapOf(
          "status" to nextStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      if (nextStatus == "paid" && linkedOrder != null) {
        batch.update(
          db.collection("orders").document(linkedOrder.id),
          mapOf(
            "payoutStatus" to "paid",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
    db.collection("users").snapshots()
      .map { snap ->
        snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "users")
        throw error
      }

  fun observePlatformSettings(): Flow<PlatformSettings> =
    db.collection("platform_settings").document("config").snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: PlatformSettings()
        } else PlatformSettings()
      }
      .catch { error ->
        logListenerError(error, OperationType.GET, "platform_settings/config")
        throw error
      }

  suspend fun adminSavePlatformSettings(settings: PlatformSettings): Result<Unit> {
    val path = "platform_settings/config"
    return try {
      db.collection("platform_settings").document("config").set(
        mapOf(
          "commissionPercent" to settings.commissionPercent.coerceIn(0.0, 50.0),
          "codEnabled" to settings.codEnabled,
          "adminWhatsappNumber" to settings.adminWhatsappNumber.trim().take(20),
          "businessLocation" to settings.businessLocation.trim().take(120),
          "razorpayMode" to settings.razorpayMode.trim().take(40),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private fun logListenerError(error: Throwable, op: OperationType, path: String) {
    if (auth.currentUser == null) return
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null) {
      handleFirestoreError(ex, op, path)
    }
  }
}
