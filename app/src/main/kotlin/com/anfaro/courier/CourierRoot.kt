package com.anfaro.courier

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.core.designsystem.components.CourierBottomNav
import com.anfaro.courier.core.designsystem.components.LocalCourierSnackbarHostState
import com.anfaro.courier.core.designsystem.components.CourierBottomNavItem
import com.anfaro.courier.core.data.util.LocationPickStore
import com.anfaro.courier.core.designsystem.components.CourierLogo
import com.anfaro.courier.core.designsystem.theme.CourierBackground
import com.anfaro.courier.core.designsystem.theme.LocalCourierThemeState
import com.anfaro.courier.core.designsystem.theme.AppMode
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens
import com.anfaro.courier.feature.admin.AdminRoute
import com.anfaro.courier.feature.admin.AdminTab
import com.anfaro.courier.feature.auth.LoginRoute
import com.anfaro.courier.feature.clusters.ClustersRoute
import com.anfaro.courier.feature.customers.CustomersRoute
import com.anfaro.courier.feature.gallery.GalleryRoute
import com.anfaro.courier.feature.home.EarningsRoute
import com.anfaro.courier.feature.home.salary.SalaryViewModel
import com.anfaro.courier.feature.home.salary.SalaryOverviewRoute
import com.anfaro.courier.feature.home.salary.SalaryHistoryRoute
import com.anfaro.courier.feature.home.salary.SalaryBreakdownRoute
import com.anfaro.courier.feature.home.HomeRoute
import com.anfaro.courier.feature.home.SearchRoute
import com.anfaro.courier.core.data.model.TimelineMapData
import com.anfaro.courier.feature.map.MapRoute
import com.anfaro.courier.feature.map.TimelineMapRoute
import com.anfaro.courier.feature.sessions.SessionsRoute
import com.anfaro.courier.feature.settings.SettingsRoute
import kotlinx.coroutines.launch

private enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
) {
    Today(R.string.nav_today, Icons.Outlined.Home),
    Deliveries(R.string.nav_sessions, Icons.Outlined.Route),
    Customers(R.string.nav_customers, Icons.Outlined.Groups),
    Earnings(com.anfaro.courier.feature.home.R.string.earnings_title, Icons.Outlined.AttachMoney),
}

private enum class EarningsTab(
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Overview(com.anfaro.courier.feature.home.R.string.nav_salary_overview, Icons.Outlined.Wallet),
    Breakdown(com.anfaro.courier.feature.home.R.string.nav_salary_breakdown, Icons.Outlined.ListAlt),
    History(com.anfaro.courier.feature.home.R.string.nav_salary_history, Icons.Outlined.History),
}

private enum class ShellOverlay {
    GALLERY, SETTINGS, MAP, SEARCH, TIMELINE_MAP,
}

