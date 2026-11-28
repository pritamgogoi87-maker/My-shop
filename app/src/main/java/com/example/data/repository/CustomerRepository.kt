package com.example.data.repository

import com.example.core.CurrencyUtils
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductItem
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class CustomerRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

  fun observeProfile(userId: String): Flow<UserProfile?> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId).snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else null
        }
        .catch { error ->
          logListenerError(error, OperationType.GET, path, userId)
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(
    displayName: String,
    email: String,
    preferredLanguage: String,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      path = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val safeName = displayName.ifBlank { "MyShop User" }.take(80)
        val payload = mapOf(
          "userId" to uid,
          "displayName" to safeName,
          "email" to email.take(120),
          "phone" to "",
          "preferredLanguage" to (if (preferredLanguage == "hi") "hi" else "en"),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    displayName: String,
    phone: String,
    preferredLanguage: String,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Name cannot be empty" }
      val cleanPhone = phone.trim().take(20)
      val docRef = db.collection("users").document(uid)
      path = docRef.path
      docRef.update(
        mapOf(
          "displayName" to cleanName,
          "phone" to cleanPhone,
          "preferredLanguage" to (if (preferredLanguage == "hi") "hi" else "en"),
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

  fun observeAddresses(userId: String): Flow<List<DeliveryAddress>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/addresses"
    emitAll(
      db.collection("users").document(userId).collection("addresses").snapshots()
        .map { snap ->
          snap.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logListenerError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  suspend fun saveAddress(address: DeliveryAddress): Result<Unit> {
    var path = "users/addresses"
    return try {
      val uid = requireUserId()
      require(address.recipientName.trim().length in 1..80) { "Recipient name required" }
      require(address.phone.filter { it.isDigit() }.length in 10..15) { "Valid 10-digit phone required" }
      require(address.street.trim().length in 3..200) { "Street address must be at least 3 chars" }
      require(address.city.trim().length in 2..60) { "City required" }
      require(address.state.trim().length in 2..60) { "State required" }
      require(Regex("^[0-9]{6}$").matches(address.pinCode.trim())) { "6-digit Indian PIN code required" }

      val col = db.collection("users").document(uid).collection("addresses")
      val docRef = if (address.id.isNotBlank()) col.document(address.id) else col.document()
      path = docRef.path
      if (address.id.isBlank()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "label" to address.label.trim().ifBlank { "Home" }.take(30),
            "recipientName" to address.recipientName.trim().take(80),
            "phone" to address.phone.trim().take(15),
            "street" to address.street.trim().take(200),
            "city" to address.city.trim().take(60),
            "state" to address.state.trim().take(60),
            "pinCode" to address.pinCode.trim(),
            "defaultAddress" to address.defaultAddress,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "label" to address.label.trim().ifBlank { "Home" }.take(30),
            "recipientName" to address.recipientName.trim().take(80),
            "phone" to address.phone.trim().take(15),
            "street" to address.street.trim().take(200),
            "city" to address.city.trim().take(60),
            "state" to address.state.trim().take(60),
            "pinCode" to address.pinCode.trim(),
            "defaultAddress" to address.defaultAddress,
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

  suspend fun deleteAddress(addressId: String): Result<Unit> {
    var path = "users/addresses/$addressId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("addresses").document(addressId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeCart(userId: String): Flow<List<CartItem>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/cart"
    emitAll(
      db.collection("users").document(userId).collection("cart").snapshots()
        .map { snap ->
          snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logListenerError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  suspend fun addToCart(product: ProductItem, quantityDelta: Long = 1L): Result<Unit> {
    var path = "users/cart"
    return try {
      val uid = requireUserId()
      require(product.id.isNotBlank()) { "Invalid product" }
      require(product.stock > 0) { "Product is out of stock" }
      val docRef = db.collection("users").document(uid).collection("cart").document(product.id)
      path = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        val currentQty = existing.getLong("quantity") ?: 1L
        val nextQty = (currentQty + quantityDelta).coerceIn(1L, minOf(50L, product.stock))
        docRef.update(
          mapOf(
            "quantity" to nextQty,
            "unitPrice" to product.price,
            "productName" to product.title.take(120),
            "productImageUrl" to (product.imageUrls.firstOrNull() ?: "").take(500),
            "localPresetKey" to product.localPresetKey.take(60),
            "sellerName" to product.sellerName.take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload = mapOf(
          "productId" to product.id,
          "sellerId" to product.sellerId,
          "sellerName" to product.sellerName.take(80),
          "productName" to product.title.take(120),
          "productImageUrl" to (product.imageUrls.firstOrNull() ?: "").take(500),
          "localPresetKey" to product.localPresetKey.take(60),
          "unitPrice" to product.price,
          "quantity" to quantityDelta.coerceIn(1L, minOf(50L, product.stock)),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCartQuantity(productId: String, newQty: Long): Result<Unit> {
    var path = "users/cart/$productId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("cart").document(productId)
      path = docRef.path
      if (newQty <= 0L) {
        docRef.delete().await()
      } else {
        docRef.update(
          mapOf(
            "quantity" to newQty.coerceIn(1L, 50L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/wishlist"
    emitAll(
      db.collection("users").document(userId).collection("wishlist").snapshots()
        .map { snap ->
          snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logListenerError(error, OperationType.LIST, path, userId)
          throw error
        }
    )
  }

  suspend fun toggleWishlist(product: ProductItem, currentlyWishlisted: Boolean): Result<Unit> {
    var path = "users/wishlist/${product.id}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("wishlist").document(product.id)
      path = docRef.path
      if (currentlyWishlisted) {
        docRef.delete().await()
      } else {
        docRef.set(
          mapOf(
            "productId" to product.id,
            "productName" to product.title.take(120),
            "price" to product.price,
            "category" to product.category.take(50),
            "imageUrl" to (product.imageUrls.firstOrNull() ?: "").take(500),
            "localPresetKey" to product.localPresetKey.take(60),
            "createdAt" to FieldValue.serverTimestamp(),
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

  suspend fun placeOrdersFromCart(
    cartItems: List<CartItem>,
    address: DeliveryAddress,
    paymentMethod: PaymentMethod,
    commissionPercent: Double = 20.0,
  ): Result<List<String>> {
    var path = "orders"
    return try {
      val uid = requireUserId()
      require(cartItems.isNotEmpty()) { "Cart is empty" }
      require(Regex("^[0-9]{6}$").matches(address.pinCode.trim())) { "Invalid 6-digit PIN code" }

      val groupedBySeller = cartItems.groupBy { it.sellerId }
      val batch = db.batch()
      val createdOrderNumbers = mutableListOf<String>()

      groupedBySeller.entries.forEachIndexed { index, (sellerId, items) ->
        val orderRef = db.collection("orders").document()
        path = orderRef.path
        val subtotal = items.sumOf { it.unitPrice * it.quantity }
        val deliveryFee = if (subtotal >= 499.0) 0.0 else 40.0
        val totalAmount = subtotal + deliveryFee
        val (commission, sellerShare) = CurrencyUtils.splitCommission(subtotal, commissionPercent)
        val suffix = abs((uid + System.currentTimeMillis() + index).hashCode()) % 9000 + 1000
        val orderNumber = "MS-${suffix}-${index + 1}"
        createdOrderNumbers += orderNumber

        val lineItems = items.take(20).map { item ->
          mapOf(
            "productId" to item.productId,
            "productName" to item.productName.take(120),
            "price" to item.unitPrice,
            "quantity" to item.quantity,
            "localPresetKey" to item.localPresetKey,
          )
        }

        val paymentStatus = when (paymentMethod) {
          PaymentMethod.COD -> "pending_cod"
          PaymentMethod.ONLINE_RAZORPAY_UPI,
          PaymentMethod.ONLINE_RAZORPAY_CARD -> "awaiting_webhook_verification"
        }

        val orderPayload = mapOf(
          "orderNumber" to orderNumber,
          "customerId" to uid,
          "customerName" to address.recipientName.trim().take(80),
          "customerPhone" to address.phone.trim().take(15),
          "deliveryAddress" to "${address.street}, ${address.city}, ${address.state}".take(300),
          "deliveryPinCode" to address.pinCode.trim(),
          "sellerId" to sellerId,
          "sellerName" to (items.firstOrNull()?.sellerName ?: "MyShop Seller").take(80),
          "deliveryPartnerId" to "",
          "deliveryPartnerName" to "",
          "deliveryPartnerPhone" to "",
          "items" to lineItems,
          "subtotal" to subtotal,
          "deliveryFee" to deliveryFee,
          "totalAmount" to totalAmount,
          "platformCommission" to commission,
          "sellerShare" to sellerShare,
          "paymentMethod" to paymentMethod.wireValue,
          "paymentStatus" to paymentStatus,
          "paymentVerified" to false,
          "codCollected" to false,
          "codAmount" to (if (paymentMethod == PaymentMethod.COD) totalAmount else 0.0),
          "status" to "PLACED",
          "proofOfDeliveryUri" to "",
          "cancellationReason" to "",
          "payoutStatus" to "unsettled",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        batch.set(orderRef, orderPayload)
      }

      cartItems.forEach { item ->
        val cartRef = db.collection("users").document(uid).collection("cart").document(item.productId)
        batch.delete(cartRef)
      }

      batch.commit().await()
      Result.success(createdOrderNumbers)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  private fun logListenerError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(ex, op, path)
    }
  }
}
