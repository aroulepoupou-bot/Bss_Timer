package com.example.bsstimer

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import com.example.bsstimer.ui.ThemeOptionTile
import com.example.bsstimer.ui.components.AppTextField
import com.example.bsstimer.ui.components.PrimaryActionButton
import com.example.bsstimer.ui.components.SecondaryActionButton
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.bsstimer.data.BeequipRepository
import com.example.bsstimer.data.AppUpdateInfo
import com.example.bsstimer.data.AppUpdateRepository
import com.example.bsstimer.ui.*
import com.example.bsstimer.ui.components.BackArrowIcon
import com.example.bsstimer.ui.components.HexagonBrandIcon
import com.example.bsstimer.ui.components.cleanTimerLabel
import com.example.bsstimer.ui.components.TutorialSpotlightOverlay
import com.example.bsstimer.ui.theme.*
import com.example.bsstimer.util.LocalAppLanguage
import com.example.bsstimer.util.TelemetryHelper
import com.example.bsstimer.util.t
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        // Pre-warm Beequip repository in background thread on app start for instant opening
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BeequipRepository.getBeequips(applicationContext)
            } catch (e: Exception) {
                // Ignore
            }
        }

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
            var themeChoice by remember {
                mutableStateOf(prefs.getString("app_theme", "macro_dark") ?: "macro_dark")
            }
            var appLanguage by remember {
                mutableStateOf(prefs.getString("app_language", "en") ?: "en")
            }

            BssTimerTheme(themeChoiceOverride = themeChoice) {
                CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
                    MainApp(
                        themeChoice = themeChoice,
                        onThemeChange = { newTheme ->
                            themeChoice = newTheme
                            prefs.edit { putString("app_theme", newTheme) }
                        },
                        appLanguage = appLanguage,
                        onLanguageChange = { newLang ->
                            appLanguage = newLang
                            prefs.edit { putString("app_language", newLang) }
                        }
                    )
                }
            }
        }
    }
}

private fun resolveScreenTitle(menu: String, selectedGearItem: String?): String {
    return when (menu) {
        "menu" -> "BSS Assistant"
        "planter" -> "Planters"
        "swirled" -> "Swirled Planters"
        "caustic" -> "Caustic Planters"
        "planter_misc" -> "Planters Misc"
        "dispenser" -> "Dispensers"
        "beesmas" -> "Beesmas"
        "boss" -> "Bosses & Monsters"
        "Puff/Mondo" -> "Puff & Mondo Alerts"
        "gear_goals" -> selectedGearItem ?: "Gear Goals"
        "bond_calculator" -> "Bond Calculator"
        "beequip_optimizer" -> "Beequip Optimizer"
        "bss_ai_assistant" -> "BSS AI Assistant"
        else -> cleanTimerLabel(menu)
    }
}

private fun resolveBackTarget(menu: String): String {
    return when (menu) {
        "swirled", "caustic", "planter_misc" -> "planter"
        "planter", "dispenser", "beesmas", "boss",
        "Puff/Mondo", "gear_goals", "bond_calculator", "beequip_optimizer", "bss_ai_assistant" -> "menu"
        else -> getTimerDetails(menu).second
    }
}

