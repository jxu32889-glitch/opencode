# Android Download Center prototype

This standalone Kotlin app downloads APKs into its private app storage, checks their package name (and catalog-provided SHA-256 where available), and shows download progress.

**This is not a virtual Android device.** APKs remain files and are never installed or run by this app. The manifest has no install permission or package-installer provider/intent. Android's per-app sandbox protects this app's own data; it does not turn downloaded APKs into guest processes. An ordinary unprivileged app cannot provide a reliable full Android guest with root on general Android 10–16 phones. This project does not fabricate `su`, spoof device identity, or bypass root/virtual-environment checks or Play Integrity.

## Architecture and feasibility

The implemented path is:

```text
Catalog screen
  -> OkHttp HTTPS catalog client (custom array or F-Droid index-v1)
  -> metadata validation (package ID, HTTPS URLs, optional SHA-256)
  -> streamed APK download with progress
  -> app-private files/apks storage
```

`PackageManager.getPackageArchiveInfo` only reads the downloaded APK metadata to check its package name; it does not register or install the package. There is intentionally no host-install or guest-install step.

Android's package manager assigns each installed package its UID, permissions, component lifecycle, and data directory. A regular app cannot create another guest OS by calling public SDK APIs. Process-hook frameworks emulate selected framework calls and filesystem behavior; they are not kernel VMs and cannot guarantee compatibility with new APIs, native code, high target SDKs, or every device. A userspace `su` shim cannot grant kernel UID 0 or access to the real system.

### Framework assessment (checked 2026-12-14)

