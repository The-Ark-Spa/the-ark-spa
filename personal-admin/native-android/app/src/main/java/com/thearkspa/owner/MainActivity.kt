package com.thearkspa.owner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ArkDeep = Color(0xFF073F2D)
private val ArkGreen = Color(0xFF0D5A41)
private val ArkGold = Color(0xFFC99A3A)
private val ArkLightGold = Color(0xFFE7C66B)
private val ArkCream = Color(0xFFFBF6E9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArkOwnerApp() }
    }
}

private data class ModuleCard(val title: String, val subtitle: String, val icon: ImageVector)

@Composable
private fun ArkOwnerApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Home", "Manage", "Bookings", "Settings")
    val icons = listOf(Icons.Rounded.Dashboard, Icons.Rounded.Language, Icons.Rounded.CalendarMonth, Icons.Rounded.Settings)
    MaterialTheme {
        Scaffold(
            containerColor = ArkDeep,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF05291E), contentColor = ArkCream) {
                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { insets ->
            Surface(
                modifier = Modifier.fillMaxSize().padding(insets),
                color = ArkDeep
            ) {
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> PlaceholderScreen("Website Management", "Content, rates, offers, hero and gallery controls will be connected in the integration phase.")
                    2 -> PlaceholderScreen("Appointments", "The existing website appointment workflow will be represented here without changing its current OFF state.")
                    else -> PlaceholderScreen("Owner Settings", "Owner-only security, device authorization, backup and app preferences.")
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    val modules = listOf(
        ModuleCard("Website", "Content & appearance", Icons.Rounded.Language),
        ModuleCard("Appointments", "Booking control", Icons.Rounded.CalendarMonth),
        ModuleCard("Offers", "Promotions & discounts", Icons.Rounded.Campaign),
        ModuleCard("Dashboard", "System overview", Icons.Rounded.Dashboard)
    )
    Column(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0C563D), ArkDeep, Color(0xFF03170F)))
        ).padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("THE ARK SPA & SALON", color = ArkLightGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Owner Control Centre", color = ArkCream, fontSize = 22.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
                Text("Private personal app", color = Color(0xFFB8C9BE), fontSize = 11.sp)
            }
            Surface(shape = RoundedCornerShape(50), color = ArkGreen) {
                Text("OWNER", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = ArkLightGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        // The exact production Buddha hero artwork is intentionally reserved for Step 4 asset integration.
        Card(
            modifier = Modifier.fillMaxWidth().height(178.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF104B36))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(Color(0xFF1A684A), Color(0xFF092D20), Color(0xFFB18A3B).copy(alpha = .28f)))
                ).padding(18.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text("THE ARK SPA", color = ArkLightGold, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("A space to relax. A system in your control.", color = ArkCream, fontSize = 17.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium)
                Text("Buddha hero artwork will be matched to the live website in the design phase.", color = Color(0xFFD7E2D9), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("QUICK ACCESS", color = ArkLightGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(modules) { module ->
                Card(
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A3023)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Icon(module.icon, contentDescription = null, tint = ArkLightGold, modifier = Modifier.size(23.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(module.title, color = ArkCream, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(module.subtitle, color = Color(0xFFB8C9BE), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize().background(ArkDeep).padding(22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = ArkLightGold, fontSize = 23.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text(description, color = ArkCream, fontSize = 13.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(16.dp))
        Text("FOUNDATION BUILD · FEATURE INTEGRATION PENDING", color = ArkGold, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
