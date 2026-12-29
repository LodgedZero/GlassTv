package com.glasstv.home;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The look sent from the PC: design.txt plus pictures. Falls back to a plain look without it. */
final class Design {
    static final String SETTINGS = "glasstv.settings", INPUTS = "glasstv.inputs", WIFI = "glasstv.wifi", ALL = "glasstv.all",
        STORE = "glasstv.store", PANEL = "glasstv.panel", MUSIC = "glasstv.music", AUDIO = "glasstv.audio", REST = "glasstv.rest", WALL = "glasstv.wall",
        FIND = "glasstv.find", ACCESS = "glasstv.access", PREV = "glasstv.prev", PLAY = "glasstv.play", NEXT = "glasstv.next";

    /** A wallpaper the clock can stand behind: the picture, its blurred copy, what is in front, and where the clock goes. */
    static final class Photo {
        String id, name, wall, glass, front;
        float cx = .5f, cy = .15f, tall = .33f;
    }

    static final class Item {
        String id = "", name = "", group = "Apps";
        int color = 0xff4c5a66;
        Bitmap pic;
        String sub = "", link;    // second line and link of a Continue watching card
        float progress = -1;
        boolean quick, card, pin, cap, ctl, own; // cap: a search key, ctl: a control panel button, own: a picture the user chose
        Bitmap icon;              // grey version of the app's icon
        List<Item> kids;          // set only for folders
        float x, y, w, h, grow;   // where it was last drawn, and how far it is into the focus animation
        static Item of(String id, String name) {
            Item i = new Item();
            i.id = id;
            i.name = name;
            return i;
        }
        Item copy() {
            Item i = of(id, name);
            i.group = group;
            i.color = color;
            i.pic = pic;
            i.own = own;
            i.pin = pin;
            i.icon = icon;
            return i;
        }
        boolean folder() { return kids != null; }
    }

    int accent = 0xffffb86b;
    float tint = .14f, radius = 2, size = 13, shade;
    String layout = "dock", lat = "", lon = "";
    boolean clock = true, date = true, weather, memory, banners, demo;

    boolean cinema() { return layout.equals("cinema"); }
    boolean liquid() { return layout.equals("liquid"); }
    /** Layouts with their own buttons for settings and inputs, so those don't need tiles. */
    boolean bare() { return cinema() || liquid(); }

    Bitmap wall, glass, front;
    String wifi = "";
    /** Every fine setting of the Liquid layout, by name. Missing ones fall back to the default given where they are used. */
    final Map<String, String> fine = new HashMap<>();

