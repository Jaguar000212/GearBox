package com.jaguar.gearbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jaguar.gearbox.data.EXTRA_SHORTCUT_ROUTE
import com.jaguar.gearbox.data.FavoritesStore
import com.jaguar.gearbox.data.LaunchScreen
import com.jaguar.gearbox.data.LaunchScreenStore
import com.jaguar.gearbox.data.RecentToolsStore
import com.jaguar.gearbox.data.SimplePrefsStore
import com.jaguar.gearbox.data.Tool
import com.jaguar.gearbox.data.ToolSearchCatalog
import com.jaguar.gearbox.data.ToolSearchOperation
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sharing.IncomingTextInbox
import com.jaguar.gearbox.sharing.IncomingTextShare
import com.jaguar.gearbox.sharing.parseIncomingTextShare
import com.jaguar.gearbox.ui.screens.FavoritesScreen
import com.jaguar.gearbox.ui.screens.HomeScreen
import com.jaguar.gearbox.ui.screens.SettingsScreen
import com.jaguar.gearbox.ui.theme.AppTheme
import com.jaguar.gearbox.ui.theme.LocalHapticsEnabled
import com.jaguar.gearbox.ui.theme.ThemeMode
import com.jaguar.gearbox.ui.theme.resolveDarkTheme

private const val KEY_THEME_MODE = "settings.theme_mode"
private const val KEY_DYNAMIC_COLOR = "settings.dynamic_color"
private const val KEY_HAPTICS = "settings.haptics"

class MainActivity : ComponentActivity() {
    private var pendingRoute by mutableStateOf<String?>(null)
    private val incomingShares = IncomingTextInbox()

