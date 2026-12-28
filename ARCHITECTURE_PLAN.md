# Xtriotunnel App — Architecture Plan

## 1. App Overview
- **App Name:** Xtriotunnel App
- **Package ID:** `com.nh.xtriotunnelapp`
- **Min / Target / Compile SDK:** `26 / 35 / 35`
- **Toolchain:** JDK 17 · Gradle 8.7 · AGP 8.5.2 · Kotlin 2.0.21 · Compose BOM 2024.10.01 · `org.jetbrains.kotlin.plugin.compose`
- **Persistence:** Offline-only `SharedPreferences` + `org.json.JSONObject` / `JSONArray` (zero Room/KSP/Hilt annotation processors).
- **Release & Safety:** `android.enableR8.fullMode=false`, `buildFeatures { compose = true; buildConfig = true }`, `lint { checkReleaseBuilds = false; abortOnError = false }`, no secrets, no extra `.github/workflows/*.yml`.
- **Engine Transparency:** Connection telemetry and payload/handshake steps run in a self-contained **Local Engine** (with optional read-only TCP socket reachability probe toggle in Settings). Every feature works 100% offline end-to-end.

## 2. Theme Palette
### Warm Light Theme (Default)
- Background: `#F6F2EB` (Warm Alabaster)
- Surface: `#FFFFFF` (Crisp White)
- Surface Variant: `#EDE7DC` (Soft Sand)
- Primary: `#0D6E66` (Deep Tunnel Teal)
- Secondary: `#C87A19` (Warm Amber)
- Tertiary / Connected: `#10966B` (Signal Emerald)
- Error: `#C93B32` (Warm Coral Red)
- On Background / Surface: `#1E1B18` (Warm Charcoal)
- On Surface Variant: `#675F56` (Muted Stone)
- Outline: `#D9D1C5`

### Dark Mode (Persisted Toggle)
- Background: `#0E1414` (Deep Obsidian Teal)
- Surface: `#151F1F` (Slate Teal)
- Surface Variant: `#1E2B2B` (Elevated Slate)
- Primary: `#2DD4BF` (Luminous Teal)
- Secondary: `#F5A623` (Amber Glow)
- Tertiary / Connected: `#34D399` (Mint Signal)
- Error: `#F87171` (Soft Coral)
- On Background / Surface: `#F3EFEA` (Warm Ivory)
- On Surface Variant: `#A0ACA9` (Cool Sage)
- Outline: `#2A3B3B`

## 3. Navigation Routes (`navigation/AppRoutes.kt`)
| Route | Tab Label | Screen | Purpose |
|---|---|---|---|
| `home` | Home | `HomeScreen` | Connection hero control, live throughput sparkline, quick profile/tweak selectors, quick toggles, recent session summary |
| `servers` | Servers | `ServersScreen` | Search, protocol filters, sort, ping check, favorites, add/edit/duplicate/delete server profiles, JSON import/export |
| `tweaks` | Tweaks | `TweaksScreen` | Saved payload tweaks library + interactive Payload Builder with live preview, validator, copy, and save |
| `logs` | Logs | `LogsScreen` | Filterable live console log viewer + network diagnostics runner, MTU/bandwidth calculator, and session history |
| `settings` | Settings | `SettingsScreen` | Theme toggle, tunnel engine options, DNS/MTU config, split-tunnel app routing rules, full backup JSON import/export, about info |

## 4. Data Models & Storage (`model/`, `data/`)
- `TunnelModels.kt`:
  - Enums: `TunnelProtocol`, `ConnectionState`, `LogLevel`, `SplitMode`, `DnsPreset`, `RoutingRuleMode`, `ServerSortOption`, `ProbeMode`
  - Models: `ServerProfile`, `PayloadTweak`, `PayloadBuilderState`, `LogEntry`, `SessionRecord`, `TrafficSample`, `SplitAppRule`, `AppSettings`, `DiagnosticCheckResult`, `DiagnosticStatus`, `MtuEstimate`, `BackupSnapshot`
