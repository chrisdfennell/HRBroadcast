# HR Broadcast

Broadcasts heart rate from a Wear OS watch to an exercise bike (via the standard
**Bluetooth LE Heart Rate Profile**) and mirrors the live reading on a companion
Android phone app with HR zones and out-of-zone alerts.

The bike sees the watch as a regular HR strap (like a Polar H10 / Wahoo TICKR).

## Modules

| Module     | What it does                                                                 |
|------------|------------------------------------------------------------------------------|
| `:shared`  | BLE UUIDs (HR Service `0x180D`, Measurement `0x2A37`), shared data classes.  |
| `:wear`    | Watch app. Reads HR via Health Services, runs a BLE GATT server, relays to phone. |
| `:mobile`  | Phone app. Receives HR mirror, controls start/stop, configures zones + alerts. |

## Prerequisites

- Android Studio (Hedgehog / Iguana / newer recommended)
- JDK 17 (Android Studio bundles one)
- A **Wear OS 3+** watch (Galaxy Watch 4 or newer) with developer options + ADB debugging enabled
- A paired Android phone (Android 8+ / API 26+)
- An exercise bike that pairs with BLE HR straps

## First-time setup in Android Studio

1. **File → Open** → select `c:\programming\HRBroadcast` (this directory).
2. When prompted to use the Gradle wrapper, accept. Android Studio will generate
   `gradlew`, `gradlew.bat`, and `gradle/wrapper/*` automatically on the first sync.
3. Let Gradle sync complete. SDK components for `compileSdk 35` and Wear OS will be
   downloaded if you don't have them.
4. After sync, you should see three run configurations: `mobile`, `wear`, and
   (auto-discovered) the `:shared` library.

If sync fails because Gradle wrapper files are missing, in a terminal at the
project root run:

```powershell
gradle wrapper --gradle-version 8.10.2
```

(requires a system Gradle install) **or** simply re-open the project and accept the
"Setup Wrapper" prompt.

## Building & deploying

### Watch

1. Connect the Galaxy Watch over ADB (`adb devices` should list it). If pairing
   the watch over Wi-Fi: `adb pair <watch-ip>:<port>` then `adb connect <watch-ip>:<port>`.
2. Select the `wear` run configuration and your watch as the target.
3. Run. Approve permissions on the watch: **Body Sensors**, **Nearby devices**
   (Bluetooth advertise/connect), **Notifications**.

### Phone

1. Connect your Android phone via USB with USB debugging on.
2. Select the `mobile` run configuration and your phone.
3. Run. Approve the notification permission when prompted.

Both devices must be signed in to the same Google account and paired through the
Galaxy Wearable or Pixel Watch companion app — that's what gives us the Wearable
Data Layer link.

## Using it

1. On the **watch**: tap the heart icon to start broadcasting. The screen shows
   live BPM and "Advertising…" until the bike connects.
2. On the **bike**: open the HR pairing menu and scan. The watch appears as
   `Galaxy Watch …` (or whatever its BT name is) under the heart rate sensors
   list. Pair/connect.
3. The watch screen will show "Bike connected (1)". The phone app mirrors live
   HR, current zone, and bike connection state.
4. Out-of-zone alerts post a notification on the phone whenever HR crosses the
   configured target band. Configure max HR + target zone via the gear icon.

You can also start/stop the broadcast from the **phone** app — it sends a
control message over the Data Layer, and the watch starts the foreground
service without you having to touch it.

## How the BLE bit works

The watch opens a BLE GATT server with one primary service:

- **Heart Rate Service** (UUID `0000180D-…`)
  - **Heart Rate Measurement** characteristic (UUID `0000180D-…`/`2A37`), property `NOTIFY`
  - **Body Sensor Location** characteristic (`2A38`), property `READ`, returns "Wrist"

It advertises connectable with the HR service UUID in the advertisement data, so
any standard HR-strap-scanning peripheral (bikes, Zwift, etc.) discovers it. When
a client subscribes (writes `01 00` to the CCCD `2902`), each new HR sample from
Health Services is encoded as `[flags=0x00][bpm_uint8]` and notified.

## Architecture notes

- **Wear → Phone** state uses `MessageClient` from `play-services-wearable`. HR
  samples are serialized as 12-byte payloads (`int32 bpm + int64 timestampMs`).
- **Foreground service** on the watch (type `health`) holds the GATT server and
  the Health Services HR subscription open.
- A single `BroadcastState` singleton bridges the service and Compose UI on the
  watch; same pattern (`PhoneState`) on the phone.
- HR zones are computed from `% of maxHr` (standard 5-zone model). Alerts are
  debounced by tracking last in-zone state — no spam when HR bounces around the
  threshold.

## Caveats

- Galaxy Watches running One UI have aggressive battery saving that can suspend
  background BLE. Keep the watch awake (workout mode on, or screen on while
  riding) for reliable streaming.
- The Heart Rate Measurement format we send is the minimal UINT8 variant. Some
  finicky devices want UINT16 — easy to extend in `BleHeartRateProfile.encodeMeasurement`.
- No persistent workout log yet (you asked for live mirror + controls + alerts).
  Adding one would mean a Room DB and a history screen.

## File map (the parts you'll touch most)

- `wear/.../ble/HeartRateGattServer.kt` — BLE peripheral + advertiser
- `wear/.../broadcast/HeartRateBroadcastService.kt` — foreground service wiring it all
- `mobile/.../ui/MainScreen.kt` — live HR + connection status
- `mobile/.../ui/SettingsScreen.kt` — zones + alerts config
- `shared/.../BleHeartRateProfile.kt` — UUIDs + payload encoding
