package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.CurrencyUtils
import com.example.core.ExternalIntents
import com.example.core.stringsFor
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.OutlineLavender
import com.example.ui.theme.RoyalPurple

@Composable
fun OrdersTrackingScreen(
  language: AppLanguage,
  ordersState: UiState<List<OrderRecord>>,
  onCancelOrder: (OrderRecord, String) -> Unit,
) {
  val context = LocalContext.current
  val strings = stringsFor(language)
  var cancellingOrder by remember { mutableStateOf<OrderRecord?>(null) }
  var cancelReason by remember { mutableStateOf("") }

  when (ordersState) {
    is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }

    is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Text(ordersState.message, color = MaterialTheme.colorScheme.error)
    }

    is UiState.Success -> {
      val orders = ordersState.data
      if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(56.dp))
            Text(
              text = if (language == AppLanguage.HI) "अभी तक कोई ऑर्डर नहीं" else "No orders placed yet",
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            Text(strings.orderHistory, style = MaterialTheme.typography.headlineSmall, color = DeepPlum)
          }
          items(orders, key = { it.id }) { order ->
            CustomerOrderCard(
              order = order,
              language = language,
              onCancelClick = { cancellingOrder = order },
              onWhatsAppClick = {
                ExternalIntents.openWhatsAppSupport(
                  context,
                  "Hello MyShop Support, regarding Order ${order.orderNumber} (Status: ${order.status}).",
                )
              },
            )
          }
        }
      }
    }
  }

  cancellingOrder?.let { target ->
    AlertDialog(
      onDismissRequest = { cancellingOrder = null },
      title = { Text("Cancel Order ${target.orderNumber}?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Orders can be cancelled before pickup. Prepaid verified orders are queued for Admin refund.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = cancelReason,
            onValueChange = { cancelReason = it },
            label = { Text("Reason for cancellation") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCancelOrder(target, cancelReason)
            cancelReason = ""
            cancellingOrder = null
          },
        ) {
          Text("Confirm Cancel")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { cancellingOrder = null }) { Text("Keep Order") }
      },
    )
  }
}

@Composable
private fun CustomerOrderCard(
  order: OrderRecord,
  language: AppLanguage,
  onCancelClick: () -> Unit,
  onWhatsAppClick: () -> Unit,
) {
  val status = OrderStatus.fromWire(order.status)
  val tone = when (status) {
    OrderStatus.DELIVERED -> StatusTone.SUCCESS
    OrderStatus.CANCELLED -> StatusTone.ERROR
    OrderStatus.OUT_FOR_DELIVERY, OrderStatus.PICKED_UP -> StatusTone.WARNING
    else -> StatusTone.PURPLE
  }
  val canCancel = order.status in listOf("PLACED", "CONFIRMED", "PACKED")

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, color = DeepPlum)
          Text("Seller: ${order.sellerName}", style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
        }
        StatusPill(
          text = if (language == AppLanguage.HI) status.labelHi else status.labelEn,
          tone = tone,
        )
      }

      order.items.forEach { item ->
        val name = item["productName"] as? String ?: "Item"
        val qty = (item["quantity"] as? Number)?.toLong() ?: 1L
        val price = (item["price"] as? Number)?.toDouble() ?: 0.0
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("$name × $qty", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Text(CurrencyUtils.formatInr(price * qty), style = MaterialTheme.typography.bodyMedium)
        }
      }

      if (order.status != "CANCELLED") {
        OrderTrackingStepper(currentStatus = status)
      }

      if (order.deliveryPartnerName.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(16.dp))
          Text(
            text = "Delivery Partner: ${order.deliveryPartnerName} (${order.deliveryPartnerPhone})",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = "${order.paymentMethod} • ${order.paymentStatus}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = CurrencyUtils.formatInr(order.totalAmount),
          style = MaterialTheme.typography.titleMedium,
          color = DeepPlum,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onWhatsAppClick, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("WhatsApp Help")
        }
        if (canCancel) {
          OutlinedButton(onClick = onCancelClick, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = CoralRed, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Cancel")
          }
        }
      }
    }
  }
}

@Composable
private fun OrderTrackingStepper(currentStatus: OrderStatus) {
  val steps = listOf(
    OrderStatus.PLACED,
    OrderStatus.CONFIRMED,
    OrderStatus.PACKED,
    OrderStatus.PICKED_UP,
    OrderStatus.OUT_FOR_DELIVERY,
    OrderStatus.DELIVERED,
  )
  val activeIndex = steps.indexOf(currentStatus).coerceAtLeast(0)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    steps.forEachIndexed { idx, _ ->
      val reached = idx <= activeIndex
      Box(
        modifier = Modifier
          .size(12.dp)
          .clip(CircleShape)
          .background(if (reached) EmeraldGreen else OutlineLavender),
      )
      if (idx < steps.lastIndex) {
        Box(
          modifier = Modifier
            .weight(1f)
            .height(3.dp)
            .background(if (idx < activeIndex) EmeraldGreen else OutlineLavender),
        )
      }
    }
  }
}