@Composable
fun CourierRoot(viewModel: AppViewModel = hiltViewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize()) {
        CourierBackground(modifier = Modifier.fillMaxSize())
        AnimatedContent(
            targetState = session != null,
            transitionSpec = {
                (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                    slideInVertically(animationSpec = tween(CourierMotion.DurationLong, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                    (fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        slideOutVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) { -it / 12 })
            },
            label = "auth-state",
        ) { loggedIn ->
            if (loggedIn) {
                val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
                MainScaffold(
                    onLogout = viewModel::logout,
                    userName = session?.user?.name.orEmpty(),
                    userEmail = session?.user?.email.orEmpty(),
                    isSuperAdmin = session?.user?.role == "superadmin",
                    pendingCount = pendingCount,
                )
            } else {
                LoginRoute()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainScaffold(
    onLogout: () -> Unit,
    userName: String,
    userEmail: String,
    isSuperAdmin: Boolean,
    pendingCount: Int = 0,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Today) }
    var selectedEarningsTab by rememberSaveable { mutableStateOf(EarningsTab.Overview) }
    var selectedAdminTab by rememberSaveable { mutableStateOf(AdminTab.Overview) }
    val themeState = LocalCourierThemeState.current
    val appMode = themeState.appMode
    val salaryViewModel: SalaryViewModel = hiltViewModel()
    var customersSegment by rememberSaveable { mutableStateOf(0) }
    var overlay by rememberSaveable { mutableStateOf<ShellOverlay?>(null) }
    var pendingMapCustomerIds by remember { mutableStateOf<List<String>?>(null) }
    var pendingTimelineMap by remember { mutableStateOf<TimelineMapData?>(null) }
    // Set when Map History closes: SessionsRoute reopens the timeline
    // for the still-selected session on return.
    var pendingReopenTimeline by remember { mutableStateOf(false) }
    var pendingOpenCustomerId by remember { mutableStateOf<String?>(null) }
    var pendingOpenNewCustomer by remember { mutableStateOf(false) }
    var pendingOpenClusterId by remember { mutableStateOf<String?>(null) }
    var pendingOpenSessionId by remember { mutableStateOf<String?>(null) }
    var locationPickActive by rememberSaveable { mutableStateOf(false) }
    var sessionDetailOpen by remember { mutableStateOf(false) }
    var customerDetailOpen by remember { mutableStateOf(false) }
    var clusterDetailOpen by remember { mutableStateOf(false) }
    var adminSubOpen by remember { mutableStateOf(false) }
    var galleryEditorOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    // Set when a customer detail was opened from a cluster detail:
    // back from the customer returns to that cluster detail instead
    // of dropping on the customers list.
    var customerDetailOriginClusterId by remember { mutableStateOf<String?>(null) }
    var showAvatarMenu by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val updateViewModel: com.anfaro.courier.feature.settings.UpdateViewModel = hiltViewModel()
    val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
    // Admin mode is superadmin-only: never leave a non-superadmin
    // (e.g. after a role change) sitting in a persisted ADMIN mode.
    LaunchedEffect(appMode, isSuperAdmin) {
        if (appMode == AppMode.ADMIN && !isSuperAdmin) {
            themeState.updateAppMode(AppMode.DELIVERY)
        }
    }
    val updateScope = rememberCoroutineScope()
    val sheetPresence = remember { com.anfaro.courier.core.designsystem.components.SheetPresenceState(updateScope) }
    val updateSnackbarText = stringResource(
        R.string.update_available_snackbar,
        updateUiState.available?.version.orEmpty(),
    )
    LaunchedEffect(Unit) { updateViewModel.checkOnStartup() }
    LaunchedEffect(updateUiState.available?.tag) {
        if (updateUiState.available != null) {
            updateScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(updateSnackbarText)
            }
        }
    }
    val floatingToolbarScrollBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(
        exitDirection = FloatingToolbarExitDirection.Bottom,
    )
    // A collapsed bar must never carry over to a new destination: arriving
    // on a short, non-scrollable screen (e.g. Earnings via the Today card)
    // would leave it hidden with no scroll gesture to bring it back.
    LaunchedEffect(selectedTab, overlay, sessionDetailOpen, customerDetailOpen, clusterDetailOpen, adminSubOpen, galleryEditorOpen, searchOpen, appMode, selectedEarningsTab, selectedAdminTab) {
        if (!sessionDetailOpen && !customerDetailOpen && !clusterDetailOpen && !adminSubOpen && !galleryEditorOpen && !searchOpen) {
            runCatching { floatingToolbarScrollBehavior.state.offset = 0f }
        }
    }

    fun closeOverlay() {
        if (overlay == ShellOverlay.TIMELINE_MAP) {
            pendingReopenTimeline = true
        }
        overlay = null
        pendingMapCustomerIds = null
        showAvatarMenu = false
    }

    val predictiveBack = remember { androidx.compose.animation.core.Animatable(0f) }
    var predictiveCompleted by remember { mutableStateOf(false) }
    PredictiveBackHandler(enabled = overlay != null) { progress ->
        try {
            progress.collect { event -> predictiveBack.snapTo(event.progress) }
            predictiveCompleted = true
            closeOverlay()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            predictiveBack.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(180),
            )
            throw e
        }
    }
    LaunchedEffect(overlay) {
        if (predictiveCompleted) {
            predictiveCompleted = false
            predictiveBack.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(220),
            )
        }
    }
    PredictiveBackHandler(enabled = showAvatarMenu) { progress ->
        progress.collect { }
        showAvatarMenu = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val shellMaxWidth = maxWidth
        // Full-screen detail surfaces render their own app bar, so the
        // shell header is hidden for them (single-pane only, except
        // admin/gallery sub-screens which are always full-screen).
        // TIMELINE_MAP hides the shell header unconditionally: opening
        // the overlay disposes SessionsRoute, which reports
        // sessionDetailOpen=false on dispose, so gating on it left the
        // shell "Route Planner" bar stacked above Map History's own bar.
        val hideShellHeader = overlay == ShellOverlay.TIMELINE_MAP ||
            ((sessionDetailOpen ||
                ((customerDetailOpen || clusterDetailOpen) && shellMaxWidth < 840.dp) ||
                adminSubOpen || galleryEditorOpen || searchOpen) &&
                (overlay == null || galleryEditorOpen || searchOpen))
        val density = LocalDensity.current
        // Map is now an overlay (bottom bar hidden), so the planner only
        // needs clearance for the system navigation bar itself.
        val bottomBarInset = if (useRail) {
            0.dp
        } else {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        }
        CompositionLocalProvider(
            LocalCourierSnackbarHostState provides snackbarHostState,
            com.anfaro.courier.core.designsystem.components.LocalSheetPresence provides sheetPresence,
        ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = if (useRail) 16.dp else 84.dp,
                    ),
                )
            },
            // While the session-detail custom bar is shown, it applies its
            // own status-bar padding inside its (borderless) surface, so
            // zero the Scaffold insets to avoid counting them twice and
            // let the bar color extend behind the status bar seamlessly.
            contentWindowInsets = if (hideShellHeader) {
                WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
            } else {
                ScaffoldDefaults.contentWindowInsets
            },
            topBar = {
                if (!hideShellHeader) {
                GlassHeader(
                    appMode = appMode,
                    isSuperAdmin = isSuperAdmin,
                    onAppModeChange = { themeState.updateAppMode(it) },
                    overlay = overlay,
                    userName = userName,
                    onBack = { closeOverlay() },
                    onSearchClick = { overlay = ShellOverlay.SEARCH },
                    onGalleryClick = { overlay = ShellOverlay.GALLERY },
                    onAvatarClick = { showAvatarMenu = true },
                )
                }
            },
        ) { innerPadding ->
          Row(modifier = Modifier.padding(innerPadding)) {
            if (useRail && overlay == null) {
                com.anfaro.courier.core.designsystem.components.CourierNavigationRail(
                    items = when (appMode) {
                        AppMode.EARNINGS -> EarningsTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                            )
                        }
                        AppMode.ADMIN -> AdminTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                            )
                        }
                        AppMode.DELIVERY -> MainTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                                badgeCount = if (tab == MainTab.Today) pendingCount else 0,
                            )
                        }
                    },
                    selectedIndex = when (appMode) {
                        AppMode.EARNINGS -> selectedEarningsTab.ordinal
                        AppMode.ADMIN -> selectedAdminTab.ordinal
                        AppMode.DELIVERY -> selectedTab.ordinal
                    },
                    onSelect = { index ->
                        when (appMode) {
                            AppMode.EARNINGS -> selectedEarningsTab = EarningsTab.entries[index]
                            AppMode.ADMIN -> selectedAdminTab = AdminTab.entries[index]
                            AppMode.DELIVERY -> selectedTab = MainTab.entries[index]
                        }
                    },
                    header = {
                        CourierLogo(size = 40.dp)
                    },
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .nestedScroll(floatingToolbarScrollBehavior),
                contentAlignment = Alignment.TopCenter,
            ) {
              Box(
                  modifier = Modifier
                      .widthIn(max = 840.dp)
                      .fillMaxSize()
                      // Backdrop for the sheet scale-down: margins exposed
                      // by the scaled layer show theme surface, not the
                      // black window background.
                      .background(MaterialTheme.colorScheme.surface),
              ) {
            val destination: Any = overlay ?: when (appMode) {
                AppMode.EARNINGS -> selectedEarningsTab
                AppMode.ADMIN -> selectedAdminTab
                AppMode.DELIVERY -> selectedTab
            }
            AnimatedContent(
                targetState = destination,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Shared predictive-back language with the
                        // sessions route: scale down slightly + fade.
                        // A shown bottom sheet additionally scales the
                        // screen to 0.95 with growing rounded corners.
                        // Anchored top-center so content stays pinned
                        // under the app bar (no black gap above detail
                        // bars, no chips severed at the header line when
                        // the sheet opens); the lift happens at the
                        // bottom, where the sheet covers it. Shape/clip
                        // are continuous (radius 0 at rest) instead of
                        // toggling rectangle<->rounded mid-animation.
                        val p = predictiveBack.value
                        val sheetP = sheetPresence.progress.value
                        alpha = 1f - 0.15f * p
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        scaleX = (1f - 0.06f * p) * (1f - 0.05f * sheetP)
                        scaleY = (1f - 0.06f * p) * (1f - 0.05f * sheetP)
                        shape = RoundedRectShape(24.dp.toPx() * sheetP)
                        clip = true
                    },
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    if (from is MainTab && to is MainTab) {
                        val direction = if (to.ordinal > from.ordinal) 1 else -1
                        (fadeIn(animationSpec = tween(CourierMotion.DurationMedium, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(animationSpec = tween(340, easing = FastOutSlowInEasing)) { offset ->
                                offset / 5 * direction
                            }) togetherWith
                            (fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(animationSpec = tween(CourierMotion.DurationMedium, easing = FastOutSlowInEasing)) { offset ->
                                    -offset / 5 * direction
                                })
                    } else if (from is AdminTab && to is AdminTab) {
                        val direction = if (to.ordinal > from.ordinal) 1 else -1
                        (fadeIn(animationSpec = tween(CourierMotion.DurationMedium, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(animationSpec = tween(340, easing = FastOutSlowInEasing)) { offset ->
                                offset / 5 * direction
                            }) togetherWith
                            (fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(animationSpec = tween(CourierMotion.DurationMedium, easing = FastOutSlowInEasing)) { offset ->
                                    -offset / 5 * direction
                                })
                    } else if (predictiveCompleted) {
                        fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                    } else {
                        (fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                            slideInVertically(animationSpec = tween(CourierMotion.DurationLong, easing = FastOutSlowInEasing)) { offset ->
                                offset / 7
                            }) togetherWith
                            (fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                slideOutVertically(animationSpec = tween(CourierMotion.DurationMedium, easing = FastOutSlowInEasing)) { offset ->
                                    offset / 7
                                })
                    }
                },
                label = "shell-destination",
            ) { current ->
                Box(modifier = Modifier.fillMaxSize()) {
                    when (current) {
                        ShellOverlay.GALLERY -> GalleryRoute(
                            onGalleryEditorOpen = { galleryEditorOpen = it },
                            onClose = { closeOverlay() },
                            onOpenCustomerProfile = { customerId ->
                                pendingOpenCustomerId = customerId
                                overlay = null
                                selectedTab = MainTab.Customers
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        ShellOverlay.SETTINGS -> SettingsRoute(modifier = Modifier.fillMaxSize())
                        ShellOverlay.MAP -> MapRoute(
                            preselectedCustomerIds = pendingMapCustomerIds,
                            modifier = Modifier.fillMaxSize(),
                            bottomInset = bottomBarInset,
                            locationPickMode = locationPickActive,
                            onLocationPicked = { lat, lng ->
                                LocationPickStore.complete(lat, lng)
                                locationPickActive = false
                                overlay = null
                            },
                            onLocationPickExit = {
                                LocationPickStore.cancel()
                                locationPickActive = false
                                overlay = null
                            },
                        )
                        ShellOverlay.TIMELINE_MAP -> TimelineMapRoute(
                            data = pendingTimelineMap,
                            onBack = { closeOverlay() },
                            onOpenCustomer = { customerId ->
                                pendingOpenCustomerId = customerId
                                overlay = null
                                selectedTab = MainTab.Customers
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        ShellOverlay.SEARCH -> SearchRoute(
                            onSearchOpen = { searchOpen = it },
                            onClose = { closeOverlay() },
                            onOpenCustomer = { customerId ->
                                pendingOpenCustomerId = customerId
                                overlay = null
                                selectedTab = MainTab.Customers
                            },
                            onOpenCluster = { clusterId ->
                                pendingOpenClusterId = clusterId
                                customersSegment = 1
                                overlay = null
                                selectedTab = MainTab.Customers
                            },
                            onOpenSession = { sessionId ->
                                pendingOpenSessionId = sessionId
                                overlay = null
                                selectedTab = MainTab.Deliveries
                            },
                            onOpenStaff = {
                                overlay = null
                                themeState.updateAppMode(AppMode.ADMIN)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        MainTab.Today -> HomeRoute(
                            onOpenSessions = { selectedTab = MainTab.Deliveries },
                            onAddCustomer = {
                                pendingOpenNewCustomer = true
                                customersSegment = 0
                                selectedTab = MainTab.Customers
                            },
                            onOpenGallery = { overlay = ShellOverlay.GALLERY },
                            onOpenEarnings = { selectedTab = MainTab.Earnings },
                            onOpenCustomers = {
                                customersSegment = 0
                                selectedTab = MainTab.Customers
                            },
                            onOpenClusters = {
                                customersSegment = 1
                                selectedTab = MainTab.Customers
                            },
                            onOpenSession = { sessionId ->
                                pendingOpenSessionId = sessionId
                                selectedTab = MainTab.Deliveries
                            },
                            onOpenMap = {
                                pendingMapCustomerIds = null
                                overlay = ShellOverlay.MAP
                            },
                        )
                        MainTab.Customers -> Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            // Left behind while a customer/cluster detail
                            // is open (single-pane): the detail's own
                            // "<- Name / #id" bar is the only app bar.
                            if (!((customerDetailOpen || clusterDetailOpen) && shellMaxWidth < 840.dp)) {
                                CustomersSegmentControl(
                                    selectedIndex = customersSegment,
                                    onSelect = {
                                        customersSegment = it
                                        customerDetailOriginClusterId = null
                                    },
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (customersSegment == 0) {
                                    CustomersRoute(
                                        onCustomerDetailOpen = { customerDetailOpen = it },
                                        detailOriginClusterId = customerDetailOriginClusterId,
                                        onReturnToCluster = { clusterId ->
                                            customerDetailOriginClusterId = null
                                            pendingOpenClusterId = clusterId
                                            customersSegment = 1
                                        },
                                        openCustomerId = pendingOpenCustomerId,
                                        onOpenCustomerConsumed = { pendingOpenCustomerId = null },
                                        openNewCustomer = pendingOpenNewCustomer,
                                        onOpenNewCustomerConsumed = { pendingOpenNewCustomer = false },
                                        onPickLocationOnMap = {
                                            locationPickActive = true
                                            overlay = ShellOverlay.MAP
                                        },
                                        onOpenRoutePlanner = {
                                            pendingMapCustomerIds = null
                                            overlay = ShellOverlay.MAP
                                        },
                                        onOpenCluster = { clusterId ->
                                            pendingOpenClusterId = clusterId
                                            customersSegment = 1
                                        },
                                        onOpenSession = { sessionId ->
                                            pendingOpenSessionId = sessionId
                                            selectedTab = MainTab.Deliveries
                                        },
                                    )
                                } else {
                                    ClustersRoute(
                                        onClusterDetailOpen = { clusterDetailOpen = it },
                                        openClusterId = pendingOpenClusterId,
                                        onOpenClusterConsumed = { pendingOpenClusterId = null },
                                        onOpenCustomer = { customerId, originClusterId ->
                                            customerDetailOriginClusterId = originClusterId
                                            pendingOpenCustomerId = customerId
                                            customersSegment = 0
                                        },
                                    )
                                }
                            }
                        }
                        MainTab.Deliveries -> SessionsRoute(
                            onOpenTimelineMap = { mapData ->
                                pendingTimelineMap = mapData
                                overlay = ShellOverlay.TIMELINE_MAP
                            },
                            reopenTimeline = pendingReopenTimeline,
                            onReopenTimelineConsumed = { pendingReopenTimeline = false },
                            onSessionDetailOpen = { sessionDetailOpen = it },
                            onOpenSearch = { overlay = ShellOverlay.SEARCH },
                            onOpenCustomer = { customerId ->
                                pendingOpenCustomerId = customerId
                                selectedTab = MainTab.Customers
                            },
                            onOpenMap = { customerIds ->
                                pendingMapCustomerIds = customerIds
                                overlay = ShellOverlay.MAP
                            },
                            openSessionId = pendingOpenSessionId,
                            onOpenSessionConsumed = { pendingOpenSessionId = null },
                        )
                        EarningsTab.Overview -> SalaryOverviewRoute(
                            viewModel = salaryViewModel,
                            onOpenBreakdown = { selectedEarningsTab = EarningsTab.Breakdown },
                        )
                        EarningsTab.Breakdown -> SalaryBreakdownRoute(
                            viewModel = salaryViewModel,
                            onOpenSession = { sessionId ->
                                themeState.updateAppMode(AppMode.DELIVERY)
                                pendingOpenSessionId = sessionId
                                selectedTab = MainTab.Deliveries
                            },
                        )
                        EarningsTab.History -> SalaryHistoryRoute(
                            viewModel = salaryViewModel,
                            onSelectPeriod = { period ->
                                salaryViewModel.selectPeriod(period)
                                selectedEarningsTab = EarningsTab.Breakdown
                            },
                        )
                        MainTab.Earnings -> EarningsRoute(modifier = Modifier.fillMaxSize())
                        AdminTab.Overview, AdminTab.Users, AdminTab.Database,
                        AdminTab.Logs, AdminTab.Data -> AdminRoute(
                            onSubScreenOpen = { adminSubOpen = it },
                            // Use the AnimatedContent-captured tab, not live
                            // state: the outgoing page must keep rendering its
                            // own tab until its exit animation finishes,
                            // otherwise both pages show the new tab and the
                            // transition reads as a double animation.
                            tab = current as AdminTab,
                            onSelectTab = { selectedAdminTab = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                        else -> HomeRoute()
                    }
                }
              }
            }
          }
        }
        }
        if (overlay == null && !useRail && !sessionDetailOpen && !customerDetailOpen && !clusterDetailOpen && !adminSubOpen && !galleryEditorOpen && !searchOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                CourierBottomNav(
                    items = when (appMode) {
                        AppMode.EARNINGS -> EarningsTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                            )
                        }
                        AppMode.ADMIN -> AdminTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                            )
                        }
                        AppMode.DELIVERY -> MainTab.entries.map { tab ->
                            CourierBottomNavItem(
                                label = stringResource(tab.labelRes),
                                icon = tab.icon,
                                badgeCount = if (tab == MainTab.Today) pendingCount else 0,
                            )
                        }
                    },
                    selectedIndex = when (appMode) {
                        AppMode.EARNINGS -> selectedEarningsTab.ordinal
                        AppMode.ADMIN -> selectedAdminTab.ordinal
                        AppMode.DELIVERY -> selectedTab.ordinal
                    },
                    onSelect = { index ->
                        when (appMode) {
                            AppMode.EARNINGS -> selectedEarningsTab = EarningsTab.entries[index]
                            AppMode.ADMIN -> selectedAdminTab = AdminTab.entries[index]
                            AppMode.DELIVERY -> selectedTab = MainTab.entries[index]
                        }
                    },
                    scrollBehavior = floatingToolbarScrollBehavior,
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                )
            }
        }
        } // snackbar provider
      }

        AvatarMenuOverlay(
            visible = showAvatarMenu,
            userName = userName,
            userEmail = userEmail,
            onDismiss = { showAvatarMenu = false },
            onGallery = {
                showAvatarMenu = false
                overlay = ShellOverlay.GALLERY
            },
            onSettings = {
                showAvatarMenu = false
                overlay = ShellOverlay.SETTINGS
            },
            onLogout = {
                showAvatarMenu = false
                onLogout()
            },
        )
    }
}

