# Auto USB Tethering

## What Android allows
On Android 10–15, the public SDK gives a normal app no way to switch USB tethering on or off. This app detects a computer, posts a one-tap notification, adds a Quick Settings tile and can open the tethering screen for you. You flip the switch.

**Hands-free, built into Android:** enable Developer options, then set *Default USB configuration* to *USB tethering*. Support varies by phone maker; unlock the phone after plugging in.

## Build the APK
- **Android Studio:** open this folder, let Gradle sync (JDK 17, SDK 35), then Build > Build APK(s).
- **No Android Studio:** push the folder (including `.github`) to a GitHub repository, open Actions > Build APK > Run workflow, and download the `apk` artifact.
- **Command line** (Gradle and Android SDK installed): `gradle wrapper --gradle-version 8.9`, then `./gradlew assembleDebug`.

Output: `app/build/outputs/apk/debug/app-debug.apk`. Install with `adb install -r app-debug.apk`, or open it on the phone and allow installs from unknown apps.

## Phone setup
1. Open the app, turn on **Auto prompt on computer** and allow notifications.
2. Optional: turn on **Open tethering screen on plug-in** and allow "Display over other apps". If you see "Restricted setting": App info > ⋮ > Allow restricted settings.
3. Edit Quick Settings and add the **USB Tethering** tile.
4. Set the app's battery use to Unrestricted. After a Force stop, open the app once.

## Version limitations
| Android | Effect |
|---|---|
| 10+ | Background screen launches are blocked, so you need the notification or overlay permission |
| 12+ | Background service starts are restricted; starting at boot is an allowed exception |
| 13+ | Notification permission is needed for the prompt |
| 14+ | The service declares the `connectedDevice` type; the tile uses a PendingIntent |
| 15 | Edge-to-edge screen; `connectedDevice` services may still start at boot |

## Detection and status
- "Computer" means Android reports USB power. Some USB-C or high-power PC ports report as a charger; use the tile then.
- Tethering status is inferred from an active `rndis`, `ncm` or `usb` network interface.
- Android ends USB tethering itself when you unplug.
- The tethering screen opens through the undocumented `android.settings.TETHER_SETTINGS` intent, with Wireless settings as fallback.
