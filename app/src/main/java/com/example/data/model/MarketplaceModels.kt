package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class ApprovalStatus(val wireValue: String) {
  PENDING("pending"),
  APPROVED("approved"),
  REJECTED("rejected");

  companion object {
    fun fromWire(value: String?): ApprovalStatus =
      entries.firstOrNull { it.wireValue == value } ?: PENDING
  }
}

enum class OrderStatus(val wireValue: String, val labelEn: String, val labelHi: String) {
  PLACED("PLACED", "Order Placed", "ऑर्डर दर्ज"),
  CONFIRMED("CONFIRMED", "Confirmed by Seller", "विक्रेता द्वारा पुष्टि"),
  PACKED("PACKED", "Packed & Ready", "पैक और तैयार"),
  PICKED_UP("PICKED_UP", "Picked Up", "पिक अप हो गया"),
  OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "Out for Delivery", "डिलीवरी के लिए निकला"),
  DELIVERED("DELIVERED", "Delivered", "डिलीवर हो गया"),
  CANCELLED("CANCELLED", "Cancelled", "रद्द");

  companion object {
    fun fromWire(value: String?): OrderStatus =
      entries.firstOrNull { it.wireValue == value } ?: PLACED
  }
}

enum class PaymentMethod(val wireValue: String, val labelEn: String, val labelHi: String) {
  COD("COD", "Cash on Delivery", "कैश ऑन डिलीवरी"),
  ONLINE_RAZORPAY_UPI("ONLINE_RAZORPAY_UPI", "UPI / Razorpay", "UPI / रेज़रपे"),
  ONLINE_RAZORPAY_CARD("ONLINE_RAZORPAY_CARD", "Card / NetBanking (Razorpay)", "कार्ड / नेटबैंकिंग");

  companion object {
    fun fromWire(value: String?): PaymentMethod =
      entries.firstOrNull { it.wireValue == value } ?: COD
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val phone: String = "",
  val preferredLanguage: String = "en",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
  @DocumentId val id: String = "",
  val userId: String = "",
  val label: String = "Home",
  val recipientName: String = "",
  val phone: String = "",
  val street: String = "",
  val city: String = "Dhemaji",
  val state: String = "Assam",
  val pinCode: String = "787057",
  val defaultAddress: Boolean = false,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItem(
  @DocumentId val id: String = "",
  val productId: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val productName: String = "",
  val productImageUrl: String = "",
  val localPresetKey: String = "",
  val unitPrice: Double = 0.0,
  val quantity: Long = 1L,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
  @DocumentId val id: String = "",
  val productId: String = "",
  val productName: String = "",
  val price: Double = 0.0,
  val category: String = "",
  val imageUrl: String = "",
  val localPresetKey: String = "",
  val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SellerProfile(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val storeName: String = "",
  val ownerName: String = "",
  val phone: String = "",
  val city: String = "Dhemaji",
  val state: String = "Assam",
  val gstOrPan: String = "",
  val bankAccountName: String = "",
  val bankAccountNumber: String = "",
  val ifscCode: String = "",
  val upiId: String = "",
  val status: String = "pending",
  val totalSales: Double = 0.0,
  val totalCommission: Double = 0.0,
  val totalEarnings: Double = 0.0,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryPartner(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val fullName: String = "",
  val phone: String = "",
  val vehicleType: String = "Bike",
  val vehicleNumber: String = "",
  val servicePinCode: String = "787057",
  val city: String = "Dhemaji",
  val status: String = "pending",
  val available: Boolean = true,
  val completedDeliveries: Long = 0L,
  val totalEarnings: Double = 0.0,
  val codCashInHand: Double = 0.0,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
  @DocumentId val id: String = "",
  val nameEn: String = "",
  val nameHi: String = "",
  val iconKey: String = "category",
  val sortOrder: Long = 0L,
  val active: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
  @DocumentId val id: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "",
  val price: Double = 0.0,
  val mrp: Double = 0.0,
  val stock: Long = 0L,
  val imageUrls: List<String> = emptyList(),
  val localPresetKey: String = "",
  val active: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
  @DocumentId val id: String = "",
  val orderNumber: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val deliveryAddress: String = "",
  val deliveryPinCode: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val deliveryPartnerId: String = "",
  val deliveryPartnerName: String = "",
  val deliveryPartnerPhone: String = "",
  val items: List<Map<String, Any>> = emptyList(),
  val subtotal: Double = 0.0,
  val deliveryFee: Double = 0.0,
  val totalAmount: Double = 0.0,
  val platformCommission: Double = 0.0,
  val sellerShare: Double = 0.0,
  val paymentMethod: String = "COD",
  val paymentStatus: String = "pending_cod",
  val paymentVerified: Boolean = false,
  val codCollected: Boolean = false,
  val codAmount: Double = 0.0,
  val status: String = "PLACED",
  val proofOfDeliveryUri: String = "",
  val cancellationReason: String = "",
  val payoutStatus: String = "unsettled",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PayoutRequest(
  @DocumentId val id: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val orderId: String = "",
  val orderNumber: String = "",
  val grossAmount: Double = 0.0,
  val commissionAmount: Double = 0.0,
  val netPayoutAmount: Double = 0.0,
  val upiOrBankSummary: String = "",
  val status: String = "requested",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
  @DocumentId val id: String = "",
  val commissionPercent: Double = 20.0,
  val codEnabled: Boolean = true,
  val adminWhatsappNumber: String = "+916000871696",
  val businessLocation: String = "Dhemaji, Assam, India",
  val razorpayMode: String = "test_or_unconfigured",
  val updatedAt: Timestamp? = null,
)
