# GlassTv tutorial

This guide takes you from nothing to a finished home screen. You don't need to know how to code. Do the parts in order the first time.

**Time:** about 15 minutes. **You need:** a Windows PC, an Android TV and its remote.

- [Part 1: Download GlassTv](#part-1-download-glasstv)
- [Part 2: Get the TV ready](#part-2-get-the-tv-ready)
- [Part 3: Start GlassTv](#part-3-start-glasstv)
- [Part 4: Connect to the TV](#part-4-connect-to-the-tv)
- [Part 5: Clean the TV](#part-5-clean-the-tv)
- [Part 6: Design the home screen](#part-6-design-the-home-screen)
- [Part 7: Send it to the TV](#part-7-send-it-to-the-tv)
- [Part 8: Use it with the remote](#part-8-use-it-with-the-remote)
- [Part 9: Extras](#part-9-extras)
- [Undo or remove everything](#undo-or-remove-everything)
- [Fix a problem](#fix-a-problem)

---

## Part 1: Download GlassTv

1. On the GitHub page, find **Releases** on the right and open the newest one.
2. Under **Assets**, download `GlassTv.exe`.

That's the whole program. You don't have to install anything, and the app for the TV is already inside.

You can keep `GlassTv.exe` anywhere, for example on your Desktop.

## Part 2: Get the TV ready

GlassTv talks to the TV through a developer feature called **USB debugging**. In spite of the name, it works over your network here, so you don't need a cable. The menu names below can differ a little between TVs.

**Turn on Developer options**

1. On the TV, open **Settings** (the gear).
2. Open **Device Preferences**. On Google TV it's called **System**.
3. Open **About**.
4. Move down to **Build**. On some TVs it's called **Android TV OS build**.
5. Press **OK** on it **seven times**. The TV says that you are now a developer.

**Turn on USB debugging**

1. Press **Back** once.
2. Open **Developer options**. It's usually near the bottom of the list.
3. Turn on **USB debugging** and confirm.

**Find the TV's IP address**

1. Go back to **Settings** and open **Network & Internet**.
2. Open the network the TV is connected to.
3. Write down the **IP address**. It looks like `192.168.1.50`.

The TV and the PC must be on the same home network. It doesn't matter if one uses a cable and the other uses Wi-Fi. Guest Wi-Fi usually doesn't work, because it keeps devices apart.

## Part 3: Start GlassTv

1. Double-click `GlassTv.exe`. A window called **GlassTv** opens after a few seconds.

> **"Windows protected your PC"?** Windows shows this for new programs that aren't signed with a paid certificate. If you downloaded GlassTv from this GitHub page, choose **More info**, then **Run anyway**. If you'd rather not, you can [run the code yourself](#run-the-code-instead-of-the-exe).

The first time, it may look like this:

![First start, with the button Download it from Google](images/01-first-start.jpg)

2. Press **Download it from Google**. GlassTv downloads Google's small connection tool, called adb. It happens only once.

When it's done, the button is replaced by a box for the IP address.

## Part 4: Connect to the TV

1. Turn the TV on and leave it on.
2. Type the IP address from Part 2 into the box.

![The IP address typed in](images/02-connect.jpg)

3. Press **Connect**.
4. **Look at the TV.** It asks if you want to allow USB debugging. Tick **Always allow from this computer** and choose **Allow**.
5. If GlassTv says that it's still waiting, press **Connect** again.

GlassTv now shows your TV model at the top right, how much memory is free, and a list of things you can switch off. Connecting only looks. Nothing has changed on the TV yet.

![The TV is connected and the list is filled](images/03-clutter-list.jpg)

## Part 5: Clean the TV

This part is optional. If you only want the new look, go to [Part 6](#part-6-design-the-home-screen).

1. Read the list. Each line says what the app does.
2. Untick anything you want to keep.
   - **Tracking**, **Ads and promos** and **Background extras** are ticked if your model was tested.
   - **Your choice** is never ticked. Those apps are useful to some people, for example Mi Gallery for photos on a USB stick.
3. At the bottom, decide about two extras:
   - **Clear temporary files** frees storage. Apps make these files again when they need them.
   - **Faster animations** makes menus move twice as fast.
4. Press **Clean**. GlassTv says exactly what it will do and asks you to confirm.

![The question before cleaning](images/04-confirm.jpg)

5. Press **Clean** again and keep the TV on until it's finished.
6. Restart the TV to feel the full effect.

![After cleaning](images/05-cleaned.jpg)

> **Is your TV a different model?** Then nothing is ticked, because the list was only tested on the Xiaomi MiTV-MOOQ0. Switch off one or two things at a time and check that the TV still works as you like.

## Part 6: Design the home screen

1. Press **Look** at the top. You see your TV's home screen on the left and the settings on the right.

![The Look tab](images/06-look.jpg)

2. Click the picture of the TV and use the **arrow keys** and **Enter** on your keyboard. It works like the remote.

**Choose a style**

- **Use the Liquid clock style**: the big glass clock, a glass dock and the control panel.
- **Use the Cinema style**: a photo, your apps, and a row with what you were watching.

![The Cinema style](images/09-cinema.jpg)

**Choose a background**

- **Clock photos** are made for the glass clock. It stands behind the tower, trees or buildings.
- **Other photos** are landscapes. The clock is in front of them.
- **Drawn backgrounds** are simple pictures, and **Your photo** lets you use your own.

A photo is downloaded the first time you pick it, so give it a moment.

**Change the clock**

Open **Clock** in the settings.

![Clock settings](images/08-clock-settings.jpg)

- Pick a font: Modern, Rounded, Stencil or Serif.
- Pick a glass look: Liquid, Crystal, Frosted, Thick or Rainbow.
- Move the sliders and watch the preview change.
- Drag the clock in the picture to move it.
- **Put these back to normal** undoes your changes to the clock.

**Choose your favourite apps**

1. Open **Favourite apps**.
2. Click the apps you want on the home screen. All the others wait under **All apps**.

To rename an app, change its colour or give it your own picture, click it in the preview and open **Selected app**.

**Show the weather**

1. Open **Date and weather** and turn on **Weather**.
2. Type your city. It's sent to the weather service Open-Meteo.

**Save your look**

Type a name under **My setups** and press **Save**. Later, one click on its picture brings it back.

![A saved setup](images/07-saved-setup.jpg)

To see the design in large, press **Try it full screen**. Nothing is sent to the TV until the next part.

## Part 7: Send it to the TV

1. Make sure the TV is on.
2. Press **Send to TV**.
3. GlassTv may ask if you want to install **Stremio** too. Choose **Install it** or **Cancel**. Both are fine.
4. Wait until it says **Done**. The first time takes longer, because GlassTv prepares all the wallpapers.
5. Press **Home** on the TV's remote.

Your new home screen is there. If you change the design later, press **Send to TV** again.

![The finished home screen](images/tv-lighthouse.jpg)

## Part 8: Use it with the remote

| Button | What it does |
|---|---|
| **Home** | Opens GlassTv |
| **Arrows** | Move around |
| **OK** | Opens the app |
| **Hold OK** on an app | Pins it to the home screen, or unpins it |
| **Back** | Closes All apps, a folder or the control panel |
| **Menu** | Opens the TV's settings |

**The control panel** is the button with two switches at the top right.

![The control panel](images/tv-control-panel.jpg)

From there you can control music, open the network and sound settings, start a full-screen clock and change the wallpaper. To change wallpapers on the TV, keep **Put all of these on the TV** ticked under **Clock photos** when you send the design.

**All apps** is the button with four squares. Your most used apps come first, and you can search with the letters on the left.

![All apps](images/tv-all-apps.jpg)

## Part 9: Extras

### Make the picture sharper

Many 4K TVs draw apps in Full HD and enlarge them. Open **Picture quality on the TV**, raise **Sharpness** a little and send the design again.

### Try it without a TV

You can use a virtual TV on your PC.

1. Install [Android Studio](https://developer.android.com/studio).
2. On its start screen, choose **More Actions**, then **Virtual Device Manager**.
3. Create a new device, choose the category **TV**, and pick **Television (1080p)**.
4. Choose an **Android TV** or **Google TV** system image, download it and finish.
5. In GlassTv, open **Look** and press **Send to virtual TV**. GlassTv starts the virtual TV itself. The first time takes a few minutes.

### Run the code instead of the .exe

`GlassTv.pyw` is the same program as plain text, so you can read what it does.

1. Install [Python 3.9 or newer](https://www.python.org/downloads/).
2. On the GitHub page, press **Code**, then **Download ZIP**, and extract it.
3. Double-click `GlassTv.pyw`.

In the same folder, `Show my TV.pyw` starts a virtual TV and puts your design on it.

### Change the TV app

You need Python and [Android Studio](https://developer.android.com/studio) with the **Android SDK Build-Tools** and one **Android SDK Platform**.

1. Edit the files in the `tv` folder.
2. Run `py tools/pack_tv.py`. It builds the TV app and puts it into `GlassTv.pyw`.
3. Start `GlassTv.pyw` and press **Send to TV**.

### Build the .exe yourself

```
py -m pip install pyinstaller
py tools/build_exe.py
```

The result is `dist/GlassTv.exe`.

---

## Undo or remove everything

**Turn the switched-off apps back on**

1. Open GlassTv and connect to the TV.
2. On the **Speed** tab, press **Undo everything** and confirm.

Use the same PC and Windows account you cleaned with, because the undo list is saved there.

**Bring back the old home screen**

1. Connect to the TV and open **Look**.
2. Press **Bring back the old home screen** and confirm. GlassTv is removed from the TV. Your design stays on your PC.

**Turn off USB debugging**

When you're happy with the TV, turn off **USB debugging** in Developer options. The home screen keeps working. Turn it on again when you want to send a new design.

**Delete GlassTv from the PC**

1. Undo everything first if you want to, because the undo list is deleted in step 3.
2. Delete `GlassTv.exe` and `GlassTv-log.txt`.
3. Press **Windows key + R**, type `%LOCALAPPDATA%`, press **Enter** and delete the folder **GlassTv**.

## Fix a problem

**Nothing happens when I double-click `GlassTv.exe`**
Wait about 20 seconds, because the first start is slower. If nothing opens, your antivirus may have blocked it. Unsigned programs made with Python are sometimes flagged by mistake. You can check the file on [VirusTotal](https://www.virustotal.com/) or [run the code instead](#run-the-code-instead-of-the-exe).

**"Couldn't reach the TV"**
- Is the TV on, and not in standby?
- Is the IP address still the same? It can change after a restart. Check it again as in Part 2.
- Is **USB debugging** still on?
- Are the PC and the TV on the same network? Turn off a VPN on the PC and try again.

**"Look at your TV: choose Allow"**
The question is waiting on the TV. Choose **Allow**, then press **Connect** again. If you don't see it, turn USB debugging off and on, and connect again.

**"The TV app inside GlassTv is older than the code"**
You only see this if you changed the files in `tv`. Run `py tools/pack_tv.py`.

**"The TV didn't accept the home screen app"**
The TV may be low on storage. Remove an app you don't use and try again. Android 7 and older can't run the home screen.

**The Home button opens the old home screen**
Press **Send to TV** again. If that doesn't help, open the TV's **Settings**, find **Accessibility** and turn on **GlassTv Home button**. You can also open GlassTv from the TV's app list.

**A photo doesn't load**
The PC needs the internet the first time you pick a photo. Check the connection and pick it again.

**The weather is missing**
Type your city under **Date and weather** and send the design again. The TV needs the internet too.

**The preview works, but something on the TV looks wrong**
GlassTv writes notes to `GlassTv-log.txt`, next to `GlassTv.exe`. If you open an issue, copy only the lines about the problem. The file also holds your TV's network address and the names of your apps, so don't post all of it.
