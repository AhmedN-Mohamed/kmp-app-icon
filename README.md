# KMP App Icon

Lightweight **Kotlin Multiplatform** library for dynamically switching app launcher icons on **Android** (`<activity-alias>`) and **iOS** (`UIApplication.setAlternateIconName`) from shared Kotlin code.

* **Zero UI/Compose dependency** — works with Compose Multiplatform, SwiftUI, XML Views, or pure KMP shared modules.
* **Zero CocoaPods required** — uses Apple's native `UIKit` APIs directly via Kotlin/Native.
* **Safe by default** — validates manifest aliases on Android before disabling existing ones (so a typo can never hide your launcher icon), dispatches UIKit calls on the main thread on iOS, and short-circuits when the target icon is already active.

---

## Installation

```kotlin
// build.gradle.kts (commonMain)
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.ahmedn-mohamed:kmp-app-icon:0.1.0")
        }
    }
}
```

---

## Usage

### 1. Define your icons in `commonMain`

```kotlin
import io.github.ahmednmohamed.appicon.appIconConfig

val AppIcons = appIconConfig {
    default(
        id = "default",
        androidAlias = ".MainActivityDefault",
    )
    alternate(
        id = "ramadan",
        androidAlias = ".MainActivityRamadan",
        iosIconName = "RamadanIcon",
    )
    alternate(
        id = "dark",
        androidAlias = ".MainActivityDark",
        iosIconName = "DarkIcon",
    )
}
```

### 2. Create `AppIconManager` per platform

**Android (`androidMain`):**
```kotlin
val iconManager: AppIconManager = createAppIconManager(context, AppIcons)
```

**iOS (`iosMain`):**
```kotlin
val iconManager: AppIconManager = createAppIconManager(AppIcons)
```

### 3. Switch or inspect icons from `commonMain`

```kotlin
suspend fun onSelectIcon(iconManager: AppIconManager, iconId: String) {
    if (!iconManager.isSupported()) return

    when (val result = iconManager.setIcon(iconId)) {
        is AppIconResult.Changed -> println("Switched to ${result.icon.id}")
        is AppIconResult.AlreadyActive -> println("Already using ${result.icon.id}")
        AppIconResult.Unsupported -> println("Alternate icons not supported")
        is AppIconResult.Failure -> println("Failed: ${result.reason}")
    }
}

// Read active icon
val current = iconManager.getCurrentIcon()

// Reset back to default
iconManager.resetToDefault()
```

---

## Platform Setup

### Android (`AndroidManifest.xml`)

1. **Remove** the `MAIN`/`LAUNCHER` `<intent-filter>` from your main `<activity>`.
2. Add one `<activity-alias>` per icon pointing to your main activity. Keep **only** the default alias `android:enabled="true"`:

```xml
<activity
    android:name=".MainActivity"
    android:exported="true">
    <!-- Keep deep-link intent-filters here, NOT MAIN/LAUNCHER -->
</activity>

<activity-alias
    android:name=".MainActivityDefault"
    android:enabled="true"
    android:exported="true"
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<activity-alias
    android:name=".MainActivityRamadan"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/ic_launcher_ramadan"
    android:roundIcon="@mipmap/ic_launcher_ramadan_round"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>
```

> **Note:** On Android, `PackageManager.setComponentEnabledSetting` refreshes the launcher icon asynchronously (usually within 1–5 seconds depending on the OEM launcher). Passing `AppIconOptions(androidDontKillApp = true)` (the default) avoids immediately terminating the app.

### iOS (`Info.plist` & Xcode)

#### Option A — Xcode 13+ Asset Catalog (Recommended)
1. Add your alternate icon sets (e.g. `RamadanIcon`, `DarkIcon`) to `Assets.xcassets`.
2. In Xcode **Build Settings**, enable **`Include All App Icon Assets` (`ASSETCATALOG_COMPILER_INCLUDE_ALL_APPICON_ASSETS = YES`)**.

#### Option B — `Info.plist` (`CFBundleIcons`)
Declare `CFBundlePrimaryIcon` and `CFBundleAlternateIcons` in `Info.plist`:

```xml
<key>CFBundleIcons</key>
<dict>
    <key>CFBundlePrimaryIcon</key>
    <dict>
        <key>CFBundleIconFiles</key>
        <array>
            <string>AppIcon</string>
        </array>
        <key>UIPrerenderedIcon</key>
        <false/>
    </dict>
    <key>CFBundleAlternateIcons</key>
    <dict>
        <key>RamadanIcon</key>
        <dict>
            <key>CFBundleIconFiles</key>
            <array>
                <string>RamadanIcon</string>
            </array>
            <key>UIPrerenderedIcon</key>
            <false/>
        </dict>
    </dict>
</dict>
```

---

## Publishing to Maven Central

1. Update `GROUP`, `POM_URL`, `POM_DEVELOPER_*`, and `POM_SCM_*` in `gradle.properties` to match your verified Maven Central namespace (e.g. `io.github.<your-github-username>`).
2. Add the following GitHub Actions secrets in your repository settings:
   * `MAVEN_CENTRAL_USERNAME` & `MAVEN_CENTRAL_PASSWORD` (Sonatype Central Portal user token)
   * `SIGNING_KEY_ID`, `SIGNING_KEY` (ASCII-armored GPG private key), `SIGNING_KEY_PASSWORD`
3. Push a version tag (`git tag v0.1.0 && git push origin v0.1.0`) — `.github/workflows/release.yml` runs all tests and publishes automatically.
4. To test locally first:
   ```bash
   ./gradlew :kmp-app-icon:publishToMavenLocal
   ```

---

## License

Apache License 2.0 — see [LICENSE](LICENSE).
