# Chromora

Chromora opens shared `https://wallhaven.cc/w/{id}` wallpaper links directly in its viewer. Its Storage settings also provide a bounded offline Home snapshot and JSON export/restore for local Likes and filters. Backups intentionally exclude API keys and downloaded files.

Native Android wallpaper discovery, in early development. Open this folder in Android Studio, allow Gradle sync, and run the `app` configuration on an Android 12 (API 31) or newer emulator or device. Install Android SDK Platform 37 and use a JDK 17 or newer (Android Studio's bundled JDK works).

Foldable support is in progress. Home and Library adjust their grid columns to the available width. The Compose activity handles screen size and orientation changes, and saves search and filter edits and Home's scroll position for recreation. Search scrolls to its submit action in short windows and gives the keyboard space when it opens. The wallpaper viewer replaces the feed inside the same activity window during display changes. Hinge, accessibility, and visual transition behavior still need further verification.

Chromora opens with its layered color-fan icon and a short startup loading screen. The animation is indeterminate, follows motion settings, and gives way to the feed or an error as soon as startup is ready.

Chromora uses the Lexend typeface throughout its Compose interface, including the splash screen. The font is bundled for offline use under the SIL Open Font License; its license and attribution are in `LICENSES/Lexend-OFL.txt`.

The initial screen loads the latest SFW wallpapers from Wallhaven without an account. Feed tiles use original-shaped thumbnails, with bounded dimensions for very tall or wide images; the Fill thumbnails setting controls cropping. Scroll for more, or pull down at the top to refresh; Home moves with the gesture, shows a pull prompt, then displays a loading bar during refresh. Search opens one combined Search & filters screen. Tap a result to open the viewer. Downloads are scheduled using WorkManager and appear in Library. Library combines local favorites and images saved under `Pictures/Chromora` or a folder selected by the user; Both is the default view, with Liked and Downloaded filters. Matching items are merged by wallpaper ID and marked with separate Liked and Downloaded badges. On first launch, choose a download folder or keep the default. Custom folders are granted through Android's system folder picker; no broad storage permission is requested. Additional viewer and download features are still in development; see IMPLEMENTATION_STATUS.md.

The viewer loads the original image by default, showing a colored loading bar while it loads. Share sends the Wallhaven link; Set wallpaper can use the cached original without saving a separate download. If the original is no longer cached, setting it may use the network. Tap the image to hide or show controls; tap or swipe the details handle to expand metadata and tags. It preloads up to two permitted neighbors in each direction and reuses cached originals when available. Storage settings show cache usage and offer 128, 256 and 512 MB limits (256 MB by default), a clear button, and Wi-Fi-only, any-network or disabled preloading. Changing the limit prompts you to restart now or later; saved downloads are unaffected. Swipe at least a quarter of the image width to move to an adjacent wallpaper; shorter swipes return to the current image. Double-tap to toggle fit-to-height, and pinch to zoom or drag to pan. Loading originals and preloading neighbors can use substantial data.

When setting a wallpaper, the preview frame matches the device screen's aspect ratio. Pinch or use the slider to zoom, drag to position, and choose Home and Lock independently. Launchers can still adjust the final wallpaper presentation.

In Settings → Experimental, enable **Free rotate wallpaper preview** to twist the wallpaper with two fingers while positioning it. The preview and applied image use the same framing.

Use the floating bottom navigation pill to switch between Home, Library and Settings. Content scrolls behind the pill and Android navigation bar, with space to reach the last controls. While Home is active, tapping Home scrolls to the top if needed; when already at the top, it refreshes the feed. Switching from another tab to Home keeps the current feed. Tap the heart in the viewer to add or remove a local favorite; favorites are stored on this device and are not synced with Wallhaven. Resolution filters offer either one minimum size or multiple exact sizes, grouped by shape, plus optional custom dimensions. Aspect ratios are selected separately and can be combined.

The application ID `com.chromora.app` is provisional. No API key is bundled.

## Building APKs

Android Studio's **Build > Build Bundle(s) / APK(s) > Build APK(s)** produces a debug-signed APK named `Chromora-<version>-debug.apk` in `app/build/outputs/apk/debug/` (the version in the name follows `versionName`).

For a release APK, use **Build > Generate Signed Bundle / APK**, select **APK**, select the app module, and create or choose a keystore and key. Select the **release** variant and build. Keep a secure backup of the keystore and passwords outside the project; do not commit them. Use the same signing key for future updates. The generated release APK is named `Chromora-<version>-release.apk` (the destination is shown by Android Studio). For Google Play, select Android App Bundle in the signing wizard instead.

### GitHub Actions pipelines

The **Android Debug APK** workflow builds on every push to `main`. It can also be started manually from any branch: open **Actions → Android Debug APK → Run workflow**, choose the branch, and download the `Chromora-debug-...` artifact from the completed run. Artifacts are retained for 30 days.

The **Android Release APK** workflow is manually started from `main` using **Actions → Android Release APK → Run workflow**. It increments the patch in `versionName` and increments `versionCode`, builds and verifies a signed APK, commits the version bump, tags the commit (`v<version>`), and publishes the APK as a GitHub Release asset. It also uploads a 90-day workflow artifact. The workflow does not run until signing secrets have been configured.

Create one release keystore and keep a secure backup. Add these repository secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded keystore file. In PowerShell, copy it with `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\secure\chromora-release.jks")) | Set-Clipboard`.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: alias of the release key.
- `ANDROID_KEY_PASSWORD`: key password.

Never put the keystore or passwords in the repository. In **Settings → Actions → General → Workflow permissions**, allow read and write access so the release workflow can commit the version bump and create a release. If `main` is protected, its rules must allow the workflow token to push, or the automated version commit will be rejected. Keep using the same keystore for every update so existing installations accept the release APK.

An APK signed with a new release key cannot update an installed debug-signed app with the same application ID. Uninstalling the debug app removes its app data, including its locally stored settings and API key; save anything needed before switching.



Open Settings from the bottom navigation and select Account to connect an optional Wallhaven API key. Chromora verifies the key before storing it encrypted on the device. SFW is the default; Sketchy and NSFW must be selected explicitly in Filters, and NSFW requires a verified key.



Settings has account, privacy, appearance, layout, motion, storage, Experimental and About categories. It includes coordinated light and dark color presets with preview swatches, custom accent hue, surface tone, feed layout, text size, scroll animation, Home default filters, theme import/export, image-cache clearing, and controls for blurring sensitive and unknown thumbnails across Home, search results, and Library. Purity badges and colored outlines are shared across these thumbnail surfaces when enabled. About provides app/version information and, after an Easter egg unlock, the original icon plus six alternate launcher icons with matching splash and loading styles. Tapping a thumbnail opens the viewer; unknown classifications are blurred by default and can be opened in the viewer. Changes are saved locally. Sensitive downloads require the selected rating and, for NSFW, a verified key. See IMPLEMENTATION_STATUS.md for remaining work and testing limitations.

In Settings → Content privacy, enable **App lock** to require Android's native fingerprint or device PIN, pattern, or password when turning the setting on or off and whenever Chromora returns to the foreground. A secure screen lock must already be configured on the device. Chromora does not store fingerprint or screen-lock credentials.

Settings opens to a category overview inspired by Android's device Settings list. Tap a category to open its own page; the toolbar Back arrow or system Back returns to the overview, with a directional slide transition. The former floating category rail and its left/right option have been removed.


