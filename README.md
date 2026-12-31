<img src="docs/assets/chromora-mark.png" alt="Chromora logo" width="120">

# Chromora

[Visit the Chromora website](https://vijay-krishna-ankit.github.io/chromora/)

The website links to the latest GitHub release and offers an Obtainium import for update tracking.

<a href="https://github.com/vijay-krishna-ankit/chromora/releases/latest"><img src="docs/assets/badge-github.svg" alt="Get it on GitHub" width="200"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.chromora.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fvijay-krishna-ankit%2Fchromora%22%2C%22author%22%3A%22vijay-krishna-ankit%22%2C%22name%22%3A%22Chromora%22%7D"><img src="docs/assets/badge-obtainium.png" alt="Get it on Obtainium" width="200"></a>

[![Android debug build on main](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/android-build.yml/badge.svg?branch=main)](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/android-build.yml?query=branch%3Amain)
[![Android release build on main](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/android-release.yml/badge.svg?branch=main)](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/android-release.yml?query=branch%3Amain)
[![GitHub Pages deployment on main](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/pages.yml/badge.svg?branch=main)](https://github.com/vijay-krishna-ankit/chromora/actions/workflows/pages.yml?query=branch%3Amain)

Chromora is an Android app for discovering and enjoying wallpapers from [Wallhaven](https://wallhaven.cc/). Browse the latest images, make them your own, and keep your favorites close at hand. The app is in early development; see [implementation status](IMPLEMENTATION_STATUS.md) for outstanding work and device checks.

Chromora is an independent app and is not affiliated with or endorsed by Wallhaven. Wallpapers are provided through Wallhaven and may be subject to rights held by their respective creators or other rights holders. Check the wallpaper's source and applicable license before sharing or reusing it.

For copyright concerns about an image hosted on Wallhaven, see [Wallhaven's contact page](https://wallhaven.cc/contact), also linked from About Chromora in the app.

## At a glance

- **Icon-matched header:** Home and search results display the selected launcher's matching illustrated wordmark, adapted for light and dark backgrounds.
- **Account:** The optional Wallhaven connection uses a status-first page with key management, setup help and privacy details.
- **Settings toggles:** Split-capsule switches use the active theme, keep touch feedback within the track and show a minus or check to make their state clear.
- **Wallpaper positioning:** Choose a composition guide from the guide picker, or use Full preview and Back to editing to hide and restore the controls. With free rotation enabled, select both Home and Lock to adjust each screen's rotation independently; positioning and zoom remain shared. Wallpaper setter settings let you choose which guides appear and whether to show the gesture hint.
- **Navigate:** Swipe horizontally across Home, Library and the main Settings page to move between them, wrapping around at either end.
- **Floating dock:** A subtly outlined, theme-aware highlight follows the dock and context-button curves and flows between selected items; the dock has no drop shadow. Use the icon-only main navigation dock to switch pages; the bookmark icon opens Library. Tap the Home search orb for search and filters, or hold it or swipe up for a radial menu of sort, random wallpapers and content rating shortcuts.
- **Library:** Browse a gallery with All, Liked and Downloaded views, name sorting, and independent SFW, Sketchy, NSFW and Unknown rating toggles. The phone grid follows the Feed layout column setting. Tap the Library orb to refresh downloads. Saved wallpapers are independent of Home and Search filters and account connection, and thumbnails follow Content Privacy settings.
- **Viewer dock:** Tap the options orb for local favorite, download, set and share actions.
- **Discovery hints:** One-time, dismissible messages explain the context orb on Home, Library and the viewer. They disappear automatically.
- **Wallpaper info:** Tap the resolution at the top left to reveal available file details, source and tags; Sketchy and NSFW labels appear beside the resolution, and a chevron indicates when more tags are available by swiping. Tap the resolution again, tap away or use Back to collapse it.
- **Image rating:** For saved or downloaded images, use the viewer's rating control to review the local content rating; unknown ratings show a warning.
- **Local image viewer:** Images without a Wallhaven ID use the same info control and options menu, with Set and Share available where permitted.
- **Dock position:** Choose a leading or trailing context orb in Settings → Feed layout; the position follows the language direction.
- **Compact navigation:** The theme-colored liquid droplet squeezes and fluidly rebounds between destinations and settles into a varied shape at each destination, with independently drifting glints at rest. The dock adapts as the context orb merges away on pages without an action; motion settings can disable the animation.
- **Accessible dock:** Main destinations and the context orb have 48 dp touch targets, and the orb position follows the layout direction.
- **Dock style:** Choose Glass or Solid in Appearance. Glass provides Frost and Refraction sliders, with Frost set to 30 by default. Refraction requires Android 13 or later.
- **Glass icons:** Dock and radial icons use a steady theme-aware color. The Glass controls include a tint slider from 0 to 100; icons gain a contrasting edge when needed.
- **Context actions:** Radial actions emerge from the orb and match the dock's Glass or Solid style and effects. Two-action menus place their options in a V above the dock. Tap the close orb, tap outside, or use Back to dismiss; reduced motion uses an immediate transition.
- **Search selection:** The dock highlights the context orb while Search & filters or text search results are open; filter-only results select Home.
- **Refine a search:** Reopen Search & filters from results to keep the search text while adjusting filters, or use the field's clear button. Returning to Home ends the search.
- **Discover:** Browse the latest SFW wallpapers, search and filter by category, size, color, ratio and more, or open a shared Wallhaven link directly.
- **Recent searches:** Tap a recent search to put it in the search field and adjust filters before searching; remove individual searches or clear the whole history. Search and filter sections use colors derived from your selected theme, with distinct category icons.
- **Sort and color:** Open the choice row to select a sort order or color family, then choose a shade to apply it.
- **Search and filters.** Tap the search field for recent searches. Choose categories and content ratings directly. Tap Date added to choose a sort method and the adjacent order button to reverse it. Active image filter tiles include a Clear button to remove that filter in one tap. Open Aspect ratio and tap **Clear ratios** to remove every selected ratio. In **Presets** below Image filters, choose **Save as preset** and name your filters. Choose **Apply preset**, then **Apply** under a saved name to restore those filters while keeping your search text. The highlighted Applied preset panel shows the active name. Tap × to restore your previous filters and keep the saved preset. Editing a filter clears the label. The top-right menu also offers preset management, Home defaults, and reset.
- **Make it yours:** Explore themes, colors, layout and motion settings. Preview and position an image before applying it to your Home screen, Lock screen, or both.
- **Appearance choices:** Browse preview cards for display modes and color themes.
- **Settings layout:** Page titles, setting labels and supporting text use a consistent hierarchy; short lists use segmented buttons and longer lists open selection sheets.
- **Settings groups:** Account, privacy, appearance, storage, wallpaper setter and About pages group related controls into clearly labeled sections.
- **Settings feedback:** The overview summarizes key choices, Glass sliders preview as you drag, and cache usage is shown against the active limit.
- **About:** Chromora's sleepy cartoon cat reacts to taps and becomes cheerful beside the launcher icon choices after those are unlocked. The cat and version text each have a surprise for curious explorers.
- **Feed layout:** Preview the grid and choose columns, corner rounding, spacing and fit directly; motion and dock position have their own groups.
- **Theme actions:** Export, import or reset appearance and feed layout settings together in Appearance.
- **Text size:** Adjust app text from 90% to 120% in 5% steps in Appearance.
- **Custom colors:** Choose one, two or three points on a segmented harmony ring; the popup itself responds as you edit. Wheel artwork and background textures are cached to keep dragging responsive. Light, dark and AMOLED modes are available in the editor. AMOLED uses a black background and a single color point.
- **Grid layout:** Adjust thumbnail fit, corners, spacing, column count and app-wide animation settings in Feed layout.
- **Settings at a glance:** Each settings category has a distinct icon color that adapts to light and dark themes and appears on its page.
- **Theme-aware actions:** Secondary action buttons use tonal colors from the selected theme, with icons for common settings actions.
- **Compose the crop:** Use the immersive preview to position the wallpaper; Preview hides controls, and Next lets you select Home, Lock or both. Floating controls follow the dock Glass/Solid, Tint, Frost and Refraction settings. The wallpaper preview offers thirds, square and 4×4 or 5×5 grids, diagonals, golden ratio and spiral, center cross or circles, and 10% margins. Guides appear only in the preview.
- **Adaptive guides:** Composition lines adapt to light and dark parts of the wallpaper preview.
- **Browse in the viewer:** Open grid wallpapers with a zoom transition, drag down to close when unzoomed, and swipe between cached wallpaper previews with a spring handoff. The viewer scales with your downward drag, hides its controls and fades its background; reversing the drag restores them. Pinch around a chosen point to zoom up to 16× fit-to-height scale, focus a tapped area with animated double-tap fit-height, interrupt it with a pinch, and optionally preload neighbors.
- **Keep your favorites:** Like wallpapers locally and find them alongside your downloads in Library. Status icons show likes and downloads; filtered views show only the additional status. Likes are stored on your device, not synced to Wallhaven.
- **Control your experience:** Configure thumbnail blur, optional app lock and its background timeout using the settings selection sheet, image cache and preloading. Home and search results retain their scroll position across the app-lock privacy cover. In the viewer, swipe between wallpapers, flick a zoomed image to pan with momentum, and use the picture-and-sparkle button for wallpaper actions. Sensitive content uses secure-window protection. An optional Wallhaven API key unlocks account-dependent content; no key is bundled.
- **Keep your place:** An active search stays on Home when you visit Library or Settings. Use the search pill to clear it.
- **Storage choices:** Use segmented buttons to choose the cache limit and wallpaper preloading behavior.
- **Personalize the launcher:** After unlocking the alternate icons, choose adaptive icon styles with centered, distinct layered marks, including circuitry-framed neon Cyberpunk, flowing Aurora and nebula-inspired Cosmic and Stained Glass designs, with matching loading screens and animations; Cyberpunk uses a neon circuit scan, and Cosmic and Stained Glass have standalone marks in Home and About. The Stained Glass launcher uses its standalone mark over a full adaptive background.
- **More icon themes:** Enamel Garden, Ink & Gold and rainbow Crystal add matching launcher icons, startup screens, Home titles and loading animations.
- **Distinct finishes:** Ink & Gold adds branching gold repair seams to its splash and title; Crystal uses a cool metallic title with colored facets and an orbiting-shard loader.
- Unknown-rated remote images remain hidden in the viewer. Opening a local image reveals it; the rating control marks unknown purity.
- **Take it with you:** Export and restore local Likes and filters. Backups exclude API keys and downloaded files. A bounded snapshot of recent SFW Home results can help when offline; image availability depends on the cache.
- **Recovery:** Empty results offer filter editing. Failed requests offer retry and Library access; saved Home results explain that some images may not be cached.
- **Existing downloads:** Use Find existing images in Settings → Storage to request photo access for existing images in the default Pictures/Chromora folder. Chromora looks up ratings for recognized filenames. Downloaded images remain viewable and zoomable from their local files if Wallhaven removes the original or is unavailable. Use the viewer's rating icon to review or change a local rating. Eligible filename-rated downloads can be checked against the original Wallhaven file; unknown ratings show an animated warning.
- **Search limitations:** Tag lookup is unavailable because Wallhaven has no documented tag-search API; use text search instead. Tags with an ID in wallpaper details can be used to search.
- **Content protection:** Unknown-rated thumbnails are blurred by default and unknown downloads are blocked. Discovering and downloading NSFW wallpapers requires a verified API key.
- **Local data:** Wallhaven does not document remote favorite or collection writes. The Library shows local Likes and downloads.

There’s also a nice surprise waiting for curious explorers. ✨

## Screenshots

Home is an edited illustration with generated wallpaper artwork; its interface may differ from the app. Search, Settings and Appearance were captured from a debug build on an Android emulator; the Settings and Appearance captures show the current layouts.

| Home | Search and filters | Settings | Appearance |
| --- | --- | --- | --- |
| ![Chromora Home wallpaper feed](docs/screenshots/home.png) | ![Search and filters](docs/screenshots/filters.png) | ![Settings categories](docs/screenshots/settings.png) | ![Appearance settings](docs/screenshots/appearance.png) |

## Getting started

1. Open the project in Android Studio and let Gradle sync. The Gradle wrapper verifies downloaded distributions against the configured SHA-256 checksum.
2. Install Android SDK Platform 37 and use JDK 17 or newer (Android Studio's bundled JDK works).
3. Run the `app` configuration on an Android 12 (API 31) or newer device or emulator.

The initial feed uses Wallhaven without an account. On first launch, choose a download folder or keep the default `Pictures/Chromora` location. You can change it in **Settings → Storage**. In **Settings → Account**, you can optionally connect a Wallhaven API key; it is verified and stored encrypted on the device. SFW is the default, and NSFW requires a verified key.

Pull requests run the configured app unit tests with `./gradlew :app:test` (currently the debug variant). Pre-releases target the next patch and increment their sequence and build number; stable releases use that patch. See [building and releasing](docs/BUILDING.md) for signing and release workflows. Local build outputs, IDE files and signing credentials are covered by the repository's Git ignore rules.

If an update removes the selected launcher icon, Chromora restores the default icon.

## Project documentation

- [Implementation status](IMPLEMENTATION_STATUS.md) — completed work, limitations and outstanding device checks.
- [Changelog](CHANGELOG.md) — changes by release.
- [F-Droid preparation](docs/BUILDING.md#f-droid-submission) — submission prerequisites and signing considerations.
- [Project website source](docs/index.html) — published from the `docs` directory on `main`.
- [Repository social preview](docs/social-preview.png) — upload under GitHub repository Settings → Social preview.

Report a problem through **Settings → About Chromora → Report a bug** or [GitHub Issues](https://github.com/vijay-krishna-ankit/chromora/issues).

Chromora's own source code is licensed under the [Apache License 2.0](LICENSE). Third-party assets and dependencies have their own terms; see the [third-party notices](app/src/main/assets/licenses/THIRD-PARTY-NOTICES.txt) and [asset and dependency review](docs/FDROID_REVIEW.md). Chromora uses the Lexend typeface under the SIL Open Font License; see [its license and attribution](LICENSES/Lexend-OFL.txt).



Account, About and Wallpaper setter settings group connection status, app information and wallpaper positioning controls for easier navigation.

Content privacy includes an illustration-only preview of thumbnail blur and badges. Storage groups cache usage, downloads, preloading and backup controls.

Feed Layout groups grid, image, navigation and app animation settings with illustrative previews. Appearance includes a live dock preview for Glass controls.
