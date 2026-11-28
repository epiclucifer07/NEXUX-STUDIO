package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CustomShortcut
import com.example.model.StudioSettings
import com.example.model.StudioTab
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_studio_prefs")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SIMPLE_MODE = booleanPreferencesKey("simple_mode")
        val AUTOSAVE = booleanPreferencesKey("autosave")
        val LOCAL_AI = booleanPreferencesKey("local_ai")
        val PERFORMANCE = stringPreferencesKey("performance")
        val DEFAULT_FOLDER = stringPreferencesKey("default_folder")
        val PINNED_TABS = stringPreferencesKey("pinned_tabs")
        val HIDDEN_TABS = stringPreferencesKey("hidden_tabs")
        val TAB_ORDER = stringPreferencesKey("tab_order")
        val FAVORITE_TOOLS = stringPreferencesKey("favorite_tools")
        val SHORTCUTS = stringPreferencesKey("shortcuts_json")
        val SEEDED = booleanPreferencesKey("workspace_seeded_v1")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val defaultOrder = StudioTab.entries.map { it.id }
        val order = prefs[Keys.TAB_ORDER]?.split(",")?.filter { it.isNotBlank() }
            ?.let { saved -> (saved + defaultOrder).distinct() }
            ?: defaultOrder

        val pinned = prefs[Keys.PINNED_TABS]?.split(",")?.filter { it.isNotBlank() }
            ?: defaultOrder

        val hidden = prefs[Keys.HIDDEN_TABS]?.split(",")?.filter { it.isNotBlank() }
            ?: emptyList()

        val favTools = prefs[Keys.FAVORITE_TOOLS]?.split(",")?.filter { it.isNotBlank() }
            ?: listOf("img_compress", "pdf_merge", "qr_gen", "word_count")

        val shortcuts = parseShortcuts(prefs[Keys.SHORTCUTS])

        StudioSettings(
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name)
            }.getOrDefault(AppThemeMode.LIGHT),
            isSimpleMode = prefs[Keys.SIMPLE_MODE] ?: true,
            autosaveEnabled = prefs[Keys.AUTOSAVE] ?: true,
            localAiEnabled = prefs[Keys.LOCAL_AI] ?: true,
            performanceMode = prefs[Keys.PERFORMANCE] ?: "Balanced",
            defaultFolder = prefs[Keys.DEFAULT_FOLDER] ?: "Workspace",
            pinnedTabs = pinned,
            hiddenTabs = hidden,
            tabOrder = order,
            favoriteTools = favTools,
            shortcuts = shortcuts
        )
    }

    val isSeededFlow: Flow<Boolean> = context.studioDataStore.data.map { it[Keys.SEEDED] ?: false }

    suspend fun markSeeded() {
        context.studioDataStore.edit { it[Keys.SEEDED] = true }
    }

    suspend fun updateTheme(mode: AppThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSimpleMode(simple: Boolean) {
        context.studioDataStore.edit { it[Keys.SIMPLE_MODE] = simple }
    }

    suspend fun setAutosave(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTOSAVE] = enabled }
    }

    suspend fun setLocalAi(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.LOCAL_AI] = enabled }
    }

    suspend fun setPerformanceMode(mode: String) {
        context.studioDataStore.edit { it[Keys.PERFORMANCE] = mode }
    }

    suspend fun setDefaultFolder(folder: String) {
        context.studioDataStore.edit { it[Keys.DEFAULT_FOLDER] = folder }
    }

    suspend fun updateSidebarCustomization(
        tabOrder: List<String>,
        pinnedTabs: List<String>,
        hiddenTabs: List<String>
    ) {
        context.studioDataStore.edit {
            it[Keys.TAB_ORDER] = tabOrder.joinToString(",")
            it[Keys.PINNED_TABS] = pinnedTabs.joinToString(",")
            it[Keys.HIDDEN_TABS] = hiddenTabs.joinToString(",")
        }
    }

    suspend fun updateFavoriteTools(tools: List<String>) {
        context.studioDataStore.edit { it[Keys.FAVORITE_TOOLS] = tools.joinToString(",") }
    }

    suspend fun updateShortcuts(shortcuts: List<CustomShortcut>) {
        val arr = JSONArray()
        shortcuts.forEach { sc ->
            arr.put(JSONObject().apply {
                put("id", sc.id)
                put("label", sc.label)
                put("targetTabId", sc.targetTabId)
            })
        }
        context.studioDataStore.edit { it[Keys.SHORTCUTS] = arr.toString() }
    }

    fun exportSettingsJson(settings: StudioSettings): String {
        val obj = JSONObject()
        obj.put("themeMode", settings.themeMode.name)
        obj.put("isSimpleMode", settings.isSimpleMode)
        obj.put("autosaveEnabled", settings.autosaveEnabled)
        obj.put("localAiEnabled", settings.localAiEnabled)
        obj.put("performanceMode", settings.performanceMode)
        obj.put("defaultFolder", settings.defaultFolder)
        obj.put("tabOrder", JSONArray(settings.tabOrder))
        obj.put("pinnedTabs", JSONArray(settings.pinnedTabs))
        obj.put("hiddenTabs", JSONArray(settings.hiddenTabs))
        obj.put("favoriteTools", JSONArray(settings.favoriteTools))
        return obj.toString(2)
    }

    suspend fun importSettingsJson(json: String): Boolean {
        return runCatching {
            val obj = JSONObject(json)
            context.studioDataStore.edit { prefs ->
                if (obj.has("themeMode")) prefs[Keys.THEME_MODE] = obj.getString("themeMode")
                if (obj.has("isSimpleMode")) prefs[Keys.SIMPLE_MODE] = obj.getBoolean("isSimpleMode")
                if (obj.has("autosaveEnabled")) prefs[Keys.AUTOSAVE] = obj.getBoolean("autosaveEnabled")
                if (obj.has("localAiEnabled")) prefs[Keys.LOCAL_AI] = obj.getBoolean("localAiEnabled")
                if (obj.has("performanceMode")) prefs[Keys.PERFORMANCE] = obj.getString("performanceMode")
                if (obj.has("defaultFolder")) prefs[Keys.DEFAULT_FOLDER] = obj.getString("defaultFolder")
                if (obj.has("tabOrder")) prefs[Keys.TAB_ORDER] = jsonArrayToList(obj.getJSONArray("tabOrder")).joinToString(",")
                if (obj.has("pinnedTabs")) prefs[Keys.PINNED_TABS] = jsonArrayToList(obj.getJSONArray("pinnedTabs")).joinToString(",")
                if (obj.has("hiddenTabs")) prefs[Keys.HIDDEN_TABS] = jsonArrayToList(obj.getJSONArray("hiddenTabs")).joinToString(",")
                if (obj.has("favoriteTools")) prefs[Keys.FAVORITE_TOOLS] = jsonArrayToList(obj.getJSONArray("favoriteTools")).joinToString(",")
            }
            true
        }.getOrDefault(false)
    }

    private fun jsonArrayToList(arr: JSONArray): List<String> =
        (0 until arr.length()).map { arr.getString(it) }

    private fun parseShortcuts(raw: String?): List<CustomShortcut> {
        if (raw.isNullOrBlank()) {
            return listOf(
                CustomShortcut("sc1", "Quick Note", StudioTab.DOCUMENTS.id),
                CustomShortcut("sc2", "Record WAV", StudioTab.AUDIO.id),
                CustomShortcut("sc3", "Convert File", StudioTab.CONVERT.id)
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                CustomShortcut(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    targetTabId = obj.getString("targetTabId")
                )
            }
        }.getOrDefault(emptyList())
    }
}
