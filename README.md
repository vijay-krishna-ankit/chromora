<img src="docs/assets/chromora-mark.png" alt="Chromora logo" width="120">

# Chromora

Chromora is an Android app for discovering and enjoying wallpapers from [Wallhaven](https://wallhaven.cc/). Browse the latest images, make them your own, and keep your favorites close at hand. The app is in early development.

## At a glance

- **Discover:** Browse the latest SFW wallpapers, search and filter by category, size, color, ratio and more, or open a shared Wallhaven link directly.
- **Set Home defaults:** Use Set as Default below the search filters to save the selected filters for future Home browsing; search text is not included.
- **Make it yours:** Explore themes, colors, layout and motion settings. Preview and position an image before applying it to your Home screen, Lock screen, or both.
- **Custom colors:** Choose one, two or three points on a segmented harmony ring; the popup itself responds as you edit. Wheel artwork and background textures are cached to keep dragging responsive. Light, dark and AMOLED modes are available in the editor. AMOLED uses a black background and a single color point.
- **Grid layout:** Adjust thumbnail corners, spacing, column count and the go-to-top animation in Feed layout.
- **Settings at a glance:** Each settings category has a distinct icon color that adapts to light and dark themes.
- **Compose the crop:** The wallpaper preview offers a dropdown with rule of thirds, square grid, diagonal + square, golden ratio, center cross, and off. Guides appear only in the preview.
- **Browse in the viewer:** Swipe between wallpapers with cached thumbnails and recent images for transitions, plus optional preloading of neighbors.
- **Keep your favorites:** Like wallpapers locally and find them alongside your downloads in Library. Likes are stored on your device, not synced to Wallhaven.
- **Control your experience:** Configure thumbnail blur, optional app lock, image cache and preloading. Sensitive content uses secure-window protection. An optional Wallhaven API key unlocks account-dependent content; no key is bundled.
- **Personalize the launcher:** Choose unlocked icon styles, including textured Cyberpunk and Aurora designs, with matching loading screens.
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

## Project documentation

- [GitHub Pages site](docs/index.html) — the project landing page; its workflow uploads and publishes the `docs` directory from `main` in separate jobs.
- [Repository social preview](docs/social-preview.png) — upload under GitHub repository Settings → Social preview.
- [Building and releasing](docs/BUILDING.md) — APKs, signing and GitHub Actions.
- [Implementation status](IMPLEMENTATION_STATUS.md) — completed work, known limitations and outstanding device checks.
- [Changelog](CHANGELOG.md) — changes by release.

Chromora uses the Lexend typeface under the SIL Open Font License; see [its license and attribution](LICENSES/Lexend-OFL.txt).