@Composable
fun MainApp(
    themeChoice: String,
    onThemeChange: (String) -> Unit,
    appLanguage: String,
    onLanguageChange: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val accountSyncScope = rememberCoroutineScope()
    val accountSyncJob = remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        AccountClient.syncIfSignedIn(context)
    }

    DisposableEffect(prefs, accountSyncScope) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null && !key.startsWith("account_")) {
                accountSyncJob.value?.cancel()
                accountSyncJob.value = accountSyncScope.launch {
                    delay(700)
                    try {
                        AccountClient.pushLocalState(context, key)
                    } catch (_: Exception) {
                        // Account sync is optional; local timers must keep working offline.
                    }
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var menu by remember { mutableStateOf("menu") }
    var selectedGearItem by remember { mutableStateOf<String?>(null) }
    var reductionRespawn by remember {
        mutableStateOf(prefs.getString("reduction_respawn", "0") ?: "0")
    }

    var showTutorial by remember {
        mutableStateOf(!prefs.getBoolean("tutorial_completed_v1", false))
    }
    var tutorialStep by remember { mutableIntStateOf(1) }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var accountSelectionRevision by remember { mutableIntStateOf(0) }
    var activeProfile by remember { mutableStateOf(AccountProfiles.active(context)) }
    var profileNames by remember { mutableStateOf(AccountProfiles.names(context)) }
    var pendingAppUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var checkingForUpdate by remember { mutableStateOf(false) }
    var updateCheckMessage by remember { mutableStateOf("") }

    LaunchedEffect(showTutorial) {
        try {
            val update = AppUpdateRepository.findUpdate(context)
            pendingAppUpdate = update
            if (update != null && !showTutorial) showUpdateDialog = true
        } catch (_: Exception) {
            // Version checks are optional and should never block offline app use.
        }
    }

    LaunchedEffect(menu) {
        TelemetryHelper.sendEvent(context, "App Navigation", "Navigated to $menu")
    }

    val handleBack: () -> Unit = {
        if (menu == "gear_goals" && selectedGearItem != null) {
            selectedGearItem = null
        } else {
            menu = resolveBackTarget(menu)
        }
    }

    BackHandler(enabled = menu != "menu") {
        handleBack()
    }

    val getMenuForStep: (Int) -> String = { step ->
        when (step) {
            in 1..9 -> "menu"
            in 10..13 -> "beequip_optimizer"
            else -> "menu"
        }
    }

    LaunchedEffect(tutorialStep, showTutorial) {
        if (showTutorial) {
            if (tutorialStep != 2) {
                showSettingsDialog = false
            }
            val targetMenu = getMenuForStep(tutorialStep)
            if (menu != targetMenu) {
                menu = targetMenu
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            reductionRespawn = reductionRespawn,
            onRespawnChange = { reductionRespawn = it },
            themeChoice = themeChoice,
            onThemeChange = onThemeChange,
            appLanguage = appLanguage,
            onLanguageChange = onLanguageChange,
            profileNames = profileNames,
            activeProfile = activeProfile,
            onAddProfile = { name ->
                val added = AccountProfiles.add(context, name)
                if (added != null) {
                    profileNames = AccountProfiles.names(context)
                    activeProfile = added
                }
                added
            },
            onProfileSelected = { name ->
                AccountProfiles.switchTo(context, name)
                activeProfile = name
            },
            onReplayTutorial = {
                tutorialStep = 1
                menu = "menu"
                showSettingsDialog = false
                showTutorial = true
            },
            checkingForUpdate = checkingForUpdate,
            updateCheckMessage = updateCheckMessage,
            onAccountSwitch = { accountSelectionRevision++ },
            onCheckForUpdates = {
                if (!checkingForUpdate) accountSyncScope.launch {
                    checkingForUpdate = true
                    updateCheckMessage = "Checking GitHub Releases…"
                    try {
                        val update = AppUpdateRepository.findUpdate(context, forceRefresh = true)
                        pendingAppUpdate = update
                        if (update == null) {
                            updateCheckMessage = "You’re up to date (${AppUpdateRepository.getInstalledVersionLabel(context)})."
                        } else {
                            updateCheckMessage = "${update.tag} is available."
                            showSettingsDialog = false
                            showUpdateDialog = true
                        }
                    } catch (error: Exception) {
                        updateCheckMessage = error.message ?: "Could not check GitHub Releases."
                    } finally {
                        checkingForUpdate = false
                    }
                }
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showUpdateDialog && pendingAppUpdate != null) {
        AppUpdateDialog(update = pendingAppUpdate!!, onDismiss = { showUpdateDialog = false })
    }

    Scaffold(
        containerColor = BgCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BssTopBar(
                title = resolveScreenTitle(menu, selectedGearItem),
                isRoot = menu == "menu",
                highlightedTutorialStep = if (showTutorial) tutorialStep else null,
                onBack = handleBack,
                onOpenSettings = {
                    showSettingsDialog = true
                    if (showTutorial && tutorialStep == 2) {
                        if (tutorialStep < 13) tutorialStep++
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            key(accountSelectionRevision) {
                AnimatedContent(
                    targetState = menu,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "screen_transition"
                ) { currentMenu ->
                    when (currentMenu) {
                    "menu" -> MainMenuScreen(
                        reductionRespawn = reductionRespawn,
                        onRespawnChange = { reductionRespawn = it },
                        themeChoice = themeChoice,
                        onThemeChange = onThemeChange,
                        highlightedTutorialStep = if (showTutorial) tutorialStep else null,
                        profileNames = profileNames,
                        activeProfile = activeProfile,
                        onProfileSelected = { name ->
                            AccountProfiles.switchTo(context, name)
                            activeProfile = name
                        },
                        onNavigate = { target ->
                            selectedGearItem = null
                            menu = target
                        }
                    )
                    "planter" -> PlanterMenuScreen(onNavigate = { menu = it })
                    "swirled" -> SwirledMenuScreen(onNavigate = { menu = it })
                    "caustic" -> CausticMenuScreen(onNavigate = { menu = it })
                    "planter_misc" -> PlanterMiscMenuScreen(onNavigate = { menu = it })
                    "dispenser" -> DispenserMenuScreen(onNavigate = { menu = it })
                    "beesmas" -> BeesmasMenuScreen(onNavigate = { menu = it })
                    "boss" -> BossMenuScreen(onNavigate = { menu = it })
                    "Puff/Mondo" -> PuffMondoScreen(onNavigate = { menu = it })
                    "gear_goals" -> GearGoalsScreen(
                        selectedItemName = selectedGearItem,
                        onSelectItem = { selectedGearItem = it },
                        onNavigate = { menu = it }
                    )
                    "bond_calculator" -> BondCalculatorScreen(onNavigate = { menu = it })
                    "beequip_optimizer" -> BeequipOptimizerScreen(
                        onNavigate = { menu = it },
                        highlightedTutorialStep = if (showTutorial) tutorialStep else null
                    )
                    "bss_ai_assistant" -> AiAssistantScreen(onNavigate = { menu = it })
                    else -> TimerOrFallbackScreen(currentMenu, onNavigate = { menu = it })
                    }
                }
            }

            if (showTutorial) {
                TutorialSpotlightOverlay(
                    step = tutorialStep,
                    totalSteps = 13,
                    appLanguage = appLanguage,
                    onLanguageChange = onLanguageChange,
                    onNext = {
                        if (tutorialStep < 13) {
                            tutorialStep++
                            menu = getMenuForStep(tutorialStep)
                        } else {
                            showTutorial = false
                            menu = "menu"
                            prefs.edit { putBoolean("tutorial_completed_v1", true) }
                        }
                    },
                    onPrev = {
                        if (tutorialStep > 1) {
                            tutorialStep--
                            menu = getMenuForStep(tutorialStep)
                        }
                    },
                    onSkip = {
                        showTutorial = false
                        menu = "menu"
                        prefs.edit { putBoolean("tutorial_completed_v1", true) }
                    }
                )
            }
        }
    }
}

@Composable
fun BssTopBar(
    title: String,
    isRoot: Boolean,
    highlightedTutorialStep: Int? = null,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val isSettingsHighlighted = highlightedTutorialStep == 2
    val pulseAlpha: Float
    val scaleAnim: Float

    if (isSettingsHighlighted) {
        val infiniteTransition = rememberInfiniteTransition(label = "settings_glow")
        pulseAlpha = infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "settings_pulse"
        ).value
        scaleAnim = infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "settings_scale"
        ).value
    } else {
        pulseAlpha = 1f
        scaleAnim = 1f
    }

    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceBase)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isRoot) {
                    HexagonBrandIcon(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BackArrowIcon(tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(
                    text = title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (isRoot) 16.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isRoot) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSettingsHighlighted) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
                            border = BorderStroke(
                                width = if (isSettingsHighlighted) 3.dp else 1.dp,
                                color = if (isSettingsHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else BorderSubtle
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .scale(if (isSettingsHighlighted) scaleAnim else 1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⚙️ Settings",
                                    color = if (isSettingsHighlighted) MaterialTheme.colorScheme.primary else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (isSettingsHighlighted) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-10).dp)
                            ) {
                                Text(
                                    text = "🎯 CLICK HERE",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, "https://discord.gg/ghnAqsp4hj".toUri())
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                println("Erreur ouverture Discord : ${e.message}")
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = DiscordBlurple.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DiscordBlurple.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Discord",
                            color = Color(0xFF9AA4FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
    }
}

@Composable
fun SettingsDialog(
    reductionRespawn: String,
    onRespawnChange: (String) -> Unit,
    themeChoice: String,
    onThemeChange: (String) -> Unit,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    profileNames: List<String>,
    activeProfile: String,
    onAddProfile: (String) -> String?,
    onProfileSelected: (String) -> Unit,
    onReplayTutorial: () -> Unit = {},
    checkingForUpdate: Boolean,
    updateCheckMessage: String,
    onAccountSwitch: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    var savedFeedback by remember { mutableStateOf(false) }
    val accountScope = rememberCoroutineScope()
    var accountUsername by remember { mutableStateOf(AccountClient.signedInUsername(context).orEmpty()) }
    var accountPassword by remember { mutableStateOf("") }
    var accountMessage by remember { mutableStateOf("") }
    var accountBusy by remember { mutableStateOf(false) }
    var linkedAccounts by remember { mutableStateOf(AccountClient.cachedAccounts(context)) }
    var selectedAccountId by remember { mutableStateOf(AccountClient.activeAccountId(context).orEmpty()) }
    var linkUsername by remember { mutableStateOf("") }
    var linkPassword by remember { mutableStateOf("") }
    var manageCurrentPassword by remember { mutableStateOf("") }
    var manageNewUsername by remember { mutableStateOf("") }
    var manageNewPassword by remember { mutableStateOf("") }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var profileMessage by remember { mutableStateOf("") }

    LaunchedEffect(accountUsername) {
        if (accountUsername.isNotBlank()) {
            runCatching { AccountClient.linkedAccounts(context) }
                .onSuccess {
                    linkedAccounts = it
                    selectedAccountId = AccountClient.activeAccountId(context).orEmpty()
                }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚙️ App Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    SecondaryActionButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.height(32.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("App updates", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    SecondaryActionButton(
                        text = if (checkingForUpdate) "Checking…" else "Check for updates",
                        onClick = onCheckForUpdates,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (updateCheckMessage.isNotBlank()) {
                        Text(updateCheckMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                // App & AI Language Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = t("language_title"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = t("language_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("en" to "EN 🇬🇧", "fr" to "FR 🇫🇷", "es" to "ES 🇪🇸").forEach { (code, label) ->
                            FilterChip(
                                selected = appLanguage == code,
                                onClick = { onLanguageChange(code) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("de" to "DE 🇩🇪", "zh" to "ZH 🇨🇳", "pt" to "PT 🇵🇹").forEach { (code, label) ->
                            FilterChip(
                                selected = appLanguage == code,
                                onClick = { onLanguageChange(code) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                // Boss Respawn Reduction
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Boss Respawn Reduction",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Applied automatically to Coconut Crab, Tunnel Bear, King Beetle, Commando Chick, and Snail.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppTextField(
                            value = reductionRespawn,
                            onValueChange = onRespawnChange,
                            label = "Reduction (%)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = if (savedFeedback) "Saved" else "Save",
                            containerColor = if (savedFeedback) StatusReady else MaterialTheme.colorScheme.primary,
                            contentColor = if (savedFeedback) Color(0xFF041C0F) else MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                prefs.edit { putString("reduction_respawn", reductionRespawn) }
                                savedFeedback = true
                            },
                            modifier = Modifier.width(88.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                // Hive Accent Theme Choice
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Hive Accent Color",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionTile(
                            label = "Balloon",
                            swatch = BalloonPrimary,
                            selected = themeChoice == "macro_dark",
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange("macro_dark") }
                        )
                        ThemeOptionTile(
                            label = "Bubble",
                            swatch = BubblePrimary,
                            selected = themeChoice == "blue_hive",
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange("blue_hive") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionTile(
                            label = "Flame",
                            swatch = FlamePrimary,
                            selected = themeChoice == "red_hive",
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange("red_hive") }
                        )
                        ThemeOptionTile(
                            label = "Honey",
                            swatch = HoneyPrimary,
                            selected = themeChoice == "white_hive",
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange("white_hive") }
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                PrimaryActionButton(
                    text = t("tutorial_replay"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        onReplayTutorial()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Game profiles", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Keep timers and alert settings separate for your main and alt accounts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        profileNames.forEach { profile ->
                            FilterChip(selected = profile == activeProfile, onClick = { onProfileSelected(profile) }, label = { Text(profile) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newProfileName, onValueChange = { newProfileName = it }, label = { Text("New profile") }, singleLine = true, modifier = Modifier.weight(1f))
                        SecondaryActionButton(text = "Add", onClick = {
                            val added = onAddProfile(newProfileName)
                            profileMessage = if (added == null) "Enter a unique profile name." else "Switched to $added."
                            if (added != null) newProfileName = ""
                        })
                    }
                    if (profileMessage.isNotBlank()) Text(profileMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BSS Account Sync", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Sign in once, link your alt accounts, and switch between them on the site or app.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedTextField(
                        value = accountUsername,
                        onValueChange = { accountUsername = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accountPassword,
                        onValueChange = { accountPassword = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryActionButton(
                            text = if (accountBusy) "Connecting…" else "Sign in",
                            onClick = {
                                if (!accountBusy) accountScope.launch {
                                    accountBusy = true
                                    accountMessage = "Connecting and syncing…"
                                    try {
                                        val account = AccountClient.signIn(context, accountUsername, accountPassword, create = false)
                                        accountUsername = account.username
                                        accountPassword = ""
                                        linkedAccounts = AccountClient.linkedAccounts(context)
                                        selectedAccountId = AccountClient.activeAccountId(context).orEmpty()
                                        accountMessage = "Signed in as ${account.username}. Timer settings synced."
                                    } catch (error: Exception) {
                                        accountMessage = error.message ?: "Could not connect to the account server."
                                    } finally { accountBusy = false }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = if (accountBusy) "Please wait" else "Create account",
                            onClick = {
                                if (!accountBusy) accountScope.launch {
                                    accountBusy = true
                                    accountMessage = "Creating account and syncing…"
                                    try {
                                        val account = AccountClient.signIn(context, accountUsername, accountPassword, create = true)
                                        accountUsername = account.username
                                        accountPassword = ""
                                        linkedAccounts = AccountClient.linkedAccounts(context)
                                        selectedAccountId = AccountClient.activeAccountId(context).orEmpty()
                                        accountMessage = "Account created. Timer settings synced."
                                    } catch (error: Exception) {
                                        accountMessage = error.message ?: "Could not create the account."
                                    } finally { accountBusy = false }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (AccountClient.signedInUsername(context) != null) {
                        Text("Linked BSS accounts", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            linkedAccounts.forEach { account ->
                                FilterChip(
                                    selected = account.id == selectedAccountId,
                                    onClick = {
                                        if (!accountBusy && account.id != selectedAccountId) accountScope.launch {
                                            accountBusy = true
                                            accountMessage = "Switching to ${account.username}…"
                                            try {
                                                AccountClient.switchAccount(context, account.id)
                                                selectedAccountId = account.id
                                                onAccountSwitch()
                                                accountMessage = "Now using ${account.username}. Its timers are synced."
                                            } catch (error: Exception) {
                                                accountMessage = error.message ?: "Could not switch accounts."
                                            } finally { accountBusy = false }
                                        }
                                    },
                                    label = { Text(account.username) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = linkUsername,
                            onValueChange = { linkUsername = it },
                            label = { Text("Alt username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = linkPassword,
                            onValueChange = { linkPassword = it },
                            label = { Text("Alt password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(
                                text = if (accountBusy) "Please wait" else "Link existing alt",
                                onClick = {
                                    if (!accountBusy) accountScope.launch {
                                        accountBusy = true
                                        try {
                                            linkedAccounts = AccountClient.linkAccount(context, linkUsername, linkPassword, create = false)
                                            linkPassword = ""
                                            selectedAccountId = linkedAccounts.firstOrNull { it.username.equals(linkUsername.trim(), true) }?.id ?: selectedAccountId
                                            AccountClient.switchAccount(context, selectedAccountId)
                                            onAccountSwitch()
                                            accountMessage = "Alt linked and selected."
                                        } catch (error: Exception) {
                                            accountMessage = error.message ?: "Could not link this account."
                                        } finally { accountBusy = false }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryActionButton(
                                text = if (accountBusy) "Please wait" else "Create and link alt",
                                onClick = {
                                    if (!accountBusy) accountScope.launch {
                                        accountBusy = true
                                        try {
                                            linkedAccounts = AccountClient.linkAccount(context, linkUsername, linkPassword, create = true)
                                            linkPassword = ""
                                            selectedAccountId = linkedAccounts.firstOrNull { it.username.equals(linkUsername.trim(), true) }?.id ?: selectedAccountId
                                            AccountClient.switchAccount(context, selectedAccountId)
                                            onAccountSwitch()
                                            accountMessage = "Alt created, linked, and selected."
                                        } catch (error: Exception) {
                                            accountMessage = error.message ?: "Could not create this alt."
                                        } finally { accountBusy = false }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        Text("Manage selected account", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Changes apply to ${linkedAccounts.firstOrNull { it.id == selectedAccountId }?.username ?: accountUsername}.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        OutlinedTextField(
                            value = manageCurrentPassword,
                            onValueChange = { manageCurrentPassword = it },
                            label = { Text("Current account password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = manageNewUsername,
                            onValueChange = { manageNewUsername = it },
                            label = { Text("New username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryActionButton(
                            text = "Change username",
                            onClick = {
                                if (!accountBusy) accountScope.launch {
                                    accountBusy = true
                                    try {
                                        AccountClient.renameAccount(context, selectedAccountId, manageCurrentPassword, manageNewUsername)
                                        linkedAccounts = AccountClient.linkedAccounts(context)
                                        if (selectedAccountId == AccountClient.activeAccountId(context)) {
                                            accountUsername = linkedAccounts.firstOrNull { it.id == selectedAccountId }?.username ?: accountUsername
                                        }
                                        manageCurrentPassword = ""
                                        manageNewUsername = ""
                                        accountMessage = "Username updated."
                                    } catch (error: Exception) {
                                        accountMessage = error.message ?: "Could not change the username."
                                    } finally { accountBusy = false }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = manageNewPassword,
                            onValueChange = { manageNewPassword = it },
                            label = { Text("New password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryActionButton(
                            text = "Change password",
                            onClick = {
                                if (!accountBusy) accountScope.launch {
                                    accountBusy = true
                                    try {
                                        AccountClient.changePassword(context, selectedAccountId, manageCurrentPassword, manageNewPassword)
                                        manageCurrentPassword = ""
                                        manageNewPassword = ""
                                        accountMessage = "Password updated."
                                    } catch (error: Exception) {
                                        accountMessage = error.message ?: "Could not change the password."
                                    } finally { accountBusy = false }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryActionButton(
                            text = "Delete selected account",
                            onClick = { confirmDeleteAccount = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryActionButton(
                            text = "Sign out",
                            onClick = {
                                AccountClient.signOut(context)
                                linkedAccounts = emptyList()
                                selectedAccountId = ""
                                accountUsername = ""
                                accountPassword = ""
                                accountMessage = "Signed out. Local timers are still available."
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (accountMessage.isNotBlank()) {
                        Text(accountMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (AccountClient.signedInUsername(context) == null) {
                        Text("Use a unique password. Account recovery is not available yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }
        }
    }

    if (confirmDeleteAccount) {
        val selectedName = linkedAccounts.firstOrNull { it.id == selectedAccountId }?.username ?: accountUsername
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            title = { Text("Delete $selectedName?") },
            text = { Text("This permanently deletes the account and its synced timers. Enter its current password above first.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAccount = false
                    if (!accountBusy) accountScope.launch {
                        accountBusy = true
                        try {
                            AccountClient.deleteAccount(context, selectedAccountId, manageCurrentPassword)
                                            onAccountSwitch()
                            accountUsername = AccountClient.signedInUsername(context).orEmpty()
                            linkedAccounts = AccountClient.cachedAccounts(context)
                            selectedAccountId = AccountClient.activeAccountId(context).orEmpty()
                            manageCurrentPassword = ""
                            accountMessage = if (accountUsername.isBlank()) "Main account deleted. You are signed out." else "Account deleted."
                        } catch (error: Exception) {
                            accountMessage = error.message ?: "Could not delete the account."
                        } finally { accountBusy = false }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAccount = false }) { Text("Cancel") }
            },
            containerColor = SurfaceBase,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}
