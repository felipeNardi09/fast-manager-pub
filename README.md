# BLEConfigurator

Kotlin Multiplatform Mobile (KMM) scaffold for a BLE (Bluetooth Low Energy) hardware configuration app targeting Android and iOS. UI is shared across both platforms via **Compose Multiplatform**, dependency injection via **Koin**, navigation via **AndroidX Navigation Compose (multiplatform)**, and reactive state via **Coroutines + StateFlow**.

This repository is **scaffolding only** — no BLE logic, no real screens. Every file is wired so the project builds on both platforms and is ready for feature work.

## Architecture overview (MVVM)

The shared module (`shared/`) follows a strict three-layer MVVM split:

```
presentation  →  ui/screen, ui/navigation, ui/theme, viewmodel/
                 Compose UI + ViewModels exposing StateFlow<XState>.
                 Screens take the ViewModel and navigation lambdas only.

domain        →  model/, usecase/
                 Pure Kotlin domain models and use cases. No Android / iOS deps.
                 Use cases depend on repository interfaces.

data          →  model/, repository/, source/
                 Repository interface in commonMain, Impl takes a BleDataSource.
                 BleDataSource is `expect` in commonMain with `actual` stubs in
                 androidMain (AndroidBleDataSource) and iosMain (IosBleDataSource).
```

Dependency direction is one-way: **presentation → domain → data**. ViewModels never import platform code. Screens never see the `NavController`.

## Folder structure

```
BLEConfigurator/
├── build.gradle.kts                          Root — plugins with apply false
├── settings.gradle.kts                       Includes :androidApp and :shared
├── gradle.properties                         KMP + Android flags
├── gradle/libs.versions.toml                 Pinned version catalog
├── README.md                                 This file
├── androidApp/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml               BLE permissions + features
│       ├── java/com/bleconfigurator/android/
│       │   ├── BleConfiguratorApp.kt         Application — initKoin {…}
│       │   ├── MainActivity.kt               setContent { App() }
│       │   └── di/AndroidModule.kt           Android-specific Koin module
│       └── res/values/strings.xml
├── iosApp/iosApp/
│   ├── iOSApp.swift                          @main; KoinKt.doInitKoin()
│   ├── ContentView.swift                     UIViewControllerRepresentable
│   └── Info.plist                            Bluetooth usage descriptions
└── shared/
    ├── build.gradle.kts                      KMP + Compose; iOS targets only
    └── src/
        ├── commonMain/kotlin/com/bleconfigurator/
        │   ├── App.kt                        @Composable fun App() (single UI entry)
        │   ├── data/{model, repository, source}
        │   ├── domain/{model, usecase}
        │   ├── presentation/{viewmodel, ui/{navigation, screen, component, theme}}
        │   └── di/{Koin.kt, SharedModule.kt}
        ├── androidMain/kotlin/com/bleconfigurator/data/source/
        │   └── AndroidBleDataSource.kt       actual + Android stub class
        └── iosMain/kotlin/com/bleconfigurator/
            ├── MainViewController.kt         ComposeUIViewController { App() }
            └── data/source/IosBleDataSource.kt
```

> **Structural note** — the original layout draft placed `AndroidBleDataSource.kt` and `IosBleDataSource.kt` directly under `com/bleconfigurator/source/`. To keep them in the same package as the `expect interface BleDataSource` (`com.bleconfigurator.data.source`), the actuals were moved to `com/bleconfigurator/data/source/`. Kotlin requires `expect`/`actual` declarations to share a package.

## Compose Multiplatform setup — single UI entry point

`shared/src/commonMain/.../App.kt` is the only place real UI is mounted:

```kotlin
@Composable
fun App() {
    AppTheme {
        AppNavigation()
    }
}
```

- **Android** — `MainActivity.onCreate` calls `setContent { App() }` and nothing else.
- **iOS** — `shared/src/iosMain/.../MainViewController.kt` exposes
  `fun MainViewController(): UIViewController = ComposeUIViewController { App() }`,
  and `ContentView.swift` wraps it in `UIViewControllerRepresentable`.

Hard rule: no UI lives in `MainActivity` or `iOSApp.swift` beyond mounting `App()`. All screens, themes, and navigation are in `commonMain`.

## Koin initialization

`shared/src/commonMain/.../di/Koin.kt`:

```kotlin
fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    startKoin {
        appDeclaration()
        modules(sharedModule)
    }
}

fun doInitKoin() = initKoin()   // Swift-callable: KoinKt.doInitKoin()
```

- **Android** — `BleConfiguratorApp.onCreate` calls
  `initKoin { androidContext(this); androidLogger(); modules(androidModule) }`.
- **iOS** — `iOSApp.init()` calls `KoinKt.doInitKoin()`.

## Navigation rules

Routes live in `shared/.../presentation/ui/navigation/AppNavigation.kt` as `@Serializable` types in a `sealed interface Route`:

```kotlin
sealed interface Route {
    @Serializable data object Scan : Route
    @Serializable data class Device(val deviceId: String) : Route
    @Serializable data class Config(val deviceId: String) : Route
}
```

`NavHost` uses the type-safe `composable<Route.X> { backStackEntry -> backStackEntry.toRoute() }` form. **No string routes.** Screens receive navigation lambdas, never the `NavController`.

ViewModels are injected via `koinViewModel()` from `koin-compose-viewmodel-navigation`.

## iOS direct integration (no CocoaPods, no SPM)

The `shared/build.gradle.kts` declares three iOS targets — `iosArm64`, `iosSimulatorArm64`, `iosX64` — each producing a static framework named `Shared`. There is **no** `cocoapods {}` block and **no** `assembleXCFramework` task.

In Xcode the iOS app is wired manually. These steps must be configured in the Xcode project (the Gradle build alone cannot do this):

