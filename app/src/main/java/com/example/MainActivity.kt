package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.*
import com.example.data.repository.SettingsRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels {
        val container = (application as ShieldApplication).container
        MainViewModel.Factory(container.smsRepository)
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            val settingsRepository = (applicationContext as ShieldApplication).container.settingsRepository
            val appThemeFlow = settingsRepository.appTheme
            val appThemeState = appThemeFlow.collectAsState(initial = "system")
            val darkTheme = when (appThemeState.value) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            MyApplicationTheme(darkTheme = darkTheme) {
                val windowSizeClass = calculateWindowSizeClass(this)

                val initialHasSeenWelcome = remember { settingsRepository.getBooleanSync(SettingsRepository.HAS_SEEN_WELCOME, false) }
                val initialOnboardingComplete = remember { settingsRepository.getBooleanSync(SettingsRepository.ONBOARDING_COMPLETE, false) }

                val hasSeenWelcome by settingsRepository.hasSeenWelcome.collectAsState(initial = initialHasSeenWelcome)
                val onboardingComplete by settingsRepository.onboardingComplete.collectAsState(initial = initialOnboardingComplete)
                val scope = rememberCoroutineScope()

                var initialRoute by remember { mutableStateOf(Screen.Dashboard.route) }

                when {
                    !hasSeenWelcome -> {
                        WelcomeOnboardingScreen(onComplete = {
                            scope.launch {
                                settingsRepository.updateBoolean(SettingsRepository.HAS_SEEN_WELCOME, true)
                            }
                        })
                    }
                    !onboardingComplete -> {
                        AssistantOnboardingScreen(onComplete = { tabRoute ->
                            scope.launch {
                                if (tabRoute != null) {
                                    initialRoute = tabRoute
                                }
                                settingsRepository.updateBoolean(SettingsRepository.ONBOARDING_COMPLETE, true)
                            }
                        })
                    }
                    else -> {
                        MainScreen(viewModel, windowSizeClass.widthSizeClass, startDestination = initialRoute)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == "com.example.ACTION_DIAL_NUMBER") {
            val number = intent.getStringExtra("DIAL_NUMBER")
            if (number != null) {
                try {
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = android.net.Uri.parse("tel:$number")
                    }
                    startActivity(dialIntent)
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Failed to start dialer", e)
                }
            }
        }
    }
}

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : Screen("dashboard", "Overview", Icons.Rounded.GridView)
    object Dnd : Screen("dnd", "DND", Icons.Rounded.DoNotDisturbOn)
    object CallGuard : Screen("call_guard", "Calls", Icons.Rounded.PhoneDisabled)
    object Connect : Screen("connect", "Auto-Reply", Icons.Rounded.Quickreply)
    object Reports : Screen("reports", "Reports", Icons.Rounded.History)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
}

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> {
    error("No SnackbarHostState provided")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    widthSizeClass: WindowWidthSizeClass,
    startDestination: String = Screen.Dashboard.route
) {
    val navController = rememberNavController()
    var showInfoDialog by remember { mutableStateOf<String?>(null) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val settingsRepository = (context.applicationContext as ShieldApplication).container.settingsRepository
    val items = remember {
        listOf(
            Screen.Dashboard,
            Screen.Dnd,
            Screen.CallGuard,
            Screen.Connect,
            Screen.Reports
        )
    }
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded) {
                NavigationRail(
                    modifier = Modifier
                        .width(96.dp)
                        .fillMaxHeight(),
                    header = {
                        Box(
                            modifier = Modifier
                                .padding(top = 24.dp, bottom = 12.dp)
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Availo Logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                ) {
                    Spacer(Modifier.height(16.dp))
                    items.forEach { screen ->
                        NavigationRailItem(
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            color = if (currentRoute == screen.route) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        screen.icon,
                                        contentDescription = screen.title,
                                        tint = if (currentRoute == screen.route) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            label = { Text(screen.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Availo",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (currentRoute == Screen.Settings.route) "Settings & Privacy"
                                            else items.find { it.route == currentRoute }?.title ?: "Overview",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                if (currentRoute == Screen.Settings.route) {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            actions = {
                                var expandedThemeMenu by remember { mutableStateOf(false) }
                                if (currentRoute != Screen.Settings.route) {
                                    IconButton(onClick = { showInfoDialog = currentRoute }) {
                                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Tab Guide")
                                    }
                                    Box {
                                        IconButton(onClick = { expandedThemeMenu = true }) {
                                            Icon(Icons.Default.Palette, contentDescription = "Theme")
                                        }
                                        DropdownMenu(expanded = expandedThemeMenu, onDismissRequest = { expandedThemeMenu = false }) {
                                            val scope = coroutineScope
                                            DropdownMenuItem(
                                                text = { Text("System Default") },
                                                onClick = {
                                                    scope.launch { settingsRepository.updateString(SettingsRepository.APP_THEME, "system") }
                                                    expandedThemeMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("White Professional (Light)", fontWeight = FontWeight.SemiBold) },
                                                onClick = {
                                                    scope.launch { settingsRepository.updateString(SettingsRepository.APP_THEME, "light") }
                                                    expandedThemeMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Obsidian Glass (Dark)", fontWeight = FontWeight.SemiBold) },
                                                onClick = {
                                                    scope.launch { settingsRepository.updateString(SettingsRepository.APP_THEME, "dark") }
                                                    expandedThemeMenu = false
                                                }
                                            )
                                        }
                                    }
                                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                                    }
                                }
                            }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            modifier = Modifier.padding(12.dp),
                            containerColor = Color(0xFF10B981),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Success",
                                    tint = Color.White
                                )
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isExpanded && currentRoute != Screen.Settings.route) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                shadowElevation = 12.dp,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.2.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                                )
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp
                                ) {
                                    items.forEach { screen ->
                                        val isSelected = currentRoute == screen.route
                                        val iconScale by androidx.compose.animation.core.animateFloatAsState(
                                            targetValue = if (isSelected) 1.08f else 1f,
                                            animationSpec = androidx.compose.animation.core.spring(
                                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                                stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                            ),
                                            label = "navIconScale"
                                        )
                                        NavigationBarItem(
                                            icon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = if (isSelected) 48.dp else 36.dp, height = 34.dp)
                                                        .background(
                                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                            shape = RoundedCornerShape(14.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        screen.icon,
                                                        contentDescription = screen.title,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size((20 * iconScale).dp)
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    screen.title,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Visible,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                        letterSpacing = androidx.compose.ui.unit.TextUnit(-0.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                                                    ),
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            selected = isSelected,
                                            onClick = {
                                                if (!isSelected) {
                                                    navController.navigate(screen.route) {
                                                        popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                            colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.weight(1f),
                        enterTransition = {
                            androidx.compose.animation.fadeIn(
                                animationSpec = androidx.compose.animation.core.tween(150)
                            ) + androidx.compose.animation.scaleIn(
                                initialScale = 0.985f,
                                animationSpec = androidx.compose.animation.core.spring(
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                )
                            )
                        },
                        exitTransition = {
                            androidx.compose.animation.fadeOut(
                                animationSpec = androidx.compose.animation.core.tween(110)
                            )
                        }
                    ) {
                        composable(Screen.Dashboard.route) { DashboardScreen(viewModel, navController) }
                        composable(Screen.Dnd.route) { DndScreen(viewModel) }
                        composable(Screen.CallGuard.route) { CallGuardScreen(viewModel) }
                        composable(Screen.Connect.route) { ConnectScreen(viewModel) }
                        composable(Screen.Reports.route) { ReportsScreen(viewModel) }
                        composable(Screen.Settings.route) { SettingsScreen() }
                    }
                }
            }
        }

        showInfoDialog?.let { route ->
            AlertDialog(
                onDismissRequest = { showInfoDialog = null },
                title = {
                    Text(
                        when (route) {
                            Screen.Dashboard.route -> "Overview Command Center"
                            Screen.Dnd.route -> "DND & Starred VIP Pinhole"
                            Screen.CallGuard.route -> "Call Guard & Internet-Only Radio"
                            Screen.Connect.route -> "WhatsApp & Business Auto-Reply"
                            Screen.Reports.route -> "Activity Reports & Logs"
                            else -> "Availo Protection Guide"
                        }
                    )
                },
                text = {
                    Text(
                        when (route) {
                            Screen.Dashboard.route -> "Monitor system readiness, live protection status across all 4 shields, and your latest intercepted calls and WhatsApp auto-replies."
                            Screen.Dnd.route -> "Choose which Starred VIP contacts can ring through silent mode (including WhatsApp voice/video calls), enable 2-call emergency breakthrough, or sync with your Sleep and Calendar schedules."
                            Screen.CallGuard.route -> "Silently reject unknown numbers before your phone rings, pause blocking for 1 hour when expecting a delivery, or launch Android's hidden Radio Info menu for Airplane Mode 4G/5G internet."
                            Screen.Connect.route -> "Send 100% on-device custom template replies to WhatsApp and WhatsApp Business. Group chats are ignored by default unless whitelisted, and #urgent triggers a 15-second emergency alarm."
                            Screen.Reports.route -> "Inspect and filter every rejected call, WhatsApp auto-reply, and Starred VIP DND breakthrough stored locally in your encrypted database."
                            else -> "All Availo features run 100% locally on your device with zero cloud servers."
                        }
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = null }) {
                        Text("Got it")
                    }
                }
            )
        }
    }
}
