# DeDroid Auto

**Hear your messages in Android Auto, without Google Assistant.**

DeDroid Auto shows your recent chats on the car screen. Tap one and the app reads it aloud. It never starts reading on its own when a message arrives.

It is made for **degoogled Android phones**, such as those running /e/OS with microG, where Google Assistant is not available to read messages.

### [⬇ Download the latest APK](https://github.com/INeDiA/dedroid-auto/releases/latest)

Free, open source, no ads, no internet access. The app is in English and Italian.

<p align="center">
  <img src="docs/screenshots/car-split.png" width="98%" alt="In the car: the list of chats in DeDroid next to the map of a navigation app">
</p>

<p align="center">
  <img src="docs/screenshots/car-list.png" width="49%" alt="In the car: Read all new messages, then four chats with new messages from WhatsApp, Telegram and SMS, each with the icon of its app">
  <img src="docs/screenshots/car-reading.png" width="49%" alt="In the car: the chat with Emma being read, with the contact photo and the previous, pause and next buttons">
</p>

<p align="center"><em>In the car. Chats, contact photo and location are made up. The map is from <a href="https://www.magicearth.com">Magic Earth</a>, a separate app; map data © <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>.</em></p>

<p align="center">
  <img src="docs/screenshots/home.png" width="30%" alt="DeDroid Auto on the phone: notification access is on, followed by the voice, reading, messaging apps and language sections">
  <img src="docs/screenshots/reading.png" width="30%" alt="Reading options: read the sender, skip emoji and web addresses, leave out groups, show the text in the list">
  <img src="docs/screenshots/apps.png" width="30%" alt="Messaging apps: a switch for each app you want to hear">
</p>

<p align="center"><em>On the phone.</em></p>

## What it does

- Lists the conversations from the messaging apps **you** choose, with the newest first.
- Reads the new messages in a chat when you tap it. If you have already heard them all, it repeats the last three.
- Reads all new messages, one chat after another, with a single tap.
- Shows the contact photo while a chat is read, or the app icon if there is no photo.
- Can play the original recording of WhatsApp voice messages (optional).
- Can skip emoji and web addresses, leave out groups, and say who wrote each message.
- Reads in Italian, in English, or picks between the two for each chat.

It only listens. You cannot reply to messages with it.

## What you need

- A phone with **Android 13 or later**.
- **Android Auto already installed and working** with your car. DeDroid Auto does not install it or fix it.
- A **text-to-speech engine**. If your phone has none, install [eSpeak NG](https://f-droid.org/packages/com.reecedunn.espeak/) from F-Droid: it is free, light and works offline.

So far the app has been tested only on /e/OS with Android 16. It may work on other phones, but nobody has confirmed it yet.

## Install

1. On your phone, open the [latest release](https://github.com/INeDiA/dedroid-auto/releases/latest) and download the file ending in `.apk`.
2. Open the file. If Android asks, allow your browser or file manager to install apps.
3. Open **DeDroid**.

To update, install the newer APK over the old one. Your settings are kept.

## Set up your phone

1. **Notification access.** In DeDroid, tap **Turn on access** and enable DeDroid Auto. This is how the app sees your messages.
   If Android says the setting is restricted, open the phone's **Settings → Apps → DeDroid Auto**, tap the **⋮** menu, choose **Allow restricted settings**, then try again.
2. **Voice.** Open **Voice**, choose the **Voice language** (it starts on Italian) and tap **Test the voice**. If you hear it, you are ready.
3. **Messaging apps.** An app appears under **Messaging apps** after its first message arrives. Every app starts switched off: switch on the ones you want to hear.
4. **WhatsApp voice messages (optional).** Open **WhatsApp voice messages**, tap **Choose the folder**, then **Use this folder**. The app can read only that folder.

## Set up Android Auto

Android Auto hides apps that do not come from an app store until you allow them. You only need to do this once:

1. Open the Android Auto settings on your phone.
2. Scroll down to **Version**, tap it, then tap the version details 10 times and confirm.
3. Open the **⋮** menu, choose **Developer settings** and turn on **Unknown sources**.
4. Connect the phone to the car. **DeDroid** appears among the apps.

Menu names can change slightly between versions of Android Auto.

## Use it in the car

| To do this | Do this |
|---|---|
| Hear one chat | Tap it. **●** means it has new messages, **✓** means you have heard it. |
| Hear everything new | Tap **Read all new messages**. |
| Go to the next chat with new messages | Tap **Next**. |
| Hear the last reading again | Tap **Previous**. |
| Stop | Tap **Pause**. |

Music pauses while a message is read. Set everything up before you drive.

## Privacy

- **No internet permission.** The app itself cannot send anything anywhere.
- **Only Android Auto can see your chats.** Other apps that ask DeDroid Auto for the list are refused.
- **Message text and contact photos stay in memory.** At most the last 20 messages are kept, and they are gone when the app stops.
- **Audio is temporary.** To play a message, the app creates a private audio file and deletes it when the reading ends.
- **What is saved on the phone:** your settings, the list of messaging apps, and codes that mark messages as heard. No text and no names.
- **Event log.** To help find problems, the app keeps a small log on the phone with times, app names and technical events. It never contains message text or senders, and it is never sent.
- **Your speech engine is a separate app.** It receives the text to read. Choose one you trust; eSpeak NG works offline.
- Message previews on the car screen are off unless you turn them on. Names and contact photos are visible to anyone in the car.

## If something is wrong

| Problem | Try this |
|---|---|
| DeDroid does not appear in the car | Check **Unknown sources** in the Android Auto settings, then reconnect the phone. |
| The list is empty | Check notification access, and that your messaging app is switched on in DeDroid. Then wait for a new message. |
| A messaging app is not listed | It appears only after a new message, and only if its notifications are in Android's conversation format. |
| No voice, or the wrong language | Open **Voice**, check the engine and the language, and tap **Test the voice**. |
| A voice message is not played | If the app is not sure which recording belongs to the message, it does not play it. |

Still stuck? [Open an issue](https://github.com/INeDiA/dedroid-auto/issues) with your phone model, Android version and what happened. Issues are public: remove names and messages from any screenshot.

## Build it yourself

You need JDK 21 and the Android SDK in `~/Android/Sdk`, with build-tools 36.1.0 and platform android-36. There are no external libraries.

```sh
sh build.sh   # creates out/leggimessaggi.apk
sh test.sh    # tests the logic that does not depend on Android; needs only the JDK
```

Without a signing key, `build.sh` creates a test key for you. An APK signed with your own key cannot update the one from the releases page: uninstall that one first.

Builds are reproducible from the first release after v0.20: the same source, JDK 21 and SDK versions give the same APK, apart from the signature. To check a release, build its tag and compare it with [apksigcopier](https://github.com/obfusk/apksigcopier):

```sh
apksigcopier compare --unsigned downloaded.apk out/aligned.apk
```

Publishing a release with a tag starting with `v` or `build-` makes GitHub build, sign and attach the APK. The key is in the repository secret `SIGNING_KEY` and is never in the code.

## License

[GNU General Public License v3.0 or later](LICENSE). You may use, study, change and share the app; if you distribute a modified version, you must share its source code under the same license.

DeDroid Auto is an independent project, not affiliated with Google, Meta, Telegram or the e Foundation. Android Auto, WhatsApp, Telegram and other names and logos shown in the screenshots belong to their owners and are not covered by this license.
