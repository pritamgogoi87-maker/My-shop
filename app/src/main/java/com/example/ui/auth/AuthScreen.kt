package com.example.ui.auth

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender

@Composable
fun AuthScreen(
  language: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val strings = stringsFor(language)
  var errorMsg by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(SoftLavender, MaterialTheme.colorScheme.background)
        )
      )
      .safeDrawingPadding()
      .padding(horizontal = 20.dp, vertical = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = RoyalPurple.copy(alpha = 0.1f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = strings.locationBadge,
            style = MaterialTheme.typography.labelMedium,
            color = DeepPlum,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = language == AppLanguage.EN,
            onClick = { onLanguageChange(AppLanguage.EN) },
            label = { Text("EN") },
            leadingIcon = {
              Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.height(16.dp))
            },
          )
          FilterChip(
            selected = language == AppLanguage.HI,
            onClick = { onLanguageChange(AppLanguage.HI) },
            label = { Text("हिन्दी") },
          )
        }
      }

      Image(
        painter = painterResource(id = R.drawable.img_auth_welcome_1795903099048),
        contentDescription = "MyShop Marketplace Welcome",
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .clip(RoundedCornerShape(24.dp)),
        contentScale = ContentScale.Crop,
      )

      Text(
        text = strings.appName,
        style = MaterialTheme.typography.displaySmall,
        color = DeepPlum,
      )
      Text(
        text = if (language == AppLanguage.EN) {
          "India's trusted multi-vendor marketplace from Dhemaji, Assam. Shop authentic products, sell nationwide, or deliver locally."
        } else {
          "धेमाजी, असम से भारत का विश्वसनीय मल्टी-वेंडर बाज़ार। उत्पाद खरीदें, पूरे भारत में बेचें या डिलीवरी पार्टनर बनें।"
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RoleHighlightRow(
            icon = Icons.Rounded.VerifiedUser,
            title = if (language == AppLanguage.EN) "Customer Shopping & Tracking" else "ग्राहक खरीदारी और ट्रैकिंग",
            subtitle = if (language == AppLanguage.EN) "₹ INR pricing • COD & UPI • Live delivery status" else "₹ मूल्य • COD और UPI • लाइव डिलीवरी स्टेटस",
          )
          RoleHighlightRow(
            icon = Icons.Rounded.Storefront,
            title = if (language == AppLanguage.EN) "Open Seller Registration" else "विक्रेता पंजीकरण",
            subtitle = if (language == AppLanguage.EN) "80% seller payout • Admin verified onboarding" else "80% विक्रेता हिस्सा • एडमिन सत्यापित",
          )
          RoleHighlightRow(
            icon = Icons.Rounded.LocalShipping,
            title = if (language == AppLanguage.EN) "Delivery Partner & Admin Hub" else "डिलीवरी पार्टनर और एडमिन",
            subtitle = if (language == AppLanguage.EN) "COD ledger • Proof of delivery • 20% commission" else "COD खाता • डिलीवरी प्रमाण • 20% कमीशन",
          )
        }
      }

      if (errorMsg != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = errorMsg ?: "",
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      GoogleSignInButton(
        label = strings.signInWithGoogle,
        onAuthSuccess = onAuthSuccess,
        onAuthError = { errorMsg = it },
      )

      Text(
        text = if (language == AppLanguage.EN) {
          "Secured by Google Sign-In & Cloud Firestore. Add your +91 mobile number in profile for order & delivery updates."
        } else {
          "Google साइन-इन और क्लाउड फ़ायरस्टोर द्वारा सुरक्षित। ऑर्डर अपडेट के लिए प्रोफ़ाइल में अपना +91 मोबाइल नंबर जोड़ें।"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun RoleHighlightRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      color = SoftLavender,
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = RoyalPurple,
        modifier = Modifier.padding(10.dp),
      )
    }
    Column {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
