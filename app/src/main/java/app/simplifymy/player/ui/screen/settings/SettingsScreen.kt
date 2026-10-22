package app.simplifymy.player.ui.screen.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.model.BarPosition
import app.simplifymy.player.core.model.RowSpacing
import app.simplifymy.player.core.model.ScreenMotion
import app.simplifymy.player.core.model.SortKey
import app.simplifymy.player.core.model.TabStyle
import app.simplifymy.player.core.model.Sorting
import app.simplifymy.player.core.prefs.Settings
import app.simplifymy.player.ui.component.AppIconPicker
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.DropdownPill
import app.simplifymy.player.ui.component.Menu
import app.simplifymy.player.ui.component.MenuItem
import app.simplifymy.player.ui.component.SectionHeader
import app.simplifymy.player.ui.component.Segmented
import app.simplifymy.player.ui.component.SettingsRow
import app.simplifymy.player.ui.component.SwatchRow
import app.simplifymy.player.ui.component.Toggle
import app.simplifymy.player.ui.theme.AccentPreset
import app.simplifymy.player.ui.theme.Contrast
import app.simplifymy.player.ui.theme.CornerRadius
import app.simplifymy.player.ui.theme.InterfaceFamily
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.TextScale
import app.simplifymy.player.ui.theme.ThemeMode
import app.simplifymy.player.util.Language
import kotlinx.coroutines.launch

