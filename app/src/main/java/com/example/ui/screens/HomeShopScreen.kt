package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.CurrencyUtils
import com.example.core.ExternalIntents
import com.example.core.stringsFor
import com.example.data.model.CategoryItem
import com.example.data.model.ProductItem
import com.example.data.model.UiState
import com.example.data.model.WishlistItem
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmGold

@Composable
fun HomeShopScreen(
  language: AppLanguage,
  isAdmin: Boolean,
  categoriesState: UiState<List<CategoryItem>>,
  productsState: UiState<List<ProductItem>>,
  wishlistState: UiState<List<WishlistItem>>,
  onToggleLanguage: () -> Unit,
  onOpenWishlist: () -> Unit,
  onOpenProduct: (ProductItem) -> Unit,
  onAddToCart: (ProductItem) -> Unit,
  onToggleWishlist: (ProductItem, Boolean) -> Unit,
  onSeedCatalog: () -> Unit,
) {
  val strings = stringsFor(language)
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf("ALL") }

  val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
  val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
  val wishlistIds = remember(wishlistState) {
    ((wishlistState as? UiState.Success)?.data ?: emptyList()).map { it.productId }.toSet()
  }

  val filteredProducts = remember(allProducts, searchQuery, selectedCategory) {
    allProducts.filter { p ->
      val matchesCat = selectedCategory == "ALL" || p.category.equals(selectedCategory, ignoreCase = true)
      val q = searchQuery.trim()
      val matchesQuery = q.isEmpty() ||
        p.title.contains(q, ignoreCase = true) ||
        p.category.contains(q, ignoreCase = true) ||
        p.sellerName.contains(q, ignoreCase = true)
      matchesCat && matchesQuery
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val columns = when {
      maxWidth >= 840.dp -> 3
      maxWidth >= 600.dp -> 3
      else -> 2
    }

    LazyVerticalGrid(
      columns = GridCells.Fixed(columns),
      contentPadding = PaddingValues(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(columns) }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          // Brand Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                color = DeepPlum,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.LocationOn,
                  contentDescription = "Location",
                  tint = RoyalPurple,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = strings.locationBadge,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              IconButton(
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("language_toggle_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Translate,
                  contentDescription = "Switch Language",
                  tint = RoyalPurple,
                )
              }
              IconButton(
                onClick = onOpenWishlist,
                modifier = Modifier.testTag("wishlist_open_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Favorite,
                  contentDescription = strings.wishlist,
                  tint = RoyalPurple,
                )
              }
            }
          }

          // Search Box
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("shop_search_input"),
          )

          // Hero Banner
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(168.dp)
              .clip(RoundedCornerShape(22.dp)),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_banner_1795903098268),
              contentDescription = strings.featuredBannerTitle,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(DeepPlum.copy(alpha = 0.90f), RoyalPurple.copy(alpha = 0.25f))
                  )
                )
                .padding(18.dp),
            ) {
              Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                StatusPill(text = "DHEMAJI • ALL INDIA", tone = StatusTone.WARNING)
                Text(
                  text = strings.featuredBannerTitle,
                  style = MaterialTheme.typography.titleLarge,
                  color = PureWhite,
                )
                Text(
                  text = strings.featuredBannerSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = PureWhite.copy(alpha = 0.92f),
                )
              }
            }
          }

          // Assam Spotlight Strip
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_assam_craft_banner_1795903099298),
                contentDescription = strings.assamSpotlightTitle,
                modifier = Modifier
                  .size(72.dp)
                  .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.assamSpotlightTitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = DeepPlum,
                )
                Text(
                  text = strings.assamSpotlightSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Category Chips
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = selectedCategory == "ALL",
                onClick = { selectedCategory = "ALL" },
                label = { Text(strings.allCategories) },
              )
            }
            items(categories, key = { it.id }) { cat ->
              val label = if (language == AppLanguage.HI) cat.nameHi else cat.nameEn
              FilterChip(
                selected = selectedCategory.equals(cat.nameEn, ignoreCase = true),
                onClick = { selectedCategory = cat.nameEn },
                label = { Text(label) },
              )
            }
          }
        }
      }

      when (productsState) {
        is UiState.Loading -> {
          item(span = { GridItemSpan(columns) }) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }
        }

        is UiState.Error -> {
          item(span = { GridItemSpan(columns) }) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = productsState.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        }

        is UiState.Success -> {
          if (filteredProducts.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.img_empty_bag_1795903099471),
                    contentDescription = "No products yet",
                    modifier = Modifier
                      .size(120.dp)
                      .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop,
                  )
                  Text(
                    text = if (allProducts.isEmpty()) {
                      if (language == AppLanguage.EN) "Marketplace catalog is ready to launch" else "बाज़ार कैटलॉग शुरू करने के लिए तैयार है"
                    } else {
                      if (language == AppLanguage.EN) "No matching products found" else "कोई उत्पाद नहीं मिला"
                    },
                    style = MaterialTheme.typography.titleMedium,
                  )
                  if (isAdmin && allProducts.isEmpty()) {
                    Button(
                      onClick = onSeedCatalog,
                      modifier = Modifier.testTag("seed_catalog_button"),
                    ) {
                      Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                      Spacer(Modifier.width(8.dp))
                      Text("Seed Dhemaji & All-India Catalog")
                    }
                  }
                }
              }
            }
          } else {
            items(filteredProducts, key = { it.id }) { product ->
              ProductGridCard(
                product = product,
                isWishlisted = wishlistIds.contains(product.id),
                onOpen = { onOpenProduct(product) },
                onAddToCart = { onAddToCart(product) },
                onToggleWishlist = { onToggleWishlist(product, wishlistIds.contains(product.id)) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProductGridCard(
  product: ProductItem,
  isWishlisted: Boolean,
  onOpen: () -> Unit,
  onAddToCart: () -> Unit,
  onToggleWishlist: () -> Unit,
) {
  val discountPct = if (product.mrp > product.price && product.mrp > 0) {
    (((product.mrp - product.price) / product.mrp) * 100).toInt()
  } else 0

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpen)
      .testTag("product_card_${product.id}"),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(144.dp),
      ) {
        ProductThumbnail(
          imageUrls = product.imageUrls,
          localPresetKey = product.localPresetKey,
          contentDescription = product.title,
          modifier = Modifier.fillMaxSize(),
        )
        if (discountPct > 0) {
          Surface(
            color = EmeraldGreen,
            shape = RoundedCornerShape(bottomEnd = 10.dp),
            modifier = Modifier.align(Alignment.TopStart),
          ) {
            Text(
              text = "$discountPct% OFF",
              color = PureWhite,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Surface(
          color = PureWhite.copy(alpha = 0.92f),
          shape = CircleShape,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp),
        ) {
          IconButton(
            onClick = onToggleWishlist,
            modifier = Modifier.size(36.dp),
          ) {
            Icon(
              imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = "Wishlist",
              tint = if (isWishlisted) Color(0xFFE11D48) else RoyalPurple,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = product.category,
          style = MaterialTheme.typography.labelSmall,
          color = RoyalPurple,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = product.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          minLines = 2,
        )
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = CurrencyUtils.formatInr(product.price),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DeepPlum,
          )
          if (product.mrp > product.price) {
            Text(
              text = CurrencyUtils.formatInr(product.mrp),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textDecoration = TextDecoration.LineThrough,
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onAddToCart,
          enabled = product.stock > 0,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .testTag("add_to_cart_${product.id}"),
        ) {
          Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (product.stock > 0) "Add" else "Sold Out",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
  product: ProductItem,
  language: AppLanguage,
  isWishlisted: Boolean,
  onBack: () -> Unit,
  onAddToCart: () -> Unit,
  onBuyNow: () -> Unit,
  onToggleWishlist: () -> Unit,
) {
  val context = LocalContext.current
  val strings = stringsFor(language)

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text(product.category, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        IconButton(onClick = onToggleWishlist) {
          Icon(
            imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = strings.wishlist,
            tint = if (isWishlisted) Color(0xFFE11D48) else RoyalPurple,
          )
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (product.imageUrls.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(product.imageUrls) { url ->
            AsyncImage(
              model = url,
              contentDescription = product.title,
              modifier = Modifier
                .width(300.dp)
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SoftLavender),
              contentScale = ContentScale.Crop,
            )
          }
        }
      } else {
        ProductThumbnail(
          imageUrls = product.imageUrls,
          localPresetKey = product.localPresetKey,
          contentDescription = product.title,
          modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(20.dp)),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(text = product.category, tone = StatusTone.PURPLE)
        StatusPill(
          text = if (product.stock > 0) "${strings.inStock} (${product.stock})" else strings.outOfStock,
          tone = if (product.stock > 0) StatusTone.SUCCESS else StatusTone.ERROR,
        )
      }

      Text(
        text = product.title,
        style = MaterialTheme.typography.headlineSmall,
      )

      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = CurrencyUtils.formatInr(product.price),
          style = MaterialTheme.typography.headlineMedium,
          color = DeepPlum,
        )
        if (product.mrp > product.price) {
          Text(
            text = CurrencyUtils.formatInr(product.mrp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textDecoration = TextDecoration.LineThrough,
          )
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = SoftLavender),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Rounded.Storefront, contentDescription = null, tint = RoyalPurple)
          Column {
            Text(text = product.sellerName, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Verified MyShop Marketplace Seller • 7-day return eligible",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Text(
        text = if (language == AppLanguage.HI) "उत्पाद विवरण" else "Product Details",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = product.description,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedButton(
        onClick = {
          ExternalIntents.openWhatsAppSupport(
            context,
            "Hello MyShop Support, I have a question about '${product.title}' (${CurrencyUtils.formatInr(product.price)}).",
          )
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldGreen)
        Spacer(Modifier.width(8.dp))
        Text(strings.whatsappSupport)
      }
    }

    Surface(
      tonalElevation = 4.dp,
      shadowElevation = 6.dp,
      color = MaterialTheme.colorScheme.surface,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onAddToCart,
          enabled = product.stock > 0,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("detail_add_to_cart"),
        ) {
          Text(strings.addToCart)
        }
        Button(
          onClick = onBuyNow,
          enabled = product.stock > 0,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("detail_buy_now"),
        ) {
          Text(strings.buyNow)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
  language: AppLanguage,
  wishlistState: UiState<List<WishlistItem>>,
  allProducts: List<ProductItem>,
  onBack: () -> Unit,
  onOpenProduct: (ProductItem) -> Unit,
  onRemoveWishlist: (ProductItem) -> Unit,
) {
  val strings = stringsFor(language)
  val items = (wishlistState as? UiState.Success)?.data ?: emptyList()

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text(strings.wishlist) },
      navigationIcon = {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
      },
    )
    if (items.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(56.dp))
          Text(
            text = if (language == AppLanguage.HI) "आपकी विशलिस्ट खाली है" else "No saved wishlist items yet",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items.forEach { w ->
          val matched = allProducts.firstOrNull { it.id == w.productId }
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = matched != null) { matched?.let(onOpenProduct) },
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ProductThumbnail(
                imageUrls = listOfNotNull(w.imageUrl.takeIf { it.isNotBlank() }),
                localPresetKey = w.localPresetKey,
                contentDescription = w.productName,
                modifier = Modifier
                  .size(64.dp)
                  .clip(RoundedCornerShape(12.dp)),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(w.productName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(w.category, style = MaterialTheme.typography.bodySmall, color = RoyalPurple)
                Text(CurrencyUtils.formatInr(w.price), style = MaterialTheme.typography.titleSmall, color = DeepPlum)
              }
              if (matched != null) {
                IconButton(onClick = { onRemoveWishlist(matched) }) {
                  Icon(Icons.Rounded.Favorite, contentDescription = "Remove", tint = Color(0xFFE11D48))
                }
              }
            }
          }
        }
      }
    }
  }
}
