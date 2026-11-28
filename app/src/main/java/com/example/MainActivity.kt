package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.AppLanguage
import com.example.core.LanguagePreferences
import com.example.core.stringsFor
import com.example.data.model.UiState
import com.example.data.repository.CatalogRepository
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.PartnerRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AccountPoliciesScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.DeliveryHubScreen
import com.example.ui.screens.HomeShopScreen
import com.example.ui.screens.OrdersTrackingScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SellerHubScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.MyShopTheme
import com.example.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_SHOP = "shop"
const val ROUTE_CART = "cart"
const val ROUTE_ORDERS = "orders"
const val ROUTE_PARTNER = "partner"
const val ROUTE_ACCOUNT = "account"
const val ROUTE_WISHLIST = "wishlist"
const val ROUTE_PRODUCT_DETAIL = "product/{productId}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyShopTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
  val language by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      language = language,
      onLanguageChange = { lang -> scope.launch { languagePrefs.setLanguage(lang) } },
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    val uid = user.uid
    key(uid) {
      val viewModel: MarketplaceViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            MarketplaceViewModel(
              customerRepo = CustomerRepository(db),
              catalogRepo = CatalogRepository(db),
              orderRepo = OrderRepository(db),
              partnerRepo = PartnerRepository(db),
              languagePrefs = LanguagePreferences(app),
              currentUserId = uid,
              currentUserEmail = user.email ?: "",
              currentUserName = user.displayName ?: "MyShop User",
            )
          }
        },
      )
      MyShopMainShell(viewModel = viewModel)
    }
  }
}

private data class TopNavItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

