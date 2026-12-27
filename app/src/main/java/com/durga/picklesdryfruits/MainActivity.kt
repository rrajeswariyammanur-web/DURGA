package com.durga.picklesdryfruits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import org.json.JSONObject
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.net.HttpURLConnection
import java.net.URL

private val DurgaMaroon = Color(0xFF76283B)
private val DurgaDeep = Color(0xFF4E1929)
private val DurgaGold = Color(0xFFD5A64A)
private val Cream = Color(0xFFFFF8EF)
private val Ink = Color(0xFF302824)
private val Muted = Color(0xFF81756D)
private val CardWhite = Color(0xFFFFFEFC)
private val PaleRose = Color(0xFFF5E7E7)
private val PaleGold = Color(0xFFF7EEDB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                getSharedPreferences("durga_diagnostics", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash", android.util.Log.getStackTraceString(error))
                    .commit()
            } catch (_: Exception) { }
            previousHandler?.uncaughtException(thread, error)
                ?: android.os.Process.killProcess(android.os.Process.myPid())
        }
        val savedCrash = getSharedPreferences("durga_diagnostics", MODE_PRIVATE)
            .getString("last_crash", null)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = DurgaMaroon,
                    secondary = DurgaGold,
                    background = Cream,
                    surface = CardWhite,
                    onPrimary = Color.White,
                    onBackground = Ink,
                    onSurface = Ink
                )
            ) {
                DurgaApp(
                    crashReport = savedCrash,
                    onCrashReportCopied = {
                        getSharedPreferences("durga_diagnostics", MODE_PRIVATE)
                            .edit().remove("last_crash").apply()
                    }
                )
            }
        }
    }
}

private enum class AppScreen { WELCOME, SHOP, CHECKOUT, ADMIN }

private data class DurgaProduct(
    val id: String,
    val code: String,
    val name: String,
    val category: String,
    val price: Double,
    val discount: Double,
    val salePrice: Double,
    val imageUrl: String
)

private const val DURGA_APPS_SCRIPT_URL =
    "https://script.google.com/macros/s/AKfycbyBlCJtxM1Mnw1Fsm2G7bR547yAU-FLC7OUOMNzO-qDj8Y7TCr0c1I7dico8VURW2Q8zA/exec"
private const val DURGA_CATALOGUE_META_API = "$DURGA_APPS_SCRIPT_URL?action=catalogue-meta"

private object CatalogueMemoryCache {
    @Volatile var value: CatalogueResponse? = null
    @Volatile var savedAtMillis: Long = 0L
}

private data class CatalogueResponse(
    val products: List<DurgaProduct>,
    val categories: List<String>
)

private fun parseDurgaCatalogue(jsonText: String): CatalogueResponse {
    val root = JSONObject(jsonText)
    if (!root.optBoolean("success", false)) {
        throw IllegalStateException(root.optString("error", "Catalogue JSON returned an error"))
    }

    val productArray = root.optJSONArray("products")
        ?: throw IllegalStateException("The published catalogue does not contain a products array")
    val products = mutableListOf<DurgaProduct>()
    for (index in 0 until productArray.length()) {
        val item = productArray.optJSONObject(index) ?: continue
        val name = item.optString("ITEM_NAME").trim()
        if (name.isBlank()) continue
        products += DurgaProduct(
            id = item.optString("ITEM_CODE").ifBlank { "product-$index" },
            code = item.optString("ITEM_CODE"),
            name = name,
            category = item.optString("ITEM_GROUP").trim(),
            price = item.optDouble("ITEM_PRICE", 0.0),
            discount = item.optDouble("ITEM_DISCOUNT", 0.0),
            salePrice = item.optDouble("ITEM_SALE_PRICE", item.optDouble("ITEM_PRICE", 0.0)),
            imageUrl = item.optString("ITEM_IMAGE_URL")
                .ifBlank { item.optString("ITEM_PICTURE") }
                .takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty()
        )
    }

    val categories = mutableListOf<String>()
    val categoryArray = root.optJSONArray("categories")
    if (categoryArray != null) {
        for (index in 0 until categoryArray.length()) {
            val value = categoryArray.optString(index).trim()
            if (value.isNotBlank()) categories += value
        }
    }
    if (categories.isEmpty()) {
        products.map { it.category }.filter { it.isNotBlank() }.distinct().forEach { categories += it }
    }
    return CatalogueResponse(products, categories.distinct().sorted())
}

