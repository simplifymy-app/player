package app.simplifymy.player.core.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.simplifymy.player.core.model.BarPosition
import app.simplifymy.player.core.model.RowSpacing
import app.simplifymy.player.core.model.ScreenMotion
import app.simplifymy.player.core.model.SortKey
import app.simplifymy.player.core.model.TabStyle
import app.simplifymy.player.core.model.Sorting
import app.simplifymy.player.ui.theme.AccentPreset
import app.simplifymy.player.ui.theme.Contrast
import app.simplifymy.player.ui.theme.CornerRadius
import app.simplifymy.player.ui.theme.InterfaceFamily
import app.simplifymy.player.ui.theme.TextScale
import app.simplifymy.player.ui.theme.ThemeMode
import app.simplifymy.player.util.AppIcon
import app.simplifymy.player.util.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class Settings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentPreset = AccentPreset.Indigo,
    val customAccent: Int? = null,
    val contrast: Contrast = Contrast.Normal,
    val family: InterfaceFamily = InterfaceFamily.SpaceGrotesk,
    val textScale: TextScale = TextScale.M,
    val cornerRadius: CornerRadius = CornerRadius.M,
    val language: Language = Language.System,
    val appIcon: AppIcon = AppIcon.Carbon,
    val sorting: Sorting = Sorting(),
    val rowSpacing: RowSpacing = RowSpacing.Medium,
    val navPosition: BarPosition = BarPosition.Top,
    val tabsPosition: BarPosition = BarPosition.Bottom,
    val tabsStyle: TabStyle = TabStyle.TextAndIcon,
    val screenMotion: ScreenMotion = ScreenMotion.Fade,
    val keepHistory: Boolean = false,
    val resumeOnStart: Boolean = true,
    val skipSilence: Boolean = false,
)

/** What playback needs back after the process dies. Kept apart: it changes on every track. */
data class PlaybackMemory(
    val paths: List<String> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
)

class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val settings: Flow<Settings> = store.data.map { it.toSettings() }

    val memory: Flow<PlaybackMemory> = store.data.map { prefs ->
        PlaybackMemory(
            paths = prefs[QUEUE]?.split(SEPARATOR)?.filter { it.isNotEmpty() } ?: emptyList(),
            index = prefs[QUEUE_INDEX] ?: 0,
            positionMs = prefs[QUEUE_POSITION] ?: 0,
        )
    }

    suspend fun update(edit: (Settings) -> Settings) {
        store.edit { prefs ->
            val next = edit(prefs.toSettings())
            prefs[THEME] = next.themeMode.name
            prefs[ACCENT] = next.accent.name
            next.customAccent?.let { prefs[CUSTOM_ACCENT] = it } ?: prefs.remove(CUSTOM_ACCENT)
            prefs[CONTRAST] = next.contrast.name
            prefs[FAMILY] = next.family.name
            prefs[TEXT_SCALE] = next.textScale.name
            prefs[RADIUS] = next.cornerRadius.name
            prefs[LANGUAGE] = next.language.name
            prefs[APP_ICON] = next.appIcon.name
            prefs[SORT_KEY] = next.sorting.key.name
            prefs[SORT_DESC] = next.sorting.descending
            prefs[ROW_SPACING] = next.rowSpacing.name
            prefs[NAV_POSITION] = next.navPosition.name
            prefs[TABS_POSITION] = next.tabsPosition.name
            prefs[TABS_STYLE] = next.tabsStyle.name
            prefs[SCREEN_MOTION] = next.screenMotion.name
            prefs[KEEP_HISTORY] = next.keepHistory
            prefs[RESUME] = next.resumeOnStart
            prefs[SKIP_SILENCE] = next.skipSilence
        }
    }

    suspend fun remember(memory: PlaybackMemory) {
        store.edit { prefs ->
            prefs[QUEUE] = memory.paths.joinToString(SEPARATOR)
            prefs[QUEUE_INDEX] = memory.index
            prefs[QUEUE_POSITION] = memory.positionMs
        }
    }

    private fun Preferences.toSettings() = Settings(
        themeMode = enum(this[THEME], ThemeMode.System),
        accent = enum(this[ACCENT], AccentPreset.Indigo),
        customAccent = this[CUSTOM_ACCENT],
        contrast = enum(this[CONTRAST], Contrast.Normal),
        family = enum(this[FAMILY], InterfaceFamily.SpaceGrotesk),
        textScale = enum(this[TEXT_SCALE], TextScale.M),
        cornerRadius = enum(this[RADIUS], CornerRadius.M),
        language = enum(this[LANGUAGE], Language.System),
        appIcon = enum(this[APP_ICON], AppIcon.Carbon),
        sorting = Sorting(enum(this[SORT_KEY], SortKey.Title), this[SORT_DESC] ?: false),
        rowSpacing = enum(this[ROW_SPACING], RowSpacing.Medium),
        navPosition = enum(this[NAV_POSITION], BarPosition.Top),
        tabsPosition = enum(this[TABS_POSITION], BarPosition.Bottom),
        tabsStyle = enum(this[TABS_STYLE], TabStyle.TextAndIcon),
        screenMotion = enum(this[SCREEN_MOTION], ScreenMotion.Fade),
        keepHistory = this[KEEP_HISTORY] ?: false,
        resumeOnStart = this[RESUME] ?: true,
        skipSilence = this[SKIP_SILENCE] ?: false,
    )

    private companion object {
        // A path cannot contain a newline, so it is the one safe separator for a joined queue.
        const val SEPARATOR = "\n"

        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent")
        val CUSTOM_ACCENT = intPreferencesKey("accent_custom")
        val CONTRAST = stringPreferencesKey("contrast")
        val FAMILY = stringPreferencesKey("family")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val RADIUS = stringPreferencesKey("radius")
        val LANGUAGE = stringPreferencesKey("language")
        val APP_ICON = stringPreferencesKey("app_icon")
        val SORT_KEY = stringPreferencesKey("sort_key")
        val SORT_DESC = booleanPreferencesKey("sort_desc")
        val ROW_SPACING = stringPreferencesKey("row_spacing")
        val NAV_POSITION = stringPreferencesKey("nav_position")
        val TABS_POSITION = stringPreferencesKey("tabs_position")
        val TABS_STYLE = stringPreferencesKey("tabs_style")
        val SCREEN_MOTION = stringPreferencesKey("screen_motion")
        val KEEP_HISTORY = booleanPreferencesKey("keep_history")
        val RESUME = booleanPreferencesKey("resume")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val QUEUE = stringPreferencesKey("queue")
        val QUEUE_INDEX = intPreferencesKey("queue_index")
        val QUEUE_POSITION = longPreferencesKey("queue_position")
    }
}

private inline fun <reified T : Enum<T>> enum(name: String?, fallback: T): T =
    name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
