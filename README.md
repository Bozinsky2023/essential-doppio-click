# Essential double click

Android app for Nothing phones: double-click the Essential key to open the app you choose.
It can also free the key from its default Nothing OS functions. It needs no Shizuku or root,
asks for no network permission and writes no logs.

## Usage

1. Install the APK and open **Essential double click**.
2. Tap **Free the key** and pick the presses to free: single, double, triple, long or all.
   If a step has to run on a PC, the app shows the exact `adb` command to copy or share.
3. Pick an app from the list or type its package name, for example `com.android.settings`.
4. **Open now** opens it straight away, **Set double click** assigns it to the key.
5. Tap **Open accessibility settings** and turn the service on. You do this once: Android turns it
   back on after every reboot, when you unlock the phone.

If Android blocks the switch with "Restricted setting": Settings > Apps > Essential double click >
top-right menu > Allow restricted settings.

## Freeing the key

Nothing OS uses the key in two places:

| Function | Presses | How it is freed |
| --- | --- | --- |
| Essential Voice, while the keyboard is open | double, long | one setting each, changed by the app |
| Essential Recorder, in every other case | all | the package is removed for the user, from a PC |

- The app can change the two voice settings only with `WRITE_SECURE_SETTINGS`, which has to be
  granted once from a PC. The command shown by the app includes it.
- Essential Recorder receives every press and tells the gestures apart by itself, so it cannot be
  freed for one press type only: removing it frees all of them, whichever you pick.
- The app assigns only the double click. The other freed presses do nothing.

The full command, for **All**:

```
adb shell "pm grant it.essential.doppioclick android.permission.WRITE_SECURE_SETTINGS; settings put secure nt_essential_voice_action_double_click 2; settings put secure nt_essential_voice_action_hold 2; pm uninstall --user 0 com.nothing.ntessentialrecorder"
```

**Restore defaults** undoes it. Essential Recorder stays on the system partition and comes back with:

```
adb shell "cmd package install-existing com.nothing.ntessentialrecorder"
```

## How it works

An accessibility service receives the hardware keys and looks for two presses within 500 ms of the
key with hardware code 250 (Nothing Phone (4a)). Other keys pass through unchanged and the screen
content is never read. The code may differ on other models: change it in `KeyService.java`.

## Building

GitHub Actions builds the APK on every push: **Actions** > latest run > **Artifacts**.
To build locally you need JDK 17, the Android SDK and Gradle 8.13: `gradle assembleDebug`.

From version 1.3 every GitHub build has the same signature, so a new version installs over the old
one and keeps the chosen app, the service and the permission. To move from 1.2 or earlier, uninstall
the old version one last time.

The signing key is not in the repository: the workflow reads it from the `SIGNING_KEY` secret, a
PKCS12 file encoded in Base64. Local builds use the debug key of the PC, so they do not install over
the GitHub ones.

# Dot calendar

A second app in this repository (folder `calendar`): a home screen widget with the month and the next
events, in the style of Nothing OS. It needs Android 12 or later.

1. On the phone, add the Hotmail account in the system settings and turn on calendar sync. The events
   must be visible in the phone calendar app.
2. Install the `dot-calendar` APK from **Actions** > latest run > **Artifacts** and open the app.
3. Allow the calendar, check that the Hotmail calendar is in the list and tap **Add the widget**.

The widget shows every calendar turned on in the calendar app, and refreshes when one changes and at
midnight. Resize it down to 2x2 for today and the next event only. It only reads the calendar and has
no network permission: Android does the sync.

The font is [Doto](https://github.com/oliverlalan/Doto), under the SIL Open Font License
(`calendar/licenses/Doto-OFL.txt`).