private suspend fun loadLocalOrBundledCatalogue(context: android.content.Context): CatalogueResponse? =
    withContext(Dispatchers.IO) {
        val preferences = context.getSharedPreferences(
            "durga_catalogue_cache",
            android.content.Context.MODE_PRIVATE
        )
        val diagnostics = context.getSharedPreferences(
            "durga_diagnostics",
            android.content.Context.MODE_PRIVATE
        )

        // Read both sources and prefer whichever contains the higher published version.
        // Android app updates preserve SharedPreferences, so an older cache must not
        // automatically override a newer catalogue snapshot packaged in this APK.
        val cachedJson = preferences.getString("catalogue_json", null)
        val cachedVersion = preferences.getLong("catalogue_version", 0L)
        val cachedCatalogue = try {
            cachedJson?.let { parseDurgaCatalogue(it) }
        } catch (_: Exception) {
            null
        }

        var bundledCatalogue: CatalogueResponse? = null
        var bundledJson: String? = null
        var bundledVersion = 0L
        var bundledError: String? = null
        try {
            val bundledMetaText = context.assets.open("catalogue-meta.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val bundledMeta = JSONObject(bundledMetaText)
            bundledVersion = bundledMeta.optLong("version", 0L)
            bundledJson = context.assets.open("products.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            bundledCatalogue = parseDurgaCatalogue(bundledJson)
            if (bundledVersion < 1L || bundledCatalogue.products.isEmpty()) {
                throw IllegalStateException("Bundled catalogue metadata or products are invalid")
            }
        } catch (error: Exception) {
            bundledError = error.message ?: error.javaClass.simpleName
        }

        if (bundledCatalogue != null && bundledJson != null &&
            (cachedCatalogue == null || bundledVersion > cachedVersion)
        ) {
            // A newer APK-bundled snapshot replaces the older persistent cache.
            val saved = preferences.edit()
                .putString("catalogue_json", bundledJson)
                .putLong("catalogue_version", bundledVersion)
                .commit()
            if (!saved) throw IllegalStateException("Unable to save the newer bundled catalogue")
            diagnostics.edit()
                .putString("bundled_catalogue_status", "PRESENT - newer APK catalogue installed into local cache")
                .putLong("bundled_catalogue_version", bundledVersion)
                .putInt("bundled_product_count", bundledCatalogue.products.size)
                .putString("catalogue_source", "APK bundled snapshot")
                .apply()
            return@withContext bundledCatalogue
        }

        if (cachedCatalogue != null) {
            diagnostics.edit()
                .putString("bundled_catalogue_status", if (bundledCatalogue != null) "PRESENT - existing cache is same or newer" else "APK snapshot unavailable")
                .putLong("bundled_catalogue_version", bundledVersion)
                .putInt("bundled_product_count", cachedCatalogue.products.size)
                .putString("catalogue_source", "Persistent local cache")
                .apply()
            return@withContext cachedCatalogue
        }

        if (bundledCatalogue != null && bundledJson != null) {
            val saved = preferences.edit()
                .putString("catalogue_json", bundledJson)
                .putLong("catalogue_version", bundledVersion)
                .commit()
            if (!saved) throw IllegalStateException("Unable to save the APK-bundled catalogue")
            diagnostics.edit()
                .putString("bundled_catalogue_status", "PRESENT - loaded from APK assets")
                .putLong("bundled_catalogue_version", bundledVersion)
                .putInt("bundled_product_count", bundledCatalogue.products.size)
                .putString("catalogue_source", "APK bundled snapshot")
                .apply()
            return@withContext bundledCatalogue
        }

        diagnostics.edit()
            .putString("bundled_catalogue_status", "MISSING OR INVALID")
            .putString("bundled_catalogue_error", bundledError ?: "No valid local catalogue is available")
            .apply()
        null
    }


private suspend fun submitDurgaOrderToSheet(
    orderId: String,
    customerName: String,
    customerMobile: String,
    customerAddress: String,
    customerLandmark: String,
    selectedProducts: List<DurgaProduct>,
    cart: Map<String, Int>,
    originalTotal: Double,
    discountTotal: Double,
    finalTotal: Double
) = withContext(Dispatchers.IO) {
    val itemArray = org.json.JSONArray()
    selectedProducts.forEach { product ->
        val quantity = cart[product.id] ?: 0
        val salePrice = if (product.discount > 0) product.salePrice else product.price
        itemArray.put(JSONObject().apply {
            put("item_code", product.code)
            put("item_name", product.name)
            put("quantity", quantity)
            put("unit_price", product.price)
            put("discount", product.discount)
            put("sale_price", salePrice)
            put("line_total", salePrice * quantity)
        })
    }
    val order = JSONObject().apply {
        put("order_id", orderId)
        put("customer_name", customerName)
        put("mobile_number", customerMobile)
        put("address", customerAddress)
        put("landmark", customerLandmark)
        put("total_amount", originalTotal)
        put("discount", discountTotal)
        put("final_amount", finalTotal)
        put("items", itemArray)
    }
    val payload = JSONObject().put("action", "submit-order").put("order", order)
    val connection = (URL(DURGA_APPS_SCRIPT_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 30_000
        readTimeout = 60_000
        doOutput = true
        instanceFollowRedirects = true
        useCaches = false
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Cache-Control", "no-cache")
    }
    try {
        connection.outputStream.use { stream ->
            stream.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            throw IllegalStateException("Order server returned HTTP $status: $responseText")
        }
        val response = JSONObject(responseText)
        if (!response.optBoolean("success", false)) {
            throw IllegalStateException(response.optString("error", "The server did not confirm the order"))
        }
        response.optString("order_id", orderId)
    } finally {
        connection.disconnect()
    }
}

private fun downloadDurgaJson(url: String): String {
    // Avoid intermediary/device HTTP caches returning an older published version.
    val separator = if (url.contains("?")) "&" else "?"
    val freshUrl = "$url${separator}durga_cache_bust=${System.currentTimeMillis()}"
    val connection = (URL(freshUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 30_000
        readTimeout = 90_000
        instanceFollowRedirects = true
        useCaches = false
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
        setRequestProperty("Pragma", "no-cache")
    }
    try {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            throw IllegalStateException("Catalogue server returned HTTP $status")
        }
        return body
    } finally {
        connection.disconnect()
    }
}

private suspend fun fetchDurgaCatalogue(context: android.content.Context): CatalogueResponse =
    withContext(Dispatchers.IO) {
        // Always check the published version on app launch/foreground.
        // The in-memory catalogue remains visible while the remote metadata is checked.

        val preferences = context.getSharedPreferences("durga_catalogue_cache", android.content.Context.MODE_PRIVATE)
        val cachedJson = preferences.getString("catalogue_json", null)
        val cachedVersion = preferences.getLong("catalogue_version", 0L)
        val diskCache = try {
            cachedJson?.let { parseDurgaCatalogue(it) }
        } catch (_: Exception) {
            null
        }

        try {
            val meta = JSONObject(downloadDurgaJson(DURGA_CATALOGUE_META_API))
            if (!meta.optBoolean("success", false) || !meta.optBoolean("published", false)) {
                throw IllegalStateException(meta.optString("message", "No published catalogue is available"))
            }

            val latestVersion = meta.optLong("version", 0L)
            val downloadUrl = meta.optString("download_url").trim()
            if (latestVersion < 1L || downloadUrl.isBlank()) {
                throw IllegalStateException("Catalogue metadata is missing its version or download URL")
            }

            if (diskCache != null && cachedVersion == latestVersion) {
                CatalogueMemoryCache.value = diskCache
                CatalogueMemoryCache.savedAtMillis = System.currentTimeMillis()
                context.getSharedPreferences("durga_diagnostics", android.content.Context.MODE_PRIVATE).edit()
                    .putString("last_download_status", "SUCCESS - local cache matches remote version")
                    .putString("last_download_error", "")
                    .putLong("last_remote_version", latestVersion)
                    .putLong("last_local_version", cachedVersion)
                    .putInt("last_product_count", diskCache.products.size)
                    .putLong("last_attempt_at", System.currentTimeMillis())
                    .apply()
                return@withContext diskCache
            }

            val catalogueJson = downloadDurgaJson(downloadUrl)
            val freshCatalogue = parseDurgaCatalogue(catalogueJson)
            val saved = preferences.edit()
                .putString("catalogue_json", catalogueJson)
                .putLong("catalogue_version", latestVersion)
                .commit()
            if (!saved) throw IllegalStateException("Unable to persist the latest downloaded catalogue")

            CatalogueMemoryCache.value = freshCatalogue
            CatalogueMemoryCache.savedAtMillis = System.currentTimeMillis()
            context.getSharedPreferences("durga_diagnostics", android.content.Context.MODE_PRIVATE).edit()
                .putString("last_download_status", "SUCCESS - catalogue downloaded and validated")
                .putString("last_download_error", "")
                .putLong("last_remote_version", latestVersion)
                .putLong("last_local_version", latestVersion)
                .putInt("last_product_count", freshCatalogue.products.size)
                .putLong("last_attempt_at", System.currentTimeMillis())
                .putLong("last_success_at", System.currentTimeMillis())
                .apply()
            freshCatalogue
        } catch (error: Exception) {
            context.getSharedPreferences("durga_diagnostics", android.content.Context.MODE_PRIVATE).edit()
                .putString("last_download_status", if (diskCache != null) "WARNING - using local cache" else "FAILED")
                .putString("last_download_error", error.message ?: error.javaClass.simpleName)
                .putLong("last_local_version", cachedVersion)
                .putInt("last_product_count", diskCache?.products?.size ?: 0)
                .putLong("last_attempt_at", System.currentTimeMillis())
                .apply()
            if (diskCache != null) {
                CatalogueMemoryCache.value = diskCache
                CatalogueMemoryCache.savedAtMillis = System.currentTimeMillis()
                diskCache
            } else {
                throw IllegalStateException(
                    "Unable to load the published catalogue and no local cache is available: ${error.message}",
                    error
                )
            }
        }
    }

@Composable
private fun DurgaApp(crashReport: String?, onCrashReportCopied: () -> Unit) {
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    var screen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }
    var cart by rememberSaveable { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var catalogue by remember { mutableStateOf(CatalogueMemoryCache.value) }
    var catalogueLoading by remember { mutableStateOf(catalogue == null) }
    var catalogueError by remember { mutableStateOf<String?>(null) }
    var catalogueReload by remember { mutableStateOf(0) }
    var initialCatalogueCheckComplete by remember { mutableStateOf(false) }
    var catalogueRefreshCompleted by remember { mutableStateOf(0) }
    suspend fun refreshCatalogue(checkLocalFirst: Boolean) {
        if (catalogue == null) catalogueLoading = true
        catalogueError = null
        try {
            // Render a local catalogue immediately on first launch, then check the server.
            if (checkLocalFirst && catalogue == null) {
                val localCatalogue = loadLocalOrBundledCatalogue(appContext)
                if (localCatalogue != null) {
                    catalogue = localCatalogue
                    catalogueLoading = false
                }
            }
            val latest = fetchDurgaCatalogue(appContext)
            catalogue = latest
        } catch (error: kotlinx.coroutines.CancellationException) {
            // A lifecycle/retry cancellation is not a catalogue failure.
            throw error
        } catch (error: Exception) {
            // Keep the last valid catalogue visible when offline or when the server is unavailable.
            if (catalogue == null) {
                catalogueError = error.message ?: "Catalogue Loading Failed"
            }
        } finally {
            if (kotlinx.coroutines.currentCoroutineContext().isActive) {
                catalogueLoading = false
                initialCatalogueCheckComplete = true
                catalogueRefreshCompleted++
            }
        }
    }

    LaunchedEffect(catalogueReload) {
        refreshCatalogue(checkLocalFirst = true)
    }

    // Every time the activity comes to the foreground, check the remote version.
    // This also refreshes after returning from another app without force-closing DURGA.
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, initialCatalogueCheckComplete) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && initialCatalogueCheckComplete) {
                // Ignore the first resume while initial loading is still in progress.
                catalogueReload++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = screen != AppScreen.WELCOME) {
        screen = when (screen) {
            AppScreen.CHECKOUT -> AppScreen.SHOP
            AppScreen.SHOP, AppScreen.ADMIN -> AppScreen.WELCOME
            AppScreen.WELCOME -> AppScreen.WELCOME
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        // Render only the active screen. This avoids keeping the outgoing screen
        // composed while CheckoutScreen registers its PDF document launcher.
        when (screen) {
            AppScreen.WELCOME -> WelcomeScreen(
                onShop = { screen = AppScreen.SHOP },
                onAdmin = { catalogueReload++; screen = AppScreen.ADMIN }
            )
            AppScreen.SHOP -> ShopScreen(
                cart = cart,
                products = catalogue?.products.orEmpty(),
                categories = catalogue?.categories.orEmpty(),
                isApiLoading = catalogueLoading,
                apiError = catalogueError,
                onRetry = { catalogueReload++ },
                onCartChange = { cart = it },
                onBack = { screen = AppScreen.WELCOME },
                onCheckout = { screen = AppScreen.CHECKOUT }
            )
            AppScreen.CHECKOUT -> CheckoutScreen(
                cart = cart,
                products = catalogue?.products.orEmpty(),
                onBackToShopping = { screen = AppScreen.SHOP },
                onCartChange = { cart = it; if (it.isEmpty()) screen = AppScreen.SHOP },
                onOrderComplete = { cart = emptyMap(); screen = AppScreen.WELCOME }
            )
            AppScreen.ADMIN -> AdminLanding(
                refreshCompleted = catalogueRefreshCompleted,
                onBack = { screen = AppScreen.WELCOME }
            )
        }
    }
    if (!crashReport.isNullOrBlank()) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { },
            title = { Text("DURGA crash details", color = DurgaMaroon, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "The app saved the error from the previous crash. Tap Copy details and send the copied text to me.",
                    color = Ink
                )
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(crashReport))
                    onCrashReportCopied()
                }) { Text("Copy details") }
            }
        )
    }
}

