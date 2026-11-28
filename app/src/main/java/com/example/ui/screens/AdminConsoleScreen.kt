package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyUtils
import com.example.data.model.ApprovalStatus
import com.example.data.model.CategoryItem
import com.example.data.model.DeliveryPartner
import com.example.data.model.OrderRecord
import com.example.data.model.PayoutRequest
import com.example.data.model.PlatformSettings
import com.example.data.model.ProductItem
import com.example.data.model.SellerProfile
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold

@Composable
fun AdminConsoleScreen(
  usersState: UiState<List<UserProfile>>,
  sellersState: UiState<List<SellerProfile>>,
  partnersState: UiState<List<DeliveryPartner>>,
  categoriesState: UiState<List<CategoryItem>>,
  productsState: UiState<List<ProductItem>>,
  ordersState: UiState<List<OrderRecord>>,
  payoutsState: UiState<List<PayoutRequest>>,
  settings: PlatformSettings,
  isBusy: Boolean,
  onSeedCatalog: () -> Unit,
  onUpdateSellerStatus: (String, ApprovalStatus) -> Unit,
  onUpdateDeliveryStatus: (String, ApprovalStatus) -> Unit,
  onSaveCategory: (CategoryItem) -> Unit,
  onAssignDelivery: (String, DeliveryPartner) -> Unit,
  onVerifySettlement: (OrderRecord) -> Unit,
  onMarkRefunded: (String) -> Unit,
  onProcessPayout: (PayoutRequest, String, OrderRecord?) -> Unit,
  onSaveSettings: (PlatformSettings) -> Unit,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  val users = (usersState as? UiState.Success)?.data ?: emptyList()
  val sellers = (sellersState as? UiState.Success)?.data ?: emptyList()
  val partners = (partnersState as? UiState.Success)?.data ?: emptyList()
  val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
  val products = (productsState as? UiState.Success)?.data ?: emptyList()
  val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
  val payouts = (payoutsState as? UiState.Success)?.data ?: emptyList()

  val approvedPartners = remember(partners) { partners.filter { it.status == "approved" } }
  val activeOrders = orders.filter { it.status != "CANCELLED" }
  val grossRevenue = activeOrders.sumOf { it.totalAmount }
  val totalCommission = activeOrders.sumOf { it.platformCommission }
  val codPending = activeOrders.filter { it.paymentMethod == "COD" && !it.codCollected }.sumOf { it.codAmount }

  var assigningOrder by remember { mutableStateOf<OrderRecord?>(null) }
  var showAddCategory by rememberSaveable { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
      listOf("Analytics", "Approvals", "Orders (${orders.size})", "Payouts & Config").forEachIndexed { i, title ->
        Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = { Text(title) })
      }
    }

    when (selectedTab) {
      0 -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("MyShop Admin Analytics", style = MaterialTheme.typography.headlineSmall, color = DeepPlum)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Gross Revenue", CurrencyUtils.formatInr(grossRevenue), "${activeOrders.size} valid orders", RoyalPurple, Modifier.weight(1f))
            MetricCard("MyShop 20% Fee", CurrencyUtils.formatInr(totalCommission, true), "Platform earnings", EmeraldGreen, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("COD Pending", CurrencyUtils.formatInr(codPending), "To be collected", WarmGold, Modifier.weight(1f))
            MetricCard("Users / Sellers", "${users.size} / ${sellers.size}", "${products.size} products", RoyalPurple, Modifier.weight(1f))
          }
          Button(
            onClick = onSeedCatalog,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_button"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Seed / Refresh Starter Dhemaji Catalog")
          }
          Text("Categories (${categories.size})", style = MaterialTheme.typography.titleMedium)
          OutlinedButton(onClick = { showAddCategory = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Add New Category")
          }
          categories.forEach { cat ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("${cat.nameEn} / ${cat.nameHi}", style = MaterialTheme.typography.titleSmall)
                  Text("Sort #${cat.sortOrder}", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                  checked = cat.active,
                  onCheckedChange = { onSaveCategory(cat.copy(active = it)) },
                )
              }
            }
          }
        }
      }

      1 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item { Text("Sellers (${sellers.size})", style = MaterialTheme.typography.titleMedium) }
          items(sellers, key = { it.id }) { s ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(s.storeName, style = MaterialTheme.typography.titleMedium)
                  StatusPill(
                    s.status.uppercase(),
                    when (s.status) {
                      "approved" -> StatusTone.SUCCESS
                      "rejected" -> StatusTone.ERROR
                      else -> StatusTone.WARNING
                    },
                  )
                }
                Text("${s.ownerName} • ${s.phone} • ${s.city}, ${s.state}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(onClick = { onUpdateSellerStatus(s.ownerId, ApprovalStatus.APPROVED) }, modifier = Modifier.weight(1f)) {
                    Text("Approve")
                  }
                  OutlinedButton(onClick = { onUpdateSellerStatus(s.ownerId, ApprovalStatus.REJECTED) }, modifier = Modifier.weight(1f)) {
                    Text("Reject")
                  }
                }
              }
            }
          }
          item {
            Spacer(Modifier.height(6.dp))
            Text("Delivery Partners (${partners.size})", style = MaterialTheme.typography.titleMedium)
          }
          items(partners, key = { it.id }) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(p.fullName, style = MaterialTheme.typography.titleMedium)
                  StatusPill(
                    p.status.uppercase(),
                    when (p.status) {
                      "approved" -> StatusTone.SUCCESS
                      "rejected" -> StatusTone.ERROR
                      else -> StatusTone.WARNING
                    },
                  )
                }
                Text("${p.vehicleType} • ${p.phone} • PIN ${p.servicePinCode}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(onClick = { onUpdateDeliveryStatus(p.ownerId, ApprovalStatus.APPROVED) }, modifier = Modifier.weight(1f)) {
                    Text("Approve")
                  }
                  OutlinedButton(onClick = { onUpdateDeliveryStatus(p.ownerId, ApprovalStatus.REJECTED) }, modifier = Modifier.weight(1f)) {
                    Text("Reject")
                  }
                }
              }
            }
          }
          item {
            Spacer(Modifier.height(6.dp))
            Text("Registered Customers (${users.size})", style = MaterialTheme.typography.titleMedium)
          }
          items(users, key = { it.id }) { u ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                  Text("${u.email} ${u.phone}", style = MaterialTheme.typography.bodySmall)
                }
                StatusPill(u.preferredLanguage.uppercase(), StatusTone.PURPLE)
              }
            }
          }
        }
      }

      2 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(orders, key = { it.id }) { ord ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${ord.orderNumber} • ${CurrencyUtils.formatInr(ord.totalAmount)}", style = MaterialTheme.typography.titleMedium)
                  StatusPill(ord.status, StatusTone.PURPLE)
                }
                Text("Customer: ${ord.customerName} (${ord.deliveryPinCode}) • Seller: ${ord.sellerName}", style = MaterialTheme.typography.bodySmall)
                Text(
                  "Payment: ${ord.paymentMethod} (${ord.paymentStatus}) | Verified: ${ord.paymentVerified} | COD Collected: ${ord.codCollected}",
                  style = MaterialTheme.typography.bodySmall,
                )
                if (ord.deliveryPartnerName.isNotBlank()) {
                  Text("Assigned Rider: ${ord.deliveryPartnerName}", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (ord.status != "CANCELLED" && ord.status != "DELIVERED") {
                    OutlinedButton(onClick = { assigningOrder = ord }, modifier = Modifier.weight(1f)) {
                      Text(if (ord.deliveryPartnerId.isBlank()) "Assign Rider" else "Reassign")
                    }
                  }
                  if (!ord.paymentVerified && ord.status != "CANCELLED") {
                    Button(onClick = { onVerifySettlement(ord) }, modifier = Modifier.weight(1f)) {
                      Icon(Icons.Rounded.Verified, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Verify Settle")
                    }
                  }
                  if (ord.paymentStatus == "refund_requested") {
                    OutlinedButton(onClick = { onMarkRefunded(ord.id) }, modifier = Modifier.weight(1f)) {
                      Text("Mark Refunded")
                    }
                  }
                }
              }
            }
          }
        }
      }

      3 -> {
        var commissionStr by remember(settings.commissionPercent) { mutableStateOf(settings.commissionPercent.toString()) }
        var codEnabled by remember(settings.codEnabled) { mutableStateOf(settings.codEnabled) }
        var waNumber by remember(settings.adminWhatsappNumber) { mutableStateOf(settings.adminWhatsappNumber) }
        var razorpayMode by remember(settings.razorpayMode) { mutableStateOf(settings.razorpayMode) }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item { Text("Seller Payout Ledger (${payouts.size})", style = MaterialTheme.typography.titleMedium) }
          items(payouts, key = { it.id }) { pay ->
            val linkedOrder = orders.firstOrNull { it.id == pay.orderId }
            val canRelease = linkedOrder != null && linkedOrder.paymentVerified && linkedOrder.status == "DELIVERED"
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${pay.sellerName} • ${pay.orderNumber}", style = MaterialTheme.typography.titleSmall)
                  StatusPill(pay.status.uppercase(), if (pay.status == "paid") StatusTone.SUCCESS else StatusTone.WARNING)
                }
                Text(
                  "Net 80%: ${CurrencyUtils.formatInr(pay.netPayoutAmount, true)} | Settlement verified: ${linkedOrder?.paymentVerified == true}",
                  style = MaterialTheme.typography.bodySmall,
                )
                if (pay.status == "requested") {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { onProcessPayout(pay, "paid", linkedOrder) },
                      enabled = canRelease && !isBusy,
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Release Payout")
                    }
                    OutlinedButton(
                      onClick = { onProcessPayout(pay, "rejected", linkedOrder) },
                      enabled = !isBusy,
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Reject")
                    }
                  }
                }
              }
            }
          }

          item {
            Spacer(Modifier.height(8.dp))
            Text("Platform Settings", style = MaterialTheme.typography.titleMedium)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = commissionStr,
                  onValueChange = { commissionStr = it },
                  label = { Text("Platform Commission (%)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.fillMaxWidth(),
                  singleLine = true,
                )
                OutlinedTextField(
                  value = waNumber,
                  onValueChange = { waNumber = it },
                  label = { Text("Admin WhatsApp Notification Number") },
                  modifier = Modifier.fillMaxWidth(),
                  singleLine = true,
                )
                OutlinedTextField(
                  value = razorpayMode,
                  onValueChange = { razorpayMode = it },
                  label = { Text("Razorpay Mode") },
                  modifier = Modifier.fillMaxWidth(),
                  singleLine = true,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Cash on Delivery (COD) Enabled")
                  Switch(checked = codEnabled, onCheckedChange = { codEnabled = it })
                }
                Button(
                  onClick = {
                    onSaveSettings(
                      settings.copy(
                        commissionPercent = commissionStr.toDoubleOrNull() ?: 20.0,
                        codEnabled = codEnabled,
                        adminWhatsappNumber = waNumber,
                        razorpayMode = razorpayMode,
                      )
                    )
                  },
                  enabled = !isBusy,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Save Platform Settings")
                }
              }
            }
          }
        }
      }
    }
  }

  assigningOrder?.let { ord ->
    AlertDialog(
      onDismissRequest = { assigningOrder = null },
      title = { Text("Assign Delivery Partner (${ord.orderNumber})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (approvedPartners.isEmpty()) {
            Text("No approved delivery partners available yet. Approve one under Approvals tab.")
          } else {
            approvedPartners.forEach { partner ->
              OutlinedButton(
                onClick = {
                  onAssignDelivery(ord.id, partner)
                  assigningOrder = null
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("${partner.fullName} (${partner.vehicleType}, PIN ${partner.servicePinCode})")
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        OutlinedButton(onClick = { assigningOrder = null }) { Text("Close") }
      },
    )
  }

  if (showAddCategory) {
    var nameEn by rememberSaveable { mutableStateOf("") }
    var nameHi by rememberSaveable { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddCategory = false },
      title = { Text("Add Category") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("English Name*") }, singleLine = true)
          OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("Hindi Name*") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveCategory(
              CategoryItem(
                nameEn = nameEn,
                nameHi = nameHi,
                iconKey = "category",
                sortOrder = (categories.size + 1).toLong(),
                active = true,
              )
            )
            showAddCategory = false
          },
          enabled = nameEn.trim().length >= 2 && nameHi.trim().length >= 2,
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showAddCategory = false }) { Text("Cancel") }
      },
    )
  }
}