    float num(String key, float otherwise) {
        try {
            return fine.containsKey(key) ? Float.parseFloat(fine.get(key)) : otherwise;
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    boolean on(String key, boolean otherwise) { return num(key, otherwise ? 1 : 0) > 0; }

    /** 0xRRGGBB, or the default when no colour was chosen. */
    int tone(String key, int otherwise) {
        try {
            return fine.containsKey(key) && fine.get(key).length() == 7 ? Integer.parseInt(fine.get(key).substring(1), 16) : otherwise;
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    Photo photo = new Photo();
    final List<Photo> photos = new ArrayList<>();

    /** Loads one of the wallpapers. Returns false, changing nothing, when its file is missing. */
    boolean use(File dir, Photo p) {
        Bitmap w = BitmapFactory.decodeFile(new File(dir, p.wall).getPath());
        if (w == null) return false;
        wall = w;
        glass = BitmapFactory.decodeFile(new File(dir, p.glass).getPath());
        front = p.front.isEmpty() ? null : BitmapFactory.decodeFile(new File(dir, p.front).getPath());
        photo = p;
        return true;
    }

    final List<Item> apps = new ArrayList<>();
    final Set<String> hidden = new HashSet<>(), folders = new HashSet<>();

    static Design read(File dir) {
        Design d = new Design();
        File f = new File(dir, "design.txt");
        if (dir == null || !f.isFile()) return d;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] p = line.split("\t", -1);
                try {
                    d.line(p, dir);
                } catch (RuntimeException skip) {
                    // One bad line must not cost the user their home screen.
                }
            }
        } catch (java.io.IOException e) {
            return new Design();
        }
        if (d.liquid() && !d.photos.isEmpty() && d.use(dir, d.photos.get(0))) return d;
        d.wall = BitmapFactory.decodeFile(new File(dir, "wall.jpg").getPath());
        d.glass = BitmapFactory.decodeFile(new File(dir, "glass.jpg").getPath());
        return d;
    }

    private void line(String[] p, File dir) {
        switch (p[0]) {
            case "accent": accent = (int) Long.parseLong("ff" + p[1], 16); break;
            case "tint": tint = Float.parseFloat(p[1]); break;
            case "radius": radius = Float.parseFloat(p[1]); break;
            case "shade": shade = Float.parseFloat(p[1]); break;
            case "size": size = Float.parseFloat(p[1]); break;
            case "layout": layout = p[1]; break;
            case "clock": clock = p[1].equals("1"); break;
            case "date": date = p[1].equals("1"); break;
            case "weather": weather = p[1].equals("1"); break;
            case "memory": memory = p[1].equals("1"); break;
            case "demo": demo = p[1].equals("1"); break;
            case "banners": banners = p[1].equals("1"); break;
            case "place": lat = p[1]; lon = p[2]; break;
            case "fine": fine.put(p[1], p[2]); break;
            case "wifi": wifi = p[1]; break;
            case "photo":
                Photo w = new Photo();
                w.id = p[1];
                w.name = p[2];
                w.wall = p[3];
                w.glass = p[4];
                w.front = p[5];
                w.cx = Float.parseFloat(p[6]);
                w.cy = Float.parseFloat(p[7]);
                w.tall = Float.parseFloat(p[8]);
                photos.add(w);
                break;
            case "folder": folders.add(p[1]); break;
            case "hide": hidden.add(p[1]); break;
            case "app":
                Item i = new Item();
                i.id = p[1];
                i.name = p[2];
                i.group = p[3];
                i.color = (int) Long.parseLong("ff" + p[4], 16);
                if (!p[5].isEmpty()) i.pic = BitmapFactory.decodeFile(new File(dir, p[5]).getPath());
                i.own = i.pic != null;
                i.pin = p.length > 6 && p[6].equals("1");
                apps.add(i);
                break;
            default:
        }
    }

    /** Every app the user can open, for the All apps screen. */
    List<Item> everything(Map<String, String> installed) {
        List<Item> out = new ArrayList<>();
        for (Item i : known(installed)) if (!bare() || !i.id.startsWith("glasstv.")) out.add(i);
        return out;
    }

    /** What to show: designed apps that are installed, then anything installed since, folders folded. */
    List<Item> entries(Map<String, String> installed) {
        Map<String, Item> folded = new HashMap<>();
        List<Item> all = known(installed), out = new ArrayList<>();
        boolean pinned = false;
        for (Item i : all) pinned |= i.pin;
        for (Item i : all) {
            // With favourites, only those are on the home screen. The rest wait under All apps.
            if (pinned && !i.pin || bare() && i.id.startsWith("glasstv.")) continue;
            if (!folders.contains(i.group)) {
                out.add(i);
                continue;
            }
            Item f = folded.get(i.group);
            if (f == null) {
                f = new Item();
                f.name = f.group = i.group;
                f.color = 0;
                f.kids = new ArrayList<>();
                folded.put(i.group, f);
                out.add(f);
            }
            f.kids.add(i);
        }
        if (pinned || bare()) out.add(Item.of(ALL, "All apps"));
        return out;
    }

    private List<Item> known(Map<String, String> installed) {
        Map<String, Item> all = new LinkedHashMap<>();
        for (Item i : apps) if (demo || installed.containsKey(i.id)) all.put(i.id, i);
        for (Map.Entry<String, String> e : installed.entrySet()) {
            if (all.containsKey(e.getKey())) continue;
            Item i = new Item();
            i.id = e.getKey();
            i.name = e.getValue();
            if (i.id.startsWith("glasstv.")) i.group = "Tools";
            all.put(i.id, i);
        }
        List<Item> out = new ArrayList<>();
        // Settings can never be lost: the Menu button opens it even when hidden.
        for (Item i : all.values()) if (!hidden.contains(i.id)) out.add(i);
        return out;
    }
}
