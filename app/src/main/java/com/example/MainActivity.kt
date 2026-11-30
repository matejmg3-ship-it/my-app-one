package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemePreference
import com.example.ui.AppDestination
import com.example.ui.MatejMailViewModel
import com.example.ui.components.WebViewController
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MatejMailTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MatejMailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingUri(intent?.data)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.preferences.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            MatejMailTheme(darkTheme = darkTheme) {
                MatejMailApp(
                    viewModel = viewModel,
                    uiState = uiState,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingUri(intent.data)
    }
}

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
private fun MatejMailApp(
    viewModel: MatejMailViewModel,
    uiState: com.example.ui.MatejMailUiState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val webViewController = remember { WebViewController() }

    val navItems = remember {
        listOf(
            NavItem(
                destination = AppDestination.HUB,
                labelRes = R.string.nav_hub,
                selectedIcon = Icons.Filled.GridView,
                unselectedIcon = Icons.Outlined.GridView,
                testTag = "nav_hub",
            ),
            NavItem(
                destination = AppDestination.BROWSER,
                labelRes = R.string.nav_browser,
                selectedIcon = Icons.Filled.Language,
                unselectedIcon = Icons.Outlined.Language,
                testTag = "nav_browser",
            ),
            NavItem(
                destination = AppDestination.SAVED,
                labelRes = R.string.nav_saved,
                selectedIcon = Icons.Filled.Bookmark,
                unselectedIcon = Icons.Outlined.BookmarkBorder,
                testTag = "nav_saved",
            ),
            NavItem(
                destination = AppDestination.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings",
            ),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.destination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.destination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Keep BrowserScreen mounted so the WebView session survives tab switches.
                    BrowserScreen(
                        uiState = uiState,
                        webViewController = webViewController,
                        isActive = uiState.destination == AppDestination.BROWSER,
                        onBackToHub = { viewModel.navigateTo(AppDestination.HUB) },
                        onSwitchPortal = { viewModel.openPortal(it) },
                        onToggleBookmark = {
                            scope.launch {
                                val added = viewModel.toggleCurrentBookmark()
                                val msg = context.getString(
                                    if (added) R.string.browser_bookmark_saved else R.string.browser_bookmark_removed,
                                )
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        onToggleDesktopMode = { viewModel.setDesktopMode(it) },
                        onPageStarted = viewModel::onWebPageStarted,
                        onProgressChanged = viewModel::onWebProgressChanged,
                        onTitleChanged = viewModel::onWebTitleChanged,
                        onNavigationUpdated = viewModel::onWebNavigationUpdated,
                        onError = viewModel::onWebError,
                        onClearError = viewModel::clearWebError,
                    )

                    when (uiState.destination) {
                        AppDestination.HUB -> {
                            HubScreen(
                                uiState = uiState,
                                onOpenPortal = viewModel::openPortal,
                                onSetDefaultPortal = viewModel::setDefaultPortal,
                                onCheckAllHealth = viewModel::checkAllPortalsHealth,
                                onCheckSingleHealth = viewModel::checkSinglePortalHealth,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                            )
                        }
                        AppDestination.SAVED -> {
                            SavedScreen(
                                uiState = uiState,
                                onOpenUrl = { viewModel.openUrl(it) },
                                onRemoveBookmark = viewModel::removeBookmark,
                                onClearRecent = viewModel::clearRecentVisits,
                                onBackToHub = { viewModel.navigateTo(AppDestination.HUB) },
                            )
                        }
                        AppDestination.SETTINGS -> {
                            SettingsScreen(
                                uiState = uiState,
                                onSetDefaultPortal = viewModel::setDefaultPortal,
                                onSetAutoOpenDefault = viewModel::setAutoOpenDefault,
                                onSetDesktopMode = viewModel::setDesktopMode,
                                onSetThemePreference = viewModel::setThemePreference,
                                onClearWebCache = {
                                    webViewController.clearBrowsingData()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.settings_clear_cache_done),
                                        )
                                    }
                                },
                                onOpenPortal = viewModel::openPortal,
                                onBackToHub = { viewModel.navigateTo(AppDestination.HUB) },
                            )
                        }
                        AppDestination.BROWSER -> Unit
                    }
                }
            }
        }
    }
}
