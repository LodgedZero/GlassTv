[![Download GlassTv.exe for Windows](docs/images/download.svg)](https://github.com/LodgedZero/GlassTv/releases/latest/download/GlassTv.exe)

![GlassTv: a glass home screen and a safe clean-up for your Android TV, from your PC](docs/images/cover.jpg)

# GlassTv

GlassTv gives an Android TV a new home screen and switches off the clutter that slows it down. You design everything on your PC, press **Send to TV**, and it appears on the TV over your home network. No root, and one button brings the old home screen back.

**New here? Follow the [step-by-step tutorial](docs/TUTORIAL.md).** It starts from zero and takes about 15 minutes.

![Five wallpapers with the glass clock standing behind lighthouses, shapes and skyscrapers](docs/images/preview.webp)

## What it does

**A new home screen**

- A large liquid glass clock that stands behind the tower, trees or buildings in the photo
- A glass dock with your favourite apps, and All apps with search
- A control panel on the TV: music, network, sound, wallpaper, full-screen clock
- 11 backgrounds made for the clock, 10 more photos, or your own picture
- Four clock fonts, and sliders for glass, size, colours and corners
- Saved setups, so you can switch between looks

**A safe clean-up**

- Switches off tracking, ads and background extras from a tested list
- Only switches apps off, never deletes them, and **Undo everything** turns them back on
- Never touches voice search, casting, USB playback, Live TV or HDMI

| | |
|---|---|
| ![The Look tab with a TV preview and settings](docs/images/06-look.jpg) | ![The list of things that can be switched off](docs/images/03-clutter-list.jpg) |
| Design the home screen on your PC | Choose what to switch off |
| ![The control panel on the TV](docs/images/tv-control-panel.jpg) | ![All apps with search](docs/images/tv-all-apps.jpg) |
| Control panel | All apps |
| ![The Cinema style](docs/images/tv-cinema.jpg) | ![The Ember wallpaper](docs/images/tv-ember.jpg) |
| The Cinema style | One of the drawn backgrounds |

And a photo of the control panel on a real TV:

<img src="docs/images/real-tv-control-panel.jpg" width="420" alt="Photo of the GlassTv control panel running on a real TV">

*The other pictures were taken in the PC app with a simulated TV and sample apps.*

## What you need

- A Windows PC
- An Android TV with Android 8 or newer, on the same home network

That's all. GlassTv is one file, and the TV app is inside it.

## Quick start

1. Download `GlassTv.exe` from **Releases**.
2. On the TV, turn on **USB debugging** in Developer options ([how to find it](docs/TUTORIAL.md#part-2-get-the-tv-ready)).
3. Double-click `GlassTv.exe`, type the TV's IP address and press **Connect**.
4. Open the **Look** tab, pick a wallpaper and press **Send to TV**.
5. Press **Home** on the remote.

Windows may warn you the first time, because the file isn't signed. The [tutorial](docs/TUTORIAL.md#part-3-start-glasstv) explains what to do. If you'd rather run the code itself, `GlassTv.pyw` is the same program and needs only [Python 3.9 or newer](https://www.python.org/downloads/).

## Which TVs work

| TV | Home screen | Clean-up |
|---|---|---|
| Xiaomi MiTV-MOOQ0, Android 10 | Tested | Tested |
| Other TVs with Android 8 or newer | Should work, not tested | Nothing is ticked for you. Check each item yourself |

If you try another model, please open an issue and say how it went.

## More to read

- [Tutorial](docs/TUTORIAL.md): every step, with pictures and fixes for common problems
- [How it works](docs/HOW_IT_WORKS.md): what happens on the PC and the TV, and what goes over the internet
- [Credits](CREDITS.md): photographers, licences and the project the safe list comes from

## Licence

The code is under the [MIT licence](LICENSE). Photos and a few other parts have their own licences, listed in [CREDITS.md](CREDITS.md). GlassTv isn't made or approved by Google, Xiaomi or any app shown here. You use it at your own risk.
