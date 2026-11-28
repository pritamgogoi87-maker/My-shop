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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CurrencyUtils
import com.example.core.ExternalIntents
import com.example.data.model.ApprovalStatus
import com.example.data.model.DeliveryPartner
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold

@Composable
fun DeliveryHubScreen(
  partnerState: UiState<DeliveryPartner?>,
  assignedOrdersState: UiState<List<OrderRecord>>,
  isBusy: Boolean,
  onSavePartner: (DeliveryPartner, Boolean) -> Unit,
  onToggleAvailability: (Boolean) -> Unit,
  onUpdateDeliveryOrder: (OrderRecord, OrderStatus, Boolean, String) -> Unit,
) {
  when (partnerState) {
    is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }

    is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Text(partnerState.message, color = MaterialTheme.colorScheme.error)
    }

    is UiState.Success -> {
      val partner = partnerState.data
      if (partner == null) {
        DeliveryRegistrationForm(existing = null, isBusy = isBusy, onSubmit = { onSavePartner(it, true) })
      } else {
        when (ApprovalStatus.fromWire(partner.status)) {
          ApprovalStatus.PENDING, ApprovalStatus.REJECTED -> {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                      Icons.Rounded.HourglassTop,
                      contentDescription = null,
                      tint = if (partner.status == "rejected") CoralRed else WarmGold,
                    )
                    Text(
                      if (partner.status == "rejected") "Delivery Partner Rejected" else "Pending Admin Approval",
                      style = MaterialTheme.typography.titleLarge,
                    )
                  }
                  Text("${partner.fullName} • ${partner.vehicleType} • PIN ${partner.servicePinCode}")
                  Text(
                    "Once approved by MyShop Admin, assigned orders and COD collections will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              DeliveryRegistrationForm(existing = partner, isBusy = isBusy, onSubmit = { onSavePartner(it, false) })
            }
          }

          ApprovalStatus.APPROVED -> {
            ApprovedDeliveryDashboard(
              partner = partner,
              orders = (assignedOrdersState as? UiState.Success)?.data ?: emptyList(),
              isBusy = isBusy,
              onToggleAvailability = onToggleAvailability,
              onUpdateDeliveryOrder = onUpdateDeliveryOrder,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DeliveryRegistrationForm(
  existing: DeliveryPartner?,
  isBusy: Boolean,
  onSubmit: (DeliveryPartner) -> Unit,
) {
  var fullName by rememberSaveable { mutableStateOf(existing?.fullName ?: "") }
  var phone by rememberSaveable { mutableStateOf(existing?.phone ?: "") }
  var vehicleType by rememberSaveable { mutableStateOf(existing?.vehicleType ?: "Bike") }
  var vehicleNumber by rememberSaveable { mutableStateOf(existing?.vehicleNumber ?: "") }
  var city by rememberSaveable { mutableStateOf(existing?.city ?: "Dhemaji") }
  var pinCode by rememberSaveable { mutableStateOf(existing?.servicePinCode ?: "787057") }

  val isValid = fullName.trim().length >= 2 &&
    phone.filter { it.isDigit() }.length >= 10 &&
    Regex("^[0-9]{6}$").matches(pinCode.trim()) &&
    city.trim().length >= 2

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = RoyalPurple)
      Text("Delivery Partner Registration", style = MaterialTheme.typography.headlineSmall, color = DeepPlum)
    }
    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name*") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(
      value = phone,
      onValueChange = { phone = it },
      label = { Text("Phone Number*") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      modifier = Modifier.fillMaxWidth(),
      singleLine = true,
    )
    Text("Vehicle Type", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("Bike", "Scooter", "Bicycle", "Van").forEach { type ->
        FilterChip(
          selected = vehicleType == type,
          onClick = { vehicleType = type },
          label = { Text(type) },
        )
      }
    }
    OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it }, label = { Text("Vehicle Registration (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City*") }, modifier = Modifier.weight(1f), singleLine = true)
      OutlinedTextField(
        value = pinCode,
        onValueChange = { if (it.length <= 6) pinCode = it.filter(Char::isDigit) },
        label = { Text("Service PIN*") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f),
        singleLine = true,
      )
    }
    Button(
      onClick = {
        onSubmit(
          DeliveryPartner(
            fullName = fullName,
            phone = phone,
            vehicleType = vehicleType,
            vehicleNumber = vehicleNumber,
            city = city,
            servicePinCode = pinCode,
            available = true,
          )
        )
      },
      enabled = isValid && !isBusy,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("submit_delivery_registration"),
    ) {
      Text(if (existing == null) "Submit Delivery Application" else "Save Partner Details")
    }
  }
}

