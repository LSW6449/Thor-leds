# Thor LEDs

Control every LED in the joystick rings of the **AYN Thor**: 115 effects, screen sync, controller-reactive lighting
and an animation editor.

**[⬇ Download the APK](https://github.com/LSW6449/Thor-leds/releases)** · [Français](README.fr.md)

> **Beta.** Tested on a single console. Independent project, not affiliated with AYN. Use at your own risk.

| Effects | Editor |
|---|---|
| ![Effect list](docs/effects-en.png) | ![Animation editor](docs/editor-en.png) |
| **Shuffle** | **Customize** |
| ![Shuffle mode](docs/shuffle-en.png) | ![Customize tab](docs/customize-en.png) |

## Features

- **LED by LED**: 4 per ring, each with its own color
- **[115 effects](docs/EFFECTS.md)**: colors, motion, glows, themes, and 22 that react to sticks, buttons and triggers
- **Screen sync**: the rings pick up the colors of the picture
- **Animation editor**: up to 16 frames painted LED by LED, faded or sharp
- **Shuffle**: effects, colors and your creations change on their own, from your favorites only if you like
- **Scenes and favorites**, with export and import to a file
- **Six languages**: English, French, Spanish, German, Italian and Portuguese, switched with the button at the top
- Quick settings tile, resumes at startup, fully usable with the controller
- When turned off, the app hands the rings back to AYN's own settings

Outside the Controller family, no effect flashes an LED more than 3 times per second.

## Install

1. On the console, download the APK from the [Releases page](https://github.com/LSW6449/Thor-leds/releases).
2. Open it and allow the installation if Android asks.
3. Start **Thor LEDs** and pick an effect.

You need an AYN Thor with its original system (Android 13). On other devices the app opens but controls nothing.

## Security and privacy

- **System privileges**: apps are not allowed to reach the LEDs, so this one starts a small program
  ([`native/thorleds.c`](native/thorleds.c)) as root through `PServerBinder`, a service already present on the console.
  The program only accepts this app, only receives colors and the order to follow the controller, and stops with the app.
  The console is not modified.
- **No internet access**: the app does not request the permission and collects nothing.
- **Screen and controller**: read only during the effects that use them. Nothing is recorded.

## How it works

Each joystick has an HTR3212 chip (I2C address 0x3c, bus 3 on the left, bus 6 on the right) driving 4 RGB LEDs.

- **LED by LED**: `native/thorleds.c` checks the chip names, then writes the colors to both chips.
- **Controller**: the same program reads the built-in controller (`/dev/input`, read-only), and nothing else.
- **Fallback**: `/sys/class/sn3112l/led` and `sn3112r` can only color a whole ring. The app then says why.

Screen sync uses MediaProjection, so Android asks for permission each time. Logs: `adb logcat -s ThorLeds`.

AYN does not document these interfaces, and a firmware update may change them. They are known thanks to
[AmbiAnalog](https://github.com/mkaflowski/AmbiAnalog), [Bifrost](https://github.com/Pollux-MoonBench/Bifrost),
[StickLed](https://github.com/merlone28/StickLed) and above all
[StickLab](https://github.com/EmuMcLovin/StickLab/pull/3), which mapped the Thor's buses, registers and LED positions.

## Build

JDK 17+ and Android SDK 36: `./gradlew assembleDebug`, and `./gradlew testDebugUnitTest` for the tests.

Signed build: `./gradlew assembleRelease -PthorKey=/path/keystore.properties`. Never commit that file
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or the key.

The native program is included prebuilt; to rebuild it: `ANDROID_NDK=... native/build.sh`.

## Translations

Texts are in `app/src/main/res/values*/strings.xml`. Corrections are welcome. Code comments are in French.

## License

[MIT](LICENSE)
