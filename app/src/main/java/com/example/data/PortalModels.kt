package com.example.data

enum class PortalCategory {
    PRIMARY,
    CLOUD_NODE,
}

data class MatejPortal(
    val id: String,
    val host: String,
    val title: String,
    val regionLabel: String,
    val shortBadge: String,
    val category: PortalCategory,
    val description: String,
) {
    val url: String get() = "https://$host"
}

object MatejPortals {
    val ALL: List<MatejPortal> = listOf(
        MatejPortal(
            id = "matejmail.com",
            host = "matejmail.com",
            title = "MatejMail Global",
            regionLabel = "Global (.com)",
            shortBadge = ".COM",
            category = PortalCategory.PRIMARY,
            description = "Primary global MatejMail web portal",
        ),
        MatejPortal(
            id = "matejmail.uk",
            host = "matejmail.uk",
            title = "MatejMail UK",
            regionLabel = "United Kingdom (.uk)",
            shortBadge = ".UK",
            category = PortalCategory.PRIMARY,
            description = "United Kingdom regional MatejMail gateway",
        ),
        MatejPortal(
            id = "matejmail.co",
            host = "matejmail.co",
            title = "MatejMail Co",
            regionLabel = "International (.co)",
            shortBadge = ".CO",
            category = PortalCategory.PRIMARY,
            description = "International short-domain MatejMail portal",
        ),
        MatejPortal(
            id = "matejmail1.web.app",
            host = "matejmail1.web.app",
            title = "MatejMail Cloud 1",
            regionLabel = "Web App Node",
            shortBadge = "W1",
            category = PortalCategory.CLOUD_NODE,
            description = "Primary Firebase Web Hosting endpoint",
        ),
        MatejPortal(
            id = "matejmail1.firebaseapp.com",
            host = "matejmail1.firebaseapp.com",
            title = "MatejMail Firebase 1",
            regionLabel = "Firebase Node 1",
            shortBadge = "FB1",
            category = PortalCategory.CLOUD_NODE,
            description = "Alternate Firebase Hosting origin for node 1",
        ),
        MatejPortal(
            id = "matejmaileu.web.app",
            host = "matejmaileu.web.app",
            title = "MatejMail EU Web",
            regionLabel = "Europe (EU)",
            shortBadge = "EU",
            category = PortalCategory.CLOUD_NODE,
            description = "European Union Firebase Web Hosting portal",
        ),
        MatejPortal(
            id = "matejmaileu.firebaseapp.com",
            host = "matejmaileu.firebaseapp.com",
            title = "MatejMail EU Firebase",
            regionLabel = "Europe Firebase",
            shortBadge = "EUF",
            category = PortalCategory.CLOUD_NODE,
            description = "European Union Firebase Hosting origin",
        ),
    )

    val DEFAULT: MatejPortal = ALL.first()

    fun findById(id: String?): MatejPortal =
        ALL.firstOrNull { it.id == id } ?: DEFAULT

    fun findByHost(rawHost: String?): MatejPortal? {
        if (rawHost.isNullOrBlank()) return null
        val normalized = rawHost.lowercase().removePrefix("www.")
        return ALL.firstOrNull { it.host == normalized }
    }

    fun isMatejMailHost(rawHost: String?): Boolean = findByHost(rawHost) != null
}

sealed interface PortalHealthState {
    data object Idle : PortalHealthState
    data object Checking : PortalHealthState
    data class Reachable(val httpCode: Int, val latencyMs: Long) : PortalHealthState
    data class Unreachable(val reason: String) : PortalHealthState
}

data class SavedBookmark(
    val url: String,
    val title: String,
    val host: String,
    val savedAtMillis: Long,
)

data class RecentVisit(
    val url: String,
    val title: String,
    val host: String,
    val visitedAtMillis: Long,
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AppPreferences(
    val defaultPortalId: String = MatejPortals.DEFAULT.id,
    val autoOpenDefaultOnLaunch: Boolean = false,
    val desktopMode: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val bookmarks: List<SavedBookmark> = emptyList(),
    val recentVisits: List<RecentVisit> = emptyList(),
)