/** Every option previews live. A setting that needs a restart is not ready. */
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenFolders: () -> Unit) {
    val context = LocalContext.current
    val container = context.container
    val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())
    val scope = rememberCoroutineScope()
    var scanned by remember { mutableStateOf<Int?>(null) }
    fun edit(change: (Settings) -> Settings) = scope.launch { container.settings.update(change) }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(stringResource(R.string.settings_title), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.section)) {

            SectionHeader(stringResource(R.string.section_playback))
            SettingsRow(
                label = stringResource(R.string.setting_history),
                subline = stringResource(R.string.setting_history_hint),
            ) {
                Toggle(settings.keepHistory, onChange = { on -> edit { it.copy(keepHistory = on) } })
            }
            SettingsRow(
                label = stringResource(R.string.setting_resume),
                subline = stringResource(R.string.setting_resume_hint),
            ) {
                Toggle(settings.resumeOnStart, onChange = { on -> edit { it.copy(resumeOnStart = on) } })
            }
            SettingsRow(
                label = stringResource(R.string.setting_skip_silence),
                subline = stringResource(R.string.setting_skip_silence_hint),
            ) {
                Toggle(settings.skipSilence, onChange = { on -> edit { it.copy(skipSilence = on) } })
            }

            SectionHeader(stringResource(R.string.section_library))
            PickerRow(
                label = stringResource(R.string.setting_default_sort),
                value = stringResource(settings.sorting.key.labelRes),
                options = SortKey.entries.map { key ->
                    stringResource(key.labelRes) to { edit { it.copy(sorting = Sorting(key, false)) }; Unit }
                },
            )
            SettingsRow(
                label = stringResource(R.string.setting_folders),
                subline = stringResource(R.string.setting_folders_hint),
                onClick = onOpenFolders,
            )
            SettingsRow(
                label = stringResource(R.string.setting_rescan),
                subline = scanned?.let { stringResource(R.string.setting_rescan_done, it) }
                    ?: stringResource(R.string.setting_rescan_hint),
                onClick = { container.rescan { scanned = it } },
            )

            SectionHeader(stringResource(R.string.section_layout))
            SettingsRow(
                label = stringResource(R.string.setting_row_spacing),
                subline = stringResource(R.string.setting_row_spacing_hint),
            )
            Segmented(
                options = RowSpacing.entries,
                selected = settings.rowSpacing,
                onSelect = { value -> edit { it.copy(rowSpacing = value) } },
                modifier = Modifier.padding(horizontal = Space.screen),
                label = { stringResource(it.labelRes) },
            )
            SettingsRow(stringResource(R.string.setting_nav_position)) {
                Segmented(
                    options = BarPosition.entries,
                    selected = settings.navPosition,
                    onSelect = { value -> edit { it.copy(navPosition = value) } },
                    compact = true,
                    label = { stringResource(it.labelRes) },
                )
            }
            SettingsRow(stringResource(R.string.setting_tabs_position)) {
                Segmented(
                    options = BarPosition.entries,
                    selected = settings.tabsPosition,
                    onSelect = { value -> edit { it.copy(tabsPosition = value) } },
                    compact = true,
                    label = { stringResource(it.labelRes) },
                )
            }
            SettingsRow(stringResource(R.string.setting_tabs_style)) {
                Segmented(
                    options = TabStyle.entries,
                    selected = settings.tabsStyle,
                    onSelect = { value -> edit { it.copy(tabsStyle = value) } },
                    compact = true,
                    label = { stringResource(it.labelRes) },
                )
            }

            SectionHeader(stringResource(R.string.section_appearance))
            SettingsRow(stringResource(R.string.setting_theme))
            Segmented(
                options = ThemeMode.entries,
                selected = settings.themeMode,
                onSelect = { mode -> edit { it.copy(themeMode = mode) } },
                modifier = Modifier.padding(horizontal = Space.screen),
                label = { stringResource(it.labelRes()) },
            )
            SettingsRow(stringResource(R.string.setting_accent)) {
                SwatchRow(
                    presets = AccentPreset.entries.map {
                        if (Simplify.colors.isLight) it.lightFill else it.darkFill
                    },
                    selectedIndex = AccentPreset.entries.indexOf(settings.accent),
                    onSelect = { index ->
                        edit { it.copy(accent = AccentPreset.entries[index], customAccent = null) }
                    },
                )
            }
            SettingsRow(stringResource(R.string.setting_contrast)) {
                Segmented(
                    options = Contrast.entries,
                    selected = settings.contrast,
                    onSelect = { value -> edit { it.copy(contrast = value) } },
                    compact = true,
                    label = { stringResource(it.labelRes()) },
                )
            }
            PickerRow(
                label = stringResource(R.string.setting_font),
                value = settings.family.label(),
                options = InterfaceFamily.entries.map { family ->
                    family.label() to { edit { it.copy(family = family) }; Unit }
                },
            )
            SettingsRow(stringResource(R.string.setting_text_size)) {
                Segmented(
                    options = TextScale.entries,
                    selected = settings.textScale,
                    onSelect = { value -> edit { it.copy(textScale = value) } },
                    compact = true,
                    label = { it.name },
                )
            }
            SettingsRow(stringResource(R.string.setting_corner_radius)) {
                Segmented(
                    options = CornerRadius.entries,
                    selected = settings.cornerRadius,
                    onSelect = { value -> edit { it.copy(cornerRadius = value) } },
                    compact = true,
                    label = { it.step.toString() },
                )
            }

            SettingsRow(stringResource(R.string.setting_screen_motion))
            Segmented(
                options = ScreenMotion.entries,
                selected = settings.screenMotion,
                onSelect = { value -> edit { it.copy(screenMotion = value) } },
                modifier = Modifier.padding(horizontal = Space.screen),
                label = { stringResource(it.labelRes) },
            )

            SectionHeader(stringResource(R.string.section_app_icon))
            AppIconPicker(settings.appIcon, onSelect = { icon -> edit { it.copy(appIcon = icon) } })

            SectionHeader(stringResource(R.string.section_language))
            PickerRow(
                label = stringResource(R.string.setting_language),
                value = stringResource(settings.language.label),
                options = Language.entries.map { language ->
                    stringResource(language.label) to { edit { it.copy(language = language) }; Unit }
                },
            )
        }
    }
}

@Composable
private fun PickerRow(label: String, value: String, options: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    SettingsRow(label) {
        androidx.compose.foundation.layout.Box {
            DropdownPill(value, { open = true })
            Menu(
                expanded = open,
                items = options.map { (text, action) -> MenuItem(text, onClick = action) },
                onDismiss = { open = false },
            )
        }
    }
}

/**
 * The theme enums are copied from the design system unchanged, so their labels are resolved here
 * rather than by adding a field to files every app shares.
 */
@Composable
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.System -> R.string.mode_system
    ThemeMode.Light -> R.string.mode_light
    ThemeMode.Dark -> R.string.mode_dark
    ThemeMode.Black -> R.string.mode_black
}

@Composable
private fun Contrast.labelRes(): Int = when (this) {
    Contrast.Soft -> R.string.contrast_soft
    Contrast.Normal -> R.string.contrast_normal
    Contrast.High -> R.string.contrast_high
}

/** Font names are proper nouns; they stay literal in every locale. */
private fun InterfaceFamily.label(): String = when (this) {
    InterfaceFamily.SpaceGrotesk -> "Space Grotesk"
    InterfaceFamily.Outfit -> "Outfit"
    InterfaceFamily.IBMPlexSans -> "IBM Plex Sans"
    InterfaceFamily.System -> "System"
}
