<p align="center">
  <img src="docs/banner.png" alt="Simplify my Player" width="100%">
</p>
<p align="center">
  <b>The music already on your phone, playing.</b><br>
  Free. No ads, no account, no analytics. No streaming, no catalogue, no recommendations.
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=app.simplifymy.player">Google Play</a> ·
  <a href="https://simplifymy.app/apps/player/">Website</a> ·
  <a href="https://github.com/simplifymy-app/player/releases">Changelog</a>
</p>

<p align="center">
  <img src="docs/library.png" alt="Library on the Tracks tab with cover art, artists and durations, Northern Lines playing in the mini player" width="24%">
  <img src="docs/albums.png" alt="Library on the Albums tab, a two-column grid of album covers with track counts" width="24%">
  <img src="docs/now-playing.png" alt="Now playing Northern Lines by Ola Varga with the scrubber, shuffle, previous, pause, next and favourite" width="24%">
  <img src="docs/make-it-yours.png" alt="Settings: tabs style, theme, accent, contrast, font, text size, corner radius, screen transition, app icon and language" width="24%">
</p>

A music player for Android that plays the files you already have, read where they sit. Tracks come straight from MediaStore and never leave the device: there is no account, no catalogue to browse and nothing to sync. It plays in the background with a real notification, lock-screen controls and headset keys, and stops there. Around the music sits the same quiet interface as the other Simplify apps: a list, a player and a menu that only holds what you use.

## ✦ What it does

| | |
| --- | --- |
| **Library** | Tracks, albums, artists and playlists as four tabs, swipe sideways between them. Sort by title, artist, album, duration or date added |
| **Player** | A mini player docked under the library, pulled up into the full player. Swipe the cover to change track, down to close, up for the queue |
| **Queue** | Play next, add to queue, reorder, remove and shuffle. The queue and position survive a restart, if you want them to |
| **Playback** | Background playback with a media notification, lock-screen controls and headset keys. Gapless, with optional skip silence |
| **Lyrics** | Put an `.lrc` file beside the audio file and it scrolls in sync |
| **Tags** | Edit title, artist, album, album artist, genre, year, track, disc, composer, comment and cover, written into the file itself. Covers from the photo picker or an online search |
| **Collections** | Favourites, playlists and an optional play history, off by default. Off means nothing is recorded at all |
| **Folders** | Every folder that holds music with its track count. Tick the ones the library should hide |
| **Search** | Find any track, album or artist |
| **Delete** | Remove a track from the device, with Android's own confirmation |
| **Make it yours** | Light, dark or pure black, five accents, text contrast, corner radius, three fonts, text size, six app icons, row spacing, tabs and actions on top or bottom, tabs as text, icons or both |
| **Language** | English and Ukrainian, picked in the app regardless of the system |

There is no analytics, no crash reporting and no account in the app. It goes online for one thing only: finding a cover when you edit a track and press Search, which sends the artist and album you typed to the iTunes Search API. Everything else stays on the phone. It reads your music, and writes only what you ask it to: new tags, or a deleted file.

## <img src="docs/family/duck.svg" alt="" height="30" align="top"> Simplify Family

Free apps in the same design, with no ads, no accounts and no tracking. More at [simplifymy.app](https://simplifymy.app/apps/).

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <a href="https://github.com/simplifymy-app/player"><img src="docs/family/player.svg" alt="Player icon" width="72"></a><br>
      <a href="https://github.com/simplifymy-app/player"><b>Player</b></a><br>
      <sub>The&nbsp;music&nbsp;on&nbsp;your&nbsp;phone,&nbsp;playing</sub><br>
      <sub><a href="https://play.google.com/store/apps/details?id=app.simplifymy.player">Google&nbsp;Play</a>&nbsp;·&nbsp;you&nbsp;are&nbsp;here</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <a href="https://github.com/simplifymy-app/gallery"><img src="docs/family/gallery.svg" alt="Gallery icon" width="72"></a><br>
      <a href="https://github.com/simplifymy-app/gallery"><b>Gallery</b></a><br>
      <sub>Your&nbsp;photos&nbsp;by&nbsp;folder,&nbsp;on&nbsp;the&nbsp;phone</sub><br>
      <sub><a href="https://play.google.com/store/apps/details?id=app.simplifymy.gallery">Google&nbsp;Play</a>&nbsp;·&nbsp;<a href="https://github.com/simplifymy-app/gallery">Source</a></sub>
    </td>
  </tr>
</table>

## 📦 Install

<a href="https://play.google.com/store/apps/details?id=app.simplifymy.player"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>

Get it from [Google Play](https://play.google.com/store/apps/details?id=app.simplifymy.player) — the recommended way, with automatic updates. Android 11 or newer.

Signed APKs of every version are also on the [Releases](https://github.com/simplifymy-app/player/releases) page, for phones without Google Play. They are signed with the same key, so you can switch between the two without losing anything.

## 🔨 Build

You need JDK 17+ and the Android SDK. Use the Makefile, not raw gradle.

```
make run         # install the debug build and launch it
make apk         # minified release APK into dist/
make bundle      # signed release AAB into dist/, for Google Play
make emulator    # boot an AVD
make logcat      # follow the app log
make lint        # android lint over the debug variant
make e2e         # instrumented end-to-end tests on a device or emulator
make version     # print the current version
```

`make help` lists the rest. The debug build installs as `app.simplifymy.player.debug`, beside the release one.

Release builds are signed with the Play upload key from `keystore.properties`, which is not in the repository. Without it they fall back to the debug keystore, so a fresh clone still builds an installable APK.

### Tests

The end-to-end suite in `app/src/androidTest` pins the default settings before every test, so it runs the same on any device whatever layout it was left on. `make e2e-report` opens the result of the last run.

Files copied with `adb push` stay invisible until the media scanner sees them, to every player, this one included. That is how Android works, not a bug.

## 🧭 Layout

```
core/model       Track, Album, Artist, sorting, plain types
core/media       MediaStore scanner, artwork, tag editor and writer
core/db          Room: favourites, playlists, history, ignored folders
core/data        library repository, lyrics reader, cover search
core/prefs       settings and the playback memory in DataStore
playback         MediaSessionService and the player controller
ui/theme         Simplify tokens, shared with the other apps
ui/component     controls, rows, mini player, scrubber and hand-drawn icons
ui/screen/*      library, now playing, album, artist, playlist, search,
                 edit, folders, history, settings
```

Kotlin and Jetpack Compose in a single `:app` module, with Media3 ExoPlayer and a `MediaSessionService`, Room, DataStore, Coil, Navigation Compose and JAudiotagger for tags, wired by hand without a DI framework. Favourites and playlists are keyed by file path, so they survive a rescan. Ships in English and Ukrainian; every language always has the same keys.

## 📄 License

© 2026 Simplify my app. The source code is licensed under the [Mozilla Public License 2.0](LICENSE): you may use, change and ship it, also in closed or commercial apps, but changes to these files must stay under the MPL and be shared. It is provided as is, without warranty of any kind.

The libraries the app is built on — AndroidX, Jetpack Compose, Room, Media3 and Coil — are under the Apache License 2.0. JAudiotagger, which reads and writes the tags, is under the GNU Lesser General Public License 2.1 and is linked unmodified. The bundled fonts Space Grotesk, Outfit and IBM Plex are under the SIL Open Font License 1.1; their copyright notices and the full licence texts are in [`licenses/`](licenses).
