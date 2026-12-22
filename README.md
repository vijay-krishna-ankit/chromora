<img src="docs/assets/chromora-mark.png" alt="Chromora logo" width="120">

# Chromora

Chromora is an Android app for discovering and enjoying wallpapers from [Wallhaven](https://wallhaven.cc/). Browse the latest images, make them your own, and keep your favorites close at hand. The app is in early development.

## At a glance

- **Navigate:** Swipe horizontally across Home, Library and the main Settings page to move between them, wrapping around at either end.
- **Floating dock:** Use the icon-only main navigation dock to switch pages; the floppy-disk icon opens Library. Tap the Home search orb for search and filters, or hold it or swipe up for a radial menu of sort, random wallpapers and content rating shortcuts.
- **Library orb:** Tap to choose All, Liked or Downloaded, or to refresh downloads. The current view appears beneath the Library title.
- **Viewer dock:** Tap the options orb for local favorite, download, set and share actions; hold it to download when available.
- **Wallpaper info:** Tap the resolution at the top left to reveal available file details, source and tags; a chevron indicates when more tags are available by swiping. Tap the resolution again, tap away or use Back to collapse it.
- **Image rating:** Use the shield in the viewer to review the local content rating; unknown ratings show a warning.
- **Local image viewer:** Images without a Wallhaven ID use the same info control and options menu, with Set and Share available where permitted.
- **Dock position:** Choose a leading or trailing context orb in Settings → Feed layout; the position follows the language direction.
- **Compact navigation:** The circular selection and dock adapt as the context orb merges away on pages without an action.
- **Accessible dock:** Main destinations and the context orb have 48 dp touch targets, and the orb position follows the layout direction.
- **Dock style:** Choose Glass or Solid in Appearance. Glass provides Frost and Refraction sliders, with Frost set to 30 by default. Refraction requires Android 13 or later.
- **Glass icons:** On supported devices, inactive dock and radial icons adapt to the brightness of the page and content behind them; other devices use the theme's icon color.
- **Context actions:** Radial actions emerge from the orb and match the dock's Glass or Solid style and effects. Tap the close orb, tap outside, or use Back to dismiss; reduced motion uses an immediate transition.
- **Search selection:** The dock highlights the context orb while Search & filters or text search results are open; filter-only results select Home.
- **Refine a search:** Reopen Search & filters from results to keep the search text while adjusting filters, or use the field's clear button. Returning to Home ends the search.
- **Discover:** Browse the latest SFW wallpapers, search and filter by category, size, color, ratio and more, or open a shared Wallhaven link directly.
- **Recent searches:** Tap a recent search to put it in the search field and adjust filters before searching; remove individual searches or clear the whole history. Search and filter sections use colors derived from your selected theme, with distinct category icons.
- **Sort and color:** Drag through looping dials or tap a neighboring choice. Color families tint the dial highlight; choose a shade to apply it.
- **Set Home defaults:** Use Set as Default below the search filters to save the selected filters for future Home browsing; search text is not included.
- **Make it yours:** Explore themes, colors, layout and motion settings. Preview and position an image before applying it to your Home screen, Lock screen, or both.
- **Appearance dials:** Swipe through display modes and color themes; the theme dial previews each palette in its highlight.
- **Settings layout:** Page titles, setting labels and supporting text use a consistent hierarchy; carousels give the selected option extra space.
- **Settings groups:** Account, privacy, appearance, storage, experimental and About pages group related controls into clearly labeled sections.
- **Settings feedback:** The overview summarizes key choices, Glass sliders preview as you drag, and cache usage is shown against the active limit.
- **About:** The Links & support card includes Chromora's dancing cat.
- **Feed layout:** Preview the grid and choose columns, corner rounding, spacing and fit directly; motion and dock position have their own groups.
- **Theme actions:** Export, import or reset appearance and feed layout settings together in Appearance.
- **Text size:** Adjust app text from 90% to 120% in 5% steps in Appearance.
- **Custom colors:** Choose one, two or three points on a segmented harmony ring; the popup itself responds as you edit. Wheel artwork and background textures are cached to keep dragging responsive. Light, dark and AMOLED modes are available in the editor. AMOLED uses a black background and a single color point.
- **Grid layout:** Use looping carousels to adjust thumbnail fit, corners, spacing, column count and the go-to-top animation in Feed layout.
- **Settings at a glance:** Each settings category has a distinct icon color that adapts to light and dark themes and appears on its page.
- **Theme-aware actions:** Secondary action buttons use tonal colors from the selected theme, with icons for common settings actions.
- **Compose the crop:** The wallpaper preview offers thirds, square and 4×4 or 5×5 grids, diagonals, golden ratio and spiral, center cross or circles, and 10% margins. Guides appear only in the preview.
- **Adaptive guides:** Composition lines adapt to light and dark parts of the wallpaper preview.
- **Browse in the viewer:** Swipe between wallpapers with cached thumbnails and recent images for transitions, pinch around a chosen point to zoom up to 16× fit-to-height scale, pinch out of double-tap fit-height, and optionally preload neighbors.
- **Keep your favorites:** Like wallpapers locally and find them alongside your downloads in Library. Status icons show likes and downloads; filtered views show only the additional status. Likes are stored on your device, not synced to Wallhaven.
- **Control your experience:** Configure thumbnail blur, optional app lock, image cache and preloading. Sensitive content uses secure-window protection. An optional Wallhaven API key unlocks account-dependent content; no key is bundled.
- **Storage choices:** Use carousels to choose the cache limit and wallpaper preloading behavior.
- **Personalize the launcher:** Choose adaptive icon styles with centered, distinct layered marks, including neon Cyberpunk, flowing Aurora and iridescent Holo designs, with matching loading screens and animations.
- Unknown-rated images remain hidden in the viewer until their rating is known.
- **Take it with you:** Export and restore local Likes and filters. Backups exclude API keys and downloaded files. A bounded snapshot of recent SFW Home results can help when offline; image availability depends on the cache.
- **Existing downloads:** The default Pictures/Chromora folder can show existing images when Android grants photo access. Chromora looks up ratings for recognized filenames. Use the viewer's rating icon to review or change a local rating, or optionally verify the original; unknown ratings show an animated warning.

There’s also a nice surprise waiting for curious explorers. ✨

To report a problem, use **Settings → About Chromora → Report a bug** or open [GitHub Issues](https://github.com/vijay-krishna-ankit/chromora/issues).

## Screenshots

Captured on an Android emulator. The Home image has been edited to replace third-party wallpaper artwork with placeholders.

| Home | Search and filters |
| --- | --- |
| ![Home feed with wallpaper placeholders](docs/screenshots/home.png) | ![Search and filters](docs/screenshots/filters.png) |

| Settings | Appearance |
| --- | --- |
| ![Settings categories](docs/screenshots/settings.png) | ![Appearance settings](docs/screenshots/appearance.png) |

## Getting started

1. Open the project in Android Studio and let Gradle sync.
2. Install Android SDK Platform 37 and use JDK 17 or newer (Android Studio’s bundled JDK works).
3. Run the `app` configuration on an Android 12 (API 31) or newer device or emulator.

The initial feed uses Wallhaven without an account. On first launch, choose a download folder or keep the default `Pictures/Chromora` location. In **Settings → Account**, you can optionally connect a Wallhaven API key; it is verified and stored encrypted on the device. SFW is the default, and NSFW requires a verified key.

Pull requests run all configured app unit tests with `./gradlew :app:test` (currently the debug variant).

Local build outputs, IDE files and signing credentials are covered by the repository's Git ignore rules.

## Project documentation

- [GitHub Pages site](docs/index.html) — the project landing page; its workflow uploads and publishes the `docs` directory from `main` in separate jobs.
- [Repository social preview](docs/social-preview.png) — upload under GitHub repository Settings → Social preview.
- [Building and releasing](docs/BUILDING.md) — APKs, signing and GitHub Actions.
- [Implementation status](IMPLEMENTATION_STATUS.md) — completed work, known limitations and outstanding device checks.
- [Changelog](CHANGELOG.md) — changes by release.

Chromora uses the Lexend typeface under the SIL Open Font License; see [its license and attribution](LICENSES/Lexend-OFL.txt).