@Composable
private fun CustomersSegmentControl(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalCourierTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                stringResource(R.string.customers_segment_customers) to 0,
                stringResource(R.string.customers_segment_clusters) to 1,
            ).forEach { (label, index) ->
                val selected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            tokens.textSecondary
                        },
                    )
                }
            }
        }
    }
}

/** Rounded-rect outline with a progress-driven corner radius (sheet scale-down). */
private class RoundedRectShape(private val radiusPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(Offset.Zero, size), CornerRadius(radiusPx, radiusPx)))
}

@Composable
private fun GlassHeader(
    appMode: AppMode = AppMode.DELIVERY,
    isSuperAdmin: Boolean = false,
    onAppModeChange: (AppMode) -> Unit = {},
    overlay: ShellOverlay?,
    userName: String,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onAvatarClick: () -> Unit,
) {
    val tokens = LocalCourierTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val showWordmark = maxWidth >= 600.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (overlay != null) {
                    // 36dp disc inside a 48dp touch target: the Surface had no
                    // size of its own before, so it wrapped
                    // the min-48 IconButton and rendered oversized.
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = tokens.textSecondary,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronLeft,
                                    contentDescription = stringResource(R.string.cd_map_back),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(overlay.titleRes()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CourierLogo()
                    if (showWordmark) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = tokens.textPrimary,
                        )
                    }
                    // Mode selector (Delivery / Earnings)
                    var modeMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.clickable { modeMenuExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = when (appMode) {
                                        AppMode.EARNINGS -> Icons.Outlined.Wallet
                                        AppMode.ADMIN -> Icons.Outlined.AdminPanelSettings
                                        AppMode.DELIVERY -> Icons.Outlined.LocalShipping
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(
                                        when (appMode) {
                                            AppMode.EARNINGS -> R.string.mode_earnings
                                            AppMode.ADMIN -> R.string.mode_admin
                                            AppMode.DELIVERY -> R.string.mode_delivery
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = modeMenuExpanded,
                            onDismissRequest = { modeMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.mode_delivery)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.LocalShipping, contentDescription = null)
                                },
                                onClick = {
                                    modeMenuExpanded = false
                                    onAppModeChange(AppMode.DELIVERY)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.mode_earnings)) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Wallet, contentDescription = null)
                                },
                                onClick = {
                                    modeMenuExpanded = false
                                    onAppModeChange(AppMode.EARNINGS)
                                },
                            )
                            if (isSuperAdmin) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.mode_admin)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null)
                                    },
                                    onClick = {
                                        modeMenuExpanded = false
                                        onAppModeChange(AppMode.ADMIN)
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.cd_open_search),
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onGalleryClick) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_open_gallery),
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Avatar (always visible, like the web header): 36dp disc
                // inside a 48dp touch target.
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAvatarClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = userName.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.cardBorder.copy(alpha = 0.5f)),
        )
    }
}

