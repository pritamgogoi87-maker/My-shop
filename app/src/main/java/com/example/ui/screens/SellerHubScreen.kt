package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CurrencyUtils
import com.example.data.model.ApprovalStatus
import com.example.data.model.CategoryItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PayoutRequest
import com.example.data.model.ProductItem
import com.example.data.model.SellerProfile
import com.example.data.model.UiState
import com.example.ui.components.MetricCard
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold

@Composable
fun SellerHubScreen(
  sellerState: UiState<SellerProfile?>,
  productsState: UiState<List<ProductItem>>,
  ordersState: UiState<List<OrderRecord>>,
  payoutsState: UiState<List<PayoutRequest>>,
  categories: List<CategoryItem>,
  isBusy: Boolean,
  onSaveSeller: (SellerProfile, Boolean) -> Unit,
  onSaveProduct: (SellerProfile, ProductItem) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onUpdateOrderStatus: (String, OrderStatus) -> Unit,
  onRequestPayout: (OrderRecord, SellerProfile) -> Unit,
) {
  when (sellerState) {
    is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }

    is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Text(sellerState.message, color = MaterialTheme.colorScheme.error)
    }

    is UiState.Success -> {
      val seller = sellerState.data
      if (seller == null) {
        SellerRegistrationForm(
          existing = null,
          isBusy = isBusy,
          onSubmit = { onSaveSeller(it, true) },
        )
      } else {
        when (ApprovalStatus.fromWire(seller.status)) {
          ApprovalStatus.PENDING, ApprovalStatus.REJECTED -> {
            SellerApprovalStatusView(seller = seller, isBusy = isBusy, onUpdate = { onSaveSeller(it, false) })
          }
          ApprovalStatus.APPROVED -> {
            ApprovedSellerDashboard(
              seller = seller,
              products = (productsState as? UiState.Success)?.data ?: emptyList(),
              orders = (ordersState as? UiState.Success)?.data ?: emptyList(),
              payouts = (payoutsState as? UiState.Success)?.data ?: emptyList(),
              categories = categories,
              isBusy = isBusy,
              onSaveSeller = { onSaveSeller(it, false) },
              onSaveProduct = { onSaveProduct(seller, it) },
              onDeleteProduct = onDeleteProduct,
              onUpdateOrderStatus = onUpdateOrderStatus,
              onRequestPayout = { onRequestPayout(it, seller) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SellerRegistrationForm(
  existing: SellerProfile?,
  isBusy: Boolean,
  onSubmit: (SellerProfile) -> Unit,
) {
  var storeName by rememberSaveable { mutableStateOf(existing?.storeName ?: "") }
  var ownerName by rememberSaveable { mutableStateOf(existing?.ownerName ?: "") }
  var phone by rememberSaveable { mutableStateOf(existing?.phone ?: "") }
  var city by rememberSaveable { mutableStateOf(existing?.city ?: "Dhemaji") }
  var state by rememberSaveable { mutableStateOf(existing?.state ?: "Assam") }
  var gstOrPan by rememberSaveable { mutableStateOf(existing?.gstOrPan ?: "") }
  var bankName by rememberSaveable { mutableStateOf(existing?.bankAccountName ?: "") }
  var bankAcc by rememberSaveable { mutableStateOf(existing?.bankAccountNumber ?: "") }
  var ifsc by rememberSaveable { mutableStateOf(existing?.ifscCode ?: "") }
  var upiId by rememberSaveable { mutableStateOf(existing?.upiId ?: "") }

  val isValid = storeName.trim().length >= 2 &&
    ownerName.trim().length >= 2 &&
    phone.filter { it.isDigit() }.length >= 10 &&
    city.trim().length >= 2 &&
    state.trim().length >= 2

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Rounded.Storefront, contentDescription = null, tint = RoyalPurple)
      Text(
        text = if (existing == null) "Open Seller Registration" else "Seller Bank & Store Profile",
        style = MaterialTheme.typography.headlineSmall,
        color = DeepPlum,
      )
    }
    Text(
      text = "Sell across All India with 80% seller share (20% MyShop commission). New stores require Admin approval.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("Store Name*") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Full Name*") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(
      value = phone,
      onValueChange = { phone = it },
      label = { Text("Business Phone*") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      modifier = Modifier.fillMaxWidth(),
      singleLine = true,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City*") }, modifier = Modifier.weight(1f), singleLine = true)
      OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State*") }, modifier = Modifier.weight(1f), singleLine = true)
    }
    OutlinedTextField(value = gstOrPan, onValueChange = { gstOrPan = it }, label = { Text("GSTIN or PAN (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Account Holder Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Account Number") }, modifier = Modifier.weight(1f), singleLine = true)
      OutlinedTextField(value = ifsc, onValueChange = { ifsc = it }, label = { Text("IFSC Code") }, modifier = Modifier.weight(1f), singleLine = true)
    }
    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID for Payouts") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

    Button(
      onClick = {
        onSubmit(
          SellerProfile(
            storeName = storeName,
            ownerName = ownerName,
            phone = phone,
            city = city,
            state = state,
            gstOrPan = gstOrPan,
            bankAccountName = bankName,
            bankAccountNumber = bankAcc,
            ifscCode = ifsc,
            upiId = upiId,
          )
        )
      },
      enabled = isValid && !isBusy,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("submit_seller_registration"),
    ) {
      Text(if (existing == null) "Submit Seller Application" else "Save Store & Bank Details")
    }
  }
}

@Composable
private fun SellerApprovalStatusView(
  seller: SellerProfile,
  isBusy: Boolean,
  onUpdate: (SellerProfile) -> Unit,
) {
  val isRejected = seller.status == "rejected"
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = if (isRejected) CoralRed else WarmGold)
          Text(
            text = if (isRejected) "Seller Application Rejected" else "Pending Admin Approval",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Text("Store: ${seller.storeName} (${seller.city}, ${seller.state})", style = MaterialTheme.typography.bodyMedium)
        Text(
          text = if (isRejected) {
            "Your seller application was rejected by Admin. Update details below or contact MyShop Support (+91 6000871696)."
          } else {
            "MyShop Admin will verify your store and bank details before enabling product listings."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    SellerRegistrationForm(existing = seller, isBusy = isBusy, onSubmit = onUpdate)
  }
}

@Composable
private fun ApprovedSellerDashboard(
  seller: SellerProfile,
  products: List<ProductItem>,
  orders: List<OrderRecord>,
  payouts: List<PayoutRequest>,
  categories: List<CategoryItem>,
  isBusy: Boolean,
  onSaveSeller: (SellerProfile) -> Unit,
  onSaveProduct: (ProductItem) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onUpdateOrderStatus: (String, OrderStatus) -> Unit,
  onRequestPayout: (OrderRecord) -> Unit,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
  var showProductDialog by rememberSaveable { mutableStateOf(false) }

  val tabs = listOf("Overview", "Products (${products.size})", "Orders (${orders.size})", "Payouts", "Profile")
  val grossSales = orders.filter { it.status != "CANCELLED" }.sumOf { it.subtotal }
  val totalCommission = orders.filter { it.status != "CANCELLED" }.sumOf { it.platformCommission }
  val netEarnings = orders.filter { it.status != "CANCELLED" }.sumOf { it.sellerShare }
  val requestedOrderIds = remember(payouts) { payouts.map { it.orderId }.toSet() }

  Column(modifier = Modifier.fillMaxSize()) {
    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
      tabs.forEachIndexed { idx, label ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text(label) },
        )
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(seller.storeName, style = MaterialTheme.typography.headlineSmall, color = DeepPlum)
              Text("${seller.city}, ${seller.state}", style = MaterialTheme.typography.bodySmall)
            }
            StatusPill("APPROVED", StatusTone.SUCCESS)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Gross Sales", CurrencyUtils.formatInr(grossSales), "${orders.size} orders", RoyalPurple, Modifier.weight(1f))
            MetricCard("Your Share (80%)", CurrencyUtils.formatInr(netEarnings, true), "After 20% fee", EmeraldGreen, Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("20% Commission", CurrencyUtils.formatInr(totalCommission, true), "MyShop Platform", WarmGold, Modifier.weight(1f))
            MetricCard("Live Products", "${products.size}", "Active catalog", RoyalPurple, Modifier.weight(1f))
          }
          Button(
            onClick = {
              editingProduct = null
              showProductDialog = true
            },
            modifier = Modifier.fillMaxWidth().testTag("seller_add_product_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add New Product")
          }
        }
      }

      1 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Button(
              onClick = {
                editingProduct = null
                showProductDialog = true
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Add New Product")
            }
          }
          items(products, key = { it.id }) { prod ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                ProductThumbnail(
                  imageUrls = prod.imageUrls,
                  localPresetKey = prod.localPresetKey,
                  contentDescription = prod.title,
                  modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(prod.title, style = MaterialTheme.typography.titleSmall)
                  Text("${CurrencyUtils.formatInr(prod.price)} • Stock: ${prod.stock}", style = MaterialTheme.typography.bodySmall)
                  StatusPill(if (prod.active) "ACTIVE" else "HIDDEN", if (prod.active) StatusTone.SUCCESS else StatusTone.WARNING)
                }
                IconButton(onClick = {
                  editingProduct = prod
                  showProductDialog = true
                }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = RoyalPurple)
                }
                IconButton(onClick = { onDeleteProduct(prod.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = CoralRed)
                }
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
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(ord.orderNumber, style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                  StatusPill(ord.status, StatusTone.PURPLE)
                }
                Text("Customer: ${ord.customerName} • PIN: ${ord.deliveryPinCode}", style = MaterialTheme.typography.bodySmall)
                Text(
                  "Subtotal: ${CurrencyUtils.formatInr(ord.subtotal)} | 20% Fee: ${CurrencyUtils.formatInr(ord.platformCommission, true)} | Net 80%: ${CurrencyUtils.formatInr(ord.sellerShare, true)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = EmeraldGreen,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (ord.status == "PLACED") {
                    Button(onClick = { onUpdateOrderStatus(ord.id, OrderStatus.CONFIRMED) }, modifier = Modifier.weight(1f)) {
                      Text("Confirm")
                    }
                  }
                  if (ord.status == "CONFIRMED") {
                    Button(onClick = { onUpdateOrderStatus(ord.id, OrderStatus.PACKED) }, modifier = Modifier.weight(1f)) {
                      Text("Mark Packed")
                    }
                  }
                  if (ord.status in listOf("PLACED", "CONFIRMED")) {
                    OutlinedButton(onClick = { onUpdateOrderStatus(ord.id, OrderStatus.CANCELLED) }, modifier = Modifier.weight(1f)) {
                      Text("Cancel")
                    }
                  }
                }
              }
            }
          }
        }
      }

      3 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Text("Settled Eligible Orders", style = MaterialTheme.typography.titleMedium)
            Text(
              "Payouts unlock only after delivery AND Admin payment verification/settlement.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          val eligibleOrders = orders.filter {
            it.status == "DELIVERED" && it.paymentVerified && !requestedOrderIds.contains(it.id)
          }
          items(eligibleOrders, key = { it.id }) { ord ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(ord.orderNumber, style = MaterialTheme.typography.titleSmall)
                  Text("80% Net: ${CurrencyUtils.formatInr(ord.sellerShare, true)}", color = EmeraldGreen)
                }
                Button(onClick = { onRequestPayout(ord) }, enabled = !isBusy) {
                  Text("Request Payout")
                }
              }
            }
          }
          item {
            Spacer(Modifier.height(6.dp))
            Text("Payout History (${payouts.size})", style = MaterialTheme.typography.titleMedium)
          }
          items(payouts, key = { it.id }) { pay ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("${pay.orderNumber} • ${pay.upiOrBankSummary}", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Gross ${CurrencyUtils.formatInr(pay.grossAmount)} • Fee ${CurrencyUtils.formatInr(pay.commissionAmount, true)} • Net ${CurrencyUtils.formatInr(pay.netPayoutAmount, true)}",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
                StatusPill(
                  pay.status.uppercase(),
                  if (pay.status == "paid") StatusTone.SUCCESS else StatusTone.WARNING,
                )
              }
            }
          }
        }
      }

      4 -> SellerRegistrationForm(existing = seller, isBusy = isBusy, onSubmit = onSaveSeller)
    }
  }

  if (showProductDialog) {
    ProductEditorDialog(
      existing = editingProduct,
      categories = categories.map { it.nameEn }.ifEmpty { listOf("Assam Crafts", "Fashion", "Electronics", "Groceries", "Home & Kitchen") },
      onDismiss = { showProductDialog = false },
      onSave = { prod ->
        onSaveProduct(prod)
        showProductDialog = false
      },
    )
  }
}

