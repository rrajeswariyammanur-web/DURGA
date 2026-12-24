package com.durga.picklesdryfruits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
            ) { DurgaApp() }
        }
    }
}

private enum class AppScreen { WELCOME, SHOP, ADMIN }
private enum class ProductCategory { ALL, PICKLES, DRY_FRUITS }

private data class CatalogueItem(
    val name: String,
    val category: ProductCategory,
    val description: String,
    val symbol: String
)

private const val DURGA_PRODUCTS_API =
    "https://script.google.com/macros/s/AKfycbyBlCJtxM1Mnw1Fsm2G7bR547yAU-FLC7OUOMNzO-qDj8Y7TCr0c1I7dico8VURW2Q8zA/exec?action=products"

private suspend fun fetchDurgaProductsJson(): String = withContext(Dispatchers.IO) {
    val connection = (URL(DURGA_PRODUCTS_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 30000
        instanceFollowRedirects = true
        setRequestProperty("Accept", "application/json")
    }

    try {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            throw IllegalStateException("Apps Script returned HTTP $status: $response")
        }
        response
    } finally {
        connection.disconnect()
    }
}

private val catalogueItems = listOf(
    CatalogueItem("Mango Pickle", ProductCategory.PICKLES, "A traditional favourite", "🥭"),
    CatalogueItem("Lemon Pickle", ProductCategory.PICKLES, "A tangy everyday classic", "🍋"),
    CatalogueItem("Mixed Pickle", ProductCategory.PICKLES, "A colourful flavourful blend", "🌶️"),
    CatalogueItem("Gongura Pickle", ProductCategory.PICKLES, "A regional special", "🌿"),
    CatalogueItem("Premium Cashews", ProductCategory.DRY_FRUITS, "A rich, crunchy snack", "🥜"),
    CatalogueItem("Almonds", ProductCategory.DRY_FRUITS, "A wholesome favourite", "🌰"),
    CatalogueItem("Pistachios", ProductCategory.DRY_FRUITS, "A delicious green bite", "💚"),
    CatalogueItem("Raisins", ProductCategory.DRY_FRUITS, "Naturally sweet", "🍇")
)

@Composable
private fun DurgaApp() {
    var screen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }
    BackHandler(enabled = screen != AppScreen.WELCOME) {
        screen = AppScreen.WELCOME
    }
    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "durga-screen-transition"
        ) { current ->
            when (current) {
                AppScreen.WELCOME -> WelcomeScreen(
                    onShop = { screen = AppScreen.SHOP },
                    onAdmin = { screen = AppScreen.ADMIN }
                )
                AppScreen.SHOP -> ShopScreen(onBack = { screen = AppScreen.WELCOME }, onAdmin = { screen = AppScreen.ADMIN })
                AppScreen.ADMIN -> AdminLanding(onBack = { screen = AppScreen.WELCOME })
            }
        }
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
private fun ShopScreen(onBack: () -> Unit, onAdmin: () -> Unit) {
    var selectedCategory by rememberSaveable { mutableStateOf(ProductCategory.ALL) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var apiJson by remember { mutableStateOf<String?>(null) }
    var apiError by remember { mutableStateOf<String?>(null) }
    var isApiLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isApiLoading = true
        apiError = null
        try {
            apiJson = fetchDurgaProductsJson()
        } catch (error: Exception) {
            apiError = error.message ?: "Unable to connect to the product API."
        } finally {
            isApiLoading = false
        }
    }
    val visibleItems = catalogueItems.filter { item ->
        (selectedCategory == ProductCategory.ALL || item.category == selectedCategory) &&
            (searchText.isBlank() || item.name.contains(searchText, ignoreCase = true))
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back to welcome", tint = DurgaMaroon)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("DURGA", color = DurgaMaroon, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("Pickles & Dry Fruits", color = Muted, fontSize = 12.sp)
            }
            Surface(shape = CircleShape, color = PaleGold, modifier = Modifier.size(46.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Storefront, contentDescription = "DURGA store", tint = DurgaMaroon)
                }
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = CardWhite,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Apps Script connection test",
                    color = DurgaDeep,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                when {
                    isApiLoading -> Text("Loading live product data...", color = Muted, fontSize = 13.sp)
                    apiError != null -> Text("API error: $apiError", color = DurgaMaroon, fontSize = 12.sp)
                    apiJson != null -> {
                        Text("Live JSON response received", color = DurgaMaroon, fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(apiJson.orEmpty(), color = Ink, fontSize = 10.sp, lineHeight = 14.sp)
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Search pickles, dry fruits...", color = Muted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DurgaMaroon) }
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Shop by category", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCategory == ProductCategory.ALL,
                    onClick = { selectedCategory = ProductCategory.ALL }, label = { Text("All products") })
                FilterChip(selected = selectedCategory == ProductCategory.PICKLES,
                    onClick = { selectedCategory = ProductCategory.PICKLES }, label = { Text("Pickles") })
                FilterChip(selected = selectedCategory == ProductCategory.DRY_FRUITS,
                    onClick = { selectedCategory = ProductCategory.DRY_FRUITS }, label = { Text("Dry fruits") })
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (selectedCategory == ProductCategory.PICKLES) "Our pickles"
                else if (selectedCategory == ProductCategory.DRY_FRUITS) "Dry fruit favourites"
                else "Popular favourites",
                color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            Text("${visibleItems.size} items", color = Muted, fontSize = 12.sp)
        }

        if (visibleItems.isEmpty()) {
            Surface(color = CardWhite, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No products found", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("Try another search term.", color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            visibleItems.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { item -> ProductCard(item = item, modifier = Modifier.weight(1f)) }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = PaleGold) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Inventory2, contentDescription = null, tint = DurgaMaroon, modifier = Modifier.size(25.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Our collection is growing", color = DurgaDeep, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Product details and prices will appear here as the shop catalogue is connected.",
                        color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        TextButton(onClick = onAdmin, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Admin", color = DurgaMaroon, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ProductCard(item: CatalogueItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (item.category == ProductCategory.PICKLES) PaleRose else PaleGold),
                contentAlignment = Alignment.Center
            ) { Text(item.symbol, fontSize = 42.sp) }
            Spacer(Modifier.height(11.dp))
            Text(item.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2)
            Spacer(Modifier.height(3.dp))
            Text(item.description, color = Muted, fontSize = 11.sp, minLines = 2, lineHeight = 15.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Explore", color = DurgaMaroon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = DurgaMaroon, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun AdminLanding(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(22.dp), color = PaleGold, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = DurgaMaroon, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Admin workspace", color = DurgaMaroon, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Admin login and order management will be added in a later milestone.",
            color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Back to welcome")
        }
    }
}
