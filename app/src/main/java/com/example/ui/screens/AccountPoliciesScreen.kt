package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.ExternalIntents
import com.example.core.stringsFor
import com.example.data.model.DeliveryAddress
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalPurple

@Composable
fun AccountPoliciesScreen(
  language: AppLanguage,
  isAdmin: Boolean,
  userEmail: String,
  profileState: UiState<UserProfile?>,
  addressesState: UiState<List<DeliveryAddress>>,
  onSetLanguage: (AppLanguage) -> Unit,
  onSaveProfile: (String, String) -> Unit,
  onSaveAddress: (DeliveryAddress) -> Unit,
  onDeleteAddress: (String) -> Unit,
  onOpenWishlist: () -> Unit,
  onOpenSellerHub: () -> Unit,
  onOpenDeliveryHub: () -> Unit,
  onOpenAdminConsole: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val strings = stringsFor(language)
  val profile = (profileState as? UiState.Success)?.data
  val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()

  var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
  var phone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
  var showAddAddress by rememberSaveable { mutableStateOf(false) }
  var selectedPolicy by remember { mutableStateOf<Pair<String, String>?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Profile Header Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(18.dp),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalPurple)
            Column {
              Text(profile?.displayName?.ifBlank { "MyShop Member" } ?: "MyShop Member", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
              Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          if (isAdmin) StatusPill("ADMIN", StatusTone.SUCCESS)
        }

        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Display Name") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Mobile Number (+91)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
        Button(
          onClick = { onSaveProfile(displayName, phone) },
          enabled = displayName.trim().isNotEmpty(),
          modifier = Modifier.fillMaxWidth().testTag("save_profile_button"),
        ) {
          Text("Save Profile")
        }
      }
    }

    // Language Switcher
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Translate, contentDescription = null, tint = RoyalPurple)
          Text("Language / भाषा", style = MaterialTheme.typography.titleSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(selected = language == AppLanguage.EN, onClick = { onSetLanguage(AppLanguage.EN) }, label = { Text("English") })
          FilterChip(selected = language == AppLanguage.HI, onClick = { onSetLanguage(AppLanguage.HI) }, label = { Text("हिन्दी") })
        }
      }
    }

    // Role Dashboards Quick Links
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column {
        AccountActionRow(Icons.Rounded.Favorite, strings.wishlist, onClick = onOpenWishlist)
        HorizontalDivider()
        AccountActionRow(Icons.Rounded.Storefront, strings.sellerHub, onClick = onOpenSellerHub)
        HorizontalDivider()
        AccountActionRow(Icons.Rounded.DeliveryDining, strings.deliveryHub, onClick = onOpenDeliveryHub)
        if (isAdmin) {
          HorizontalDivider()
          AccountActionRow(Icons.Rounded.AdminPanelSettings, strings.adminConsole, onClick = onOpenAdminConsole)
        }
      }
    }

    // Saved Addresses
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = RoyalPurple)
            Text("Saved Addresses (${addresses.size})", style = MaterialTheme.typography.titleMedium)
          }
          TextButton(onClick = { showAddAddress = true }) { Text("Add") }
        }
        addresses.forEach { addr ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.titleSmall)
              Text("${addr.street}, ${addr.city}, ${addr.state} - ${addr.pinCode}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { onDeleteAddress(addr.id) }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete address", tint = CoralRed)
            }
          }
        }
      }
    }

    // WhatsApp Support
    OutlinedButton(
      onClick = {
        ExternalIntents.openWhatsAppSupport(context, "Hello MyShop Support (Dhemaji, Assam), I need assistance with my account.")
      },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldGreen)
      Spacer(Modifier.width(8.dp))
      Text("${strings.whatsappSupport} (${ExternalIntents.ADMIN_WHATSAPP_DISPLAY})")
    }

    // Policies & Information
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column {
        Text(
          text = strings.policiesTitle,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        HorizontalDivider()
        marketplacePolicies.forEachIndexed { idx, policy ->
          AccountActionRow(Icons.Rounded.Description, policy.first) {
            selectedPolicy = policy
          }
          if (idx < marketplacePolicies.lastIndex) HorizontalDivider()
        }
      }
    }

    OutlinedButton(
      onClick = onSignOut,
      modifier = Modifier
        .fillMaxWidth()
        .height(50.dp)
        .testTag("sign_out_button"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralRed)
      Spacer(Modifier.width(8.dp))
      Text(strings.signOut, color = CoralRed)
    }
    Spacer(Modifier.height(12.dp))
  }

  if (showAddAddress) {
    AddAddressDialog(
      onDismiss = { showAddAddress = false },
      onSave = {
        onSaveAddress(it)
        showAddAddress = false
      },
    )
  }

  selectedPolicy?.let { (title, body) ->
    AlertDialog(
      onDismissRequest = { selectedPolicy = null },
      title = { Text(title) },
      text = {
        Text(
          text = body,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.verticalScroll(rememberScrollState()),
        )
      },
      confirmButton = {
        Button(onClick = { selectedPolicy = null }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun AccountActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Icon(icon, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(20.dp))
      Text(title, style = MaterialTheme.typography.bodyLarge)
    }
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
  }
}

private val marketplacePolicies = listOf(
  "About Us" to "MyShop is a multi-vendor e-commerce marketplace headquartered in Dhemaji, Assam, India, empowering regional artisans, MSMEs, and Pan-India sellers with transparent 80% seller share and reliable doorstep delivery.",
  "Contact Us" to "MyShop Marketplace\nLocation: Dhemaji, Assam, India (PIN 787057)\nWhatsApp & Support: +91 6000871696\nSupport Hours: 9:00 AM – 8:00 PM IST (Mon–Sat)",
  "Privacy Policy" to "Customer contact details, delivery addresses, and order records are isolated in Cloud Firestore per authenticated user and shared only with the fulfilling seller and assigned delivery partner.",
  "Terms & Conditions" to "Sellers and Delivery Partners operate upon Admin approval. Platform commission is 20% of order subtotal; seller payouts are unlocked strictly after delivery and payment settlement verification.",
  "Return & Refund Policy" to "Orders may be cancelled by customers prior to pickup. Eligible returns within 7 days of delivery are reviewed by MyShop Admin; verified prepaid refunds are credited to the original payment source.",
  "Shipping Policy" to "Orders across Dhemaji, Assam, and All India ship via approved local delivery partners or national couriers. Orders ₹499 and above qualify for free standard delivery; orders under ₹499 carry a ₹40 shipping fee.",
)