@Composable
private fun MyShopMainShell(viewModel: MarketplaceViewModel) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val language by viewModel.language.collectAsStateWithLifecycle()
  val strings = stringsFor(language)
  val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val addresses by viewModel.addresses.collectAsStateWithLifecycle()
  val cartState by viewModel.cartItems.collectAsStateWithLifecycle()
  val wishlistState by viewModel.wishlistItems.collectAsStateWithLifecycle()
  val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
  val productsState by viewModel.products.collectAsStateWithLifecycle()
  val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
  val sellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
  val sellerProducts by viewModel.sellerProducts.collectAsStateWithLifecycle()
  val sellerOrders by viewModel.sellerOrders.collectAsStateWithLifecycle()
  val sellerPayouts by viewModel.sellerPayouts.collectAsStateWithLifecycle()
  val deliveryProfile by viewModel.myDeliveryProfile.collectAsStateWithLifecycle()
  val deliveryOrders by viewModel.deliveryOrders.collectAsStateWithLifecycle()
  val platformSettings by viewModel.platformSettings.collectAsStateWithLifecycle()

  val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
  val adminSellers by viewModel.adminSellers.collectAsStateWithLifecycle()
  val adminPartners by viewModel.adminDeliveryPartners.collectAsStateWithLifecycle()
  val adminCategories by viewModel.adminCategories.collectAsStateWithLifecycle()
  val adminProducts by viewModel.adminProducts.collectAsStateWithLifecycle()
  val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
  val adminPayouts by viewModel.adminPayouts.collectAsStateWithLifecycle()

  LaunchedEffect(toastMsg) {
    val msg = toastMsg
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  val cartCount = ((cartState as? UiState.Success)?.data ?: emptyList()).sumOf { it.quantity }.toInt()
  val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
  val wishlistIds = ((wishlistState as? UiState.Success)?.data ?: emptyList()).map { it.productId }.toSet()
  val categoryList = (categoriesState as? UiState.Success)?.data ?: emptyList()

  var partnerHubTab by rememberSaveable { mutableIntStateOf(0) }

  val navItems = remember(strings) {
    listOf(
      TopNavItem(ROUTE_SHOP, strings.navShop, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
      TopNavItem(ROUTE_CART, strings.navCart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
      TopNavItem(ROUTE_ORDERS, strings.navOrders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
      TopNavItem(ROUTE_PARTNER, strings.navPartner, Icons.Rounded.Hub, Icons.Outlined.Hub),
      TopNavItem(ROUTE_ACCOUNT, strings.navAccount, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle),
    )
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showPrimaryChrome = currentRoute in navItems.map { it.route }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail && showPrimaryChrome) {
          NavigationBar {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = {
                  if (item.route == ROUTE_CART && cartCount > 0) {
                    BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                      Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                    }
                  } else {
                    Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                  }
                },
                label = { Text(item.label, maxLines = 1) },
                modifier = Modifier.testTag("nav_${item.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail && showPrimaryChrome) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = {
                  if (item.route == ROUTE_CART && cartCount > 0) {
                    BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                      Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                    }
                  } else {
                    Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                  }
                },
                label = { Text(item.label) },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_SHOP,
          ) {
            composable(ROUTE_SHOP) {
              HomeShopScreen(
                language = language,
                isAdmin = viewModel.isAdmin,
                categoriesState = categoriesState,
                productsState = productsState,
                wishlistState = wishlistState,
                onToggleLanguage = {
                  viewModel.setLanguage(if (language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN)
                },
                onOpenWishlist = { navController.navigate(ROUTE_WISHLIST) },
                onOpenProduct = { p -> navController.navigate("product/${p.id}") },
                onAddToCart = { p -> viewModel.addToCart(p, 1L) },
                onToggleWishlist = { p, wish -> viewModel.toggleWishlist(p, wish) },
                onSeedCatalog = { viewModel.adminSeedCatalog() },
              )
            }

            composable(
              route = ROUTE_PRODUCT_DETAIL,
              arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            ) { entry ->
              val pid = entry.arguments?.getString("productId") ?: ""
              val product = allProducts.firstOrNull { it.id == pid }
              if (product == null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                  Text("Product not found", style = MaterialTheme.typography.titleMedium)
                }
              } else {
                ProductDetailScreen(
                  product = product,
                  language = language,
                  isWishlisted = wishlistIds.contains(product.id),
                  onBack = { navController.popBackStack() },
                  onAddToCart = { viewModel.addToCart(product, 1L) },
                  onBuyNow = {
                    viewModel.addToCart(product, 1L)
                    navigateTopLevel(ROUTE_CART)
                  },
                  onToggleWishlist = { viewModel.toggleWishlist(product, wishlistIds.contains(product.id)) },
                )
              }
            }

            composable(ROUTE_WISHLIST) {
              WishlistScreen(
                language = language,
                wishlistState = wishlistState,
                allProducts = allProducts,
                onBack = { navController.popBackStack() },
                onOpenProduct = { p -> navController.navigate("product/${p.id}") },
                onRemoveWishlist = { p -> viewModel.toggleWishlist(p, true) },
              )
            }

            composable(ROUTE_CART) {
              CartCheckoutScreen(
                language = language,
                cartState = cartState,
                addressesState = addresses,
                settings = platformSettings,
                isBusy = isBusy,
                onBrowseProducts = { navigateTopLevel(ROUTE_SHOP) },
                onUpdateQty = { pid, qty -> viewModel.updateCartQty(pid, qty) },
                onSaveAddress = { addr -> viewModel.saveAddress(addr) },
                onCheckout = { cart, addr, method, onPlaced ->
                  viewModel.checkout(cart, addr, method, onPlaced)
                },
                onOrderSuccessNavigate = { navigateTopLevel(ROUTE_ORDERS) },
              )
            }

            composable(ROUTE_ORDERS) {
              OrdersTrackingScreen(
                language = language,
                ordersState = customerOrders,
                onCancelOrder = { order, reason -> viewModel.cancelOrder(order, reason) },
              )
            }

            composable(ROUTE_PARTNER) {
              val hubTabs = buildList {
                add(strings.sellerHub)
                add(strings.deliveryHub)
                if (viewModel.isAdmin) add(strings.adminConsole)
              }
              val safeTab = partnerHubTab.coerceIn(0, hubTabs.lastIndex)
              Column(modifier = Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = safeTab, modifier = Modifier.fillMaxWidth()) {
                  hubTabs.forEachIndexed { idx, title ->
                    Tab(
                      selected = safeTab == idx,
                      onClick = { partnerHubTab = idx },
                      text = { Text(title, maxLines = 1) },
                    )
                  }
                }
                when (safeTab) {
                  0 -> SellerHubScreen(
                    sellerState = sellerProfile,
                    productsState = sellerProducts,
                    ordersState = sellerOrders,
                    payoutsState = sellerPayouts,
                    categories = categoryList,
                    isBusy = isBusy,
                    onSaveSeller = { prof, isNew -> viewModel.registerOrUpdateSeller(prof, isNew) },
                    onSaveProduct = { seller, prod -> viewModel.saveSellerProduct(seller, prod) },
                    onDeleteProduct = { pid -> viewModel.deleteProduct(pid) },
                    onUpdateOrderStatus = { oid, status -> viewModel.sellerUpdateOrderStatus(oid, status) },
                    onRequestPayout = { ord, seller -> viewModel.requestSellerPayout(ord, seller) },
                  )

                  1 -> DeliveryHubScreen(
                    partnerState = deliveryProfile,
                    assignedOrdersState = deliveryOrders,
                    isBusy = isBusy,
                    onSavePartner = { partner, isNew -> viewModel.registerOrUpdateDeliveryPartner(partner, isNew) },
                    onToggleAvailability = { avail -> viewModel.toggleDeliveryAvailability(avail) },
                    onUpdateDeliveryOrder = { ord, status, cod, proof ->
                      viewModel.deliveryUpdateOrder(ord, status, cod, proof)
                    },
                  )

                  2 -> AdminConsoleScreen(
                    usersState = adminUsers,
                    sellersState = adminSellers,
                    partnersState = adminPartners,
                    categoriesState = adminCategories,
                    productsState = adminProducts,
                    ordersState = adminOrders,
                    payoutsState = adminPayouts,
                    settings = platformSettings,
                    isBusy = isBusy,
                    onSeedCatalog = { viewModel.adminSeedCatalog() },
                    onUpdateSellerStatus = { sid, st -> viewModel.adminUpdateSellerStatus(sid, st) },
                    onUpdateDeliveryStatus = { pid, st -> viewModel.adminUpdateDeliveryStatus(pid, st) },
                    onSaveCategory = { cat -> viewModel.adminSaveCategory(cat) },
                    onAssignDelivery = { oid, p -> viewModel.adminAssignDeliveryPartner(oid, p) },
                    onVerifySettlement = { ord -> viewModel.adminVerifySettlement(ord) },
                    onMarkRefunded = { oid -> viewModel.adminMarkRefunded(oid) },
                    onProcessPayout = { pay, st, ord -> viewModel.adminProcessPayout(pay, st, ord) },
                    onSaveSettings = { s -> viewModel.adminSavePlatformSettings(s) },
                  )
                }
              }
            }

            composable(ROUTE_ACCOUNT) {
              AccountPoliciesScreen(
                language = language,
                isAdmin = viewModel.isAdmin,
                userEmail = viewModel.currentUserEmail,
                profileState = userProfile,
                addressesState = addresses,
                onSetLanguage = { viewModel.setLanguage(it) },
                onSaveProfile = { name, phone -> viewModel.updateProfile(name, phone) },
                onSaveAddress = { addr -> viewModel.saveAddress(addr) },
                onDeleteAddress = { id -> viewModel.deleteAddress(id) },
                onOpenWishlist = { navController.navigate(ROUTE_WISHLIST) },
                onOpenSellerHub = {
                  partnerHubTab = 0
                  navigateTopLevel(ROUTE_PARTNER)
                },
                onOpenDeliveryHub = {
                  partnerHubTab = 1
                  navigateTopLevel(ROUTE_PARTNER)
                },
                onOpenAdminConsole = {
                  partnerHubTab = 2
                  navigateTopLevel(ROUTE_PARTNER)
                },
                onSignOut = {
                  signOut(credentialManager = credentialManager, scope = scope)
                },
              )
            }
          }
        }
      }
    }
  }
}
