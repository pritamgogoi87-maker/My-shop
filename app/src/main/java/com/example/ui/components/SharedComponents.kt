package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.SoftEmerald
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftRose
import com.example.ui.theme.WarmGold

@Composable
fun ProductThumbnail(
  imageUrls: List<String>,
  localPresetKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val firstUrl = imageUrls.firstOrNull { it.isNotBlank() }
  if (firstUrl != null) {
    AsyncImage(
      model = firstUrl,
      contentDescription = contentDescription,
      modifier = modifier.background(SoftLavender),
      contentScale = ContentScale.Crop,
    )
  } else {
    val presetDrawable = when (localPresetKey) {
      "assam_craft" -> R.drawable.img_assam_craft_banner_1795903099298
      "hero_festive" -> R.drawable.img_hero_banner_1795903098268
      "tech_welcome" -> R.drawable.img_auth_welcome_1795903099048
      else -> null
    }
    if (presetDrawable != null) {
      Image(
        painter = painterResource(id = presetDrawable),
        contentDescription = contentDescription,
        modifier = modifier.background(SoftLavender),
        contentScale = ContentScale.Crop,
      )
    } else {
      Box(
        modifier = modifier.background(SoftLavender),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ShoppingBag,
          contentDescription = contentDescription,
          tint = RoyalPurple,
          modifier = Modifier.size(36.dp),
        )
      }
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  tone: StatusTone = StatusTone.PURPLE,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) = when (tone) {
    StatusTone.PURPLE -> SoftLavender to RoyalPurple
    StatusTone.SUCCESS -> SoftEmerald to EmeraldGreen
    StatusTone.WARNING -> SoftAmber to WarmGold
    StatusTone.ERROR -> SoftRose to CoralRed
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = text,
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

enum class StatusTone {
  PURPLE,
  SUCCESS,
  WARNING,
  ERROR,
}

@Composable
fun MetricCard(
  title: String,
  value: String,
  subtitle: String = "",
  accent: Color = RoyalPurple,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(16.dp),
    tonalElevation = 2.dp,
    shadowElevation = 1.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = accent,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      androidx.compose.material3.TextButton(onClick = onAction) {
        Text(text = actionLabel, color = RoyalPurple)
      }
    }
  }
}
