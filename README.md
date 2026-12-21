<h1 align="center">Mist Live - Android Client</h1>

<p align="center">
  <strong>An official Android client for <a href="https://mistlive.tv/">Mist Live</a>, letting viewers browse and watch live streams on their TV, phone, or tablet.</strong>
</p>

---

## Supported Devices

- **TVs and streaming devices:** Android-based streaming boxes, for example: Android TV, Google TV, and Fire TV, and more.
- **Phones and tablets:** Android phones and tablets.
- **Android version:** Android 7.0 (API 24) or newer. 

---

## Features

### Channel Grid
<img width="1920" height="1080" alt="Screenshot_20261221_090528" src="https://github.com/user-attachments/assets/e849dd1e-bb1a-44e7-807f-4f7143b4f338" />

- **Sorted Alphabetically:** Every active channel is displayed in a single row sorted alphabetically.
- **Channel Details:** Displays the channel title, live viewer count, live preview thumbnail, and description for the highlighted channel.
- **Program Guide:** Shows **"Now"** and **"Next"** program info for channels that support scheduling.
- **Favorites:** Favorite channels appear first, separated from the full channel list by a divider.
- **Private Channels:** Select the last tile, **Enter Channel ID**, to watch an unlisted or private channel by typing its ID.

### Video Player
<img width="1920" height="1080" alt="Screenshot_20261221_133716" src="https://github.com/user-attachments/assets/903b718e-0a00-478b-9ee7-9adee1489643" />

- **Stream Overlay:** Shows the channel icon, title, description, what's on now and next, and the current time. It fades away after a few seconds, and any button press brings it back.
- **Closed Captions:** Available for streams that support captions.
- **Full-Screen Playback:** On phones and tablets, the status and navigation bars are hidden while a stream plays. Swipe from the edge of the screen to bring them back briefly.
- **Picture-in-Picture (phones and tablets):** Leave the app while a stream is playing and it keeps playing in a small floating window. Tap the window to return to full screen, or close it to stop the stream.
- **Settings Menu:**
  - **Favorites:** Add or remove the channel you are currently watching.
  - **Sleep Timer:** Set a timer for 30, 60, 90, 120, 180, or 240 minutes. A countdown appears during the final 30 seconds, and pressing any button cancels it.
  - **Stream Info:** Displays resolution, framerate, bitrate, connection speed, buffering state, uptime, and device details (helpful when reporting issues).

---

## Controls

| Button | In the Guide | While Watching |
| :--- | :--- | :--- |
| **Left / Right** | Moves between channels | Moves between the caption and settings icons |
| **Down** | — | Highlights the caption icon |
| **Up** | — | Clears the highlight |
| **OK / Select** | Plays the highlighted channel (or opens the Channel ID dialog on the last tile) | Activates the highlighted icon |
| **Back** | Exits the app | Closes the settings panel if open, or returns to the guide |
| **Menu** (Fire TV remotes) | Opens a Channel ID dialog to play unlisted/private channels | Shows the player overlay |
| **Any Button** | — | Shows the player overlay if it has faded |

> **Note:** Google TV remotes don't have a Menu button. Use the **Enter Channel ID** tile at the end of the channel row instead.

### Touchscreen Controls

On phones and tablets, everything can be done by touch:

| Action | Result |
| :--- | :--- |
| **Tap a channel** | Plays it |
| **Tap the stream** | Shows the player overlay |
| **Tap the caption or settings icon** | Turns captions on or off, or opens the settings panel |
| **Back gesture or button** | Closes the settings panel if open, or returns to the guide |
| **Home gesture or button while watching** | Moves the stream into a picture-in-picture window |

---


## Installation

### Phones and Tablets

1. Download the latest `.apk` from the [Releases](../../releases) page on your device.
2. Open the file. If Android asks, allow your browser or file manager to **install unknown apps**.
3. Follow the prompts to install, then open **Mist Live**.

### TVs and Streaming Devices: Sideloading the APK

Download the latest `.apk` from the [Releases](../../releases) page. You can then install it with ADB from a computer on the same network (below), or with a file-transfer or downloader app on the TV.

#### Step 1: Enable Developer Options and ADB

**Google TV / Android TV**
1. Open **Settings > System > About** and select the **Build** entry (or **Android TV OS build**) seven times to unlock Developer options.
2. Go back, open **Developer options**, and turn on **USB debugging** (or **Wireless debugging** / **Network debugging**, depending on your device).
3. Note your TV's **IP address** (**Settings > Network**).

**Fire TV**
1. Open **Settings > My Fire TV > About** and select the device name seven times to unlock Developer options.
2. Open **Developer options**, turn on **ADB debugging**, and turn on **Apps from Unknown Sources**.
3. Note your Fire TV's **IP address** (**Settings > My Fire TV > About > Network**).

> **Note:** Menu names vary between devices and software versions.

#### Step 2: Install with ADB

On a computer with [ADB (Android platform-tools)](https://developer.android.com/tools/releases/platform-tools) installed and on the same Wi-Fi network as your TV:

```bash
adb connect <your-tv-ip>:5555
adb install -r <downloaded-file>.apk
```

Accept the connection prompt on your TV if one appears. Mist Live will then appear in your apps list.

---

## Troubleshooting

- **ADB can't connect:** Verify that your computer and your TV are on the same Wi-Fi network, that debugging is turned on, and that you accepted the prompt on the TV. Some devices need the **Wireless debugging** pairing code flow instead of a plain connect.
- **No captions appearing:** Not every stream carries captions. Check the same stream on [mistlive.tv](https://mistlive.tv) to confirm whether captions are available. Caption appearance (size, color, and font) is controlled by your device's system caption settings.
- **No "Now / Next" info on a channel:** Most channels do not publish schedules, so those lines stay hidden for channels without one.
- **Error screen details:** The error screen shows a small line with an error code, the app version, your device model, and the Android version. Include it when you report an issue.
- **"Secure connection failed" on an older device:** Very old Android versions may not trust the server's certificate. Make sure your device's date and time are correct, and update the system software if an update is available.
- **Installation fails or the app crashes:** Open an issue in this repository or create a ticket in the [Mist Live Discord](https://discord.gg/KcAccNaJ7a) with a description (and a photo or video if possible) of what happened. For playback issues, please enable **Stream Info** in the settings panel and include the displayed details.

---

## Development

This app is built with Kotlin and Jetpack Compose for TV, and plays streams with Media3 (ExoPlayer). To build and run it locally:

1. Clone this repository.
2. Open the project in the latest stable [Android Studio](https://developer.android.com/studio).
3. Create an **Android TV (1080p)** emulator for the TV experience, or a phone or tablet emulator for the touch experience. You can also enable ADB debugging on a real device (see the sideloading steps above). The minimum supported version is Android 7.0 (API 24).
4. Press **Run**, or build from the command line:

```bash
./gradlew installDebug
```

**Application ID:** `com.mistwx.mistlive`

---

## License & Disclaimer

- **License:** See [LICENSE](./LICENSE) for details.
- **Disclaimer:** Most streams and channel content are provided by members of Mist Live. This project solely provides the Android TV client for browsing and viewing them.

---

## Contact

For questions or support:
- Join the [Mist Live Discord Server](https://discord.gg/KcAccNaJ7a) and open a ticket.
- Email: [rukasu@mistwx.com](mailto:rukasu@mistwx.com)
