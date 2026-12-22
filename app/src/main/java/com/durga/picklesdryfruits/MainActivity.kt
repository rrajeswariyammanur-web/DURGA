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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

private enum class HomeMode { CUSTOMER, ADMIN }

@Composable
private fun DurgaApp() {
    var mode by rememberSaveable { mutableStateOf(HomeMode.CUSTOMER) }
    Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
        // Shared root background: the supplied brand logo watermark stays behind every screen.
        Box(modifier = Modifier.fillMaxSize()) {
            WatermarkBackground()
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 26.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(54.dp).background(DurgaMaroon, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text("D", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text("DURGA", color = DurgaMaroon, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                        Text("PICKLES & DRY FRUITS", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                    }
                }
                Text("A little goodness in every bite.", color = Ink.copy(alpha = 0.72f), fontSize = 15.sp)
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "home-mode"
                ) { selected ->
                    if (selected == HomeMode.CUSTOMER) CustomerLanding(onAdmin = { mode = HomeMode.ADMIN })
                    else AdminLanding(onCustomer = { mode = HomeMode.CUSTOMER })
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
            modifier = Modifier.fillMaxWidth().alpha(0.34f),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun CustomerLanding(onAdmin: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                Text("Welcome!", color = DurgaMaroon, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("Discover traditional pickles and carefully selected dry fruits.", color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(18.dp))
                Button(onClick = { /* Catalogue is the next milestone. */ }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null)
                    Text("  Explore Products")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryTile("Pickles", "Homestyle favourites", Modifier.weight(1f))
            CategoryTile("Dry Fruits", "Everyday goodness", Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
            Text("  Admin")
        }
    }
}

@Composable
private fun CategoryTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Default.LocalGroceryStore, contentDescription = null, tint = DurgaMaroon)
            Spacer(Modifier.height(10.dp))
            Text(title, color = DurgaMaroon, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(subtitle, color = Ink.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun AdminLanding(onCustomer: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Admin workspace", color = DurgaMaroon, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Order review and product management will be connected in the next milestone.", color = Ink)
            Button(onClick = onCustomer, modifier = Modifier.fillMaxWidth()) {
                Text("Back to customer home")
            }
        }
    }
}
