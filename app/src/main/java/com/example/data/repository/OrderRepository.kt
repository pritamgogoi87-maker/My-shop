package com.example.data.repository

import com.example.data.model.DeliveryPartner
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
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

class OrderRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  fun observeCustomerOrders(customerId: String): Flow<List<OrderRecord>> =
    db.collection("orders")
      .whereEqualTo("customerId", customerId)
      .snapshots()
      .map { snap ->
        snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "orders", customerId)
        throw error
      }

  fun observeSellerOrders(sellerId: String): Flow<List<OrderRecord>> =
    db.collection("orders")
      .whereEqualTo("sellerId", sellerId)
      .snapshots()
      .map { snap ->
        snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "orders", sellerId)
        throw error
      }

  fun observeDeliveryOrders(partnerId: String): Flow<List<OrderRecord>> =
    db.collection("orders")
      .whereEqualTo("deliveryPartnerId", partnerId)
      .snapshots()
      .map { snap ->
        snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "orders", partnerId)
        throw error
      }

  fun observeAllOrdersForAdmin(): Flow<List<OrderRecord>> =
    db.collection("orders")
      .snapshots()
      .map { snap ->
        snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "orders", auth.currentUser?.uid ?: "")
        throw error
      }

  suspend fun customerCancelOrder(order: OrderRecord, reason: String): Result<Unit> {
    val path = "orders/${order.id}"
    return try {
      require(order.status in listOf("PLACED", "CONFIRMED", "PACKED")) {
        "Cannot cancel order after pickup"
      }
      val nextPaymentStatus = if (order.paymentVerified) "refund_requested" else order.paymentStatus
      db.collection("orders").document(order.id).update(
        mapOf(
          "status" to OrderStatus.CANCELLED.wireValue,
          "cancellationReason" to reason.trim().ifBlank { "Cancelled by customer" }.take(200),
          "paymentStatus" to nextPaymentStatus,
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

  suspend fun sellerUpdateOrderStatus(
    orderId: String,
    nextStatus: OrderStatus,
    reason: String = "",
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      require(nextStatus in listOf(OrderStatus.CONFIRMED, OrderStatus.PACKED, OrderStatus.CANCELLED)) {
        "Invalid seller status transition"
      }
      val payload = mutableMapOf<String, Any>(
        "status" to nextStatus.wireValue,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (nextStatus == OrderStatus.CANCELLED) {
        payload["cancellationReason"] = reason.trim().ifBlank { "Cancelled by seller" }.take(200)
      }
      db.collection("orders").document(orderId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deliveryUpdateOrder(
    order: OrderRecord,
    nextStatus: OrderStatus,
    codCollected: Boolean,
    proofUri: String,
  ): Result<Unit> {
    val path = "orders/${order.id}"
    return try {
      require(nextStatus in listOf(OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED)) {
        "Invalid delivery status"
      }
      db.collection("orders").document(order.id).update(
        mapOf(
          "status" to nextStatus.wireValue,
          "codCollected" to codCollected,
          "proofOfDeliveryUri" to proofUri.take(500),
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

  suspend fun adminAssignDeliveryPartner(
    orderId: String,
    partner: DeliveryPartner,
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      db.collection("orders").document(orderId).update(
        mapOf(
          "deliveryPartnerId" to partner.ownerId,
          "deliveryPartnerName" to partner.fullName.take(80),
          "deliveryPartnerPhone" to partner.phone.take(20),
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

  suspend fun adminVerifySettlement(order: OrderRecord): Result<Unit> {
    val path = "orders/${order.id}"
    return try {
      val nextPayoutStatus = if (order.status == "DELIVERED" && order.payoutStatus == "unsettled") {
        "eligible"
      } else {
        order.payoutStatus
      }
      db.collection("orders").document(order.id).update(
        mapOf(
          "paymentVerified" to true,
          "paymentStatus" to "verified_paid",
          "payoutStatus" to nextPayoutStatus,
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

  suspend fun adminMarkRefunded(orderId: String): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      db.collection("orders").document(orderId).update(
        mapOf(
          "paymentStatus" to "refunded",
          "status" to OrderStatus.CANCELLED.wireValue,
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

  private fun logListenerError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
    if (auth.currentUser?.uid != expectedUid) return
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
