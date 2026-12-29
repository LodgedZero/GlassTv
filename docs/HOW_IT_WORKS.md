# How GlassTv works

GlassTv has two parts: a program on your PC and an app on the TV. The PC does the heavy work. The TV only shows the result.

```mermaid
flowchart LR
  subgraph PC["Your PC"]
    W["Window: Speed and Look"] <--> P["GlassTv.exe"]
    P <--> A["adb"]
  end
  subgraph TV["Your TV"]
    D["Android's debugging service"] --> F["design.txt and pictures"]
    F --> H["GlassTv home screen"]
    D --> S["Switched-off apps"]
  end
  A <-->|"home network, port 5555"| D
```

## The PC program

The program is one Python file, `GlassTv.pyw`, which uses only what comes with Python. `GlassTv.exe` is that same file packed together with Python, so people don't have to install anything.

1. It starts a small web server that only your own PC can reach (`127.0.0.1`).
2. It opens the page in an app window of Edge or Chrome, or in your normal browser.
3. Buttons on the page send requests to the Python part, which does the work.
4. When you close the window, the program ends by itself after a few minutes.

Every start makes a new random key. The server refuses requests without it, so other websites can't control GlassTv.

The file also carries the finished TV app and its source code, three drawn wallpapers, and the cut-outs that let the clock stand behind a tower.

## Talking to the TV

GlassTv uses **adb**, Google's own tool for developers. It's the reason you turn on USB debugging and choose **Allow** on the TV. GlassTv only accepts home network addresses, so it can't be pointed at a device on the internet.

## The clean-up

1. GlassTv asks the TV which apps are installed and compares them with its safe list.
2. It shows only the matches. It refuses to switch off anything that isn't on the list.
3. **Before** changing anything, it saves an undo list on your PC.
4. Each app is switched off with Android's own command, `pm disable-user`. The app stays on the TV but can't run.
5. Faster animations set three Android settings from their old value to 0.5. The old values are in the undo list.
6. **Undo everything** switches the apps on again and restores the old values.

Clearing temporary files can't be undone, but apps make those files again.

## Sending a design

1. The page crops, sharpens and blurs the wallpaper on your PC. The TV gets finished pictures, which keeps a slow TV smooth.
2. GlassTv installs its TV app if it's missing or old. The finished app is kept inside GlassTv.
3. It writes a text file, `design.txt`, with one setting on each line.
4. It copies the pictures first and `design.txt` last, so the TV never reads half a design.
5. It gives the TV app the permissions below and tells it to load the design.

## The TV app

The source is in the [`tv`](../tv) folder. It's plain Java for Android 8 and newer, without extra libraries.

| File | What it does |
|---|---|
| `Home.java` | Starts apps, reads the design, gets the weather, controls music |
| `HomeView.java` | Draws the whole screen and handles the remote |
| `Lens.java` | Turns the clock's shapes into thick glass that bends the picture behind it |
| `Design.java` | Reads `design.txt` |
| `Grey.java` | Makes the grey app icons |
| `HomeKey.java` | Opens GlassTv when you press Home |
| `Media.java` | Lets the control panel show what is playing |
| `Stripes.java` | The 4K test picture |

**The glass clock.** The time is drawn as a flat shape. `Lens.java` works out how far each point is from the edge and treats that as the thickness of the glass. Thick and curved parts bend the photo behind them more, and the edges catch light. Then the cut-out of the tower is drawn on top, so the clock looks like it stands behind it.

**The Home button.** Android TV doesn't let you simply choose another home screen. GlassTv uses an accessibility service that listens for the Home button and opens GlassTv. If something goes wrong and the TV keeps returning to its own home screen, GlassTv steps aside for two minutes, so you're never locked out.

## Permissions on the TV

| Permission | Why |
|---|---|
| Accessibility service | To react to the Home button. It isn't allowed to read what's on the screen |
| Notification access | Android asks for it before an app may see which song is playing. GlassTv's service is empty and never reads notifications |
| Usage access | To sort All apps by most used |
| TV listings | For the Continue watching row in the Cinema style |
| Internet and network state | For the weather and the network button |

GlassTv switches these on through adb when you press **Send to TV**. **Bring back the old home screen** removes the app, and its permissions with it.

## What goes over the internet

GlassTv has no account, no ads and no tracking. It contacts these addresses, and only for these reasons:

| Address | When |
|---|---|
| `dl.google.com` | You press **Download it from Google** to get adb |
| `thumb.wikimedia.org` | A photo is used for the first time |
| `geocoding-api.open-meteo.com` | You typed a city for the weather. The city name is sent |
| `api.open-meteo.com` | The TV shows the weather. The city's position is sent |
| `dl.strem.io` | You chose to install Stremio |

Like every website, they can see your internet address. In the Cinema style, the TV also loads the cover pictures that your streaming apps provide.

## What is saved, and where

| Place | What |
|---|---|
| `%LOCALAPPDATA%\GlassTv` on the PC | Your design, saved setups, photos, the TV's address, the undo list, adb, and a picture of GlassTv's own screen on the TV for finding problems |
| `GlassTv-log.txt` next to the program | Notes for finding problems. It holds the TV's address and app names, so don't share all of it |
| The GlassTv app's folder on the TV | `design.txt` and the wallpapers |

None of this is sent to the makers of GlassTv.

## Good to know

- The TV app is signed with a key that stays with whoever built it. If you switch to someone else's build, GlassTv removes the old TV app and installs the new one.
- While USB debugging is on, the TV accepts connections from PCs you allowed. Turn it off when you don't need it.

## The project's files

| File | What it is |
|---|---|
| `GlassTv.pyw` | The whole PC program |
| `Show my TV.pyw` | Shortcut that opens the design on a virtual TV |
| `tv/` | Source of the TV app |
| `tools/pack_tv.py` | Builds the TV app and puts it into `GlassTv.pyw` |
| `tools/build_apk.py` | Builds only the TV app, as `dist/GlassTvHome.apk` |
| `tools/build_exe.py` | Builds `GlassTv.exe` |
| `.github/workflows/build.yml` | Builds `GlassTv.exe` on GitHub's computers and adds it to each release |
