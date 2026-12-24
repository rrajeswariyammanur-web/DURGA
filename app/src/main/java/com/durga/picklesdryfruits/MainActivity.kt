package com.durga.picklesdryfruits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DurgaMaroon = Color(0xFF7B263A)
private val DurgaGold = Color(0xFFD7A84B)
private val Cream = Color(0xFFFFF9F0)
private val Ink = Color(0xFF342A27)
private val SoftCard = Color(0xFFFFFEFC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = DurgaMaroon,
                    secondary = DurgaGold,
                    background = Cream,
                    surface = Color.White,
                    onPrimary = Color.White,
                    onBackground = Ink
                )
            ) { DurgaApp() }
        }
    }
}

private enum class AppScreen { WELCOME, CATALOG, ADMIN }

private data class CatalogueItem(
    val name: String,
    val category: String,
    val note: String
)

private val previewItems = listOf(
    CatalogueItem("Mango Pickle", "Pickles", "Traditional favourite"),
    CatalogueItem("Lemon Pickle", "Pickles", "A tangy classic"),
    CatalogueItem("Mixed Pickle", "Pickles", "A colourful blend"),
    CatalogueItem("Cashews", "Dry Fruits", "Premium dry fruit"),
    CatalogueItem("Almonds", "Dry Fruits", "Everyday goodness"),
    CatalogueItem("Pistachios", "Dry Fruits", "A delicious snack"),
    CatalogueItem("Raisins", "Dry Fruits", "Naturally sweet")
)

@Composable
private fun DurgaApp() {
    var screen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }

    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        // Shared root layer keeps the client's original logo watermark behind every screen.
        Box(modifier = Modifier.fillMaxSize()) {
            WatermarkBackground()
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "durga-screen-transition"
            ) { current ->
                when (current) {
                    AppScreen.WELCOME -> WelcomeScreen(
                        onShop = { screen = AppScreen.CATALOG },
                        onAdmin = { screen = AppScreen.ADMIN }
                    )
                    AppScreen.CATALOG -> CatalogueScreen(onBack = { screen = AppScreen.WELCOME })
                    AppScreen.ADMIN -> AdminLanding(onBack = { screen = AppScreen.WELCOME })
                }
            }
        }
    }
}

@Composable
private fun WatermarkBackground() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.durga_watermark),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().alpha(0.12f),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun WelcomeScreen(onShop: () -> Unit, onAdmin: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(12.dp))
        Image(
            painter = painterResource(id = R.drawable.durga_watermark),
            contentDescription = "DURGA Pickles and Dry Fruit House logo",
            modifier = Modifier.fillMaxWidth(0.88f).height(270.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Welcome!",
            color = DurgaMaroon,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Tradition in every taste.\nGoodness in every bite.",
            color = Ink,
            fontSize = 19.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(30.dp))
        Button(
            onClick = onShop,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Default.ShoppingBag, contentDescription = null)
            Text("  Let's Shop", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onAdmin) {
            Text("Admin", color = DurgaMaroon)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CatalogueScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                Text("  Back")
            }
            Spacer(Modifier.weight(1f))
            Text("DURGA", color = DurgaMaroon, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "Explore our products",
                color = DurgaMaroon,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Fresh favourites, selected with care.",
                color = Ink.copy(alpha = 0.75f),
                fontSize = 14.sp
            )
        }
        CatalogueSectionTitle("Pickles")
        previewItems.filter { it.category == "Pickles" }.forEach { item ->
            CatalogueItemCard(item)
        }
        CatalogueSectionTitle("Dry Fruits")
        previewItems.filter { it.category == "Dry Fruits" }.forEach { item ->
            CatalogueItemCard(item)
        }
        Text(
            "Product names shown are an initial catalogue preview. Final items, pack sizes and prices will be loaded from the DURGA shop catalogue.",
            color = Ink.copy(alpha = 0.65f),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun CatalogueSectionTitle(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = DurgaMaroon, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier.size(34.dp).background(DurgaGold.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = DurgaMaroon)
        }
    }
}

@Composable
private fun CatalogueItemCard(item: CatalogueItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = SoftCard.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(DurgaGold.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.LocalFlorist, contentDescription = null, tint = DurgaMaroon)
            }
            Column(modifier = Modifier.padding(start = 13.dp)) {
                Text(item.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(item.note, color = Ink.copy(alpha = 0.65f), fontSize = 12.sp)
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
        Text("Admin workspace", color = DurgaMaroon, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Admin login and order management will be added in a later milestone.", color = Ink)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text("Back to welcome") }
    }
}