1. **Create an iOS app target in Xcode** pointing at `iosApp/iosApp/` (sources: `iOSApp.swift`, `ContentView.swift`, `Info.plist`).
   - Bundle Identifier: `com.bleconfigurator.ios`.

2. **Run Script build phase** — add a new "Run Script" phase **before** "Compile Sources":
   ```bash
   cd "$SRCROOT/.."
   ./gradlew :shared:embedAndSignAppleFrameworkForXcode
   ```
   This task is provided by the Kotlin Multiplatform plugin when iOS targets are declared. It builds the right slice for the active Xcode `CONFIGURATION` and `SDK_NAME` and embeds it into the app bundle.

3. **Build Settings → Framework Search Paths** — add:
   ```
   $(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)
   ```

4. **Link Binary With Libraries** — add `Shared.framework` set to **"Do Not Embed"**. The Run Script handles embedding and signing.

5. (Optional) Set `ENABLE_USER_SCRIPT_SANDBOXING = NO` if Xcode's sandboxing flags the Gradle script.

After this, build the iOS target from Xcode normally — the framework is rebuilt from Gradle on each build.

## How to add a new screen (MVVM checklist)

1. **Add a route** — extend `sealed interface Route` in `AppNavigation.kt`:
   ```kotlin
   @Serializable data class Foo(val arg: String) : Route
   ```

2. **Create the ViewModel** — in `presentation/viewmodel/FooViewModel.kt`, extend `androidx.lifecycle.ViewModel` with a `MutableStateFlow<FooState>` exposed as `val uiState: StateFlow<FooState>`. Use `viewModelScope` for coroutines.

3. **Create the Screen** — in `presentation/ui/screen/FooScreen.kt`:
   ```kotlin
   @Composable
   fun FooScreen(viewModel: FooViewModel, /* nav lambdas */) { … }
   ```

4. **Register the ViewModel in Koin** — add `viewModelOf(::FooViewModel)` (or equivalent) inside `sharedModule` in `di/SharedModule.kt`.

5. **Wire the route** — add a `composable<Route.Foo> { entry -> FooScreen(koinViewModel(), …) }` block to `NavHost` in `AppNavigation.kt`.

## How to run

### Android
```
./gradlew :androidApp:installDebug
```
Or open the project root in Android Studio and run the `androidApp` configuration.

### iOS
Open `iosApp/iosApp.xcodeproj` (you'll need to create the Xcode project on first checkout — see the iOS direct integration section above) and Run on a Simulator or device. The Run Script phase invokes Gradle, so the shared framework rebuilds automatically.

## BLE permission notes

The manifest and `Info.plist` already declare BLE-related permissions/usages:

**Android** (`androidApp/src/main/AndroidManifest.xml`):
- `BLUETOOTH_SCAN` with `usesPermissionFlags="neverForLocation"` (API 31+)
- `BLUETOOTH_CONNECT` (API 31+)
- `BLUETOOTH` and `BLUETOOTH_ADMIN` capped at `maxSdkVersion="30"`
- `ACCESS_FINE_LOCATION` capped at `maxSdkVersion="30"`
- `<uses-feature android:name="android.hardware.bluetooth_le" android:required="true" />`

Runtime permission requests for `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` (API 31+) and `ACCESS_FINE_LOCATION` (API ≤ 30) are **not yet implemented** — they should be added when the BLE feature work begins.

**iOS** (`iosApp/iosApp/Info.plist`):
- `NSBluetoothAlwaysUsageDescription` and `NSBluetoothPeripheralUsageDescription` — same explanatory string ("BLE Configurator uses Bluetooth to discover and configure your hardware device.").
- `UIBackgroundModes` array containing `bluetooth-central` so scanning can continue when backgrounded (subject to iOS's own scheduling).

## Pinned versions

See `gradle/libs.versions.toml`. Key pins:

| Component                              | Version |
|----------------------------------------|---------|
| Kotlin                                 | 2.3.21  |
| Android Gradle Plugin                  | 8.7.3   |
| Gradle wrapper                         | 8.10    |
| Compose Multiplatform                  | 1.10.3  |
| AndroidX Lifecycle (multiplatform)     | 2.9.4   |
| AndroidX Navigation Compose (multipl.) | 2.9.2   |
| Koin BOM                               | 4.2.0   |
| kotlinx-coroutines                     | 1.10.2  |
| kotlinx-serialization-json             | 1.7.3   |
| Kermit                                 | 2.0.5   |
| compileSdk / targetSdk                 | 35      |
| minSdk                                 | 26      |
| JVM target                             | 17      |

If a pinned version above fails to resolve at build time, swap it for the latest stable in the same major line on Maven Central (do **not** downgrade Kotlin or Compose Multiplatform). Record any swap here.

## Version substitutions

None at scaffold time. If you adjust a version in `libs.versions.toml`, document the change in this section so future contributors know why.

## Choices documented at scaffold time

- **`androidx.activity:activity-compose` was added** (`libs.androidx.activity.compose`) so `MainActivity` can call `setContent { App() }`. Pinned to 1.9.3 (stable, compatible with `compileSdk = 35`).
- **`BleDataSource` actuals were placed in `com/bleconfigurator/data/source/`** (matching the expect package) rather than `com/bleconfigurator/source/`. See the structural note above.
- **Gradle wrapper files (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) are not committed** in this scaffold. Run `gradle wrapper --gradle-version 8.10` once locally to generate them, or open the project in Android Studio and let it generate the wrapper.
- **No Xcode project file was generated.** This scaffold only provides the iOS sources (`iOSApp.swift`, `ContentView.swift`, `Info.plist`). Create the Xcode project pointing at `iosApp/iosApp/` and follow the iOS direct integration steps above on first setup.
