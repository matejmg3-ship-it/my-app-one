package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.matejMailDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "matejmail_preferences"
)

class PortalPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_PORTAL_ID = stringPreferencesKey("default_portal_id")
        val AUTO_OPEN_DEFAULT = booleanPreferencesKey("auto_open_default")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val RECENT_VISITS_JSON = stringPreferencesKey("recent_visits_json")
    }

    val preferencesFlow: Flow<AppPreferences> = context.matejMailDataStore.data.map { prefs ->
        val defaultId = prefs[Keys.DEFAULT_PORTAL_ID] ?: MatejPortals.DEFAULT.id
        val autoOpen = prefs[Keys.AUTO_OPEN_DEFAULT] ?: false
        val desktopMode = prefs[Keys.DESKTOP_MODE] ?: false
        val themeName = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
        val themePref = runCatching { ThemePreference.valueOf(themeName) }
            .getOrDefault(ThemePreference.SYSTEM)
        val bookmarks = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON])
        val recents = decodeRecents(prefs[Keys.RECENT_VISITS_JSON])

        AppPreferences(
            defaultPortalId = MatejPortals.findById(defaultId).id,
            autoOpenDefaultOnLaunch = autoOpen,
            desktopMode = desktopMode,
            themePreference = themePref,
            bookmarks = bookmarks,
            recentVisits = recents,
        )
    }

    suspend fun setDefaultPortal(portalId: String) {
        context.matejMailDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_PORTAL_ID] = portalId
        }
    }

    suspend fun setAutoOpenDefault(enabled: Boolean) {
        context.matejMailDataStore.edit { prefs ->
            prefs[Keys.AUTO_OPEN_DEFAULT] = enabled
        }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.matejMailDataStore.edit { prefs ->
            prefs[Keys.DESKTOP_MODE] = enabled
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.matejMailDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = theme.name
        }
    }

    suspend fun toggleBookmark(url: String, title: String, host: String): Boolean {
        var added = false
        context.matejMailDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON]).toMutableList()
            val existingIndex = current.indexOfFirst { it.url == url }
            if (existingIndex >= 0) {
                current.removeAt(existingIndex)
                added = false
            } else {
                current.add(
                    0,
                    SavedBookmark(
                        url = url,
                        title = title.ifBlank { host },
                        host = host,
                        savedAtMillis = System.currentTimeMillis(),
                    ),
                )
                added = true
            }
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(current)
        }
        return added
    }

    suspend fun removeBookmark(url: String) {
        context.matejMailDataStore.edit { prefs ->
            val current = decodeBookmarks(prefs[Keys.BOOKMARKS_JSON])
                .filterNot { it.url == url }
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(current)
        }
    }

    suspend fun recordRecentVisit(url: String, title: String, host: String) {
        if (url.isBlank() || url == "about:blank") return
        context.matejMailDataStore.edit { prefs ->
            val current = decodeRecents(prefs[Keys.RECENT_VISITS_JSON])
                .filterNot { it.url == url }
                .toMutableList()
            current.add(
                0,
                RecentVisit(
                    url = url,
                    title = title.ifBlank { host },
                    host = host,
                    visitedAtMillis = System.currentTimeMillis(),
                ),
            )
            prefs[Keys.RECENT_VISITS_JSON] = encodeRecents(current.take(15))
        }
    }

    suspend fun clearRecentVisits() {
        context.matejMailDataStore.edit { prefs ->
            prefs[Keys.RECENT_VISITS_JSON] = "[]"
        }
    }

    private fun encodeBookmarks(list: List<SavedBookmark>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("host", item.host)
                    put("savedAtMillis", item.savedAtMillis)
                },
            )
        }
        return array.toString()
    }

    private fun decodeBookmarks(raw: String?): List<SavedBookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            SavedBookmark(
                                url = url,
                                title = obj.optString("title", url),
                                host = obj.optString("host", ""),
                                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRecents(list: List<RecentVisit>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("host", item.host)
                    put("visitedAtMillis", item.visitedAtMillis)
                },
            )
        }
        return array.toString()
    }

    private fun decodeRecents(raw: String?): List<RecentVisit> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            RecentVisit(
                                url = url,
                                title = obj.optString("title", url),
                                host = obj.optString("host", ""),
                                visitedAtMillis = obj.optLong("visitedAtMillis", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