private fun ShellOverlay.titleRes(): Int = when (this) {
    ShellOverlay.GALLERY -> R.string.nav_gallery
    ShellOverlay.SETTINGS -> R.string.nav_settings
    ShellOverlay.MAP -> R.string.nav_map
    ShellOverlay.TIMELINE_MAP -> R.string.nav_map
    ShellOverlay.SEARCH -> com.anfaro.courier.feature.home.R.string.search_title
}

@Composable
private fun AvatarMenuOverlay(
    visible: Boolean,
    userName: String,
    userEmail: String,
    onDismiss: () -> Unit,
    onGallery: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    val tokens = LocalCourierTokens.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = 0.8f,
                stiffness = androidx.compose.animation.core.Spring.StiffnessHigh,
            ),
            initialScale = 0.92f,
        ),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.08f))
                    .clickable(onClick = onDismiss),
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 104.dp, end = 16.dp)
                    .width(288.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = tokens.textPrimary,
                border = androidx.compose.foundation.BorderStroke(1.dp, tokens.cardBorder),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = tokens.surfaceHover.copy(alpha = 0.5f),
                        contentColor = tokens.textPrimary,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            tokens.cardBorder.copy(alpha = 0.5f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Text(
                                text = userName.ifBlank { "User" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    AvatarMenuItem(
                        label = stringResource(R.string.nav_gallery),
                        icon = Icons.Outlined.Home,
                        iconBg = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onGallery,
                    )
                    AvatarMenuItem(
                        label = stringResource(R.string.nav_settings),
                        icon = Icons.Outlined.Settings,
                        iconBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onSettings,
                    )
                    AvatarMenuItem(
                        label = stringResource(R.string.cd_logout),
                        icon = Icons.Outlined.Logout,
                        iconBg = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        iconTint = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        onClick = onLogout,
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarMenuItem(
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    textColor: Color? = null,
    onClick: () -> Unit,
) {
    val tokens = LocalCourierTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            color = iconBg,
            contentColor = iconTint,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(17.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = textColor ?: tokens.textPrimary,
        )
    }
}
