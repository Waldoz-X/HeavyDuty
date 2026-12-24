# HeavyDuty

An Android app to log your strength training: routines, sets, rest timers, personal records and statistics.

> **Beta.** A test version for friends; it may have bugs. The app starts in Spanish; on Android 13 or newer you can switch it to English in the phone's *Settings → Apps → HeavyDuty → Language*.

🇪🇸 [Leer en español](README.md)

## Download

**[⬇️ Download HeavyDuty.apk](https://github.com/Waldoz-X/HeavyDuty/releases/latest/download/HeavyDuty.apk)** — always the latest version.

Every version and its changes are in [Releases](https://github.com/Waldoz-X/HeavyDuty/releases).

### Installing

1. Open the link above **on your Android phone** (Android 7.0 or newer).
2. If Chrome says **"File might be harmful"**, tap **Download anyway**: it says so for any APK that doesn't come from the Play Store.
3. When the download finishes, tap `HeavyDuty.apk`.
4. If Android says it can't install apps from that source, tap **Settings** and turn on **Allow from this source** (for Chrome or Files). Then go back and install.
5. If Play Protect shows a warning, tap **More details → Install anyway**. It's because the app isn't from the Play Store.

### Updating

Download and install the new APK over the old one. No need to uninstall, and your data stays. The app tells you on Home when a new version is out, and **Profile → Check for updates** checks whenever you like.

**Automatic updates with Obtainium (optional).** [Obtainium](https://github.com/ImranR98/Obtainium) is a free, open-source app that watches the versions published on GitHub and offers to install them, without the browser or its warnings:

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases) (or from F-Droid).
2. In Obtainium tap **Add app** and paste `https://github.com/Waldoz-X/HeavyDuty`.
3. That's it: when a new version is out, Obtainium tells you and installs it over the old one, your data intact.

### Your data

Everything stays on your phone; the app has no accounts and no server. So you don't lose anything:

- **Automatic backup (recommended):** in **Profile → Automatic backup**, choose a folder (for example one your phone syncs with Drive) and the app saves a copy there every week, on its own. It keeps the 5 most recent.
- **By hand:** **Profile → Your data → Export**, before changing phones or uninstalling.

To get your data back on another phone: install the app and use **Profile → Your data → Import** with the most recent file. Importing never deletes anything.

### Privacy

- **What it stores:** your routines, workouts, body weight and settings, only on your phone. No accounts, no server of its own, no ads, no analytics.
- **Connections it makes:**
  - Exercise images are downloaded from a public GitHub repository ([exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset)), pinned to one version. GitHub sees your IP, as with any web page.
  - At most once a day, it asks GitHub whether there's a new version. The request is anonymous: nothing of yours is sent.
- **Error reports and comments:** if the app closes on its own, it saves a technical report on your phone (version, model and where it failed; nothing of your workouts). It only leaves if you tap **Send report** and choose the app to send it with. The same for **Profile → Send comment**.
- **Health Connect (optional):** only if you turn it on, the app writes your workouts there and reads your weight.
- **Android backup:** if it's on in your Google account, your workouts and settings go into it, encrypted with your phone's screen lock, and come back when you move to a new phone.
- **Exported file and automatic backups:** not encrypted. The automatic backup only writes to the folder you choose, with no internet and without sending anything anywhere. Keep those files somewhere safe and share them only with people you trust.
