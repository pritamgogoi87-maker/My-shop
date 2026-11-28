package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val label: String) {
  EN("en", "English"),
  HI("hi", "हिन्दी");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: EN
  }
}

private val Context.myShopDataStore by preferencesDataStore(name = "myshop_prefs")

class LanguagePreferences(private val context: Context) {
  private val keyLang = stringPreferencesKey("app_language")

  val languageFlow: Flow<AppLanguage> = context.myShopDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[keyLang])
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.myShopDataStore.edit { prefs ->
      prefs[keyLang] = language.code
    }
  }
}

data class AppStrings(
  val appName: String,
  val locationBadge: String,
  val navShop: String,
  val navCart: String,
  val navOrders: String,
  val navPartner: String,
  val navAccount: String,
  val searchHint: String,
  val allCategories: String,
  val featuredBannerTitle: String,
  val featuredBannerSubtitle: String,
  val assamSpotlightTitle: String,
  val assamSpotlightSubtitle: String,
  val addToCart: String,
  val buyNow: String,
  val outOfStock: String,
  val inStock: String,
  val emptyCartTitle: String,
  val emptyCartSubtitle: String,
  val browseProducts: String,
  val checkoutTitle: String,
  val placeOrder: String,
  val deliveryAddress: String,
  val addAddress: String,
  val paymentMethod: String,
  val cashOnDelivery: String,
  val onlinePayment: String,
  val orderHistory: String,
  val cancelOrder: String,
  val whatsappSupport: String,
  val sellerHub: String,
  val deliveryHub: String,
  val adminConsole: String,
  val signInWithGoogle: String,
  val signOut: String,
  val wishlist: String,
  val policiesTitle: String,
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
  AppLanguage.EN -> AppStrings(
    appName = "MyShop",
    locationBadge = "Dhemaji, Assam • All India",
    navShop = "Shop",
    navCart = "Cart",
    navOrders = "Orders",
    navPartner = "Hub",
    navAccount = "Account",
    searchHint = "Search products, Assam crafts, electronics...",
    allCategories = "All",
    featuredBannerTitle = "Assam & All-India Marketplace",
    featuredBannerSubtitle = "Trusted local sellers • COD & UPI • Pan-India delivery",
    assamSpotlightTitle = "Handcrafted in Dhemaji & Assam",
    assamSpotlightSubtitle = "Authentic Muga silk, bamboo craft & verified regional sellers",
    addToCart = "Add to Cart",
    buyNow = "Buy Now",
    outOfStock = "Out of Stock",
    inStock = "In Stock",
    emptyCartTitle = "Your MyShop bag is empty",
    emptyCartSubtitle = "Explore handpicked products from verified Indian sellers.",
    browseProducts = "Browse Products",
    checkoutTitle = "Checkout",
    placeOrder = "Place Order",
    deliveryAddress = "Delivery Address",
    addAddress = "Add Address",
    paymentMethod = "Payment Method",
    cashOnDelivery = "Cash on Delivery (COD)",
    onlinePayment = "Online Payment (UPI / Razorpay)",
    orderHistory = "My Orders",
    cancelOrder = "Cancel Order",
    whatsappSupport = "WhatsApp Support",
    sellerHub = "Seller Dashboard",
    deliveryHub = "Delivery Partner",
    adminConsole = "Admin Dashboard",
    signInWithGoogle = "Sign in with Google",
    signOut = "Sign Out",
    wishlist = "Wishlist",
    policiesTitle = "Policies & Info",
  )

  AppLanguage.HI -> AppStrings(
    appName = "मायशॉप",
    locationBadge = "धेमाजी, असम • संपूर्ण भारत",
    navShop = "खरीदें",
    navCart = "कार्ट",
    navOrders = "ऑर्डर",
    navPartner = "पार्टनर",
    navAccount = "खाता",
    searchHint = "उत्पाद, असम हस्तशिल्प, इलेक्ट्रॉनिक्स खोजें...",
    allCategories = "सभी",
    featuredBannerTitle = "असम और अखिल भारतीय बाज़ार",
    featuredBannerSubtitle = "विश्वसनीय विक्रेता • COD और UPI • पूरे भारत में डिलीवरी",
    assamSpotlightTitle = "धेमाजी और असम की विशेष कला",
    assamSpotlightSubtitle = "असली मूगा सिल्क, बांस शिल्प और सत्यापित विक्रेता",
    addToCart = "कार्ट में जोड़ें",
    buyNow = "अभी खरीदें",
    outOfStock = "स्टॉक समाप्त",
    inStock = "उपलब्ध",
    emptyCartTitle = "आपका मायशॉप बैग खाली है",
    emptyCartSubtitle = "सत्यापित भारतीय विक्रेताओं के चुनिंदा उत्पाद देखें।",
    browseProducts = "उत्पाद देखें",
    checkoutTitle = "चेकआउट",
    placeOrder = "ऑर्डर करें",
    deliveryAddress = "डिलीवरी का पता",
    addAddress = "नया पता जोड़ें",
    paymentMethod = "भुगतान का तरीका",
    cashOnDelivery = "कैश ऑन डिलीवरी (COD)",
    onlinePayment = "ऑनलाइन भुगतान (UPI / Razorpay)",
    orderHistory = "मेरे ऑर्डर",
    cancelOrder = "ऑर्डर रद्द करें",
    whatsappSupport = "व्हाट्सएप सहायता",
    sellerHub = "विक्रेता डैशबोर्ड",
    deliveryHub = "डिलीवरी पार्टनर",
    adminConsole = "एडमिन डैशबोर्ड",
    signInWithGoogle = "Google से साइन इन करें",
    signOut = "लॉग आउट",
    wishlist = "पसंदीदा",
    policiesTitle = "नीतियाँ और जानकारी",
  )
}
