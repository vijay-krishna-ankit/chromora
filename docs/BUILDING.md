# Building and releasing Chromora

## Building APKs

Android Studio's **Build > Build Bundle(s) / APK(s) > Build APK(s)** produces a debug-signed APK named `Chromora-<version>-debug.apk` in `app/build/outputs/apk/debug/` (the version in the name follows `versionName`).

For a release APK, use **Build > Generate Signed Bundle / APK**, select **APK**, select the app module, and create or choose a keystore and key. Select the **release** variant and build. Keep a secure backup of the keystore and passwords outside the project; do not commit them. Use the same signing key for future updates. The generated release APK is named `Chromora-<version>-release.apk` (the destination is shown by Android Studio). For Google Play, select Android App Bundle in the signing wizard instead.

### GitHub Actions pipelines

The **Android Debug APK** workflow builds on every push to `main`. It can also be started manually from any branch: open **Actions → Android Debug APK → Run workflow**, choose the branch, and download the `Chromora-debug-...` artifact from the completed run. Artifacts are retained for 30 days.

The **Android Release APK** workflow has two manual phases, both started from `main` using **Actions → Android Release APK → Run workflow**:

1. Select **candidate**. The workflow increments the patch and version code in its checkout, builds and verifies the signed APK, and uploads a `release-candidate` artifact retained for 90 days. It does not publish or change `main`. Note the run ID and APK SHA-256 from the run summary.
2. Download the artifact, check the APK's SHA-256 against the run summary, and install that exact APK on a test device. Accept the Play Protect scan if prompted and review its result and the app. Scanning the candidate may make Google aware of it, but does not guarantee that other devices or later releases will avoid a prompt.
3. Run the workflow again with **publish**, the candidate run ID, and **I scanned and reviewed the exact candidate APK** checked. The workflow retrieves that run's artifact, validates its checksum and version, requires `main` to remain at the candidate's source commit, and publishes the same APK without rebuilding it. It commits the version bump and creates the `v<version>` tag and GitHub Release. If `main` has advanced, build and review a new candidate.

The candidate build requires the signing secrets below. The publish phase requires Actions read and repository contents write permissions. If publication fails after the version commit and tag have already been pushed, inspect the run and create or repair the GitHub Release using the same reviewed APK; do not start a new candidate for that version without first resolving the existing tag.

Create one release keystore and keep a secure backup. Add these repository secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded keystore file. In PowerShell, copy it with `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\secure\chromora-release.jks")) | Set-Clipboard`.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: alias of the release key.
- `ANDROID_KEY_PASSWORD`: key password.

Never put the keystore or passwords in the repository. In **Settings → Actions → General → Workflow permissions**, allow read and write access so the release workflow can commit the version bump and create a release. If `main` is protected, its rules must allow the workflow token to push, or the automated version commit will be rejected. Keep using the same keystore for every update so existing installations accept the release APK.

An APK signed with a new release key cannot update an installed debug-signed app with the same application ID. Uninstalling the debug app removes its app data, including its locally stored settings and API key; save anything needed before switching.
