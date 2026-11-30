package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.MatejPortal
import com.example.data.MatejPortals
import com.example.data.PortalHealthChecker
import com.example.data.PortalHealthState
import com.example.data.PortalPreferencesRepository
import com.example.data.ThemePreference
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    HUB,
    BROWSER,
    SAVED,
    SETTINGS,
}

data class BrowserSessionState(
    val activePortal: MatejPortal = MatejPortals.DEFAULT,
    val targetUrl: String = MatejPortals.DEFAULT.url,
    val navigationNonce: Long = 0L,
    val currentUrl: String = MatejPortals.DEFAULT.url,
    val currentTitle: String = MatejPortals.DEFAULT.title,
    val loadingProgress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val errorMessage: String? = null,
)

data class MatejMailUiState(
    val destination: AppDestination = AppDestination.HUB,
    val searchQuery: String = "",
    val portals: List<MatejPortal> = MatejPortals.ALL,
    val healthById: Map<String, PortalHealthState> = MatejPortals.ALL.associate { it.id to PortalHealthState.Idle },
    val isCheckingAll: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val browser: BrowserSessionState = BrowserSessionState(),
)

class MatejMailViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PortalPreferencesRepository(application.applicationContext)
    private val healthChecker = PortalHealthChecker()

    private val destinationFlow = MutableStateFlow(AppDestination.HUB)
    private val searchQueryFlow = MutableStateFlow("")
    private val healthMapFlow = MutableStateFlow<Map<String, PortalHealthState>>(
        MatejPortals.ALL.associate { it.id to PortalHealthState.Idle },
    )
    private val isCheckingAllFlow = MutableStateFlow(false)
    private val browserStateFlow = MutableStateFlow(BrowserSessionState())

    val uiState: StateFlow<MatejMailUiState> = combine(
        destinationFlow,
        searchQueryFlow,
        healthMapFlow,
        isCheckingAllFlow,
        repository.preferencesFlow,
        browserStateFlow,
    ) { values ->
        val destination = values[0] as AppDestination
        val query = values[1] as String
        @Suppress("UNCHECKED_CAST")
        val healthMap = values[2] as Map<String, PortalHealthState>
        val checkingAll = values[3] as Boolean
        val prefs = values[4] as AppPreferences
        val browser = values[5] as BrowserSessionState

        MatejMailUiState(
            destination = destination,
            searchQuery = query,
            portals = MatejPortals.ALL,
            healthById = healthMap,
            isCheckingAll = checkingAll,
            preferences = prefs,
            browser = browser,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatejMailUiState(),
    )

    init {
        viewModelScope.launch {
            val initialPrefs = repository.preferencesFlow.first()
            val defaultPortal = MatejPortals.findById(initialPrefs.defaultPortalId)
            browserStateFlow.update {
                it.copy(
                    activePortal = defaultPortal,
                    targetUrl = defaultPortal.url,
                    currentUrl = defaultPortal.url,
                    currentTitle = defaultPortal.title,
                    navigationNonce = System.nanoTime(),
                )
            }
            if (initialPrefs.autoOpenDefaultOnLaunch && destinationFlow.value == AppDestination.HUB) {
                destinationFlow.value = AppDestination.BROWSER
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        destinationFlow.value = destination
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun openPortal(portal: MatejPortal) {
        openUrl(portal.url, portal)
    }

    fun openUrl(rawUrl: String, explicitPortal: MatejPortal? = null) {
        val parsedUri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val portal = explicitPortal
            ?: MatejPortals.findByHost(parsedUri?.host)
            ?: browserStateFlow.value.activePortal

        browserStateFlow.update {
            it.copy(
                activePortal = portal,
                targetUrl = rawUrl,
                currentUrl = rawUrl,
                currentTitle = portal.title,
                navigationNonce = System.nanoTime(),
                errorMessage = null,
            )
        }
        destinationFlow.value = AppDestination.BROWSER
    }

    fun handleIncomingUri(uri: Uri?) {
        if (uri == null) return
        val scheme = uri.scheme?.lowercase()
        if (scheme == "https" || scheme == "http") {
            val matchedPortal = MatejPortals.findByHost(uri.host)
            if (matchedPortal != null) {
                openUrl(uri.toString(), matchedPortal)
            }
        }
    }

    fun onWebPageStarted(url: String) {
        val matchedPortal = runCatching { Uri.parse(url).host }.getOrNull()?.let { MatejPortals.findByHost(it) }
        browserStateFlow.update { current ->
            current.copy(
                activePortal = matchedPortal ?: current.activePortal,
                currentUrl = url,
                isLoading = true,
                errorMessage = null,
            )
        }
    }

    fun onWebProgressChanged(progress: Int) {
        browserStateFlow.update { current ->
            current.copy(
                loadingProgress = progress,
                isLoading = progress in 1..99,
            )
        }
    }

    fun onWebTitleChanged(title: String) {
        if (title.isBlank()) return
        browserStateFlow.update { current ->
            current.copy(currentTitle = title)
        }
    }

    fun onWebNavigationUpdated(
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val host = runCatching { Uri.parse(url).host }.getOrNull().orEmpty()
        val matchedPortal = MatejPortals.findByHost(host)
        browserStateFlow.update { current ->
            current.copy(
                activePortal = matchedPortal ?: current.activePortal,
                currentUrl = url.ifBlank { current.currentUrl },
                currentTitle = title.ifBlank { current.currentTitle },
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isLoading = false,
            )
        }
        if (url.startsWith("https://") || url.startsWith("http://")) {
            viewModelScope.launch {
                repository.recordRecentVisit(
                    url = url,
                    title = title.ifBlank { host },
                    host = host,
                )
            }
        }
    }

    fun onWebError(message: String) {
        browserStateFlow.update { current ->
            current.copy(
                isLoading = false,
                errorMessage = message,
            )
        }
    }

    fun clearWebError() {
        browserStateFlow.update { it.copy(errorMessage = null) }
    }

    fun checkAllPortalsHealth() {
        if (isCheckingAllFlow.value) return
        viewModelScope.launch {
            isCheckingAllFlow.value = true
            healthMapFlow.value = MatejPortals.ALL.associate { it.id to PortalHealthState.Checking }
            val results = MatejPortals.ALL.map { portal ->
                async {
                    portal.id to healthChecker.checkPortal(portal)
                }
            }.awaitAll()
            healthMapFlow.value = results.toMap()
            isCheckingAllFlow.value = false
        }
    }

    fun checkSinglePortalHealth(portal: MatejPortal) {
        viewModelScope.launch {
            healthMapFlow.update { it + (portal.id to PortalHealthState.Checking) }
            val result = healthChecker.checkPortal(portal)
            healthMapFlow.update { it + (portal.id to result) }
        }
    }

    fun setDefaultPortal(portalId: String) {
        viewModelScope.launch {
            repository.setDefaultPortal(portalId)
        }
    }

    fun setAutoOpenDefault(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoOpenDefault(enabled)
        }
    }

    fun setDesktopMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDesktopMode(enabled)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    suspend fun toggleCurrentBookmark(): Boolean {
        val browser = browserStateFlow.value
        val host = runCatching { Uri.parse(browser.currentUrl).host }.getOrNull()
            ?: browser.activePortal.host
        return repository.toggleBookmark(
            url = browser.currentUrl,
            title = browser.currentTitle,
            host = host,
        )
    }

    fun removeBookmark(url: String) {
        viewModelScope.launch {
            repository.removeBookmark(url)
        }
    }

    fun clearRecentVisits() {
        viewModelScope.launch {
            repository.clearRecentVisits()
        }
    }
}