@Composable
private fun WelcomeScreen(onShop: () -> Unit, onAdmin: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFFFFBF5), Cream, Color(0xFFF4E7DD)))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.durga),
                contentDescription = "Original DURGA Pickles and Dry Fruit House logo",
                modifier = Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 12.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(22.dp))
            Text("Welcome", color = DurgaDeep, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(7.dp))
            Text("DURGA Pickles and Dry Fruit House", color = DurgaMaroon, fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = 29.sp)
            Spacer(Modifier.height(5.dp))
            Text("Badvel", color = Muted, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(30.dp))
            Button(
                onClick = onShop,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Let's Shop", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onAdmin) { Text("Admin", color = DurgaMaroon, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
            Text("PICKLES  •  DRY FRUITS  •  EVERYDAY GOODNESS", color = Muted,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ShopScreen(
    cart: Map<String, Int>,
    products: List<DurgaProduct>,
    categories: List<String>,
    isApiLoading: Boolean,
    apiError: String?,
    onRetry: () -> Unit,
    onCartChange: (Map<String, Int>) -> Unit,
    onBack: () -> Unit,
    onCheckout: () -> Unit
) {
    var selectedQuantities by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var selectedCategory by rememberSaveable { mutableStateOf("All products") }
    var searchText by rememberSaveable { mutableStateOf("") }

    val visibleProducts = products.filter { product ->
        (selectedCategory == "All products" || product.category.equals(selectedCategory, ignoreCase = true)) &&
            (searchText.isBlank() || product.name.contains(searchText.trim(), ignoreCase = true))
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(bottom = if (cart.isNotEmpty()) 82.dp else 0.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to welcome", tint = DurgaMaroon)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DURGA", color = DurgaMaroon, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("Pickles & Dry Fruits", color = Muted, fontSize = 12.sp)
                    }

                }

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.horizontalGradient(listOf(DurgaDeep, DurgaMaroon)))
                        .padding(20.dp)
                ) {
                    Text("A little taste of tradition", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Made for your\neveryday moments.", color = Color.White, fontSize = 25.sp,
                        lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = DurgaGold, shape = RoundedCornerShape(50)) {
                            Text("SHOP OUR COLLECTION", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = DurgaDeep, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(35.dp))
                    }
                }

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Search products...", color = Muted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DurgaMaroon) }
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Shop by category", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == "All products",
                            onClick = { selectedCategory = "All products" },
                            label = { Text("All products") }
                        )
                        categories.forEach { category ->
                            FilterChip(
                                selected = selectedCategory.equals(category, ignoreCase = true),
                                onClick = { selectedCategory = category },
                                label = { Text(category) }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (selectedCategory == "All products") "Our products" else selectedCategory,
                        color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${visibleProducts.size} items", color = Muted, fontSize = 12.sp)
                }
            }
        }

        when {
            isApiLoading -> item {
                Surface(color = CardWhite, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = DurgaMaroon)
                        Text(
                            "Getting products, please wait...",
                            color = DurgaMaroon,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Please wait while we prepare our product catalogue for you.",
                            color = Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            apiError != null -> item {
                Surface(color = CardWhite, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Catalogue Loading Failed", color = DurgaMaroon, fontWeight = FontWeight.Bold)
                        Text("The catalogue is missing, could not be downloaded, or failed validation.\n\nDetails: " + apiError.orEmpty(), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            visibleProducts.isEmpty() -> item {
                Surface(color = CardWhite, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No products found", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Try another search or category.", color = Muted, fontSize = 13.sp)
                    }
                }
            }
            else -> {
                items(visibleProducts.chunked(2), key = { row -> row.first().id }) { rowProducts ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowProducts.forEach { product ->
                            ProductCard(product = product, quantity = selectedQuantities[product.id] ?: cart[product.id] ?: 1,
                                onQuantityChange = { qty -> selectedQuantities = selectedQuantities + (product.id to qty.coerceAtLeast(1)) },
                                onAddToCart = { onCartChange(cart + (product.id to (selectedQuantities[product.id] ?: cart[product.id] ?: 1))) },
                                modifier = Modifier.weight(1f))
                        }
                        if (rowProducts.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

    }
    if (cart.isNotEmpty()) {
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = Cream,
            shadowElevation = 12.dp
        ) {
            Button(
                onClick = onCheckout,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Proceed to Checkout  •  ${cart.values.sum()} items", fontWeight = FontWeight.Bold)
            }
        }
    }
    }
}

@Composable
private fun ProductCard(product: DurgaProduct, quantity: Int, onQuantityChange: (Int) -> Unit, onAddToCart: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(340.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp)
        ) {
            // Fixed image slot keeps every product card aligned.
            Box(
                modifier = Modifier.fillMaxWidth().height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(Icons.Default.Inventory2, contentDescription = "Product image unavailable",
                        tint = DurgaMaroon, modifier = Modifier.size(38.dp))
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                product.name,
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                minLines = 2,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(product.category, color = Muted, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.height(5.dp))
            // Dedicated two-line pricing area keeps the discount visible on compact cards.
            Column(
                modifier = Modifier.fillMaxWidth().height(50.dp),
                verticalArrangement = Arrangement.Top
            ) {
                if (product.discount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "₹${"%.2f".format(java.util.Locale("en", "IN"), product.price)}",
                            color = Muted,
                            fontSize = 9.sp,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1
                        )
                        Text(
                            "₹${"%.2f".format(java.util.Locale("en", "IN"), product.salePrice)}",
                            color = DurgaMaroon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    Surface(
                        color = Color(0xFFE5F3E8),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            "${product.discount}% OFF",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Color(0xFF176B36),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        "₹${"%.2f".format(java.util.Locale("en", "IN"), product.price)}",
                        color = DurgaMaroon,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onQuantityChange((quantity - 1).coerceAtLeast(1)) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", tint = DurgaMaroon) }
                Text(quantity.toString(), color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp))
                IconButton(onClick = { onQuantityChange(quantity + 1) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Add, contentDescription = "Increase quantity", tint = DurgaMaroon) }
            }
            Spacer(Modifier.height(3.dp))
            Button(onClick = onAddToCart, modifier = Modifier.fillMaxWidth().height(36.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)) { Text("Add to Cart", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
    }
}


@Composable
private fun CheckoutScreen(
    cart: Map<String, Int>,
    products: List<DurgaProduct>,
    onBackToShopping: () -> Unit,
    onCartChange: (Map<String, Int>) -> Unit,
    onOrderComplete: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedProducts = products.filter { (cart[it.id] ?: 0) > 0 }
    val originalTotal = selectedProducts.sumOf { it.price * (cart[it.id] ?: 0) }
    val finalTotal = selectedProducts.sumOf { (if (it.discount > 0) it.salePrice else it.price) * (cart[it.id] ?: 0) }
    val discountTotal = originalTotal - finalTotal
    var orderId by rememberSaveable { mutableStateOf("") }
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }
    var showCustomerForm by rememberSaveable { mutableStateOf(false) }
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerMobile by rememberSaveable { mutableStateOf("") }
    var customerAddress by rememberSaveable { mutableStateOf("") }
    var customerLandmark by rememberSaveable { mutableStateOf("") }
    var customerError by remember { mutableStateOf<String?>(null) }
    var isSubmittingOrder by remember { mutableStateOf(false) }

    fun savePdfToDownloads(bytes: ByteArray, id: String) {
        val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val fileName = "Durga-${id}_${timestamp}.pdf"
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Unable to create PDF in Downloads")
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IllegalStateException("Unable to write PDF")
                values.clear()
                values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                android.widget.Toast.makeText(context, "Receipt saved. Opening PDF...", android.widget.Toast.LENGTH_LONG).show()
                val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(android.content.Intent.createChooser(viewIntent, "Open receipt"))
                } catch (_: android.content.ActivityNotFoundException) {
                    android.widget.Toast.makeText(context, "PDF saved in Downloads. Install a PDF viewer to open it.", android.widget.Toast.LENGTH_LONG).show()
                }
            } else {
                val directory = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                    ?: throw IllegalStateException("Downloads folder is unavailable")
                val file = java.io.File(directory, fileName)
                file.writeBytes(bytes)
                android.widget.Toast.makeText(context, "Receipt saved at $fileName. Open it from DURGA app storage.", android.widget.Toast.LENGTH_LONG).show()
            }
        } catch (error: Exception) {
            android.widget.Toast.makeText(context, "Unable to save PDF: ${error.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun makeBillPdf(id: String): ByteArray {
        val document = android.graphics.pdf.PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val left = 40f
        val right = 555f
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val maroon = android.graphics.Color.rgb(78, 25, 41)
        val bold = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        var pageNumber = 0
        lateinit var page: android.graphics.pdf.PdfDocument.Page
        lateinit var canvas: android.graphics.Canvas
        var y = 0f

        fun drawColumnHeadings(top: Float) {
            paint.color = android.graphics.Color.DKGRAY
            paint.textSize = 12f
            paint.typeface = bold
            canvas.drawLine(left, top - 22f, right, top - 22f, paint)
            canvas.drawText("Item", 40f, top, paint)
            canvas.drawText("Qty", 315f, top, paint)
            canvas.drawText("Rate", 375f, top, paint)
            canvas.drawText("Amount", 465f, top, paint)
            canvas.drawLine(left, top + 8f, right, top + 8f, paint)
            paint.typeface = android.graphics.Typeface.DEFAULT
            y = top + 30f
        }

        fun drawFooter() {
            paint.color = android.graphics.Color.DKGRAY
            paint.textSize = 10f
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText("Thank you for shopping with DURGA!", left, 815f, paint)
            canvas.drawText("Page $pageNumber", 505f, 815f, paint)
        }

        fun startNewPage(firstPage: Boolean) {
            if (pageNumber > 0) {
                drawFooter()
                document.finishPage(page)
            }
            pageNumber += 1
            val info = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(info)
            canvas = page.canvas

            // The three-line shop header is centered against the full A4 page width
            // on every page, independently of the logo or the details below it.
            paint.color = maroon
            paint.textAlign = android.graphics.Paint.Align.CENTER
            paint.textSize = 21f
            paint.typeface = bold
            canvas.drawText("DURGA Pickles and Dry Fruits", pageWidth / 2f, 48f, paint)
            paint.textSize = 15f
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText("Badvel", pageWidth / 2f, 76f, paint)
            canvas.drawText("Contact: 9999999999", pageWidth / 2f, 100f, paint)
            paint.textAlign = android.graphics.Paint.Align.LEFT

            paint.color = maroon
            paint.typeface = android.graphics.Typeface.DEFAULT
            paint.textSize = 12f
            if (firstPage) {
                canvas.drawText("Order ID: $id", left, 139f, paint)
                canvas.drawText("Date: ${java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}", left, 160f, paint)
                canvas.drawText("Customer: ${customerName.take(42)}", left, 184f, paint)
                canvas.drawText("Mobile: ${customerMobile.take(20)}", left, 205f, paint)
                canvas.drawText("Address: ${customerAddress.take(55)}", left, 226f, paint)
                canvas.drawText("Landmark: ${customerLandmark.take(45)}", left, 247f, paint)

                // Use only the original drawable-nodpi/durga.webp on page one.
                // Draw directly from the decoded source into a proportional destination
                // rectangle; avoid a lower-resolution intermediate bitmap.
                try {
                    val options = android.graphics.BitmapFactory.Options().apply { inScaled = false }
                    val logo = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.durga, options)
                    if (logo != null) {
                        val logoArea = android.graphics.RectF(390f, 125f, right, 260f)
                        val scale = minOf(logoArea.width() / logo.width, logoArea.height() / logo.height)
                        val width = logo.width * scale
                        val height = logo.height * scale
                        val leftEdge = logoArea.centerX() - width / 2f
                        val topEdge = logoArea.centerY() - height / 2f
                        val destination = android.graphics.RectF(leftEdge, topEdge, leftEdge + width, topEdge + height)
                        val logoPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
                        canvas.drawBitmap(logo, null, destination, logoPaint)
                        logo.recycle()
                    }
                } catch (_: Exception) { }
                drawColumnHeadings(278f)
            } else {
                paint.color = maroon
                paint.textSize = 12f
                paint.typeface = android.graphics.Typeface.DEFAULT
                canvas.drawText("Order ID: $id", left, 139f, paint)
                paint.textSize = 13f
                paint.typeface = bold
                paint.textAlign = android.graphics.Paint.Align.RIGHT
                canvas.drawText("(Continued)", right, 139f, paint)
                paint.textAlign = android.graphics.Paint.Align.LEFT
                drawColumnHeadings(190f)
            }
        }

        startNewPage(true)
        selectedProducts.forEach { product ->
            if (y > 770f) startNewPage(false)
            val qty = cart[product.id] ?: 0
            val rate = if (product.discount > 0) product.salePrice else product.price
            val amount = rate * qty
            val itemName = if (product.name.length > 35) product.name.take(32) + "..." else product.name
            paint.color = android.graphics.Color.DKGRAY
            paint.textSize = 12f
            paint.typeface = android.graphics.Typeface.DEFAULT
            canvas.drawText(itemName, 40f, y, paint)
            canvas.drawText(qty.toString(), 320f, y, paint)
            canvas.drawText("₹%.2f".format(java.util.Locale("en", "IN"), rate), 375f, y, paint)
            canvas.drawText("₹%.2f".format(java.util.Locale("en", "IN"), amount), 465f, y, paint)
            y += 25f
        }

        // Keep the complete bill summary together on the final page.
        if (y > 690f) startNewPage(false)
        paint.color = android.graphics.Color.DKGRAY
        paint.textSize = 12f
        paint.typeface = bold
        canvas.drawLine(left, y + 5f, right, y + 5f, paint)
        y += 34f
        canvas.drawText("Original total: ₹%.2f".format(java.util.Locale("en", "IN"), originalTotal), 350f, y, paint)
        y += 24f
        canvas.drawText("Discount: ₹%.2f".format(java.util.Locale("en", "IN"), discountTotal), 350f, y, paint)
        y += 30f
        paint.color = maroon
        paint.textSize = 17f
        canvas.drawText("Final total: ₹%.2f".format(java.util.Locale("en", "IN"), finalTotal), 350f, y, paint)
        drawFooter()
        document.finishPage(page)

        val output = java.io.ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackToShopping) { Icon(Icons.Default.ArrowBack, contentDescription = "Back to shopping", tint = DurgaMaroon) }
                Column { Text("Review Your Cart", color = DurgaMaroon, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold); Text("${cart.values.sum()} items selected", color = Muted, fontSize = 12.sp) }
            }
            Button(onClick = onBackToShopping, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Back to Shopping")
            }
        }
        items(selectedProducts, key = { it.id }) { product ->
            val qty = cart[product.id] ?: 0
            val unitPrice = if (product.discount > 0) product.salePrice else product.price
            val lineTotal = unitPrice * qty
            Card(colors = CardDefaults.cardColors(containerColor = CardWhite), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(product.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Original price: ₹%.2f".format(java.util.Locale("en", "IN"), product.price) + " each", color = Muted, fontSize = 12.sp)
                    if (product.discount > 0) Text("Discount: ${product.discount}%  •  You save ₹${"%.2f".format(java.util.Locale("en", "IN"), (product.price - product.salePrice) * qty)} total", color = Color(0xFF287A45), fontSize = 12.sp)
                    Text("Selling price: ₹%.2f".format(java.util.Locale("en", "IN"), unitPrice) + " each", color = DurgaMaroon, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Subtotal: ₹%.2f".format(java.util.Locale("en", "IN"), lineTotal), color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Quantity", color = Muted, modifier = Modifier.weight(1f))
                        IconButton(onClick = { val next = qty - 1; onCartChange(if (next <= 0) cart - product.id else cart + (product.id to next)) }) { Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", tint = DurgaMaroon) }
                        Text(qty.toString(), color = Ink, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onCartChange(cart + (product.id to (qty + 1))) }) { Icon(Icons.Default.Add, contentDescription = "Increase quantity", tint = DurgaMaroon) }
                        IconButton(onClick = { onCartChange(cart - product.id) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Remove product", tint = DurgaMaroon) }
                    }
                    Text("Remove product", color = DurgaMaroon, fontSize = 11.sp, modifier = Modifier.align(Alignment.End))
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardWhite), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Bill Summary", color = DurgaMaroon, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    SummaryRow("Total original value", originalTotal)
                    SummaryRow("Total discount", discountTotal, Color(0xFF287A45))
                    androidx.compose.material3.HorizontalDivider()
                    SummaryRow("Final total", finalTotal, DurgaMaroon, true)
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { showCustomerForm = true; customerError = null },
                enabled = selectedProducts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Submit Order", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCustomerForm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCustomerForm = false },
            title = { Text("Customer Details", color = DurgaMaroon, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    OutlinedTextField(value = customerName, onValueChange = { customerName = it; customerError = null }, label = { Text("Customer Name") }, singleLine = true)
                    OutlinedTextField(value = customerMobile, onValueChange = { customerMobile = it.filter { ch -> ch.isDigit() }.take(10); customerError = null }, label = { Text("Mobile Number") }, singleLine = true)
                    OutlinedTextField(value = customerAddress, onValueChange = { customerAddress = it; customerError = null }, label = { Text("Address") }, minLines = 2)
                    OutlinedTextField(value = customerLandmark, onValueChange = { customerLandmark = it; customerError = null }, label = { Text("Landmark") }, singleLine = true)
                    if (customerError != null) Text(customerError.orEmpty(), color = Color.Red, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        customerError = when {
                            customerName.isBlank() -> "Please enter customer name."
                            customerMobile.length != 10 -> "Enter a valid 10-digit mobile number."
                            customerAddress.isBlank() -> "Please enter address."
                            customerLandmark.isBlank() -> "Please enter landmark."
                            else -> null
                        }
                        if (customerError == null && !isSubmittingOrder) {
                            val newOrderId = "DUR${(100000..999999).random()}"
                            isSubmittingOrder = true
                            scope.launch {
                                try {
                                    val savedOrderId = submitDurgaOrderToSheet(
                                        orderId = newOrderId,
                                        customerName = customerName,
                                        customerMobile = customerMobile,
                                        customerAddress = customerAddress,
                                        customerLandmark = customerLandmark,
                                        selectedProducts = selectedProducts,
                                        cart = cart,
                                        originalTotal = originalTotal,
                                        discountTotal = discountTotal,
                                        finalTotal = finalTotal
                                    )
                                    orderId = savedOrderId
                                    pendingPdf = makeBillPdf(savedOrderId)
                                    showCustomerForm = false
                                } catch (error: Exception) {
                                    customerError = "Order could not be saved. Please check your internet and try again. Details: ${error.message ?: error.javaClass.simpleName}"
                                } finally {
                                    isSubmittingOrder = false
                                }
                            }
                        }
                    },
                    enabled = !isSubmittingOrder,
                    colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)
                ) {
                    if (isSubmittingOrder) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Saving Order...")
                    } else Text("Submit Details")
                }
            },
            dismissButton = { TextButton(onClick = { showCustomerForm = false }) { Text("Cancel") } }
        )
    }

    if (orderId.isNotBlank()) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { },
            title = { Text("Order submitted successfully!", color = DurgaMaroon, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Your order number is:")
                    Text(orderId, color = DurgaMaroon, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Your bill is ready to download as a PDF.")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        pendingPdf?.let { savePdfToDownloads(it, orderId) }
                    }) {
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Download PDF")
                    }
                    Button(onClick = {
                        orderId = ""
                        pendingPdf = null
                        onOrderComplete()
                    }, colors = ButtonDefaults.buttonColors(containerColor = DurgaMaroon)) {
                        Text("OK")
                    }
                }
            }
        )
    }
}
@Composable
private fun SummaryRow(label: String, amount: Double, color: Color = Ink, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Text("₹${"%.2f".format(java.util.Locale("en", "IN"), amount)}", color = color, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}

@Composable
private fun AdminLanding(refreshCompleted: Int, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val cache = remember { context.getSharedPreferences("durga_catalogue_cache", android.content.Context.MODE_PRIVATE) }
    val diagnostics = remember { context.getSharedPreferences("durga_diagnostics", android.content.Context.MODE_PRIVATE) }
    val hasCache = !cache.getString("catalogue_json", null).isNullOrBlank()
    val localVersion = cache.getLong("catalogue_version", 0L)
    val status = diagnostics.getString("last_download_status", "Not tested yet") ?: "Not tested yet"
    val error = diagnostics.getString("last_download_error", "").orEmpty()
    val remoteVersion = diagnostics.getLong("last_remote_version", 0L)
    val productCount = diagnostics.getInt("last_product_count", 0)
    val attemptedAt = diagnostics.getLong("last_attempt_at", 0L)
    val successfulAt = diagnostics.getLong("last_success_at", 0L)
    fun time(value: Long): String =
        if (value <= 0L) "Not recorded"
        else java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(value))

    // Rebuild the diagnostic screen when the catalogue refresh completes.
    androidx.compose.runtime.key(refreshCompleted) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DurgaMaroon) }
            Text("Catalogue Diagnostics", color = DurgaMaroon, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardWhite), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Local catalogue cache", color = DurgaMaroon, fontWeight = FontWeight.Bold)
                Text("Cache present: " + if (hasCache) "YES" else "NO", color = Ink)
                Text("Local version: " + localVersion, color = Ink)
                Text("Last recorded product count: " + productCount, color = Ink)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardWhite), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Download status", color = DurgaMaroon, fontWeight = FontWeight.Bold)
                Text(status, color = if (status.startsWith("FAILED")) Color(0xFFB3261E) else Ink)
                Text("Remote version last seen: " + remoteVersion, color = Ink)
                Text("Last attempt: " + time(attemptedAt), color = Ink)
                Text("Last successful download: " + time(successfulAt), color = Ink)
                if (error.isNotBlank()) Text("Last error: " + error, color = Color(0xFFB3261E), fontSize = 12.sp)
            }
        }
        Text("Open the Shop screen to run a catalogue check, then return here to view the result.", color = Muted, fontSize = 12.sp)
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("Back to welcome")
        }
    }
    }
}