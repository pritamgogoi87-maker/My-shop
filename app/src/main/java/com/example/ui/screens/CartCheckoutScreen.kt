package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CurrencyUtils
import com.example.core.ExternalIntents
import com.example.core.stringsFor
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.PaymentMethod
import com.example.data.model.PlatformSettings
import com.example.data.model.UiState
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftAmber

@Composable
fun CartCheckoutScreen(
  language: AppLanguage,
  cartState: UiState<List<CartItem>>,
  addressesState: UiState<List<DeliveryAddress>>,
  settings: PlatformSettings,
  isBusy: Boolean,
  onBrowseProducts: () -> Unit,
  onUpdateQty: (String, Long) -> Unit,
  onSaveAddress: (DeliveryAddress) -> Unit,
  onCheckout: (List<CartItem>, DeliveryAddress, PaymentMethod, (List<String>, Double) -> Unit) -> Unit,
  onOrderSuccessNavigate: () -> Unit,
) {
  val context = LocalContext.current
  val strings = stringsFor(language)
  val cart = (cartState as? UiState.Success)?.data ?: emptyList()
  val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()

  var selectedAddressId by rememberSaveable { mutableStateOf("") }
  val selectedAddress = remember(addresses, selectedAddressId) {
    addresses.firstOrNull { it.id == selectedAddressId }
      ?: addresses.firstOrNull { it.defaultAddress }
      ?: addresses.firstOrNull()
  }

  var selectedPayment by rememberSaveable { mutableStateOf(PaymentMethod.COD) }
  var showAddAddressDialog by rememberSaveable { mutableStateOf(false) }

  if (cartState is UiState.Loading) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  if (cart.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_empty_bag_1795903099471),
          contentDescription = strings.emptyCartTitle,
          modifier = Modifier
            .size(160.dp)
            .clip(RoundedCornerShape(24.dp)),
          contentScale = ContentScale.Crop,
        )
        Text(strings.emptyCartTitle, style = MaterialTheme.typography.titleLarge)
        Text(
          strings.emptyCartSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onBrowseProducts, modifier = Modifier.testTag("empty_cart_browse_button")) {
          Text(strings.browseProducts)
        }
      }
    }
    return
  }

  val subtotal = cart.sumOf { it.unitPrice * it.quantity }
  val deliveryFee = if (subtotal >= 499.0) 0.0 else 40.0
  val total = subtotal + deliveryFee

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "${strings.navCart} (${cart.sumOf { it.quantity }})",
      style = MaterialTheme.typography.headlineSmall,
      color = DeepPlum,
    )

    cart.forEach { item ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ProductThumbnail(
            imageUrls = listOfNotNull(item.productImageUrl.takeIf { it.isNotBlank() }),
            localPresetKey = item.localPresetKey,
            contentDescription = item.productName,
            modifier = Modifier
              .size(70.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.productName, style = MaterialTheme.typography.titleSmall)
            Text(item.sellerName, style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
            Text(
              CurrencyUtils.formatInr(item.unitPrice * item.quantity),
              style = MaterialTheme.typography.titleMedium,
              color = DeepPlum,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdateQty(item.productId, item.quantity - 1) }) {
              Icon(
                imageVector = if (item.quantity <= 1L) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove,
                contentDescription = "Decrease quantity",
              )
            }
            Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onUpdateQty(item.productId, item.quantity + 1) }) {
              Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
            }
          }
        }
      }
    }

    // Delivery Address Section
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.deliveryAddress, style = MaterialTheme.typography.titleMedium)
          TextButton(
            onClick = { showAddAddressDialog = true },
            modifier = Modifier.testTag("add_address_button"),
          ) {
            Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.addAddress)
          }
        }

        if (addresses.isEmpty()) {
          Text(
            text = if (language == AppLanguage.HI) "कृपया पहले डिलीवरी पता जोड़ें" else "Please add a delivery address to place your order.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else {
          addresses.forEach { addr ->
            val selected = selectedAddress?.id == addr.id
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = { selectedAddressId = addr.id },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text("${addr.label} • ${addr.recipientName} (${addr.phone})", style = MaterialTheme.typography.titleSmall)
                Text(
                  "${addr.street}, ${addr.city}, ${addr.state} - ${addr.pinCode}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Payment Method Section
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Payment, contentDescription = null, tint = RoyalPurple)
          Text(strings.paymentMethod, style = MaterialTheme.typography.titleMedium)
        }

        val methods = buildList {
          if (settings.codEnabled) add(PaymentMethod.COD)
          add(PaymentMethod.ONLINE_RAZORPAY_UPI)
          add(PaymentMethod.ONLINE_RAZORPAY_CARD)
        }
        methods.forEach { method ->
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            RadioButton(
              selected = selectedPayment == method,
              onClick = { selectedPayment = method },
            )
            Text(
              text = if (language == AppLanguage.HI) method.labelHi else method.labelEn,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }

        if (selectedPayment != PaymentMethod.COD) {
          Surface(
            color = SoftAmber,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Shield, contentDescription = null, tint = DeepPlum, modifier = Modifier.size(18.dp))
              Text(
                text = "Online payments open UPI intent & await server/Admin Razorpay webhook verification before seller payout settlement.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    }

    // Order Price Summary
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SummaryRow("Subtotal", CurrencyUtils.formatInr(subtotal))
        SummaryRow("Delivery Fee", if (deliveryFee == 0.0) "FREE" else CurrencyUtils.formatInr(deliveryFee))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        SummaryRow("Total Payable", CurrencyUtils.formatInr(total), bold = true)
      }
    }

    Button(
      onClick = {
        val addr = selectedAddress ?: return@Button
        onCheckout(cart, addr, selectedPayment) { orderNumbers, orderTotal ->
          if (selectedPayment == PaymentMethod.ONLINE_RAZORPAY_UPI && orderNumbers.isNotEmpty()) {
            ExternalIntents.launchUpiIntent(context, orderTotal, orderNumbers.first())
          }
          onOrderSuccessNavigate()
        }
      },
      enabled = selectedAddress != null && !isBusy,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("place_order_button"),
    ) {
      if (isBusy) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
      } else {
        Text("${strings.placeOrder} • ${CurrencyUtils.formatInr(total)}")
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
  }

  if (showAddAddressDialog) {
    AddAddressDialog(
      onDismiss = { showAddAddressDialog = false },
      onSave = { addr ->
        onSaveAddress(addr)
        showAddAddressDialog = false
      },
    )
  }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    )
    Text(
      text = value,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
      color = if (bold) DeepPlum else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun AddAddressDialog(
  onDismiss: () -> Unit,
  onSave: (DeliveryAddress) -> Unit,
) {
  var label by rememberSaveable { mutableStateOf("Home") }
  var name by rememberSaveable { mutableStateOf("") }
  var phone by rememberSaveable { mutableStateOf("") }
  var street by rememberSaveable { mutableStateOf("") }
  var city by rememberSaveable { mutableStateOf("Dhemaji") }
  var state by rememberSaveable { mutableStateOf("Assam") }
  var pinCode by rememberSaveable { mutableStateOf("787057") }

  val isValid = name.trim().isNotEmpty() &&
    phone.filter { it.isDigit() }.length >= 10 &&
    street.trim().length >= 3 &&
    Regex("^[0-9]{6}$").matches(pinCode.trim())

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Delivery Address") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Recipient Name*") }, singleLine = true)
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("10-Digit Mobile*") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
        )
        OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("House / Street / Locality*") })
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City*") }, singleLine = true)
        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State*") }, singleLine = true)
        OutlinedTextField(
          value = pinCode,
          onValueChange = { if (it.length <= 6) pinCode = it.filter(Char::isDigit) },
          label = { Text("6-Digit PIN Code*") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            DeliveryAddress(
              label = label,
              recipientName = name,
              phone = phone,
              street = street,
              city = city,
              state = state,
              pinCode = pinCode,
              defaultAddress = true,
            )
          )
        },
        enabled = isValid,
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
