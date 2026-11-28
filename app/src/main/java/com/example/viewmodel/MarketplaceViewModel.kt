package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.LanguagePreferences
import com.example.data.model.ApprovalStatus
import com.example.data.model.CartItem
import com.example.data.model.CategoryItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.DeliveryPartner
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PlatformSettings
import com.example.data.model.ProductItem
import com.example.data.model.SellerProfile
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.CatalogRepository
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.PartnerRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MarketplaceViewModel(
  private val customerRepo: CustomerRepository,
  private val catalogRepo: CatalogRepository,
  private val orderRepo: OrderRepository,
  private val partnerRepo: PartnerRepository,
  private val languagePrefs: LanguagePreferences,
  val currentUserId: String,
  val currentUserEmail: String,
  val currentUserName: String,
) : ViewModel() {

  val isAdmin: Boolean =
    currentUserEmail.equals("gogoipritam731@gmail.com", ignoreCase = true)

  val language: StateFlow<AppLanguage> = languagePrefs.languageFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.EN)

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val userProfile: StateFlow<UiState<UserProfile?>> =
    customerRepo.observeProfile(currentUserId).toUiState("profile")

  val addresses: StateFlow<UiState<List<DeliveryAddress>>> =
    customerRepo.observeAddresses(currentUserId).toUiState("addresses")

  val cartItems: StateFlow<UiState<List<CartItem>>> =
    customerRepo.observeCart(currentUserId).toUiState("cart")

  val wishlistItems: StateFlow<UiState<List<WishlistItem>>> =
    customerRepo.observeWishlist(currentUserId).toUiState("wishlist")

  val categories: StateFlow<UiState<List<CategoryItem>>> =
    catalogRepo.observeActiveCategories().toUiState("categories")

  val products: StateFlow<UiState<List<ProductItem>>> =
    catalogRepo.observeActiveProducts().toUiState("products")

  val customerOrders: StateFlow<UiState<List<OrderRecord>>> =
    orderRepo.observeCustomerOrders(currentUserId).toUiState("customerOrders")

  val mySellerProfile: StateFlow<UiState<SellerProfile?>> =
    partnerRepo.observeMySellerProfile(currentUserId).toUiState("sellerProfile")

  val sellerProducts: StateFlow<UiState<List<ProductItem>>> =
    catalogRepo.observeSellerProducts(currentUserId).toUiState("sellerProducts")

  val sellerOrders: StateFlow<UiState<List<OrderRecord>>> =
    orderRepo.observeSellerOrders(currentUserId).toUiState("sellerOrders")

  val sellerPayouts: StateFlow<UiState<List<PayoutRequest>>> =
    partnerRepo.observeSellerPayouts(currentUserId).toUiState("sellerPayouts")

  val myDeliveryProfile: StateFlow<UiState<DeliveryPartner?>> =
    partnerRepo.observeMyDeliveryProfile(currentUserId).toUiState("deliveryProfile")

  val deliveryOrders: StateFlow<UiState<List<OrderRecord>>> =
    orderRepo.observeDeliveryOrders(currentUserId).toUiState("deliveryOrders")

  val platformSettings: StateFlow<PlatformSettings> =
    partnerRepo.observePlatformSettings()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(PlatformSettings())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

  // Admin-gated streams (empty for non-admin users so no PERMISSION_DENIED errors ever occur)
  val adminUsers: StateFlow<UiState<List<UserProfile>>> =
    (if (isAdmin) partnerRepo.observeAllUsersForAdmin() else flowOf(emptyList()))
      .toUiState("adminUsers")

  val adminSellers: StateFlow<UiState<List<SellerProfile>>> =
    (if (isAdmin) partnerRepo.observeAllSellersForAdmin() else flowOf(emptyList()))
      .toUiState("adminSellers")

  val adminDeliveryPartners: StateFlow<UiState<List<DeliveryPartner>>> =
    (if (isAdmin) partnerRepo.observeAllDeliveryPartnersForAdmin() else flowOf(emptyList()))
      .toUiState("adminPartners")

  val adminCategories: StateFlow<UiState<List<CategoryItem>>> =
    (if (isAdmin) catalogRepo.observeAllCategoriesForAdmin() else flowOf(emptyList()))
      .toUiState("adminCategories")

  val adminProducts: StateFlow<UiState<List<ProductItem>>> =
    (if (isAdmin) catalogRepo.observeAllProductsForAdmin() else flowOf(emptyList()))
      .toUiState("adminProducts")

  val adminOrders: StateFlow<UiState<List<OrderRecord>>> =
    (if (isAdmin) orderRepo.observeAllOrdersForAdmin() else flowOf(emptyList()))
      .toUiState("adminOrders")

  val adminPayouts: StateFlow<UiState<List<PayoutRequest>>> =
    (if (isAdmin) partnerRepo.observeAllPayoutsForAdmin() else flowOf(emptyList()))
      .toUiState("adminPayouts")

  init {
    viewModelScope.launch {
      customerRepo.ensureUserProfile(
        displayName = currentUserName,
        email = currentUserEmail,
        preferredLanguage = language.value.code,
      )
    }
  }

  fun clearToast() {
    _toastMessage.value = null
  }

  fun showToast(msg: String) {
    _toastMessage.value = msg
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      languagePrefs.setLanguage(lang)
      val prof = (userProfile.value as? UiState.Success)?.data
      if (prof != null) {
        customerRepo.updateUserProfile(prof.displayName, prof.phone, lang.code)
      }
    }
  }

  fun updateProfile(name: String, phone: String) = runAction("Profile saved") {
    customerRepo.updateUserProfile(name, phone, language.value.code)
  }

  fun saveAddress(address: DeliveryAddress) = runAction("Delivery address saved") {
    customerRepo.saveAddress(address)
  }

  fun deleteAddress(addressId: String) = runAction("Address removed") {
    customerRepo.deleteAddress(addressId)
  }

  fun addToCart(product: ProductItem, qty: Long = 1L) = runAction("Added to cart") {
    customerRepo.addToCart(product, qty)
  }

  fun updateCartQty(productId: String, qty: Long) {
    viewModelScope.launch {
      val result = customerRepo.updateCartQuantity(productId, qty)
      result.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update cart" }
    }
  }

  fun toggleWishlist(product: ProductItem, isWishlisted: Boolean) {
    viewModelScope.launch {
      val res = customerRepo.toggleWishlist(product, isWishlisted)
      res.onSuccess {
        _toastMessage.value = if (isWishlisted) "Removed from wishlist" else "Saved to wishlist"
      }.onFailure {
        _toastMessage.value = it.localizedMessage ?: "Wishlist update failed"
      }
    }
  }

  fun checkout(
    cart: List<CartItem>,
    address: DeliveryAddress,
    paymentMethod: PaymentMethod,
    onPlaced: (List<String>, Double) -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val subtotal = cart.sumOf { it.unitPrice * it.quantity }
      val total = subtotal + if (subtotal >= 499.0) 0.0 else 40.0
      val res = customerRepo.placeOrdersFromCart(
        cartItems = cart,
        address = address,
        paymentMethod = paymentMethod,
        commissionPercent = platformSettings.value.commissionPercent,
      )
      _isBusy.value = false
      res.onSuccess { orderNumbers ->
        _toastMessage.value = "Order placed: ${orderNumbers.joinToString()}"
        onPlaced(orderNumbers, total)
      }.onFailure {
        _toastMessage.value = it.localizedMessage ?: "Checkout failed"
      }
    }
  }

  fun cancelOrder(order: OrderRecord, reason: String) = runAction("Order cancelled") {
    orderRepo.customerCancelOrder(order, reason)
  }

  fun registerOrUpdateSeller(profile: SellerProfile, isNew: Boolean) =
    runAction(if (isNew) "Seller application submitted for Admin approval" else "Seller profile updated") {
      partnerRepo.registerOrUpdateSeller(profile, isNew)
    }

  fun saveSellerProduct(seller: SellerProfile, product: ProductItem) =
    runAction("Product saved") {
      catalogRepo.saveProduct(seller.ownerId, seller.storeName, product)
    }

  fun deleteProduct(productId: String) = runAction("Product deleted") {
    catalogRepo.deleteProduct(productId)
  }

  fun sellerUpdateOrderStatus(orderId: String, nextStatus: OrderStatus, reason: String = "") =
    runAction("Order updated to ${nextStatus.labelEn}") {
      orderRepo.sellerUpdateOrderStatus(orderId, nextStatus, reason)
    }

  fun requestSellerPayout(order: OrderRecord, seller: SellerProfile) =
    runAction("Payout request submitted") {
      partnerRepo.requestSellerPayout(order, seller)
    }

  fun registerOrUpdateDeliveryPartner(partner: DeliveryPartner, isNew: Boolean) =
    runAction(if (isNew) "Delivery application submitted for Admin approval" else "Delivery profile updated") {
      partnerRepo.registerOrUpdateDeliveryPartner(partner, isNew)
    }

  fun toggleDeliveryAvailability(available: Boolean) =
    runAction(if (available) "You are now online for deliveries" else "Availability set to offline") {
      partnerRepo.toggleDeliveryAvailability(available)
    }

  fun deliveryUpdateOrder(
    order: OrderRecord,
    nextStatus: OrderStatus,
    codCollected: Boolean,
    proofUri: String,
  ) = runAction("Delivery status updated: ${nextStatus.labelEn}") {
    orderRepo.deliveryUpdateOrder(order, nextStatus, codCollected, proofUri)
  }

  fun adminSeedCatalog() = runAction("Dhemaji & All-India starter catalog seeded") {
    catalogRepo.seedStarterCatalog()
  }

  fun adminUpdateSellerStatus(sellerId: String, status: ApprovalStatus) =
    runAction("Seller status: ${status.wireValue}") {
      partnerRepo.adminUpdateSellerStatus(sellerId, status)
    }

  fun adminUpdateDeliveryStatus(partnerId: String, status: ApprovalStatus) =
    runAction("Delivery partner status: ${status.wireValue}") {
      partnerRepo.adminUpdateDeliveryPartnerStatus(partnerId, status)
    }

  fun adminSaveCategory(category: CategoryItem) = runAction("Category saved") {
    catalogRepo.saveCategory(category)
  }

  fun adminAssignDeliveryPartner(orderId: String, partner: DeliveryPartner) =
    runAction("Assigned to ${partner.fullName}") {
      orderRepo.adminAssignDeliveryPartner(orderId, partner)
    }

  fun adminVerifySettlement(order: OrderRecord) =
    runAction("Payment verified & settlement unlocked") {
      orderRepo.adminVerifySettlement(order)
    }

  fun adminMarkRefunded(orderId: String) = runAction("Refund marked processed") {
    orderRepo.adminMarkRefunded(orderId)
  }

  fun adminProcessPayout(payout: PayoutRequest, nextStatus: String, linkedOrder: OrderRecord?) =
    runAction("Payout marked $nextStatus") {
      partnerRepo.adminProcessPayout(payout, nextStatus, linkedOrder)
    }

  fun adminSavePlatformSettings(settings: PlatformSettings) = runAction("Platform settings saved") {
    partnerRepo.adminSavePlatformSettings(settings)
  }

  private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = block()
      _isBusy.value = false
      res.onSuccess {
        _toastMessage.value = successMessage
      }.onFailure { err ->
        _toastMessage.value = err.localizedMessage ?: "Operation failed"
      }
    }
  }

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MarketplaceVM", "Error observing $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )
}