@Composable
private fun ApprovedDeliveryDashboard(
  partner: DeliveryPartner,
  orders: List<OrderRecord>,
  isBusy: Boolean,
  onToggleAvailability: (Boolean) -> Unit,
  onUpdateDeliveryOrder: (OrderRecord, OrderStatus, Boolean, String) -> Unit,
) {
  val context = LocalContext.current
  val activeOrders = orders.filter { it.status != "DELIVERED" && it.status != "CANCELLED" }
  val completedOrders = orders.filter { it.status == "DELIVERED" }
  val codCollectedSum = completedOrders.filter { it.paymentMethod == "COD" && it.codCollected }.sumOf { it.codAmount }
  val estimatedEarnings = completedOrders.size * 45.0

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(partner.fullName, style = MaterialTheme.typography.titleLarge, color = DeepPlum)
            Text("${partner.vehicleType} • PIN ${partner.servicePinCode}", style = MaterialTheme.typography.bodySmall)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (partner.available) "Online" else "Offline", style = MaterialTheme.typography.labelLarge)
            Switch(checked = partner.available, onCheckedChange = onToggleAvailability)
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        MetricCard("Completed", "${completedOrders.size}", "Est. ${CurrencyUtils.formatInr(estimatedEarnings)}", EmeraldGreen, Modifier.weight(1f))
        MetricCard("COD Cash", CurrencyUtils.formatInr(codCollectedSum), "Collected cash", WarmGold, Modifier.weight(1f))
      }
    }

    item {
      Text("Assigned Deliveries (${activeOrders.size})", style = MaterialTheme.typography.titleMedium)
    }

    if (activeOrders.isEmpty()) {
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Text(
            "No active assigned orders yet. Admin assigns orders from the Admin Console.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(activeOrders, key = { it.id }) { order ->
        DeliveryOrderCard(
          order = order,
          isBusy = isBusy,
          onDialCustomer = { ExternalIntents.dialPhone(context, order.customerPhone) },
          onUpdate = onUpdateDeliveryOrder,
        )
      }
    }

    if (completedOrders.isNotEmpty()) {
      item {
        Text("Completed History (${completedOrders.size})", style = MaterialTheme.typography.titleMedium)
      }
      items(completedOrders, key = { it.id }) { order ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
              Text(
                if (order.paymentMethod == "COD") "COD Collected: ${CurrencyUtils.formatInr(order.codAmount)}" else "Prepaid Order",
                style = MaterialTheme.typography.bodySmall,
              )
            }
            StatusPill("DELIVERED", StatusTone.SUCCESS)
          }
        }
      }
    }
  }
}

@Composable
private fun DeliveryOrderCard(
  order: OrderRecord,
  isBusy: Boolean,
  onDialCustomer: () -> Unit,
  onUpdate: (OrderRecord, OrderStatus, Boolean, String) -> Unit,
) {
  var proofUri by remember(order.id) { mutableStateOf(order.proofOfDeliveryUri) }
  var codConfirmed by remember(order.id) { mutableStateOf(order.codCollected || order.paymentMethod != "COD") }

  val podPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) proofUri = uri.toString()
  }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = DeepPlum)
        StatusPill(order.status, StatusTone.WARNING)
      }
      Text("Customer: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.titleSmall)
      Text("${order.deliveryAddress} • PIN ${order.deliveryPinCode}", style = MaterialTheme.typography.bodySmall)
      if (order.paymentMethod == "COD") {
        StatusPill("Collect COD: ${CurrencyUtils.formatInr(order.codAmount)}", StatusTone.WARNING)
      } else {
        StatusPill("Prepaid (${order.paymentMethod})", StatusTone.SUCCESS)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onDialCustomer, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Call Customer")
        }
        OutlinedButton(
          onClick = { podPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (proofUri.isBlank()) "POD Photo" else "POD Attached")
        }
      }

      if (proofUri.isNotBlank()) {
        AsyncImage(
          model = proofUri,
          contentDescription = "Proof of delivery",
          modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
          contentScale = ContentScale.Crop,
        )
      }

      if (order.status in listOf("CONFIRMED", "PACKED")) {
        Button(
          onClick = { onUpdate(order, OrderStatus.PICKED_UP, false, proofUri) },
          enabled = !isBusy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Mark Picked Up")
        }
      } else if (order.status == "PICKED_UP") {
        Button(
          onClick = { onUpdate(order, OrderStatus.OUT_FOR_DELIVERY, false, proofUri) },
          enabled = !isBusy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Mark Out for Delivery")
        }
      } else if (order.status == "OUT_FOR_DELIVERY") {
        if (order.paymentMethod == "COD") {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = codConfirmed, onCheckedChange = { codConfirmed = it })
            Text("Confirm COD ${CurrencyUtils.formatInr(order.codAmount)} collected", style = MaterialTheme.typography.bodySmall)
          }
        }
        Button(
          onClick = { onUpdate(order, OrderStatus.DELIVERED, codConfirmed, proofUri) },
          enabled = !isBusy && (order.paymentMethod != "COD" || codConfirmed),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Mark Delivered")
        }
      }
    }
  }
}
