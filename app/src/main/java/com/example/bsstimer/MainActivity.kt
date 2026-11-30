package com.example.bsstimer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.bsstimer.data.BeequipRepository
import com.example.bsstimer.ui.*
import com.example.bsstimer.ui.theme.BssTimerTheme
import com.example.bsstimer.util.TelemetryHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Pre-warm Beequip repository in background thread on app start for instant 0.0s opening
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BeequipRepository.getBeequips(applicationContext)
            } catch (e: Exception) {
                // Ignore
            }
        }

        setContent {
            BssTimerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainApp()
                }
            }
        }
    }
}

@Composable
fun MainApp() {
    var menu by remember { mutableStateOf("menu") }
    var reductionRespawn by remember { mutableStateOf("0") }
    val context = LocalContext.current

    LaunchedEffect(menu) {
        TelemetryHelper.sendEvent(context, "App Navigation", "Navigated to $menu")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Macro Header Bar
        MacroHeader(currentMenu = menu, onNavigate = { menu = it })
        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (menu) {
                "menu" -> MainMenuScreen(
                    reductionRespawn = reductionRespawn,
                    onRespawnChange = { reductionRespawn = it },
                    onNavigate = { menu = it }
                )
                "planter" -> PlanterMenuScreen(onNavigate = { menu = it })
                "swirled" -> SwirledMenuScreen(onNavigate = { menu = it })
                "caustic" -> CausticMenuScreen(onNavigate = { menu = it })
                "dispenser" -> DispenserMenuScreen(onNavigate = { menu = it })
                "beesmas" -> BeesmasMenuScreen(onNavigate = { menu = it })
                "boss" -> BossMenuScreen(onNavigate = { menu = it })
                "Puff/Mondo" -> PuffMondoScreen(onNavigate = { menu = it })
                "gear_goals" -> GearGoalsScreen(onNavigate = { menu = it })
                "bond_calculator" -> BondCalculatorScreen(onNavigate = { menu = it })
                "beequip_optimizer" -> BeequipOptimizerScreen(onNavigate = { menu = it })
                else -> TimerOrFallbackScreen(menu, onNavigate = { menu = it })
            }
        }
    }
}

@Composable
fun MacroHeader(currentMenu: String, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚡ BSS Assistant",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://discord.gg/ghnAqsp4hj".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            println("Erreur ouverture Discord : ${e.message}")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF5865F2)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Discord", color = androidx.compose.ui.graphics.Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (currentMenu != "menu") {
                    Button(
                        onClick = { onNavigate("menu") },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Home", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
