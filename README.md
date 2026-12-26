# Quran-ps4-companion

Control [Quran-ps4](https://github.com/Mikadolebg/Quran-ps4) from your
Android phone or tablet.

<p>
  <img src="docs/screenshots/consoles.png" alt="The PS4s found on the network" width="480"><br>
  <img src="docs/screenshots/remote.png" alt="The remote control" width="480">
</p>

[Quran-ps4](https://github.com/Mikadolebg/Quran-ps4) is my app to listen to
the Quran on a jailbroken PS4. This one finds the console on your Wi-Fi, so
you don't have to type its address. Tap it and you have the whole remote
control:

- Play, pause, jump, change the volume and the playback settings
- Browse and search the surahs and the reciters
- Manage your favourites and downloads

It only talks to your console. No account, no ads, no tracking.

It works on Android 8 and up, in 15 languages.

## Install

1. On the PS4, install
   [Quran-ps4](https://github.com/Mikadolebg/Quran-ps4/releases/latest), open
   it and turn on **Settings → Service → Remote control**. Turn on
   **Advanced page** too if you want the lists.
2. On your phone, get the APK from the
   [latest release](https://github.com/Mikadolebg/Quran-ps4-companion/releases/latest)
   and open it. Android will ask you to allow installs from your browser.
3. Open Quran Companion and tap your console.

## It doesn't find my PS4

- Check that both are on the same network. Guest Wi-Fi often keeps devices
  apart.
- Check that the remote control is still on, on the PS4.
- Search again with the button at the top right.

## Build

You need JDK 17 and an Android SDK with platform 36.

```sh
./gradlew assembleRelease
```

The APK ends up in `app/build/outputs/apk/release/`, signed with your debug
key. The screens' texts are in `app/src/main/res/values-*/strings.xml`.

The remote control is the page the console serves, so it updates with
Quran-ps4, not with this app.

If you publish your own version, change the `applicationId` in
`app/build.gradle.kts` and sign it with your own key. Describe the key in
`signing/signing.properties`, which Git ignores:

```properties
storeFile=release.p12
storePassword=...
keyAlias=...
keyPassword=...
```

## License

[GPLNC-1.0](LICENSE): the GPL-3.0 plus the
[No-Claude Clause](https://github.com/CodeOfMe/GPLNC).

Gradle's wrapper and Kotlin's library are under Apache-2.0.
