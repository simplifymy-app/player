package app.simplifymy.player

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import app.simplifymy.player.core.prefs.Settings
import app.simplifymy.player.core.prefs.SettingsStore
import kotlinx.coroutines.runBlocking
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

private const val TIMEOUT = 20_000L
private val SEEDED = listOf("E2E Alpha", "E2E Bravo", "E2E Charlie")

@RunWith(AndroidJUnit4::class)
class PlayerE2eTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val compose = createAndroidComposeRule<MainActivity>()

    /** Seeding must finish before the activity starts, or the first scan can race the inserts. */
    private val media = object : ExternalResource() {
        override fun before() {
            // Layout and ignored folders are both stored, so the suite pins them rather than
            // inheriting whatever the device was left on.
            runBlocking {
                SettingsStore(context).update { Settings() }
                ApplicationProvider.getApplicationContext<PlayerApp>()
                    .container.library.setIgnoredFolders(emptySet())
            }
            MediaSeed.clear(context)
            MediaSeed.insert(context, SEEDED)
        }

        /** A running ticker republishes state every 50ms, so Compose never reports idle. */
        override fun after() {
            val app = ApplicationProvider.getApplicationContext<PlayerApp>()
            InstrumentationRegistry.getInstrumentation().runOnMainSync { app.container.player.pause() }
            MediaSeed.clear(context)
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain
        .outerRule(GrantPermissionRule.grant(Manifest.permission.READ_MEDIA_AUDIO))
        .around(media)
        .around(compose)

    @Test
    fun seededTracksAppearOnTheLibraryScreen() {
        awaitText(SEEDED[0])
        compose.onAllNodesWithText(str(R.string.library_title)).onFirst().assertIsDisplayed()
        SEEDED.forEach { compose.onAllNodesWithText(it).onFirst().assertIsDisplayed() }
    }

    @Test
    fun tappingATrackStartsPlaybackAndShowsTheMiniPlayer() {
        awaitText(SEEDED[0])
        compose.onAllNodesWithText(SEEDED[0]).onFirst().performClick()
        // The title also appears in the mini player, so two nodes carry it once playback starts.
        compose.waitUntil(TIMEOUT) {
            compose.onAllNodesWithText(SEEDED[0]).fetchSemanticsNodes().size >= 2
        }
        compose.onNodeWithContentDescription(str(R.string.icon_next)).assertIsDisplayed()
    }

    @Test
    fun libraryTabsReachAlbumsAndArtists() {
        awaitText(SEEDED[0])
        compose.onNodeWithText(str(R.string.tab_albums)).performClick()
        awaitText(MediaSeed.ALBUM)
        compose.onAllNodesWithText(MediaSeed.ALBUM).onFirst().assertIsDisplayed()

        compose.onNodeWithText(str(R.string.tab_artists)).performClick()
        awaitText(MediaSeed.ARTIST)
        compose.onAllNodesWithText(MediaSeed.ARTIST).onFirst().assertIsDisplayed()
    }

    @Test
    fun overflowMenuOffersSortingAndSettings() {
        awaitText(SEEDED[0])
        compose.onNodeWithContentDescription(str(R.string.icon_more)).performClick()
        awaitText(str(R.string.menu_settings))
        compose.onNodeWithText(str(R.string.menu_sort_by)).assertExists()
        compose.onNodeWithText(str(R.string.action_shuffle_all)).assertExists()
    }

    @Test
    fun settingsOpenFromTheOverflowAndSwitchThemeLive() {
        openSettings()
        compose.onNodeWithText(str(R.string.setting_theme)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(str(R.string.mode_light)).performScrollTo().performClick()
        // A live preview means the row is still there afterwards; nothing was recreated.
        compose.onNodeWithText(str(R.string.setting_theme)).assertIsDisplayed()
    }

    @Test
    fun theSearchIconInTheToolbarOpensSearch() {
        awaitText(SEEDED[0])
        compose.onNodeWithContentDescription(str(R.string.nav_search)).performClick()
        awaitText(str(R.string.search_placeholder))
        compose.onNodeWithText(str(R.string.search_placeholder)).assertIsDisplayed()
    }

    /** The path rule itself is covered by IgnoredFolderTest; this is the one way in, twice over. */
    @Test
    fun theFoldersScreenIsReachableFromTheOverflowAndFromSettings() {
        awaitText(SEEDED[0])
        compose.onNodeWithContentDescription(str(R.string.icon_more)).performClick()
        awaitText(str(R.string.menu_folders))
        compose.onNodeWithText(str(R.string.menu_folders)).performClick()
        awaitText(MediaSeed.FOLDER)
        compose.onNodeWithText(MediaSeed.FOLDER).assertExists()
        compose.onNodeWithContentDescription(str(R.string.icon_back)).performClick()

        openSettings()
        compose.onNodeWithText(str(R.string.setting_folders)).performScrollTo().performClick()
        awaitText(str(R.string.folders_title))
        compose.onNodeWithText(MediaSeed.FOLDER).assertExists()
    }

    @Test
    fun settingsOfferTheLayoutControls() {
        openSettings()
        compose.onNodeWithText(str(R.string.section_layout).uppercase()).performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText(str(R.string.setting_row_spacing)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(str(R.string.setting_nav_position)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(str(R.string.setting_tabs_style)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(str(R.string.setting_screen_motion)).performScrollTo()
            .assertIsDisplayed()
    }

    private fun openSettings() {
        awaitText(SEEDED[0])
        compose.onNodeWithContentDescription(str(R.string.icon_more)).performClick()
        awaitText(str(R.string.menu_settings))
        compose.onNodeWithText(str(R.string.menu_settings)).performClick()
        awaitText(str(R.string.section_playback).uppercase())
    }

    private fun str(id: Int) = context.getString(id)

    private fun awaitText(text: String) = compose.waitUntil(TIMEOUT) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

}
