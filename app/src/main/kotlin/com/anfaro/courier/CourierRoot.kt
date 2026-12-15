package com.anfaro.courier

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anfaro.courier.feature.admin.AdminRoute
import com.anfaro.courier.feature.auth.LoginRoute
import com.anfaro.courier.feature.clusters.ClustersRoute
import com.anfaro.courier.feature.customers.CustomersRoute
import com.anfaro.courier.feature.gallery.GalleryRoute
import com.anfaro.courier.feature.home.HomeRoute
import com.anfaro.courier.feature.map.MapRoute
import com.anfaro.courier.feature.sessions.SessionsRoute
import com.anfaro.courier.feature.settings.SettingsRoute

private enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
) {
    Home(R.string.nav_home, Icons.Outlined.Home),
    Customers(R.string.nav_customers, Icons.Outlined.Groups),
    Sessions(R.string.nav_sessions, Icons.Outlined.Route),
    Clusters(R.string.nav_clusters, Icons.Outlined.Hub),
    Settings(R.string.nav_settings, Icons.Outlined.Settings),
}

@Composable
fun CourierRoot(viewModel: AppViewModel = hiltViewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    Crossfade(targetState = session != null, label = "auth-state") { loggedIn ->
        if (loggedIn) {
            MainScaffold(
                onLogout = viewModel::logout,
                isSuperAdmin = session?.user?.role == "superadmin",
            )
        } else {
            LoginRoute()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    onLogout: () -> Unit,
    isSuperAdmin: Boolean,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.Home) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    var pendingMapCustomerIds by remember { mutableStateOf<List<String>?>(null) }
    var showGallery by rememberSaveable { mutableStateOf(false) }
    var pendingGalleryCustomerId by remember { mutableStateOf<String?>(null) }
    var showAdmin by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showMap) {
        showMap = false
        pendingMapCustomerIds = null
    }
    BackHandler(enabled = showGallery) {
        showGallery = false
    }
    BackHandler(enabled = showAdmin) {
        showAdmin = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = when {
                            showMap -> stringResource(R.string.nav_map)
                            showGallery -> stringResource(R.string.nav_gallery)
                            showAdmin -> stringResource(R.string.nav_admin)
                            selectedTab == MainTab.Home -> stringResource(R.string.app_name)
                            else -> stringResource(selectedTab.labelRes)
                        },
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                navigationIcon = {
                    if (showMap || showGallery || showAdmin) {
                        IconButton(
                            onClick = {
                                showMap = false
                                showGallery = false
                                showAdmin = false
                                pendingMapCustomerIds = null
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_map_back),
                            )
                        }
                    }
                },
                actions = {
                    if (!showMap && !showGallery && !showAdmin) {
                        IconButton(
                            onClick = {
                                pendingMapCustomerIds = null
                                showMap = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = stringResource(R.string.cd_open_map),
                            )
                        }
                        IconButton(
                            onClick = { showGallery = true },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_open_gallery),
                            )
                        }
                        if (isSuperAdmin) {
                            IconButton(
                                onClick = { showAdmin = true },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = stringResource(R.string.cd_open_admin),
                                )
                            }
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.Outlined.Logout,
                            contentDescription = stringResource(R.string.cd_logout),
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (!showMap && !showGallery && !showAdmin) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = stringResource(tab.labelRes),
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (showMap) {
                MapRoute(
                    preselectedCustomerIds = pendingMapCustomerIds,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (showGallery) {
                GalleryRoute(
                    onOpenCustomerProfile = { customerId ->
                        pendingGalleryCustomerId = customerId
                        showGallery = false
                        selectedTab = MainTab.Customers
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (showAdmin) {
                AdminRoute(modifier = Modifier.fillMaxSize())
            } else {
                when (selectedTab) {
                    MainTab.Home -> HomeRoute()
                    MainTab.Customers -> CustomersRoute(
                        openCustomerId = pendingGalleryCustomerId,
                        onOpenCustomerConsumed = { pendingGalleryCustomerId = null },
                    )
                    MainTab.Sessions -> SessionsRoute(
                        onOpenMap = { customerIds ->
                            pendingMapCustomerIds = customerIds
                            showMap = true
                        },
                    )
                    MainTab.Clusters -> ClustersRoute()
                    MainTab.Settings -> SettingsRoute()
                }
            }
        }
    }
}
