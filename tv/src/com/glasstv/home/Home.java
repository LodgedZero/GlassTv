package com.glasstv.home;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PaintFlagsDrawFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Toast;
import com.glasstv.home.Design.Item;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Home extends Activity implements HomeView.Listener {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private final Runnable follow = this::follow;
    private MediaController playing;
    private boolean switching;
    private HomeView view;
    private final Map<String, Bitmap> artCache = new java.util.concurrent.ConcurrentHashMap<String, Bitmap>() {
        @Override
        public Bitmap put(String k, Bitmap v) {
            return v == null ? null : super.put(k, v); // a failed picture is tried again next time
        }
    };
    private final Map<String, String> names = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Bitmap> icons = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile Design design;
    private volatile String stamp = "";
    private String temp = "", sky = "", shown = "";
    private long weatherAt;
    private boolean fetching;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFormat(PixelFormat.RGBA_8888); // full colour, so soft gradients stay smooth
        view = new HomeView(this);
        view.setListener(this);
        setContentView(view);
        view.requestFocus();
        StringBuilder modes = new StringBuilder();
        for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) modes.append(m.getPhysicalWidth()).append('x').append(m.getPhysicalHeight()).append('@').append(Math.round(m.getRefreshRate())).append(' ');
        Log.w("GlassTv", "screen modes: " + modes);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra("reload", false)) stamp = "";
        view.goTop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
        tick();
        if (view.panelOpen()) follow();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(follow);
        view.wake();
        super.onPause();
    }

    @Override
    public void onBackPressed() { view.back(); }

    /** Reads files off the main thread, and only when the design or the installed apps changed. */
    private void load() {
        new Thread(() -> {
            File dir = getExternalFilesDir(null);
            File f = new File(dir, "design.txt");
            String now = f.lastModified() + ":" + f.length();
            Design d = design;
            boolean changed = d == null || !now.equals(stamp);
            if (changed) {
                d = Design.read(dir);
                SharedPreferences last = getSharedPreferences("wall", MODE_PRIVATE);
                if (now.equals(last.getString("for", ""))) for (Design.Photo w : d.photos) if (w.id.equals(last.getString("id", ""))) d.use(dir, w);
            }
            Map<String, String> apps = installed();
            localPins(d, now, apps);
            if (d.banners) for (Item i : d.apps) if (i.pic == null) i.pic = banner(i.id);
            List<Item> cards = new ArrayList<>();
            if (d.bare()) {
                cards = continueWatching();
            }
            boolean sample = d.demo && d.bare() && cards.isEmpty();
            if (sample) cards = samples(dir);
            final Design ready = d;
            final List<Item> next = cards, entries = d.entries(apps), every = byUse(d.everything(apps));
            if (d.bare()) {
                for (Item i : every) giveIcon(i, apps);
                for (Item i : entries) {
                    if (i.folder()) for (Item k : i.kids) giveIcon(k, apps);
                    else giveIcon(i, apps);
                }
            }
            writeNames(dir, apps);
            StringBuilder key = new StringBuilder(apps.keySet().toString());
            for (Item i : every) if (i.pin) key.append(i.id);
            for (Item i : cards) key.append(i.id).append(i.name).append(i.sub);
            final String all = key.toString();
            design = d;
            stamp = now;
            runOnUiThread(() -> {
                if (changed) weatherAt = 0;
                view.setEverything(every);
                if (!changed && all.equals(shown)) return;
                shown = all;
                if (ready.bare()) view.show(ready, entries, next, sample);
                else view.show(ready, entries);
                handler.removeCallbacks(tick);
                tick();
            });
        }).start();
    }

    /** Favourites pinned with the remote. They count until a new design arrives from the PC. */
    private void localPins(Design d, String stamp, Map<String, String> apps) {
        SharedPreferences p = getSharedPreferences("pins", MODE_PRIVATE);
        if (!stamp.equals(p.getString("for", ""))) return;
        Set<String> on = p.getStringSet("on", new HashSet<>());
        for (Item i : d.apps) i.pin = on.contains(i.id);
        for (String id : on) {
            boolean known = false;
            for (Item i : d.apps) known |= i.id.equals(id);
            if (known) continue;
            Item extra = Item.of(id, apps.getOrDefault(id, id));
            extra.pin = true;
            d.apps.add(extra);
        }
    }

    @Override
    public void pin(Item item) {
        SharedPreferences p = getSharedPreferences("pins", MODE_PRIVATE);
        Set<String> on = new HashSet<>();
        if (stamp.equals(p.getString("for", ""))) on.addAll(p.getStringSet("on", new HashSet<>()));
        else if (design != null) for (Item i : design.apps) if (i.pin) on.add(i.id);
        if (item.pin) on.add(item.id);
        else on.remove(item.id);
        p.edit().putString("for", stamp).putStringSet("on", on).apply();
        Toast.makeText(this, item.name + (item.pin ? " pinned" : " unpinned"), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void pinsDone() { load(); }

    /** Most used first: time on screen in the last 30 days, plus how often it was opened from here. */
    private List<Item> byUse(List<Item> all) {
        final Map<String, Long> score = new HashMap<>();
        SharedPreferences opened = getSharedPreferences("opened", MODE_PRIVATE);
        for (Item i : all) score.put(i.id, opened.getInt(i.id, 0) * 60000L);
        try {
            long now = System.currentTimeMillis();
            UsageStatsManager m = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            for (Map.Entry<String, UsageStats> e : m.queryAndAggregateUsageStats(now - 30L * 86400000, now).entrySet())
                if (score.containsKey(e.getKey())) score.put(e.getKey(), score.get(e.getKey()) + e.getValue().getTotalTimeInForeground());
        } catch (RuntimeException e) {
            Log.w("GlassTv", "usage", e);
        }
        List<Item> out = new ArrayList<>(all);
        Collections.sort(out, (a, b) -> Long.compare(score.get(b.id), score.get(a.id)));
        return out;
    }

    private Map<String, String> installed() {
        Map<String, String> out = new LinkedHashMap<>();
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(q, 0);
        for (ResolveInfo i : found) {
            String id = i.activityInfo.packageName;
            if (id.equals(getPackageName()) || out.containsKey(id)) continue;
            if (!names.containsKey(id)) names.put(id, String.valueOf(i.loadLabel(pm))); // slow, so only once per app
            out.put(id, names.get(id));
        }
        out.put(Design.INPUTS, "Inputs");
        out.put(Design.SETTINGS, "Settings");
        return out;
    }

    private static List<Item> samples(File dir) {
        List<Item> out = new ArrayList<>();
        String[] names = {"A film you started", "A series", "A cooking show", "A documentary"};
        String[] subs = {"57 min left", "S1 E3, 32 min left", "S2 E1, 5 min left", "18 min left"};
        int[] colors = {0xff6b4a35, 0xff35586b, 0xff4f6340, 0xff5a4468};
        float[] done = {.25f, .4f, .85f, .6f};
        for (int n = 0; n < 4; n++) {
            Item i = Item.of("sample" + n, names[n]);
            i.card = true;
            i.sub = subs[n];
            i.color = colors[n];
            i.progress = done[n];
            i.pic = BitmapFactory.decodeFile(new File(dir, "card" + n + ".jpg").getPath());
            out.add(i);
        }
        return out;
    }

    /** What the TV's streaming apps have put on Android TV's own "Play next" list. */
    private List<Item> continueWatching() {
        List<Item> out = new ArrayList<>();
        try (Cursor c = getContentResolver().query(Uri.parse("content://android.media.tv/watch_next_program"), null, null, null, null)) {
            if (c == null) return out;
            List<Object[]> rows = new ArrayList<>();
            while (c.moveToNext()) {
                if ("0".equals(get(c, "browsable"))) continue;
                Item i = Item.of("next" + get(c, "_id"), get(c, "title"));
                i.link = get(c, "intent_uri");
                if (i.name.isEmpty() || i.link.isEmpty()) continue;
                i.card = true;
                i.color = 0xff20282b;
                long at = num(get(c, "last_playback_position_millis")), of = num(get(c, "duration_millis"));
                String s = get(c, "season_display_number"), e = get(c, "episode_display_number"), sub = "";
                if (!e.isEmpty()) sub = (s.isEmpty() ? "" : "S" + s + " ") + "E" + e;
                if (of > 0 && at > 0 && at < of) {
                    i.progress = at / (float) of;
                    long min = Math.max(1, (of - at) / 60000);
                    sub += (sub.isEmpty() ? "" : ", ") + (min >= 60 ? min / 60 + " hr " + min % 60 + " min left" : min + " min left");
                }
                i.sub = sub;
                String art = get(c, "poster_art_uri");
                rows.add(new Object[]{num(get(c, "last_engagement_time_utc_millis")), i, art.isEmpty() ? get(c, "thumbnail_uri") : art});
            }
            Collections.sort(rows, (a, b) -> Long.compare((Long) b[0], (Long) a[0]));
            for (Object[] row : rows) {
                if (out.size() == 8) break;
                Item i = (Item) row[1];
                String art = (String) row[2];
                if (!art.isEmpty()) {
                    if (!artCache.containsKey(art)) artCache.put(art, art(art));
                    i.pic = artCache.get(art);
                }
                out.add(i);
            }
        } catch (RuntimeException e) {
            // Not allowed or not supported on this TV: the row is simply left out.
        }
        return out;
    }

    private static String get(Cursor c, String column) {
        int n = c.getColumnIndex(column);
        String v = n < 0 ? null : c.getString(n);
        return v == null ? "" : v;
    }

    private static long num(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Bitmap art(String address) {
        try (InputStream in = address.startsWith("http") ? open(address) : getContentResolver().openInputStream(Uri.parse(address))) {
            if (in == null) return null;
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] part = new byte[16384];
            for (int n; (n = in.read(part)) > 0 && all.size() < 6000000; ) all.write(part, 0, n);
            byte[] data = all.toByteArray();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            o.inJustDecodeBounds = false;
            o.inSampleSize = 1;
            while (o.outWidth / (o.inSampleSize * 2) >= 400) o.inSampleSize *= 2;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    private static InputStream open(String address) throws java.io.IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        return c.getInputStream();
    }

    private void giveIcon(Item i, Map<String, String> apps) {
        if (i.own || i.icon != null || !apps.containsKey(i.id) || i.id.startsWith("glasstv.")) return;
        if (!icons.containsKey(i.id)) {
            Bitmap b = greyIcon(i.id);
            if (b == null) return;
            icons.put(i.id, b);
        }
        i.icon = icons.get(i.id);
    }

    /** Real app names for the PC, which can only see package names. */
    private void writeNames(File dir, Map<String, String> apps) {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, String> e : apps.entrySet()) s.append(e.getKey()).append('\t').append(e.getValue().replaceAll("\\s+", " ")).append('\n');
        try (FileOutputStream out = new FileOutputStream(new File(dir, "names.txt"))) {
            out.write(s.toString().getBytes("UTF-8"));
        } catch (java.io.IOException e) {
            Log.w("GlassTv", "names", e);
        }
    }

    /** The app's own icon without its background plate, trimmed and turned grey. */
    private Bitmap greyIcon(String id) {
        Drawable icon = null;
        try {
            Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(id);
            icon = i == null ? getPackageManager().getApplicationIcon(id) : getPackageManager().getActivityIcon(i);
            // TVs ask for small icons by default. Take the biggest one the app has.
            ApplicationInfo info = getPackageManager().getApplicationInfo(id, 0);
            ActivityInfo screen = i == null ? null : i.resolveActivityInfo(getPackageManager(), 0);
            int res = screen != null && screen.icon != 0 ? screen.icon : info.icon;
            if (res != 0) {
                Drawable sharp = getPackageManager().getResourcesForApplication(info).getDrawableForDensity(res, 640, null);
                if (sharp != null) icon = sharp;
            }
            if (icon instanceof AdaptiveIconDrawable) {
                Bitmap front = grey(((AdaptiveIconDrawable) icon).getForeground());
                if (front != null) return front;
            }
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            Log.w("GlassTv", "icon of " + id, e);
        }
        return grey(icon);
    }

    private static Bitmap grey(Drawable d) {
        if (d == null) return null;
        try {
            Bitmap b = Bitmap.createBitmap(384, 384, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, 384, 384);
            d.draw(new Canvas(b));
            return Grey.trim(b);
        } catch (RuntimeException e) {
            Log.w("GlassTv", "drawing " + d, e);
            return null;
        }
    }

    /** The app's own picture, from the sharpest version it has. */
    private Bitmap banner(String id) {
        PackageManager pm = getPackageManager();
        Drawable b = null;
        try {
            ApplicationInfo info = pm.getApplicationInfo(id, 0);
            Intent i = pm.getLeanbackLaunchIntentForPackage(id);
            ActivityInfo screen = i == null ? null : i.resolveActivityInfo(pm, 0);
            int res = screen != null && screen.banner != 0 ? screen.banner : info.banner;
            b = pm.getApplicationBanner(id);
            if (b == null && i != null) b = pm.getActivityBanner(i);
            if (res != 0) {
                Drawable sharp = pm.getResourcesForApplication(info).getDrawableForDensity(res, 640, null);
                if (sharp != null) b = sharp;
            }
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            Log.w("GlassTv", "sharp banner of " + id + ": " + e);
        }
        if (b == null) return null;
        try {
            int w = 640, h = 360; // twice a tile, enough for sharp edges without filling the memory
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            c.setDrawFilter(new PaintFlagsDrawFilter(0, Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
            b.setBounds(0, 0, w, h);
            b.draw(c);
            return out;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void open(Item item) {
        Intent i;
        if (item.card) {
            if (item.link == null) return;
            try {
                i = Intent.parseUri(item.link, Intent.URI_INTENT_SCHEME);
                i.setSelector(null);
            } catch (java.net.URISyntaxException e) {
                i = null;
            }
        } else if (control(item.id)) return;
        else if (item.id.equals(Design.WIFI)) i = new Intent(Settings.ACTION_WIFI_SETTINGS);
        else if (item.id.equals(Design.SETTINGS)) i = new Intent(Settings.ACTION_SETTINGS);
        else if (item.id.equals(Design.INPUTS)) i = new Intent("com.android.tv.action.VIEW_INPUTS");
        else {
            String id = item.id.equals(Design.STORE) ? "com.android.vending" : item.id;
            i = getPackageManager().getLeanbackLaunchIntentForPackage(id);
            if (i == null) i = getPackageManager().getLaunchIntentForPackage(id);
        }
        try {
            if (i == null) throw new RuntimeException();
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            if (!item.card && !item.quick && !item.ctl) {
                SharedPreferences p = getSharedPreferences("opened", MODE_PRIVATE);
                p.edit().putInt(item.id, p.getInt(item.id, 0) + 1).apply();
            }
        } catch (RuntimeException e) {
            Toast.makeText(this, item.name + " couldn't be opened", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void menu() {
        Item s = new Item();
        s.id = Design.SETTINGS;
        s.name = "Settings";
        open(s);
    }

    // ---------- control panel ----------
    /** Control panel buttons. Returns false for anything that simply opens an app or a settings page. */
    private boolean control(String id) {
        switch (id) {
            case Design.PREV: media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); return true;
            case Design.NEXT: media(KeyEvent.KEYCODE_MEDIA_NEXT); return true;
            case Design.PLAY: media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); return true;
            case Design.WALL: nextWall(); return true;
            case Design.AUDIO: first(Settings.ACTION_SOUND_SETTINGS); return true;
            case Design.ACCESS: first(Settings.ACTION_ACCESSIBILITY_SETTINGS); return true;
            case Design.FIND: first(Intent.ACTION_ASSIST); return true;
            default: return false;
        }
    }

    /** Opens a system page, or the main settings when this TV doesn't have that page. */
    private void first(String action) {
        try {
            startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            menu();
        }
    }

    private void media(int key) {
        try {
            if (playing != null) {
                PlaybackState s = playing.getPlaybackState();
                MediaController.TransportControls t = playing.getTransportControls();
                if (key == KeyEvent.KEYCODE_MEDIA_NEXT) t.skipToNext();
                else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) t.skipToPrevious();
                else if (s != null && s.getState() == PlaybackState.STATE_PLAYING) t.pause();
                else t.play();
            } else {
                AudioManager a = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
            }
        } catch (RuntimeException e) {
            Log.w("GlassTv", "media", e);
        }
        handler.postDelayed(this::status, 350);
    }

    @Override
    public void panel(boolean open) {
        handler.removeCallbacks(follow);
        if (open) follow();
    }

    @Override
    public void resting(boolean on) {
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void follow() {
        status();
        handler.removeCallbacks(follow);
        handler.postDelayed(follow, 1000);
    }

    /** Everything the top buttons and the control panel show. */
    private void status() {
        Design d = design;
        if (d == null || !d.liquid()) return;
        HomeView.Status s = new HomeView.Status();
        try {
            NetworkInfo n = ((ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
            if (n == null || !n.isConnected()) s.net = "Offline";
            else if (n.getType() == ConnectivityManager.TYPE_ETHERNET) s.net = "Ethernet";
            else s.net = d.wifi.isEmpty() ? "Connected" : d.wifi;
        } catch (RuntimeException e) {
            s.net = "Network";
        }
        for (AudioDeviceInfo a : ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            if (a.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) s.audio = String.valueOf(a.getProductName());
            else if (a.getType() == AudioDeviceInfo.TYPE_WIRED_HEADPHONES && s.audio.equals("TV speakers")) s.audio = "Headphones";
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
        long disk = new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();
        s.space = String.format(Locale.UK, "%.1f GB RAM \u00b7 %.1f GB storage free", info.availMem / 1e9, disk / 1e9);
        s.wall = d.photo.name == null ? "Your photo" : d.photo.name;
        playing = null;
        try {
            MediaSessionManager m = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            for (MediaController c : m.getActiveSessions(new ComponentName(this, Media.class))) {
                PlaybackState p = c.getPlaybackState();
                if (c.getMetadata() == null || p == null) continue;
                boolean on = p.getState() == PlaybackState.STATE_PLAYING;
                if (playing != null && !on) continue;
                playing = c;
                if (on) break;
            }
        } catch (RuntimeException notAllowed) {
            // Without that permission the buttons still work, only the title is missing.
        }
        if (playing != null) {
            MediaMetadata m = playing.getMetadata();
            PlaybackState p = playing.getPlaybackState();
            s.title = words(m, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            s.artist = words(m, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            s.art = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (s.art == null) s.art = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (s.art == null) s.art = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            s.on = p.getState() == PlaybackState.STATE_PLAYING;
            long of = m.getLong(MediaMetadata.METADATA_KEY_DURATION);
            long at = p.getPosition() + (s.on ? SystemClock.elapsedRealtime() - p.getLastPositionUpdateTime() : 0);
            if (of > 0) s.progress = Math.max(0, Math.min(1, at / (float) of));
        }
        view.status(s);
    }

    private static String words(MediaMetadata m, String a, String b) {
        CharSequence s = m.getText(a);
        if (s == null || s.length() == 0) s = m.getText(b);
        return s == null ? "" : s.toString();
    }

    /** Shows the next wallpaper that came from the PC and remembers it until a new design arrives. */
    private void nextWall() {
        final Design d = design;
        if (d == null || switching) return;
        if (d.photos.size() < 2) {
            Toast.makeText(this, "Send more wallpapers from GlassTv on your PC", Toast.LENGTH_SHORT).show();
            return;
        }
        switching = true;
        final String now = stamp;
        new Thread(() -> {
            File dir = getExternalFilesDir(null);
            Design next = new Design();
            int at = d.photos.indexOf(d.photo);
            for (int n = 1; n < d.photos.size(); n++) if (next.use(dir, d.photos.get((at + n) % d.photos.size()))) break;
            runOnUiThread(() -> {
                switching = false;
                if (next.wall == null || design != d) return;
                d.wall = next.wall;
                d.glass = next.glass;
                d.front = next.front;
                d.photo = next.photo;
                getSharedPreferences("wall", MODE_PRIVATE).edit().putString("for", now).putString("id", d.photo.id).apply();
                view.newWall();
                status();
            });
        }).start();
    }

    /** Once a minute while visible: clock, memory and, every half hour, the weather. */
    private void tick() {
        String mem = "";
        Design d = design;
        if (d != null && d.memory) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
            mem = info.availMem / 1048576 + " MB";
        }
        view.widgets(temp, sky, mem);
        status();
        long now = System.currentTimeMillis();
        if (d != null && d.weather && !d.lat.isEmpty() && !fetching && Math.abs(now - weatherAt) > 1800000) weather(d);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 60000 - now % 60000 + 50);
    }

    private void weather(Design d) {
        fetching = true;
        weatherAt = System.currentTimeMillis();
        new Thread(() -> {
            String t = "", s = "";
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.open-meteo.com/v1/forecast?latitude=" + d.lat + "&longitude=" + d.lon + "&current=temperature_2m,weather_code").openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                try (InputStream in = c.getInputStream(); java.util.Scanner sc = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A")) {
                    String body = sc.hasNext() ? sc.next() : "";
                    Matcher a = Pattern.compile("\"current\":\\{[^}]*\"temperature_2m\":(-?[0-9.]+)").matcher(body);
                    Matcher b = Pattern.compile("\"current\":\\{[^}]*\"weather_code\":([0-9]+)").matcher(body);
                    if (a.find()) t = Math.round(Float.parseFloat(a.group(1))) + "\u00b0";
                    if (b.find()) s = sky(Integer.parseInt(b.group(1)));
                }
            } catch (Exception offline) {
                // Keep the last reading; try again in five minutes.
            }
            final String temp2 = t, sky2 = s;
            runOnUiThread(() -> {
                fetching = false;
                if (temp2.isEmpty()) weatherAt = System.currentTimeMillis() - 1500000;
                else {
                    temp = temp2;
                    sky = sky2;
                }
                handler.removeCallbacks(tick);
                tick();
            });
        }).start();
    }

    private static String sky(int c) {
        if (c == 0) return "Clear";
        if (c <= 2) return "Partly cloudy";
        if (c == 3) return "Cloudy";
        if (c <= 48) return "Fog";
        if (c <= 57) return "Drizzle";
        if (c <= 67) return "Rain";
        if (c <= 77) return "Snow";
        if (c <= 82) return "Showers";
        if (c <= 86) return "Snow showers";
        return "Thunderstorm";
    }
}
