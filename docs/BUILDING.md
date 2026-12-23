# Building and releasing Chromora

## F-Droid submission

The listing text is in `fastlane/metadata/android/en-US/`. The application ID is `com.chromora.app` and the Gradle module is `app`. A release build does not require signing credentials; without them Gradle produces an unsigned release APK for F-Droid to sign.

Before requesting inclusion in the official repository:

1. Complete the [asset and dependency review](FDROID_REVIEW.md). Chromora's source is Apache-2.0; third-party assets and dependencies have separate terms.
2. Verify that the app and dependencies meet the [inclusion policy](https://f-droid.org/docs/Inclusion_Policy/), including the Wallhaven service dependency and any applicable anti-features. F-Droid reviewers make the final determination.
3. Publish a stable release with a matching version name, increasing version code and Git tag. The existing release workflow tags pre-releases in the same format as stable releases; coordinate update selection with F-Droid reviewers to avoid automatically publishing pre-releases.
4. Test an unsigned release build from the tagged source in an F-Droid build environment. The current compile SDK and Android Gradle Plugin may need support in that environment. Follow the [submission guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/) to request inclusion and respond to review.

To try the preliminary container build, push a commit to the public Chromora repository, then run **Actions → F-Droid build test → Run workflow** on that branch. It generates temporary metadata for the checked-out commit and executes `fdroid build --test`; it does not publish. The first run stopped because Gradle was missing; the workflow now provides F-Droid's wrapper and needs another run to validate the fix and the rest of the recipe. For an official inclusion request, test the new stable release commit and follow the F-Droid maintainers' build and review process.

F-Droid normally signs its own builds. Its APK cannot update an installation signed with a different key; switching requires uninstalling the existing app and may remove local data. Reproducible builds and inclusion of an upstream-signed APK are separate arrangements that require verification with F-Droid.

## Building APKs

Android Studio's **Build > Build Bundle(s) / APK(s) > Build APK(s)** produces a debug-signed APK named `Chromora-<version>-debug.apk` in `app/build/outputs/apk/debug/` (the version in the name follows `versionName`).

For a release APK, use **Build > Generate Signed Bundle / APK**, select **APK**, select the app module, and create or choose a keystore and key. Select the **release** variant and build. Keep a secure backup of the keystore and passwords outside the project; do not commit them. Use the same signing key for future updates. The generated release APK is named `Chromora-<version>-release.apk` (the destination is shown by Android Studio). For Google Play, select Android App Bundle in the signing wizard instead.

### GitHub Actions pipelines

The **Android Debug APK** workflow builds on every push to `main`. It can also be started manually from any branch: open **Actions → Android Debug APK → Run workflow**, choose the branch, and download the `Chromora-debug-...` artifact from the completed run. Artifacts are retained for 30 days.

The **Android Release APK** workflow is manually started from `main` using **Actions → Android Release APK → Run workflow**. It increments the patch in `versionName` and increments `versionCode`, builds and verifies a signed APK, commits the version bump, tags the commit (`v<version>`), and publishes the APK as a GitHub Release asset. It also uploads a 90-day workflow artifact. The workflow does not run until signing secrets have been configured.

Select **Publish as a GitHub pre-release** when starting the workflow to mark the GitHub Release as a pre-release. It still increments the normal patch version and version code, commits to `main`, creates a `v<version>` tag and publishes the signed APK; the next run increments the patch again. Leave it unchecked for a regular release. Whether an app store offers pre-releases to users depends on that store's settings.

Create one release keystore and keep a secure backup. Add these repository secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded keystore file. In PowerShell, copy it with `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\secure\chromora-release.jks")) | Set-Clipboard`.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: alias of the release key.
- `ANDROID_KEY_PASSWORD`: key password.

Never put the keystore or passwords in the repository. In **Settings → Actions → General → Workflow permissions**, allow read and write access so the release workflow can commit the version bump and create a release. If `main` is protected, its rules must allow the workflow token to push, or the automated version commit will be rejected. Keep using the same keystore for every update so existing installations accept the release APK.

An APK signed with a new release key cannot update an installed debug-signed app with the same application ID. Uninstalling the debug app removes its app data, including its locally stored settings and API key; save anything needed before switching.
