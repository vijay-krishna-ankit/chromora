# F-Droid asset and dependency review

Chromora's own source code is Apache-2.0. This does not grant rights to third-party media or dependencies. This is a preliminary review, not a complete F-Droid audit.

## Assets requiring follow-up

- `app/src/main/res/font/lexend.ttf` and `docs/assets/lexend.ttf` have matching SHA-256 hashes. Their Git blob hash `f70999106bfa76d48051b73ad7c888573663879c` matches [`ofl/lexend/Lexend[wght].ttf` in Google Fonts](https://github.com/google/fonts/tree/main/ofl/lexend). The repository includes the SIL OFL 1.1 license and attribution in `LICENSES/Lexend-OFL.txt`.
- The former cat GIF, whose source and redistribution rights were unknown, has been removed. `DancingCat.kt` draws an original cat in Compose under the project's source license.
- The project owner reports that the logo, launcher icons and background textures were created using Codex/ChatGPT from prompts without reference images. Other drawable resources still need their origins reviewed. Do not assume a project source-code license covers third-party artwork.
- `docs/screenshots/home.png` is an AI-edited illustration with generated wallpaper artwork replacing the supplied wallpaper thumbnails. It is documentation, not bundled in the APK, and its generated interface is not an exact app screenshot.
- The `appearance.png`, `filters.png` and `settings.png` documentation screenshots were visually inspected; no wallpaper photographs are visible. The social-preview artwork and the origins of individual UI icons and vector drawables still need review, including any third-party sources.

F-Droid's [inclusion policy](https://f-droid.org/docs/Inclusion_Policy/) allows some non-free non-functional assets under conditions, but distribution rights must still be established; its reviewers decide whether an [anti-feature](https://f-droid.org/docs/Anti-Features/) applies.

## Dependencies and build

Local cached POMs for versions declared in `gradle/libs.versions.toml` include Apache-2.0 declarations for AndroidX, Coil, Retrofit, Dagger, KSP and OkHttp artifacts. Some cached Room and DataStore POMs additionally declare BSD-3-Clause. JUnit 4.13.2 declares EPL-1.0 and is test-only. These are metadata declarations, not an audit of every selected artifact or its license and notice files.

Gradle resolved `releaseRuntimeClasspath` locally, including transitive dependencies. A preliminary scan of the dependency report found 192 distinct module coordinates: 191 had Apache-2.0 or BSD-3-Clause declarations in their cached POMs. The remaining `com.google.guava:listenablefuture:1.0` POM inherits from `guava-parent:26.0-android`, whose cached POM declares Apache-2.0. The [module-by-module POM inventory](FDROID_RUNTIME_POMS.tsv) records the results. No Google Play Services or Firebase coordinates appeared in the report. This is a metadata scan, not a verification of artifact contents or source availability; dependency constraints are excluded, and build tools and tests are outside this runtime scan.

A preliminary scan of cached JAR/AAR archives found license or notice filenames in 66 module entries, no such top-level archive entry in 55, and no cached JAR/AAR for 71. The latter groups can include metadata-only or multiplatform coordinates; absence of an entry does not establish the absence of a license or obligation. Nested archives, source distributions, actual packaged components and notice contents have not been fully reviewed. The locally built APK includes `META-INF/NOTICE.md` for Eclipse Jakarta Dependency Injection and several license files; these alone do not establish complete attribution. The project Apache-2.0 and Lexend OFL license texts are now also packaged under `assets/licenses/`.

A complete artifact-by-artifact review of the resolved graph, build tools, tests, source availability and license/notice requirements is still needed; resolution alone does not establish compliance. A local Gradle release build succeeded; `apksigner verify` confirmed that its APK is unsigned. The manually dispatched `F-Droid build test` workflow prepares temporary metadata and runs F-Droid's scanner and build command inside its build-server container. It tests a committed revision available in the public Chromora repository, removes the bundled Gradle wrapper JAR for the scan, and does not publish an app. Its first run stopped before scanning because it could not find Gradle; the workflow now supplies F-Droid's standalone wrapper, but the fix has not yet been tested. This container test is not equivalent to the official isolated VM build. The host has no `fdroid` or Docker, and WSL reports that virtualization is not enabled. Verify the workflow and F-Droid's handling of the current Gradle, JDK, Android Gradle Plugin and SDK versions.

The existing `v0.1.11` tag predates the project license and still contains the old cat GIF. Publish a new stable tag containing these fixes before requesting inclusion; do not submit that historical tag as if it included them.

Wallhaven is required for online discovery and may warrant a NonFreeNet anti-feature; F-Droid reviewers determine the applicable classification.