| Option | Current evidence and limitations | Decision |
| --- | --- | --- |
| [BlackBox](https://github.com/FBlackBox/BlackBox) | GitHub reports the last push as 2024-04-12. Its README says the project is being dissolved/deleted; GitHub does not identify a repository license. | Do not embed without a renewed maintenance commitment and licensing clarification. |
| [VirtualApp](https://github.com/asLody/VirtualApp) | A 2026-12-01 commit updates its README, but that README says the public GitHub source stopped updating in December 2017 and continuing development is in a commercial edition. The public repository has no GitHub-detected license. A recent README edit is not evidence that the public runtime supports Android 15/16. | Do not select based on its current marketing claims; review source maintenance and obtain license clarity first. |
| [Android Virtualization Framework](https://source.android.com/docs/core/virtualization) | A genuine guest-OS direction on supported devices, but hardware support, guest images, and management API access are device/platform dependent rather than universal third-party-app capabilities. It does not imply root or universal app compatibility. | Consider only as a separate device-qualified product after confirming support and system permissions. |
| Android managed/work profile | Uses platform profile/package-management isolation and explicit user/device-policy enrollment. Installed apps still exist in the device's package manager/profile and may appear in a work launcher; it is not an invisible guest phone and does not provide root. | A possible compliant isolation alternative if profile visibility and enrollment are acceptable; not implemented. |

For a real guest-OS product, first pick and validate a specific supported platform (for example a device-qualified AVF product or an enrolled managed profile). This download-center prototype remains a private APK vault; it does not claim that a process-hook framework or downloaded APK is a sandbox.

## Catalog and download

The default catalog is F-Droid's public `index-v1.json`. The source field accepts HTTPS URLs returning either:

1. A JSON array of `{ "name", "pkg", "ver", "icon", "apk" }` objects. `icon` may be empty; `sha256` is an optional additional field.
2. An F-Droid `index-v1.json` document. APK URLs and optional SHA-256 values are derived from its repository metadata.

Only HTTPS URLs are accepted. F-Droid package hashes are checked when the index supplies SHA-256. A custom source without a hash is protected by HTTPS transport only; use a trusted source. Catalog metadata is not a guarantee that an APK is safe.

Downloads run while the screen is active and display byte progress. They are kept in the app's private files directory. No background download service or notification permission is needed. Downloaded APKs are not installed or executed.

## Android version and compatibility limits

The project uses `minSdk 29`, `compileSdk 36`, and `targetSdk 35`. This keeps the prototype usable on Android 10+ while targeting Android 15 behavior, but it does not make arbitrary third-party APKs compatible.

| Android | Relevant behavior / project handling |
| --- | --- |
| 10 (API 29) | Scoped storage applies; APKs remain in app-private storage and no broad storage permission is requested. |
| 11–12 (API 30–32) | Package visibility and hidden-API restrictions make package enumeration and framework hooks less dependable. The prototype does not enumerate installed apps or hook system services. |
| 13 (API 33) | No notification permission is requested because this prototype does not post notifications or run background downloads. |
| 14 (API 34) | Apps targeting 34 must declare appropriate foreground-service types when using foreground services. None are used here; a guest runtime would need to redesign or proxy this behavior. |
| 15 (API 35) | Target-35 edge-to-edge is handled for this screen with window insets. Background/foreground-service restrictions and native 16 KB page-size support can affect other apps and libraries; they are not virtualized here. |
| 16 (API 36) | The app compiles against API 36 but targets 35. API 36 behavior changes still require device testing; no compatibility claim is made for guest apps or framework hooks. A future target-36 migration needs separate validation. |

Compatibility issues a future guest runtime would need to address include missing ABI/native libraries, split-only APKs, Google Play services dependencies, privileged permissions, device features, and per-OS changes to storage, package visibility, exported components, `PendingIntent` mutability, notifications, and foreground services. Account/device checks and Play Integrity are publisher-controlled; this project does not bypass them. Test apps using their supported configuration or on an authorized emulator/device.

## Build locally

Install Android Studio with Android SDK Platform 36, JDK 17, and Gradle 8.13. Open `android/` in Android Studio and configure its Gradle distribution to use the local Gradle 8.13 installation, then run the `app` configuration on a device with Android 10 or later.

The sample application ID is `dev.example.downloadcenter`. Replace it with a unique reverse-DNS ID you control before distributing a public release; keep it unchanged for updates to an already-installed build.

For a signed release build, set these environment variables before Gradle:

```sh
export ANDROID_KEYSTORE_PATH=/absolute/path/to/download-center-release.jks
export ANDROID_KEYSTORE_PASSWORD='your-store-password'
export ANDROID_KEY_ALIAS='download-center'
export ANDROID_KEY_PASSWORD='your-key-password'
cd android
gradle assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`. Never commit the keystore or passwords. A local `assembleRelease` requires the same signing environment as CI.

## GitHub Actions signed releases

The workflow at `.github/workflows/android-build.yml` builds a signed APK on pushes and manual runs. Pushing a semantic version tag such as `v1.0.0` additionally creates a GitHub Release and uploads the APK as `app-release.apk`. The Android `versionName` comes from the tag; the CI run number is used as `versionCode`.

Create a signing key locally and keep a secure backup:

```sh
keytool -genkeypair -v \
  -keystore download-center-release.jks \
  -alias download-center \
  -keyalg RSA -keysize 3072 -validity 10000
base64 -w 0 download-center-release.jks
```

On macOS, use `base64 < download-center-release.jks | tr -d '\n'` instead. In the GitHub repository, add these Actions repository Secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | The base64 output for the keystore |
| `ANDROID_KEYSTORE_PASSWORD` | The keystore password |
| `ANDROID_KEY_ALIAS` | `download-center` (or the alias chosen above) |
| `ANDROID_KEY_PASSWORD` | The key password |

Then push code to run a signed build, or push a tag to build and publish:

```sh
git tag v1.0.0
git push origin v1.0.0
```

Do not lose the keystore: Android updates must be signed with the same key. If secrets are missing, the build fails rather than producing an unsigned APK that looks like a release.

No signed APK has been produced in this worktree because Gradle, Android SDK tools, and repository signing Secrets are unavailable. Also, the current `setup-android` action defaults to accepting Android SDK licenses; that automated acceptance has not been approved here. Do not trigger the workflow until the repository owner has explicitly approved the SDK license acceptance and runner setup.

## Common packaging issues

- **Missing 64-bit ABI or native libraries:** this app currently has no native `.so` files. If adding native dependencies, include each required ABI (at least `arm64-v8a` for current phones) and verify the resulting APK contents.
- **Signature mismatch:** Android will reject updates signed with a different key. Keep the release keystore backed up and never replace it casually.
- **APK from a custom catalog does not match its entry:** publish a correct package ID and SHA-256; the app rejects package mismatches and supplied hash mismatches.
- **Resource conflicts:** keep resources namespaced under this app, avoid copying third-party resources into `res/`, and prefer dependency resources through Gradle.
- **APK compatibility:** this prototype only downloads and validates APK metadata; it does not install or run the APK. ABI, split-package, signature, device-feature, and service dependencies are not tested here.
