# Phone companion: Zepp message test

Small Android app for exercising Gadgetbridge's Zepp OS watch-app bridge. It is a test tool, not a product.

Package: `nodomain.freeyourgadget.zeppos.messagetest`, launcher name "Zepp message test". Requires Android 8 (API 26) or newer.

It only works with a Gadgetbridge build that contains the Zepp OS watch-app message bridge. A Gadgetbridge without the bridge ignores these intents.

## What it does

Phone to watch uses the existing Gadgetbridge Intent API command:

`nodomain.freeyourgadget.gadgetbridge.command.SEND_WATCH_APP_MESSAGE`

Extras:

- `device`: watch MAC address, as shown in Gadgetbridge
- `appId`: Zepp app id as a decimal string, for example `3266001`
- `payload`: standard base64 of the exact bytes, with `=` padding and no newlines
- `replyTo`: a `PendingIntent` created by this app

Gadgetbridge reads the creator package from `replyTo`. That is how it learns which Android package may receive replies. The Zepp app id is not that package, and it is not permission to read the traffic.

Watch to phone arrives as:

`nodomain.freeyourgadget.gadgetbridge.action.WATCH_APP_MESSAGE`

Extras: `device`, `appId`, `payload` (base64). It is addressed with `setPackage` to the registered companion only. There is no implicit broadcast.

Xiaomi and Garmin still send the `payload` string through as UTF-8. Only the Zepp OS implementation treats that string as base64. This app always base64-encodes, so use it with a Zepp OS device.

## Gadgetbridge package

The first field is the package of the Gadgetbridge build you run. It is prefilled with the mainline package `nodomain.freeyourgadget.gadgetbridge`. Nightly is `nodomain.freeyourgadget.gadgetbridge.nightly`. If you built a separately named debug Gadgetbridge so it can sit beside your normal install, enter that build's package instead.

## Security

- The opt-in `third_party_apps_watch_app_messages` (Developer settings, Intent API, Allow watch app messages) is off until you enable it per device. While it is off, Gadgetbridge does not send to the watch and does not deliver watch messages.
- Enabling it allows any app on the phone to send to a Zepp app id, which is the existing Intent API trust model. It does not check the sender's package or signature.
- `replyTo` selects the recipient. Android sets the creator package; a string extra cannot name a different package. A later registration for the same watch and app id replaces the previous one. That is recipient selection, not proof that the Android app is the rightful companion.
- Messages with no registered companion, or a companion package that is not installed, are dropped.
- This app does not rebroadcast received payloads. Its receiver ignores intents that are not explicitly addressed to it. It does not authenticate that Gadgetbridge was the sender.
- Received payloads stay in memory for the test screen. They are not written to logcat or disk.

## Build

The Gradle file uses Gadgetbridge's version catalog, so build it inside a Gadgetbridge checkout. With Android SDK platform 37.0 installed:

1. Copy this `phone` directory to `examples/zepp-os-watch-message` in the Gadgetbridge tree.
2. Add these lines to Gadgetbridge's `settings.gradle.kts`:

   ```kotlin
   include(":zepp-os-watch-message")
   project(":zepp-os-watch-message").projectDir = file("examples/zepp-os-watch-message")
   ```

3. Build and install:

   ```sh
   ./gradlew :zepp-os-watch-message:assembleDebug
   adb install -r examples/zepp-os-watch-message/build/outputs/apk/debug/zepp-os-watch-message-debug.apk
   ```

Unit checks that do not need a device:

```sh
./gradlew :zepp-os-watch-message:testDebugUnitTest
```

A prebuilt debug APK is attached to this repository's release.

## Use

1. Enter the Gadgetbridge package, the watch address from Gadgetbridge's device info (`AA:BB:CC:DD:EE:FF` format), and the decimal app id.
2. Tap **Listen**. That registers this app as the recipient and does not send a watch payload. The status reads "Listening. Replies for this app id come only to this app." Leave the screen open; the process has to stay alive to show a message.
3. Messages from the watch app appear under **Received** as a line with the watch address, `app <id>` and the byte count, followed by the text.
4. Type text and tap **Send**. The UTF-8 bytes are base64-encoded into `payload`, and the status shows "Sent N bytes."
5. If the watch disconnects, further sends are dropped until it is initialized again. Nothing is queued.

The largest accepted body is 393216 bytes, from half of Android's 1 MiB Binder transaction limit and base64's 4/3 expansion. Larger sends are rejected on the phone.
