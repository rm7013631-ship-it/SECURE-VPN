# SecureVPN

A Kotlin and Jetpack Compose Android VPN client built on native **OpenVPN 3** (`VpnService`) with live public relays from **VPN Gate**, custom `.ovpn` profile support, real-time 4-stage handshake progress, and public exit IP verification.

## Features

- **Real OpenVPN 3 Tunneling**: Routes device traffic (`redirect-gateway def1` + `mssfix 1400`) through Android `VpnService` using `vpnprotocols-openvpn` (`libovpn3.so`) for web browsers, messaging apps (e.g., Telegram), and general network traffic.
- **All Countries & Live Relays**: Fetches live relay lists from VPN Gate, groups servers by country (retaining top relays per country), measures real TCP socket latency, and supports automatic same-country and cross-country fallback on connection failures.
- **Live VPN Progress & Streaming Logs**: Interactive progress card on the Home screen opens a detailed 4-stage pipeline sheet (`Relay Reachability Probe` → `TLS Handshake` → `Android TUN & Routing` → `Exit IP Verification`) alongside live OpenVPN 3 engine logs and connect/cancel/disconnect controls.
- **Public IP & Traffic Telemetry**: Verifies active exit IP, country, city, and ISP via `ipwho.is` (with `api64.ipify.org` fallback) and tracks session upload/download bytes, speeds, and duration via `TrafficStats`.
- **Pro Tunneling Tools & Split Tunneling**:
  - Selectable DNS resolvers (`Cloudflare 1.1.1.1`, `Google 8.8.8.8`, `AdGuard DNS`, or `VPN Server DNS`).
  - Custom `.ovpn` configuration file import via the Android document picker.
  - Per-app split tunneling (exclude chosen installed apps from the VPN tunnel) and LAN bypass toggle.
- **Diagnostics & Offline Preferences**: Built-in reachability and permission checks, local session history, and on-device settings persisted with Jetpack DataStore.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose (Material 3, Edge-to-Edge), StateFlow + `AndroidViewModel`
- **VPN Engine**: `io.github.tim06:vpnprotocols-openvpn:3.0.4` & `vpnprotocols-base:3.0.4` (OpenVPN 3 native library)
- **Networking & Storage**: OkHttp, Jetpack DataStore Preferences
- **Testing**: JUnit 4, Robolectric, Compose UI Test (`@Config(sdk = [35])`)

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — App entry point, permission flows (`POST_NOTIFICATIONS`, `VpnService.prepare`), navigation, and modal sheets
- `app/src/main/java/com/example/SecureVpnApplication.kt` — OpenVPN 3 library initialization, foreground notification factory, split-tunnel app filter, and runtime log file management
- `app/src/main/java/com/example/vpn/VpnController.kt` — Tunnel lifecycle management, TCP pre-probing, auto-fallback, log-driven progress tracking, disconnect safety timeout, and traffic telemetry
- `app/src/main/java/com/example/data/remote/` — `VpnGateClient`, `OvpnConfigSanitizer`, and `IpLookupClient`
- `app/src/main/java/com/example/data/local/` — `VpnPreferencesRepository` (DataStore persistence)
- `app/src/main/java/com/example/ui/` — `SecureVpnViewModel`, Material 3 theme, custom Canvas artwork (`VpnArtwork.kt`), and screens (`HomeScreen`, `ConnectionProgressSheet`, `ServerListSheet`, `StatsScreen`, `ProToolsScreen`, `HelpScreen`, `SettingsSheet`)
- `src/SecureVPN.apk` — Prebuilt debug APK (`arm64-v8a`, `armeabi-v7a`, `x86_64`, ~23 MB) ready for device installation

## Build & Test

- **Minimum / Target SDK**: `minSdk 24` / `targetSdk 36` (`compileSdk 36.1`)
- **Application ID**: `com.aistudio.securevpn.kqztmr`

Run unit and Robolectric UI tests:

```bash
./gradlew :app:testDebugUnitTest
```

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

The compiled APK is output to `app/build/outputs/apk/debug/app-debug.apk` (and mirrored to `src/SecureVPN.apk`).