- `SeedData.kt`: Rich realistic offline starter servers, payload tweaks, sample split-app rules, and initial welcome logs.
- `TunnelJsonCodec.kt`: Strict `org.json.JSONObject`/`JSONArray` serialization using `optString`, `optInt`, `optLong`, `optBoolean`, `optDouble` exclusively. Also provides payload syntax validator, config URI generator, MTU calculator, and local diagnostics evaluator.
- `TunnelPreferencesRepository.kt`: Thread-safe `SharedPreferences` repository persisting servers, tweaks, settings, session history, split-app rules, active server/tweak IDs, and logs.

## 5. State Management (`viewmodel/`)
- `TunnelUiState.kt`: Immutable UI state snapshot.
- `XtriotunnelViewModel.kt`: `AndroidViewModel` owning `StateFlow<TunnelUiState>`, coroutine connection state machine (Disconnected → Connecting → Handshaking → Connected → Reconnecting), live throughput ticker, optional non-blocking TCP ping probe with offline fallback, CRUD for servers/tweaks/split-app rules, payload builder actions, diagnostics runner, backup export/import, and log management.

## 6. Bottom-Up File & Dependency Map
```
settings.gradle.kts
build.gradle.kts
gradle.properties
gradle/wrapper/gradle-wrapper.properties
app/build.gradle.kts
app/proguard-rules.pro
app/src/main/AndroidManifest.xml
app/src/main/res/values/strings.xml
app/src/main/res/values/themes.xml
app/src/main/res/drawable/ic_launcher_background.xml
app/src/main/res/drawable/ic_launcher_foreground.xml
app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml

com.nh.xtriotunnelapp.model.TunnelModels.kt           (no internal deps)
com.nh.xtriotunnelapp.data.SeedData.kt                (imports model.*)
com.nh.xtriotunnelapp.data.TunnelJsonCodec.kt         (imports model.*, org.json.*)
com.nh.xtriotunnelapp.data.TunnelPreferencesRepository.kt (imports model.*, data.SeedData, data.TunnelJsonCodec)
com.nh.xtriotunnelapp.viewmodel.TunnelUiState.kt      (imports model.*)
com.nh.xtriotunnelapp.viewmodel.XtriotunnelViewModel.kt (imports model.*, data.*, viewmodel.TunnelUiState)
com.nh.xtriotunnelapp.ui.theme.Color.kt               (no internal deps)
com.nh.xtriotunnelapp.ui.theme.Type.kt                (no internal deps)
com.nh.xtriotunnelapp.ui.theme.Theme.kt               (imports ui.theme.Color, Type)
com.nh.xtriotunnelapp.ui.components.CommonComponents.kt (imports model.*, ui.theme.*)
com.nh.xtriotunnelapp.ui.components.TrafficChart.kt   (imports model.TrafficSample)
com.nh.xtriotunnelapp.ui.components.ServerEditorDialog.kt (imports model.*, ui.components.*)
com.nh.xtriotunnelapp.ui.components.TweakEditorDialog.kt  (imports model.*, ui.components.*)
com.nh.xtriotunnelapp.ui.components.JsonTransferDialog.kt (imports model.*, androidx.compose.*)
com.nh.xtriotunnelapp.ui.screens.HomeScreen.kt        (imports model.*, viewmodel.*, ui.components.*)
com.nh.xtriotunnelapp.ui.screens.ServersScreen.kt     (imports model.*, viewmodel.*, ui.components.*)
com.nh.xtriotunnelapp.ui.screens.TweaksScreen.kt      (imports model.*, viewmodel.*, ui.components.*, data.TunnelJsonCodec)
com.nh.xtriotunnelapp.ui.screens.LogsScreen.kt        (imports model.*, viewmodel.*, ui.components.*, data.TunnelJsonCodec)
com.nh.xtriotunnelapp.ui.screens.SettingsScreen.kt    (imports BuildConfig, model.*, viewmodel.*, ui.components.*)
com.nh.xtriotunnelapp.navigation.AppRoutes.kt         (imports Icons.Rounded.*)
com.nh.xtriotunnelapp.navigation.XtriotunnelAppScaffold.kt (imports navigation.AppRoutes, ui.screens.*, viewmodel.*, model.*)
com.nh.xtriotunnelapp.MainActivity.kt                 (imports ui.theme.XtriotunnelTheme, navigation.XtriotunnelAppScaffold, viewmodel.XtriotunnelViewModel)
```
