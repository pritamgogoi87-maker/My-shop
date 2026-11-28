package com.example.data.repository

import com.example.data.model.CategoryItem
import com.example.data.model.ProductItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CatalogRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  fun observeActiveCategories(): Flow<List<CategoryItem>> =
    db.collection("categories")
      .whereEqualTo("active", true)
      .snapshots()
      .map { snap ->
        snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedBy { it.sortOrder }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "categories")
        throw error
      }

  fun observeAllCategoriesForAdmin(): Flow<List<CategoryItem>> =
    db.collection("categories")
      .snapshots()
      .map { snap ->
        snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedBy { it.sortOrder }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "categories")
        throw error
      }

  fun observeActiveProducts(): Flow<List<ProductItem>> =
    db.collection("products")
      .whereEqualTo("active", true)
      .snapshots()
      .map { snap ->
        snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "products")
        throw error
      }

  fun observeSellerProducts(sellerId: String): Flow<List<ProductItem>> =
    db.collection("products")
      .whereEqualTo("sellerId", sellerId)
      .snapshots()
      .map { snap ->
        snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "products")
        throw error
      }

  fun observeAllProductsForAdmin(): Flow<List<ProductItem>> =
    db.collection("products")
      .snapshots()
      .map { snap ->
        snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      }
      .catch { error ->
        logListenerError(error, OperationType.LIST, "products")
        throw error
      }

  suspend fun saveProduct(
    sellerId: String,
    sellerName: String,
    product: ProductItem,
  ): Result<Unit> {
    var path = "products"
    return try {
      val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")
      require(product.title.trim().length in 2..120) { "Product title must be 2-120 chars" }
      require(product.description.trim().length in 2..1500) { "Description must be 2-1500 chars" }
      require(product.category.trim().length in 2..50) { "Category required" }
      require(product.price > 0.0 && product.price <= 10000000.0) { "Price must be > 0" }
      val safeMrp = maxOf(product.mrp, product.price)
      require(product.stock in 0L..100000L) { "Stock must be 0-100000" }
      val safeImages = product.imageUrls.filter { it.isNotBlank() }.take(5)

      val col = db.collection("products")
      val docRef = if (product.id.isNotBlank()) col.document(product.id) else col.document()
      path = docRef.path
      if (product.id.isBlank()) {
        docRef.set(
          mapOf(
            "sellerId" to sellerId.ifBlank { uid },
            "sellerName" to sellerName.ifBlank { "MyShop Seller" }.take(80),
            "title" to product.title.trim().take(120),
            "description" to product.description.trim().take(1500),
            "category" to product.category.trim().take(50),
            "price" to product.price,
            "mrp" to safeMrp,
            "stock" to product.stock,
            "imageUrls" to safeImages,
            "localPresetKey" to product.localPresetKey.take(60),
            "active" to product.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "sellerName" to sellerName.ifBlank { product.sellerName }.take(80),
            "title" to product.title.trim().take(120),
            "description" to product.description.trim().take(1500),
            "category" to product.category.trim().take(50),
            "price" to product.price,
            "mrp" to safeMrp,
            "stock" to product.stock,
            "imageUrls" to safeImages,
            "localPresetKey" to product.localPresetKey.take(60),
            "active" to product.active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> {
    val path = "products/$productId"
    return try {
      db.collection("products").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveCategory(category: CategoryItem): Result<Unit> {
    var path = "categories"
    return try {
      require(category.nameEn.trim().length in 2..50) { "English name must be 2-50 chars" }
      require(category.nameHi.trim().length in 2..50) { "Hindi name must be 2-50 chars" }
      val col = db.collection("categories")
      val docRef = if (category.id.isNotBlank()) col.document(category.id) else col.document()
      path = docRef.path
      if (category.id.isBlank()) {
        docRef.set(
          mapOf(
            "nameEn" to category.nameEn.trim().take(50),
            "nameHi" to category.nameHi.trim().take(50),
            "iconKey" to category.iconKey.ifBlank { "category" }.take(40),
            "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
            "active" to category.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "nameEn" to category.nameEn.trim().take(50),
            "nameHi" to category.nameHi.trim().take(50),
            "iconKey" to category.iconKey.ifBlank { "category" }.take(40),
            "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
            "active" to category.active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun seedStarterCatalog(): Result<Unit> {
    var path = "categories"
    return try {
      val batch = db.batch()

      // Seed default platform settings
      val settingsRef = db.collection("platform_settings").document("config")
      batch.set(
        settingsRef,
        mapOf(
          "commissionPercent" to 20.0,
          "codEnabled" to true,
          "adminWhatsappNumber" to "+916000871696",
          "businessLocation" to "Dhemaji, Assam, India",
          "razorpayMode" to "test_or_unconfigured",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )

      // Seed official Dhemaji flagship seller so checkout exists() checks pass cleanly
      val flagshipSellerId = "myshop_dhemaji_official"
      batch.set(
        db.collection("sellers").document(flagshipSellerId),
        mapOf(
          "ownerId" to flagshipSellerId,
          "storeName" to "Assam Heritage & Crafts",
          "ownerName" to "MyShop Dhemaji Hub",
          "phone" to "6000871696",
          "city" to "Dhemaji",
          "state" to "Assam",
          "gstOrPan" to "18MYSHP0001A1Z5",
          "bankAccountName" to "MyShop Assam Hub",
          "bankAccountNumber" to "XXXX4812",
          "ifscCode" to "SBIN0007870",
          "upiId" to "myshopdhemaji@upi",
          "status" to "approved",
          "totalSales" to 0.0,
          "totalCommission" to 0.0,
          "totalEarnings" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )

      val categories = listOf(
        Triple("cat_assam_handloom", "Assam Crafts", "असम शिल्प") to ("craft" to 1L),
        Triple("cat_fashion", "Fashion", "फ़ैशन") to ("fashion" to 2L),
        Triple("cat_electronics", "Electronics", "इलेक्ट्रॉनिक्स") to ("electronics" to 3L),
        Triple("cat_groceries", "Groceries", "किराना") to ("groceries" to 4L),
        Triple("cat_home", "Home & Kitchen", "घर और रसोई") to ("home" to 5L),
        Triple("cat_beauty", "Beauty", "सौंदर्य") to ("beauty" to 6L),
      )

      categories.forEach { (ids, meta) ->
        val (id, en, hi) = ids
        val (iconKey, order) = meta
        batch.set(
          db.collection("categories").document(id),
          mapOf(
            "nameEn" to en,
            "nameHi" to hi,
            "iconKey" to iconKey,
            "sortOrder" to order,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      val starterProducts = listOf(
        mapOf(
          "id" to "prod_muga_stole",
          "title" to "Dhemaji Golden Muga Silk Stole",
          "description" to "Authentic handwoven Assam Muga silk stole crafted by master weavers in Dhemaji. Naturally luminous golden sheen with traditional motif border.",
          "category" to "Assam Crafts",
          "price" to 2499.0,
          "mrp" to 3299.0,
          "stock" to 18L,
          "localPresetKey" to "assam_craft",
        ),
        mapOf(
          "id" to "prod_bamboo_basket",
          "title" to "Handcrafted Assam Bamboo Utility Basket",
          "description" to "Eco-friendly cane & bamboo woven serving and storage basket from Upper Assam artisans. Lightweight, durable, and treated naturally.",
          "category" to "Home & Kitchen",
          "price" to 649.0,
          "mrp" to 899.0,
          "stock" to 35L,
          "localPresetKey" to "assam_craft",
        ),
        mapOf(
          "id" to "prod_gamosa_pack",
          "title" to "Pure Cotton Assamese Phulam Gamosa (Pack of 2)",
          "description" to "Soft breathable handloom cotton Gamosa featuring crisp red traditional floral weaving. Ideal for daily use and festive gifting.",
          "category" to "Fashion",
          "price" to 449.0,
          "mrp" to 599.0,
          "stock" to 60L,
          "localPresetKey" to "hero_festive",
        ),
        mapOf(
          "id" to "prod_smart_earbuds",
          "title" to "PulseAir ANC Wireless Earbuds",
          "description" to "40-hour playback, Type-C fast charge, deep bass drivers, and IPX5 sweat resistance with crystal-clear voice calling across India.",
          "category" to "Electronics",
          "price" to 1499.0,
          "mrp" to 2999.0,
          "stock" to 42L,
          "localPresetKey" to "tech_welcome",
        ),
        mapOf(
          "id" to "prod_assam_tea",
          "title" to "Upper Assam Orthodox Loose Leaf Tea (500g)",
          "description" to "Single-origin second-flush Assam black tea with rich malty aroma and bright amber liquor, packed fresh in Dhemaji.",
          "category" to "Groceries",
          "price" to 389.0,
          "mrp" to 490.0,
          "stock" to 80L,
          "localPresetKey" to "assam_craft",
        ),
        mapOf(
          "id" to "prod_brass_bowl",
          "title" to "Artisanal Bell-Metal Kansa Serving Bowl",
          "description" to "Traditional Assamese Sarthebari-style handcrafted bell-metal bowl with engraved floral detailing for festive dining.",
          "category" to "Home & Kitchen",
          "price" to 1199.0,
          "mrp" to 1599.0,
          "stock" to 22L,
          "localPresetKey" to "assam_craft",
        ),
      )

      starterProducts.forEach { p ->
        val prodId = p["id"] as String
        path = "products/$prodId"
        batch.set(
          db.collection("products").document(prodId),
          mapOf(
            "sellerId" to flagshipSellerId,
            "sellerName" to "Assam Heritage & Crafts",
            "title" to p["title"]!!,
            "description" to p["description"]!!,
            "category" to p["category"]!!,
            "price" to p["price"]!!,
            "mrp" to p["mrp"]!!,
            "stock" to p["stock"]!!,
            "imageUrls" to emptyList<String>(),
            "localPresetKey" to p["localPresetKey"]!!,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private fun logListenerError(error: Throwable, op: OperationType, path: String) {
    if (auth.currentUser == null) return
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null) {
      handleFirestoreError(ex, op, path)
    }
  }
}