    private fun receiveShare(source: Intent): Boolean {
        val parsed = parseIncomingTextShare(source) ?: return false
        incomingShares.replace(parsed)
        pendingRoute = null // An external share cannot smuggle a shortcut or clock action.
        // Drop all external extras/ClipData from the Activity intent before state can be saved.
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            if (!receiveShare(intent)) pendingRoute = intent?.getStringExtra(EXTRA_SHORTCUT_ROUTE)
        } else {
            pendingRoute = savedInstanceState.getString("navigation.pending_route")
            // Preview text is intentionally discarded on recreation, never restored or replayed.
            if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE)
                setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
        }
        setContent {
            val context = LocalContext.current
            val prefs = remember { SimplePrefsStore(context) }
            val launchScreenStore = remember {
                LaunchScreenStore(
                    context.getSharedPreferences(
                        "gearbox_prefs",
                        MODE_PRIVATE
                    )
                )
            }
            var launchScreen by remember { mutableStateOf(launchScreenStore.load()) }
            var themeMode by remember {
                mutableStateOf(
                    ThemeMode.entries.firstOrNull {
                        it.name == prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
                    } ?: ThemeMode.SYSTEM,
                )
            }
            var dynamicColorEnabled by remember {
                mutableStateOf(prefs.getBoolean(KEY_DYNAMIC_COLOR, true))
            }
            var hapticsEnabled by remember {
                mutableStateOf(prefs.getBoolean(KEY_HAPTICS, true))
            }

            CompositionLocalProvider(LocalHapticsEnabled provides hapticsEnabled) {
                AppTheme(
                    darkTheme = themeMode.resolveDarkTheme(),
                    dynamicColor = dynamicColorEnabled,
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        GearBoxApp(
                            themeMode = themeMode,
                            onThemeModeChange = {
                                themeMode = it
                                prefs.putString(KEY_THEME_MODE, it.name)
                            },
                            dynamicColorEnabled = dynamicColorEnabled,
                            onDynamicColorChange = {
                                dynamicColorEnabled = it
                                prefs.putBoolean(KEY_DYNAMIC_COLOR, it)
                            },
                            hapticsEnabled = hapticsEnabled,
                            onHapticsChange = {
                                hapticsEnabled = it
                                prefs.putBoolean(KEY_HAPTICS, it)
                            },
                            launchScreen = launchScreen,
                            onLaunchScreenChange = {
                                launchScreenStore.save(it)
                                launchScreen = it
                            },
                            incomingShare = incomingShares.pending,
                            onIncomingShareConsumed = { id ->
                                // Claim at the Activity state boundary, not a stale Compose snapshot.
                                incomingShares.claim(id)
                            },
                            pendingRoute = pendingRoute,
                            onPendingRouteConsumed = {
                                pendingRoute = null
                                intent?.removeExtra(EXTRA_SHORTCUT_ROUTE)
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("navigation.pending_route", pendingRoute)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!receiveShare(intent)) {
            incomingShares.replace(null)
            pendingRoute = intent.getStringExtra(EXTRA_SHORTCUT_ROUTE)
        }
    }
}

private const val ROUTE_HOME = "home"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_SETTINGS = "settings"

private data class TabItem(val title: Int, val route: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(R.string.screen_tab_home, ROUTE_HOME, Icons.Filled.Home),
    TabItem(R.string.screen_tab_favorites, ROUTE_FAVORITES, Icons.Filled.Star),
    TabItem(R.string.screen_tab_settings, ROUTE_SETTINGS, Icons.Filled.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GearBoxApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicColorEnabled: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    launchScreen: LaunchScreen = LaunchScreen.HOME,
    onLaunchScreenChange: (LaunchScreen) -> Unit = {},
    pendingRoute: String? = null,
    onPendingRouteConsumed: () -> Unit = {},
    favoritesStore: FavoritesStore? = null,
    incomingShare: IncomingTextShare? = null,
    onIncomingShareConsumed: (String) -> Boolean = { false },
) {
    // Keep the graph stable while editing preferences and across recreation.
    // A fresh app session picks up the newly saved preference.
    val sessionStartRoute = rememberSaveable { launchScreen.route }
    val navController = rememberNavController()
    val context = LocalContext.current
    val favorites = remember(context, favoritesStore) { favoritesStore ?: FavoritesStore(context) }
    val recentTools = remember { RecentToolsStore(context) }
    val recentEvents = remember(recentTools) {
        com.jaguar.gearbox.data.RecentToolEventQueue { route, generation ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                recentTools.recordOpened(
                    route,
                    expectedGeneration = generation
                )
            }
        }
    }
    LaunchedEffect(recentEvents) { recentEvents.consume() }
    val navigationRequests = remember { com.jaguar.gearbox.logic.NavigationRequestGuard() }
    val clockNavigationTarget = rememberSaveable { mutableStateOf<String?>(null) }
    var toolImport by remember { mutableStateOf<com.jaguar.gearbox.ui.components.ToolImport?>(null) }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val isTopLevel = currentRoute in tabs.map { it.route }

    fun userNavigation() {
        navigationRequests.invalidate()
        clockNavigationTarget.value = null
    }

    fun navigateBack() {
        userNavigation()
        navController.popBackStack()
    }

    fun navigateToTool(tool: Tool, switching: Boolean = false) {
        userNavigation()
        val sourceRoute = navController.currentDestination?.route
        if (switching && sourceRoute == tool.route) return
        recentEvents.enqueue(tool.route, recentTools.generation())
        val targetCanRestore = tool.route != Tools.ROUTE_PASSWORD_GENERATOR
        if (!targetCanRestore) navController.clearBackStack(tool.route)
        navController.navigate(tool.route) {
            launchSingleTop = true
            restoreState = targetCanRestore
            if (switching && sourceRoute != null && Tools.byRoute(sourceRoute) != null) {
                popUpTo(sourceRoute) {
                    inclusive = true
                    saveState = sourceRoute != Tools.ROUTE_PASSWORD_GENERATOR
                }
            }
        }
    }

    val openTool: (Tool) -> Unit = { navigateToTool(it) }
    incomingShare?.let { share ->
        androidx.compose.runtime.key(share.id) {
            com.jaguar.gearbox.sharing.IncomingTextShareDialog(
                share,
                onDismiss = { onIncomingShareConsumed(share.id) },
                onImport = { route, inputs ->
                    Tools.byRoute(route)?.takeIf { onIncomingShareConsumed(share.id) }
                        ?.let { tool ->
                            toolImport = com.jaguar.gearbox.ui.components.ToolImport(
                                route,
                                inputs,
                                suppressInitialRetention = true
                            )
                            navigateToTool(tool, switching = true)
                        }
                })
        }
    }
    var pendingOperation by remember { mutableStateOf<Pair<Tool, ToolSearchOperation>?>(null) }
    val openOperation: (Tool, ToolSearchOperation) -> Unit = { selected, operation ->
        // Only the catalog's canonical operation may supply a mode map. No user input is imported.
        ToolSearchCatalog.resolveOperation(context, operation.id)
            ?.takeIf { it.tool.route == selected.route }?.let {
            pendingOperation = it.tool to requireNotNull(it.operation)
        }
    }
    LaunchedEffect(currentRoute) { pendingOperation = null }
    LaunchedEffect(incomingShare?.id) {
        if (incomingShare != null) {
            userNavigation(); pendingOperation = null
        }
    }


    // Deep-links straight into a tool when GearBox is launched from one of its own app shortcuts.
    LaunchedEffect(pendingRoute) {
        val requestedRoute = pendingRoute ?: return@LaunchedEffect
        val request = navigationRequests.begin()
        val originEntry = navController.currentBackStackEntry?.id
        fun requestStillCurrent() = navigationRequests.isCurrent(request) &&
                (originEntry == null || navController.currentBackStackEntry?.id == originEntry)

        val tileLaunch = com.jaguar.gearbox.tiles.ClockTileLaunch.fromRoute(requestedRoute)
        clockNavigationTarget.value = tileLaunch?.route ?: when (requestedRoute) {
            com.jaguar.gearbox.timer.TimerStatusNotification.COUNTDOWN_ROUTE -> "TIMER"
            com.jaguar.gearbox.timer.StopwatchStatusNotification.STOPWATCH_ROUTE -> "STOPWATCH"
            com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE -> "RESET"
            else -> null
        }
        val route = if (tileLaunch != null) Tools.ROUTE_TIMER_STOPWATCH
        else if (requestedRoute == com.jaguar.gearbox.timer.TimerStatusNotification.COUNTDOWN_ROUTE || requestedRoute == com.jaguar.gearbox.timer.StopwatchStatusNotification.STOPWATCH_ROUTE || requestedRoute == com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.jaguar.gearbox.timer.ClockRepository.update(context) { current ->
                    if (navigationRequests.isCurrent(request)) current.copy(mode = if (requestedRoute == com.jaguar.gearbox.timer.TimerStatusNotification.COUNTDOWN_ROUTE) "TIMER" else "STOPWATCH") else current
                }
            }
            if (requestedRoute == com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE) requestedRoute else Tools.ROUTE_TIMER_STOPWATCH
        } else requestedRoute
        if (requestStillCurrent() && (Tools.byRoute(route) != null || route == com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE)) {
            recentEvents.enqueue(
                if (route == com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE) Tools.ROUTE_TIMER_STOPWATCH else route,
                recentTools.generation()
            )
            navController.navigate(route)
        }
        onPendingRouteConsumed()
    }

    Scaffold(
        topBar = {
            if (isTopLevel) {
                TopAppBar(title = { Text(stringForRoute(currentRoute)) }, actions = {
                    androidx.compose.material3.TextButton(onClick = {
                        userNavigation(); navController.navigate(
                        "workbench"
                    ) { launchSingleTop = true }
                    }) {
                        Text(androidx.compose.ui.res.stringResource(R.string.screen_workbench))
                    }
                })
            }
        },
        bottomBar = {
            if (isTopLevel) BottomNavigationBar(navController, currentRoute, ::userNavigation)
        },
    ) { padding ->
        // The root has already applied these insets; nested tool app bars must not add them again.
        Box(modifier = Modifier
            .padding(padding)
            .consumeWindowInsets(padding)) {
            NavHost(navController = navController, startDestination = sessionStartRoute) {
                composable(com.jaguar.gearbox.timer.StopwatchStatusNotification.RESET_ROUTE) {
                    CompositionLocalProvider(com.jaguar.gearbox.ui.tools.LocalClockNavigationTarget provides clockNavigationTarget) {
                        com.jaguar.gearbox.ui.tools.TimerStopwatchScreen(
                            onNavigateBack = ::navigateBack, requestStopwatchReset = true
                        )
                    }
                }
                composable(
                    "workbench?presets={presets}", arguments = listOf(
                        androidx.navigation.navArgument("presets") {
                            type = androidx.navigation.NavType.BoolType; defaultValue = false
                        },
                    )
                ) { entry ->
                    com.jaguar.gearbox.ui.screens.WorkbenchScreen(
                        initialPresetsSelected = entry.arguments?.getBoolean("presets") ?: false,
                        onNavigateBack = ::navigateBack,
                        onOpen = { route, inputs, isPreset ->
                            Tools.byRoute(route)?.let { tool ->
                                toolImport = com.jaguar.gearbox.ui.components.ToolImport(
                                    route,
                                    inputs,
                                    modeOnly = isPreset,
                                    confirmDraftReplacement = true
                                )
                                openTool(tool)
                            }
                        },
                    )
                }
                composable(ROUTE_HOME) {
                    HomeScreen(
                        tools = Tools.all,
                        favorites = favorites,
                        recentTools = recentTools,
                        onOpenTool = openTool,
                        onOpenOperation = openOperation,
                    )
                }
                composable(ROUTE_FAVORITES) {
                    FavoritesScreen(
                        tools = Tools.all,
                        favorites = favorites,
                        onOpenTool = openTool,
                        onManagePresets = {
                            userNavigation(); navController.navigate("workbench?presets=true") {
                            launchSingleTop = true
                        }
                        },
                        onOpenPreset = { route, inputs ->
                            Tools.byRoute(route)?.let { tool ->
                                toolImport = com.jaguar.gearbox.ui.components.ToolImport(
                                    route,
                                    inputs,
                                    modeOnly = true,
                                    confirmDraftReplacement = true
                                )
                                openTool(tool)
                            }
                        },
                    )
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        recentTools = recentTools,
                        launchScreen = launchScreen,
                        onLaunchScreenChange = onLaunchScreenChange,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        dynamicColorEnabled = dynamicColorEnabled,
                        onDynamicColorChange = onDynamicColorChange,
                        hapticsEnabled = hapticsEnabled,
                        onHapticsChange = onHapticsChange,
                    )
                }

                // Every tool destination registers itself here - adding a new tool only means
                // adding one Tool(...) entry to Tools.all, not a new composable(...) line too.
                Tools.all.forEach { tool ->
                    composable(tool.route) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.jaguar.gearbox.ui.tools.LocalClockNavigationTarget provides clockNavigationTarget,
                            com.jaguar.gearbox.ui.components.LocalToolHandoff provides { route: String, inputs: Map<String, String> ->
                                Tools.byRoute(route)?.takeIf {
                                    com.jaguar.gearbox.data.ToolMemoryPolicy.permitsRoute(route) && com.jaguar.gearbox.data.ToolMemoryPolicy.validInputs(
                                        inputs
                                    )
                                }?.let { selected ->
                                    toolImport =
                                        com.jaguar.gearbox.ui.components.ToolImport(route, inputs)
                                    openTool(selected)
                                }
                            },
                            com.jaguar.gearbox.ui.components.LocalToolImport provides toolImport,
                            com.jaguar.gearbox.ui.components.LocalConsumeToolImport provides {
                                toolImport = null
                            },
                            com.jaguar.gearbox.ui.components.LocalWorkbenchOpener provides {
                                userNavigation(); navController.navigate("workbench") {
                                launchSingleTop = true
                            }
                            },
                            com.jaguar.gearbox.ui.components.LocalToolPresetOpener provides { inputs: Map<String, String> ->
                                userNavigation()
                                if (com.jaguar.gearbox.data.ToolMemoryPolicy.permitsRoute(tool.route) && com.jaguar.gearbox.data.ToolMemoryPolicy.validInputs(
                                        inputs
                                    )
                                ) {
                                    toolImport = com.jaguar.gearbox.ui.components.ToolImport(
                                        tool.route,
                                        inputs,
                                        modeOnly = true,
                                        confirmDraftReplacement = true
                                    )
                                }
                            },
                            com.jaguar.gearbox.ui.components.LocalToolOperationOpener provides openOperation,
                            com.jaguar.gearbox.ui.components.LocalToolOpener provides { selected: Tool ->
                                if (selected.route != tool.route) navigateToTool(
                                    selected,
                                    switching = true
                                )
                            },
                        ) { tool.content { navigateBack() } }
                    }
                }
            }
        }
    }
    pendingOperation?.let { (selected, operation) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingOperation = null },
            title = { Text(context.getString(R.string.operation_open_title, operation.label)) },
            text = { Text(context.getString(R.string.operation_mode_only_notice, selected.name)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    pendingOperation = null
                    // Re-resolve at the action boundary; never trust a copied/transformed mode map.
                    ToolSearchCatalog.resolveOperation(context, operation.id)
                        ?.takeIf { it.tool.route == selected.route }?.let { canonical ->
                        val modes = canonical.operation?.modeInputs ?: return@let
                        if (com.jaguar.gearbox.data.ToolMemoryPolicy.permitsRoute(canonical.tool.route) &&
                            com.jaguar.gearbox.data.ToolMemoryPolicy.validInputs(modes)
                        ) {
                            userNavigation()
                            toolImport = com.jaguar.gearbox.ui.components.ToolImport(
                                canonical.tool.route,
                                modes,
                                modeOnly = true
                            )
                            if (navController.currentDestination?.route != canonical.tool.route)
                                navigateToTool(canonical.tool, switching = true)
                        }
                    }
                }) { Text(context.getString(R.string.operation_select_mode)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingOperation = null }) {
                    Text(context.getString(R.string.operation_cancel))
                }
            },
        )
    }
}

@Composable
private fun stringForRoute(route: String?): String = androidx.compose.ui.res.stringResource(
    when (route) {
        ROUTE_FAVORITES -> R.string.screen_tab_favorites
        ROUTE_SETTINGS -> R.string.screen_tab_settings
        else -> R.string.screen_brand_name
    }
)

@Composable
private fun BottomNavigationBar(
    navController: NavController,
    currentRoute: String?,
    onUserNavigation: () -> Unit
) {
    NavigationBar {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = {
                    if (currentRoute != tab.route) {
                        onUserNavigation()
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                label = { Text(androidx.compose.ui.res.stringResource(tab.title)) },
                icon = {
                    Icon(
                        tab.icon,
                        contentDescription = androidx.compose.ui.res.stringResource(tab.title)
                    )
                },
            )
        }
    }
}
