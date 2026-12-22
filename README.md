# Quran-ps4-companion

Quran Companion, an Android app that finds the PS4s of your network running
[Quran-ps4](https://github.com/Mikadolebg/Quran-ps4) and controls the
recitation from a phone or a tablet.

[Quran-ps4](https://github.com/Mikadolebg/Quran-ps4) is the homebrew that
plays the Quran on the console. This app needs it: install it first, from
[its latest release](https://github.com/Mikadolebg/Quran-ps4/releases/latest).

## Features

- Finds the consoles by itself and shows them by name: no address to type
- Everything the console's remote control page does: play, pause, jumps, the
  volume and the playback settings; with the advanced page on, the surahs,
  the reciters, the favourites, the downloads and the recent surahs, with
  their search
- A console that is on with its remote control off is named, with where to
  turn it on
- Works on the home network only: nothing goes through the Internet, and
  there is no account, no advertising and no tracking
- 15 languages: English, French, German, Dutch, Spanish, Italian,
  Portuguese, Polish, Turkish, Russian, Simplified and Traditional Chinese,
  Japanese, Korean and Arabic

## Requirements

- Android 8 or later
- A PS4 with [Quran-ps4](https://github.com/Mikadolebg/Quran-ps4) 1.0 or
  later, on the same network

## Installation

1. On the PS4, install and open Quran, then turn on **Settings → Service →
   Remote control**. **Advanced page**, below it, adds the lists.
2. On the phone or the tablet, download `Quran-Companion-1.0.apk` from the
   [latest release](https://github.com/Mikadolebg/Quran-ps4-companion/releases/latest)
   and open it. Android asks to allow the installation of apps from the
   browser the first time.
3. Open Quran Companion and choose the console.

## How it works

The app asks the network's PS4s for their names with the console's own
discovery, the one Remote Play uses (UDP port 987), then looks on each for
Quran's page, on the ports its service takes one of (8080 to 8089). It looks
once when it opens, when the network changes and when asked to: nothing runs
in the background.

The remote control is the page the console serves, shown in the app. So the
app does what the console's version of Quran does, in the console's language,
and follows its updates without one of its own. Only that page opens in the
app.

As the page, the app has no password: the remote control is meant for the
home network, and stays off on the console until it is turned on.

## Building

With JDK 17 or later and an Android SDK (`ANDROID_HOME`) with platform 36:

| Command | Result |
|---|---|
| `gradlew assembleRelease` | The APK, in `app/build/outputs/apk/release/` |
| `gradlew testReleaseUnitTest` | The tests, over real sockets with made-up consoles |
| `gradlew lintRelease` | Android's static checks, any warning being an error |

The app is written in Kotlin, without any library but Android's.

### Signing your own version

Android installs an update only when it is signed with the same key as the
app installed. The key of this repository's releases is private, so a
version of your own takes its own key, and its own `applicationId` in
`app/build.gradle.kts` to be installed beside this one. Make a key with
`keytool`, and describe it in `signing/signing.properties`, which Git
ignores:

```properties
storeFile=release.p12
storePassword=...
keyAlias=...
keyPassword=...
```

Without that file, the APK is signed with the machine's debug key: enough to
try it.

## Translations

The texts are in `app/src/main/res/values-<language>/strings.xml`, English
(`values/`) being the reference. The path of the console's settings
(`remote_path`) uses the words Quran-ps4 shows in that language. The remote
control's own texts come from the console.

## License

[GPLNC-1.0](LICENSE): the [GNU GPL, version 3](docs/GPL-3.0.txt), plus the
[No-Claude Clause](https://github.com/CodeOfMe/GPLNC), which grants no right
to Anthropic, its models or its products. Anyone else may use, study, change
and share the code; a version that is distributed comes with its source,
under the same license. It covers every version, 1.0 included.

Gradle's wrapper (`gradle/`, `gradlew`) and Kotlin's library keep their own,
Apache-2.0.