@Composable
private fun ProductEditorDialog(
  existing: ProductItem?,
  categories: List<String>,
  onDismiss: () -> Unit,
  onSave: (ProductItem) -> Unit,
) {
  var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
  var description by rememberSaveable { mutableStateOf(existing?.description ?: "") }
  var category by rememberSaveable { mutableStateOf(existing?.category ?: categories.first()) }
  var priceStr by rememberSaveable { mutableStateOf(existing?.price?.takeIf { it > 0 }?.toString() ?: "") }
  var mrpStr by rememberSaveable { mutableStateOf(existing?.mrp?.takeIf { it > 0 }?.toString() ?: "") }
  var stockStr by rememberSaveable { mutableStateOf(existing?.stock?.toString() ?: "10") }
  var imageUrls by remember { mutableStateOf(existing?.imageUrls ?: emptyList()) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(5),
  ) { uris ->
    if (uris.isNotEmpty()) {
      imageUrls = (imageUrls + uris.map { it.toString() }).distinct().take(5)
    }
  }

  val price = priceStr.toDoubleOrNull() ?: 0.0
  val mrp = mrpStr.toDoubleOrNull() ?: price
  val stock = stockStr.toLongOrNull() ?: 0L
  val valid = title.trim().length >= 2 && description.trim().length >= 2 && price > 0.0

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add Product" else "Edit Product") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Title*") }, singleLine = true)
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description*") })
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category*") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = priceStr,
            onValueChange = { priceStr = it },
            label = { Text("Price (₹)*") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            singleLine = true,
          )
          OutlinedTextField(
            value = mrpStr,
            onValueChange = { mrpStr = it },
            label = { Text("MRP (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            singleLine = true,
          )
        }
        OutlinedTextField(
          value = stockStr,
          onValueChange = { stockStr = it.filter(Char::isDigit) },
          label = { Text("Stock Quantity*") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Pick Photos (${imageUrls.size}/5)")
        }
        if (imageUrls.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(imageUrls) { uri ->
              AsyncImage(
                model = uri,
                contentDescription = "Selected product photo",
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (existing ?: ProductItem()).copy(
              title = title,
              description = description,
              category = category,
              price = price,
              mrp = maxOf(mrp, price),
              stock = stock,
              imageUrls = imageUrls,
              localPresetKey = existing?.localPresetKey?.ifBlank { "assam_craft" } ?: "assam_craft",
              active = true,
            )
          )
        },
        enabled = valid,
      ) {
        Text("Save Product")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
