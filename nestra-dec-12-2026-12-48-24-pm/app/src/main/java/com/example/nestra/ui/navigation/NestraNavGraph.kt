package com.example.nestra.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nestra.ui.components.NestraLogoMark
import com.example.nestra.ui.components.PinLockOverlay
import com.example.nestra.ui.components.QrLabelDialog
import com.example.nestra.ui.components.QrScannerDialog
import com.example.nestra.ui.screens.AboutScreen
import com.example.nestra.ui.screens.AddEditItemScreen
import com.example.nestra.ui.screens.DocumentDetailScreen
import com.example.nestra.ui.screens.ExploreScreen
import com.example.nestra.ui.screens.HomeScreen
import com.example.nestra.ui.screens.ItemDetailScreen
import com.example.nestra.ui.screens.RemindersScreen
import com.example.nestra.ui.screens.SettingsScreen
import com.example.nestra.ui.screens.SpacesScreen
import com.example.nestra.viewmodel.ExploreTab
import com.example.nestra.viewmodel.NestraMainUiState
import com.example.nestra.viewmodel.NestraViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object NestraRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val ADD = "add"
    const val SPACES = "spaces"
    const val SETTINGS = "settings"

    const val ITEM_DETAIL = "item_detail/{itemId}"
    const val EDIT_ITEM = "edit_item/{itemId}"
    const val ADD_IN_SPACE = "add_in_space?locationId={locationId}&camera={camera}"
    const val DOCUMENT_DETAIL = "document_detail/{docId}"
    const val REMINDERS = "reminders?itemId={itemId}&itemName={itemName}"
    const val ABOUT = "about"

    fun itemDetail(itemId: Long) = "item_detail/$itemId"
    fun editItem(itemId: Long) = "edit_item/$itemId"
    fun addInSpace(locationId: Long? = null, camera: Boolean = false) =
        "add_in_space?locationId=${locationId ?: -1L}&camera=$camera"
    fun documentDetail(docId: Long) = "document_detail/$docId"
    fun reminders(itemId: Long? = null, itemName: String? = null) =
        "reminders?itemId=${itemId ?: -1L}&itemName=${itemName.orEmpty()}"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topDestinations = listOf(
    TopDestination(NestraRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopDestination(NestraRoutes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    TopDestination(NestraRoutes.ADD, "Add", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    TopDestination(NestraRoutes.SPACES, "Spaces", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    TopDestination(NestraRoutes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun NestraAppShell(
    viewModel: NestraViewModel,
    openRemindersOnLaunch: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedSpaceParentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showBrandedSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(550L)
        showBrandedSplash = false
    }

    LaunchedEffect(openRemindersOnLaunch) {
        if (openRemindersOnLaunch) {
            navController.navigate(NestraRoutes.reminders())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Trigger BiometricPrompt automatically when locked & biometric enabled
    LaunchedEffect(uiState.isLocked, uiState.preferences.biometricEnabled) {
        if (uiState.isLocked && uiState.preferences.biometricEnabled) {
            val activity = context as? FragmentActivity
            if (activity != null && viewModel.appLockManager.isBiometricAvailable()) {
                viewModel.appLockManager.promptBiometric(
                    activity = activity,
                    onSuccess = { viewModel.unlockWithBiometric() },
                    onError = { /* User can fall back to PIN */ }
                )
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = topDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedScreen = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !isExpandedScreen) {
                    NestraBottomBar(
                        currentRoute = currentDestination?.route,
                        onSelectRoute = ::navigateTopLevel
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && isExpandedScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        NestraLogoMark(size = 38.dp)
                        Spacer(modifier = Modifier.height(20.dp))
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 840.dp)
                    ) {
                        NestraNavHost(
                            navController = navController,
                            viewModel = viewModel,
                            uiState = uiState,
                            voiceState = voiceState,
                            selectedSpaceParentId = selectedSpaceParentId,
                            onSelectSpaceParentId = { selectedSpaceParentId = it },
                            onOpenQrScanner = { showQrScanner = true },
                            onNavigateTopLevel = ::navigateTopLevel
                        )
                    }
                }
            }
        }

        if (showQrScanner) {
            QrScannerDialog(
                qrCodeManager = viewModel.qrCodeManager,
                onQrDetected = { rawQr ->
                    showQrScanner = false
                    scope.launch {
                        val matchedLoc = viewModel.findLocationByQr(rawQr)
                        if (matchedLoc != null) {
                            selectedSpaceParentId = matchedLoc.id
                            navigateTopLevel(NestraRoutes.SPACES)
                            viewModel.notifyMessage("Opened space: ${matchedLoc.name}")
                        } else {
                            viewModel.notifyMessage("QR code scanned, but no matching NESTRA space found.")
                        }
                    }
                },
                onDismiss = { showQrScanner = false },
                onError = { viewModel.notifyMessage(it) }
            )
        }

        uiState.qrLabelPreview?.let { preview ->
            QrLabelDialog(
                preview = preview,
                qrCodeManager = viewModel.qrCodeManager,
                fileStorage = viewModel.fileStorage,
                onDismiss = { viewModel.dismissQrLabelPreview() },
                onSavedNotification = { viewModel.notifyMessage(it) }
            )
        }

        if (uiState.isLocked) {
            PinLockOverlay(
                biometricEnabled = uiState.preferences.biometricEnabled &&
                    viewModel.appLockManager.isBiometricAvailable(),
                onVerifyPin = { pin -> viewModel.verifyAndUnlockWithPin(pin) },
                onBiometricRequest = {
                    val activity = context as? FragmentActivity
                    if (activity != null) {
                        viewModel.appLockManager.promptBiometric(
                            activity = activity,
                            onSuccess = { viewModel.unlockWithBiometric() },
                            onError = { msg -> viewModel.notifyMessage(msg) }
                        )
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = showBrandedSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            NestraSplashOverlay()
        }
    }
}

@Composable
private fun NestraNavHost(
    navController: androidx.navigation.NavHostController,
    viewModel: NestraViewModel,
    uiState: NestraMainUiState,
    voiceState: com.example.nestra.search.VoiceSearchState,
    selectedSpaceParentId: Long?,
    onSelectSpaceParentId: (Long?) -> Unit,
    onOpenQrScanner: () -> Unit,
    onNavigateTopLevel: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = NestraRoutes.HOME
    ) {
        composable(NestraRoutes.HOME) {
            HomeScreen(
                uiState = uiState,
                voiceState = voiceState,
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onSearchSubmit = { viewModel.submitSearch() },
                onStartVoiceSearch = { viewModel.startVoiceSearch() },
                onClearHistory = { viewModel.clearSearchHistory() },
                onDeleteHistoryQuery = { viewModel.deleteSearchHistoryItem(it) },
                onOpenQrScanner = onOpenQrScanner,
                onOpenAddItem = { openCam ->
                    if (openCam) {
                        navController.navigate(NestraRoutes.addInSpace(camera = true))
                    } else {
                        onNavigateTopLevel(NestraRoutes.ADD)
                    }
                },
                onOpenItem = { itemId -> navController.navigate(NestraRoutes.itemDetail(itemId)) },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onOpenSpace = { spaceId ->
                    onSelectSpaceParentId(if (spaceId <= 0L) null else spaceId)
                    onNavigateTopLevel(NestraRoutes.SPACES)
                },
                onOpenDocumentsTab = {
                    viewModel.setExploreTab(ExploreTab.DOCUMENTS)
                    onNavigateTopLevel(NestraRoutes.EXPLORE)
                },
                onOpenReminders = { navController.navigate(NestraRoutes.reminders()) },
                onOpenSettings = { onNavigateTopLevel(NestraRoutes.SETTINGS) },
                onVoiceFeedback = { viewModel.notifyMessage(it) }
            )
        }

        composable(NestraRoutes.EXPLORE) {
            ExploreScreen(
                uiState = uiState,
                onSelectTab = { viewModel.setExploreTab(it) },
                onSelectSort = { viewModel.setExploreSort(it) },
                onSelectCategoryFilter = { viewModel.setExploreCategoryFilter(it) },
                onSelectLocationFilter = { viewModel.setExploreLocationFilter(it) },
                onOpenItem = { itemId -> navController.navigate(NestraRoutes.itemDetail(itemId)) },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onOpenDocument = { docId -> navController.navigate(NestraRoutes.documentDetail(docId)) },
                onImportDocumentUri = { uri, title, cat, notes, itemId, onSaved ->
                    viewModel.importDocumentFromUri(uri, title, cat, notes, itemId, onSaved)
                },
                onSaveCapturedDocBitmap = { bmp, title, cat, notes, itemId, onSaved ->
                    viewModel.saveCapturedDocumentBitmap(bmp, title, cat, notes, itemId, onSaved)
                },
                onError = { viewModel.notifyMessage(it) }
            )
        }

        composable(NestraRoutes.ADD) {
            AddEditItemScreen(
                existingItem = null,
                categories = uiState.categories,
                locationNodes = uiState.locationNodes,
                fileStorage = viewModel.fileStorage,
                onBack = { onNavigateTopLevel(NestraRoutes.HOME) },
                onAddCategory = { name, onCreated -> viewModel.addCustomCategory(name, onCreated) },
                onSaveItem = { existingId, name, desc, img, thumb, extras, catId, locId, room, storage, container, tags, notes, pDate, price, wDate, fav, createRem ->
                    viewModel.saveItemWithHierarchy(
                        existingId, name, desc, img, thumb, extras, catId, locId,
                        room, storage, container, tags, notes, pDate, price, wDate, fav, createRem
                    ) { savedId ->
                        navController.navigate(NestraRoutes.itemDetail(savedId)) {
                            popUpTo(NestraRoutes.HOME)
                        }
                    }
                },
                onError = { viewModel.notifyMessage(it) }
            )
        }

        composable(NestraRoutes.SPACES) {
            SpacesScreen(
                uiState = uiState,
                selectedParentId = selectedSpaceParentId,
                onSelectParentId = onSelectSpaceParentId,
                onCreateLocation = { name, parentId, type, notes ->
                    viewModel.createLocation(name, parentId, type, notes)
                },
                onRenameLocation = { id, name -> viewModel.renameLocation(id, name) },
                onDeleteLocation = { id, strategy, targetId ->
                    if (selectedSpaceParentId == id) onSelectSpaceParentId(targetId)
                    viewModel.deleteLocation(id, strategy, targetId)
                },
                onOpenQrLabel = { node -> viewModel.openQrLabelPreview(node) },
                onOpenQrScanner = onOpenQrScanner,
                onOpenItem = { itemId -> navController.navigate(NestraRoutes.itemDetail(itemId)) },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onAddItemInSpace = { locId ->
                    navController.navigate(NestraRoutes.addInSpace(locationId = locId))
                }
            )
        }

        composable(NestraRoutes.SETTINGS) {
            SettingsScreen(
                uiState = uiState,
                biometricAvailable = viewModel.appLockManager.isBiometricAvailable(),
                onThemeChange = { viewModel.setThemeMode(it) },
                onLanguageChange = { viewModel.setLanguage(it) },
                onNotificationsToggle = { viewModel.setNotificationsEnabled(it) },
                onOpenReminders = { navController.navigate(NestraRoutes.reminders()) },
                onEnableAppLock = { pin, bio -> viewModel.enableAppLockWithPin(pin, bio) },
                onDisableAppLock = { viewModel.disableAppLock() },
                onBiometricToggle = { viewModel.toggleBiometricLock(it) },
                onLockNow = { viewModel.lockVaultNow() },
                onExportBackup = { uri -> viewModel.exportBackup(uri) },
                onInspectBackupForRestore = { uri -> viewModel.inspectBackupForRestore(uri) },
                onConfirmRestoreBackup = { uriStr -> viewModel.confirmRestoreBackup(uriStr) },
                onResetBackupState = { viewModel.resetBackupState() },
                onRefreshStorageStats = { viewModel.refreshStorageStats() },
                onOpenAbout = {
                    navController.navigate(NestraRoutes.ABOUT) {
                        launchSingleTop = true
                    }
                },
                onDeleteAllData = { viewModel.deleteAllLocalData() }
            )
        }

        composable(NestraRoutes.ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NestraRoutes.ADD_IN_SPACE,
            arguments = listOf(
                navArgument("locationId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("camera") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entry ->
            val locId = entry.arguments?.getLong("locationId")?.takeIf { it > 0L }
            val openCam = entry.arguments?.getBoolean("camera") ?: false
            AddEditItemScreen(
                existingItem = null,
                categories = uiState.categories,
                locationNodes = uiState.locationNodes,
                fileStorage = viewModel.fileStorage,
                preselectedLocationId = locId,
                openCameraOnLaunch = openCam,
                showBackButton = true,
                onBack = { navController.popBackStack() },
                onAddCategory = { name, onCreated -> viewModel.addCustomCategory(name, onCreated) },
                onSaveItem = { existingId, name, desc, img, thumb, extras, catId, selLocId, room, storage, container, tags, notes, pDate, price, wDate, fav, createRem ->
                    viewModel.saveItemWithHierarchy(
                        existingId, name, desc, img, thumb, extras, catId, selLocId,
                        room, storage, container, tags, notes, pDate, price, wDate, fav, createRem
                    ) { savedId ->
                        navController.navigate(NestraRoutes.itemDetail(savedId)) {
                            popUpTo(NestraRoutes.HOME)
                        }
                    }
                },
                onError = { viewModel.notifyMessage(it) }
            )
        }

        composable(
            route = NestraRoutes.ITEM_DETAIL,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType })
        ) { entry ->
            val itemId = entry.arguments?.getLong("itemId") ?: 0L
            val details by viewModel.observeItem(itemId).collectAsStateWithLifecycle(initialValue = null)
            val reminders by viewModel.observeRemindersForItem(itemId).collectAsStateWithLifecycle(initialValue = emptyList())
            ItemDetailScreen(
                details = details,
                reminders = reminders,
                allSpaces = uiState.locationNodes,
                onBack = { navController.popBackStack() },
                onRecordAccess = { viewModel.recordItemViewed(it) },
                onEdit = { id -> navController.navigate(NestraRoutes.editItem(id)) },
                onMoveItem = { id, targetLoc -> viewModel.moveItem(id, targetLoc) },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onOpenSpace = { spaceId ->
                    onSelectSpaceParentId(spaceId)
                    onNavigateTopLevel(NestraRoutes.SPACES)
                },
                onAddReminder = { id, itemName ->
                    navController.navigate(NestraRoutes.reminders(id, itemName))
                },
                onToggleReminderDone = { viewModel.toggleReminderCompleted(it) },
                onDeleteItem = { id ->
                    viewModel.deleteItem(id) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = NestraRoutes.EDIT_ITEM,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType })
        ) { entry ->
            val itemId = entry.arguments?.getLong("itemId") ?: 0L
            val details by viewModel.observeItem(itemId).collectAsStateWithLifecycle(initialValue = null)
            AddEditItemScreen(
                existingItem = details,
                categories = uiState.categories,
                locationNodes = uiState.locationNodes,
                fileStorage = viewModel.fileStorage,
                showBackButton = true,
                onBack = { navController.popBackStack() },
                onAddCategory = { name, onCreated -> viewModel.addCustomCategory(name, onCreated) },
                onSaveItem = { existingId, name, desc, img, thumb, extras, catId, selLocId, room, storage, container, tags, notes, pDate, price, wDate, fav, createRem ->
                    viewModel.saveItemWithHierarchy(
                        existingId, name, desc, img, thumb, extras, catId, selLocId,
                        room, storage, container, tags, notes, pDate, price, wDate, fav, createRem
                    ) {
                        navController.popBackStack()
                    }
                },
                onError = { viewModel.notifyMessage(it) }
            )
        }

        composable(
            route = NestraRoutes.DOCUMENT_DETAIL,
            arguments = listOf(navArgument("docId") { type = NavType.LongType })
        ) { entry ->
            val docId = entry.arguments?.getLong("docId") ?: 0L
            val doc by viewModel.observeDocument(docId).collectAsStateWithLifecycle(initialValue = null)
            DocumentDetailScreen(
                document = doc,
                ocrEngine = viewModel.ocrEngine,
                isOcrRunning = uiState.isOcrRunning,
                onBack = { navController.popBackStack() },
                onSaveChanges = { entity, title, cat, text, notes, verified ->
                    viewModel.updateDocumentOcrAndNotes(entity, title, cat, text, notes, verified)
                },
                onRerunOcr = { viewModel.rerunDocumentOcr(it) },
                onDeleteDocument = { id ->
                    viewModel.deleteDocument(id) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = NestraRoutes.REMINDERS,
            arguments = listOf(
                navArgument("itemId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("itemName") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            val itemId = entry.arguments?.getLong("itemId")?.takeIf { it > 0L }
            val itemName = entry.arguments?.getString("itemName")?.takeIf { it.isNotBlank() }
            RemindersScreen(
                reminders = uiState.reminders,
                items = uiState.allItems,
                preselectedItemId = itemId,
                preselectedItemName = itemName,
                onBack = { navController.popBackStack() },
                onSaveReminder = { remId, linkedId, title, desc, type, date ->
                    viewModel.saveReminder(remId, linkedId, title, desc, type, date)
                },
                onToggleCompleted = { viewModel.toggleReminderCompleted(it) },
                onDeleteReminder = { viewModel.deleteReminder(it) },
                onNotificationPermissionResult = { viewModel.notifyMessage(it) }
            )
        }
    }
}

@Composable
private fun NestraBottomBar(
    currentRoute: String?,
    onSelectRoute: (String) -> Unit
) {
    Surface(
        tonalElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp
        ) {
            topDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectRoute(dest.route) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label
                        )
                    },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_${dest.route}")
                )
            }
        }
    }
}

@Composable
private fun NestraSplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            NestraLogoMark(size = 88.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NESTRA",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your World. Never Forgotten.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
