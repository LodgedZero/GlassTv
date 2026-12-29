package com.glasstv.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.View;
import com.glasstv.home.Design.Item;
import java.text.SimpleDateFormat;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Draws the whole home screen. All sizes are in u = 1% of the width, the same unit the PC preview uses. */
final class HomeView extends View {
    interface Listener { void open(Item item); void menu(); void pin(Item item); void pinsDone(); void panel(boolean open); void resting(boolean on); }

    /** What the top buttons and the control panel show. */
    static final class Status {
        String net = "Network", audio = "TV speakers", wall = "", space = "", title = "", artist = "";
        Bitmap art;
        boolean on;
        float progress = -1;
    }

    private static final class Line {
        String title;
        final List<Item> items = new ArrayList<>();
        float y, x, width, scroll;
        boolean panel;
        float iw, ih, gap;
    }

    private static final class Layer {
        List<Item> all = new ArrayList<>();
        final List<Line> lines = new ArrayList<>();
        int sel, first;
        float top, bottom, height, scroll;
        boolean fresh = true, search, panel;
    }

    private Design d = new Design();
    private Layer base = new Layer(), over;
    private String cardsTitle = "Continue watching";
    private String overTitle = "", temp = "", sky = "", mem = "";
    private Listener listener;
    private float u = 19.2f;
    private boolean moving, armed, pinsChanged;
    private List<Item> every = new ArrayList<>();
    private Shader glassShader;

    // Everything that doesn't change is drawn once into these and then only copied to the screen.
    private Bitmap scene, veil;
    private Design sceneOf;
    private final Map<String, Bitmap> art = new HashMap<>();
    private final Map<String, String> clipped = new HashMap<>();
    private final Rect src = new Rect(0, 0, 0, 0);
    private long frameStart;
    private int made;
    private String clockText = "", dateText = "";

    // Liquid layout: the glass clock, its place in the picture, and the control panel
    private Status now = new Status();
    private boolean resting, making;
    private float fade = 1;
    private int inkColor = 0xfff7faf9;
    private Bitmap face, faceScene;
    private String faceText = "";
    private int[] behind;
    private byte[] before;
    private int faceX, faceY, faceW, faceH;

    // All apps
    private String query = "";
    private List<Item> found = new ArrayList<>();
    private final List<Item> caps = new ArrayList<>();
    private static final int CAPS = 6;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Matrix m = new Matrix();
    private final RectF r = new RectF();
    private final Shader edge = new LinearGradient(0, 0, 1, 1, new int[]{0xe6ffffff, 0x2effffff, 0x14ffffff, 0x8cffffff}, new float[]{0, .35f, .65f, 1}, Shader.TileMode.CLAMP);
    private final Shader backdrop = new LinearGradient(0, 0, 0, 1, new int[]{0xff28475a, 0xffb07a5c, 0xff3d2429}, new float[]{0, .62f, 1}, Shader.TileMode.CLAMP);
    private final Shader dusk = new LinearGradient(0, 0, 0, 1, new int[]{0x66000000, 0x33000000, 0xb3050708, 0xf0050708}, new float[]{0, .32f, .68f, 1}, Shader.TileMode.CLAMP);
    private Shader sheen;
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    HomeView(Context c) {
        super(c);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    void setListener(Listener l) { listener = l; }

    /** Cinema layout: quick buttons on top, one row of apps, then Continue watching. */
    void show(Design design, List<Item> apps, List<Item> cards, boolean sample) {
        List<Item> all = new ArrayList<>();
        String[][] quick = design.liquid()
            ? new String[][]{{Design.ALL, "All apps"}, {Design.INPUTS, "Inputs"}, {Design.STORE, "Store"}, {Design.WIFI, "Network"}, {Design.PANEL, "Control panel"}, {Design.SETTINGS, "Settings"}}
            : new String[][]{{Design.WIFI, "Network"}, {Design.INPUTS, "Inputs"}, {Design.SETTINGS, "Settings"}};
        for (String[] q : quick) {
            if (design.liquid() && !design.on("b_" + shortName(q[0]), true)) continue;
            Item i = Item.of(q[0], q[1]);
            i.quick = true;
            all.add(i);
        }
        all.addAll(apps);
        all.addAll(cards);
        cardsTitle = sample ? "Continue watching (sample)" : "Continue watching";
        show(design, all);
    }

    void show(Design design, List<Item> items) {
        String was = selected() == null ? "" : key(selected());
        art.clear();
        clipped.clear();
        d = design;
        setGlass();
        float t = d.tint;
        sheen = new LinearGradient(0, 0, .35f, 1, new int[]{white(t * 1.6f), white(t * .45f), white(t)}, new float[]{0, .48f, 1}, Shader.TileMode.CLAMP);
        Layer open = d.liquid() && over != null && over.panel ? over : null; // new apps must not close the control panel
        over = open;
        base = new Layer();
        base.all = items;
        if (d.bare()) {
            while (base.first < items.size() - 1 && items.get(base.first).quick) base.first++;
            base.sel = base.first;
        }
        for (int i = 0; i < items.size(); i++) if (key(items.get(i)).equals(was)) base.sel = i;
        invalidate();
    }

    private void setGlass() {
        glassShader = d.glass == null ? null : new BitmapShader(d.glass, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    /** The design got another picture. */
    void newWall() {
        scene = null;
        sceneOf = null;
        setGlass();
        art.clear();
        invalidate();
    }

    void status(Status s) {
        now = s;
        if (d.liquid()) invalidate();
    }

    boolean panelOpen() { return over != null && over.panel; }

    /** Leaves the full-screen clock. */
    void wake() {
        if (!resting) return;
        resting = false;
        if (listener != null) listener.resting(false);
        invalidate();
    }

    void setEverything(List<Item> all) { every = all; }

    void widgets(String temp, String sky, String mem) {
        this.temp = temp;
        this.sky = sky;
        this.mem = mem;
        Date now = new Date();
        clockText = new SimpleDateFormat(d.liquid() && d.on("h12", false) ? "h:mm" : "HH:mm", Locale.UK).format(now);
        dateText = new SimpleDateFormat(d.cinema() ? "EEE d MMM" : "EEEE d MMMM", Locale.UK).format(now);
        invalidate();
    }

    /** Home pressed while already here: close the folder and go to the first app. */
    void goTop() {
        wake();
        closeOver();
        base.sel = base.first;
        invalidate();
    }

    boolean back() {
        if (resting) {
            wake();
            return true;
        }
        if (over == null) return false;
        closeOver();
        invalidate();
        return true;
    }

    private void closeOver() {
        if (panelOpen() && listener != null) listener.panel(false);
        over = null;
        if (pinsChanged && listener != null) listener.pinsDone();
        pinsChanged = false;
    }

    Item selected() {
        Layer l = over != null ? over : base;
        return l.sel < l.all.size() ? l.all.get(l.sel) : null;
    }

    private static String key(Item i) { return i.folder() ? "folder:" + i.group : i.id; }

    // ---------- remote ----------
    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (resting) {
            // Any button leaves the clock, but volume should still change the volume.
            if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE || code == KeyEvent.KEYCODE_BACK) return super.onKeyDown(code, e);
            wake();
            armed = false;
            return true;
        }
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT: move(-1, 0); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: move(1, 0); return true;
            case KeyEvent.KEYCODE_DPAD_UP: move(0, -1); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: move(0, 1); return true;
            case KeyEvent.KEYCODE_MENU: if (listener != null) listener.menu(); return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                // Short press opens on release; holding pins or unpins.
                if (e.getRepeatCount() == 0) armed = true;
                else if (armed) {
                    armed = false;
                    hold();
                }
                return true;
            case KeyEvent.KEYCODE_DEL:
                if (over == null || !over.search || query.isEmpty()) return super.onKeyDown(code, e);
                type("\b");
                return true;
            default:
                int typed = over != null && over.search ? e.getUnicodeChar() : 0;
                if (typed > 32 && Character.isLetterOrDigit(typed) || typed == 32 && !query.isEmpty()) {
                    type(String.valueOf((char) typed));
                    return true;
                }
                return super.onKeyDown(code, e);
        }
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent e) {
        if (code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_NUMPAD_ENTER) return super.onKeyUp(code, e);
        if (armed) press();
        armed = false;
        return true;
    }

    private void hold() {
        Item i = selected();
        if (i == null || i.quick || i.card || i.cap || i.ctl || i.folder() || i.id.equals(Design.ALL) || listener == null) return;
        i.pin = !i.pin;
        for (Item e : every) if (e.id.equals(i.id)) e.pin = i.pin;
        listener.pin(i);
        if (over == null) listener.pinsDone();
        else pinsChanged = true;
        invalidate();
    }

    private void press() {
        Item i = selected();
        if (i == null) return;
        if (i.id.equals(Design.ALL)) {
            openAll();
        } else if (i.id.equals(Design.PANEL)) {
            openPanel();
        } else if (i.id.equals(Design.REST)) {
            closeOver();
            resting = true;
            if (listener != null) listener.resting(true);
            invalidate();
        } else if (i.cap) {
            type(i.id);
        } else if (i.folder()) {
            over = new Layer();
            over.all = i.kids;
            overTitle = i.name;
            for (Item k : i.kids) k.grow = 0;
            invalidate();
        } else if (listener != null) listener.open(i);
    }

    // ---------- control panel ----------
    private static boolean media(Item i) { return i.id.equals(Design.PREV) || i.id.equals(Design.PLAY) || i.id.equals(Design.NEXT); }

    private static boolean wide(Item i) { return i.id.equals(Design.WIFI) || i.id.equals(Design.AUDIO) || i.id.equals(Design.REST) || i.id.equals(Design.WALL); }

    /** The name a button has in the design: p_audio, b_store and so on. */
    private static String shortName(String id) { return id.substring(id.indexOf('.') + 1); }

    private void openPanel() {
        Layer l = new Layer();
        l.panel = true;
        String[] ids = {Design.PREV, Design.PLAY, Design.NEXT, Design.WIFI, Design.AUDIO, Design.REST, Design.WALL, Design.FIND, Design.ACCESS, Design.INPUTS, Design.SETTINGS};
        for (String id : ids) {
            Item i = Item.of(id, "");
            i.ctl = true;
            if (d.on(media(i) ? "p_media" : "p_" + shortName(id), true)) l.all.add(i);
        }
        if (l.all.isEmpty()) return;
        for (Item i : l.all) if (l.sel == 0 && !media(i)) l.sel = l.all.indexOf(i);
        over = l;
        if (listener != null) listener.panel(true);
        invalidate();
    }

    private float panelX() { return (d.on("pleft", false) ? 4.2f : 65.8f) * u; }

    /** Places the buttons and returns where the last row ends. */
    private float placePanel(Layer l) {
        float x = panelX(), y = panelY(), half = 14.55f * u, row = 6.5f * u, gap = .9f * u, dot = 6.2f * u, step = (30 * u - dot) / 3;
        Item cur = selected();
        boolean card = false;
        int wides = 0, dots = 0, k = 0;
        for (Item i : l.all) {
            card |= media(i);
            if (wide(i)) wides++;
        }
        int cells = card ? Math.max(4, wides + 2) : wides, rows = (cells + 1) / 2, slot = 0;
        for (Item i : l.all) {
            if (media(i)) {
                i.w = i.h = 3.6f * u;
                i.x = x + (1 + k++ * 4.45f) * u;
                i.y = y + 5.7f * u;
            } else if (wide(i)) {
                // The music card fills the first two places on the left.
                int at = !card ? slot : slot < 2 ? slot * 2 + 1 : slot + 2;
                slot++;
                i.w = half;
                i.h = row;
                i.x = x + (at % 2) * (half + gap);
                i.y = y + (at / 2) * (row + gap);
            } else {
                i.w = i.h = dot;
                i.x = x + dots++ * step;
                i.y = y + rows * (row + gap);
            }
            i.grow = ease(i.grow, i == cur ? 1 : 0, l.fresh, .02f);
        }
        l.fresh = false;
        return y + rows * (row + gap) + (dots > 0 ? dot + .8f * u : 0);
    }

    private float panelY() { return (3.1f + 4.2f * d.num("bsize", 100) / 100 + 1.7f) * u; }

    private void movePanel(int dx, int dy) {
        Layer l = over;
        placePanel(l);
        Item cur = selected(), next = null;
        float best = Float.MAX_VALUE, cx = cur.x + cur.w / 2, cy = cur.y + cur.h / 2;
        for (Item i : l.all) {
            float mx = i.x + i.w / 2 - cx, my = i.y + i.h / 2 - cy, ahead = mx * dx + my * dy, aside = Math.abs(dx != 0 ? my : mx);
            if (i == cur || ahead < u || aside > (dx != 0 ? (cur.h + i.h) / 2 : ahead * 2.2f)) continue; // sideways stays in the same row
            if (ahead + aside * 1.5f < best) {
                best = ahead + aside * 1.5f;
                next = i;
            }
        }
        if (next == null) return;
        l.sel = l.all.indexOf(next);
        invalidate();
    }

    private void drawPanel(Canvas c) {
        float foot = placePanel(over), x = panelX(), y = panelY(), half = 14.55f * u, deep = 13.9f * u;
        int smoke = smoke(), pale = tone();
        boolean has = !now.title.isEmpty();
        for (Item i : over.all) {
            if (media(i)) {
                if (i == over.all.get(0)) drawCard(c, x, y, half, deep, has, smoke, pale);
                float cx = i.x + i.w / 2, cy = i.y + i.h / 2;
                shaderPaint(null);
                fill.setColor((has ? 0x14191c : d.accent & 0xffffff) | (int) (i.grow * (has ? 38 : 235)) << 24);
                c.drawCircle(cx, cy, 1.8f * u * (1 + .08f * i.grow), fill);
                glyph(c, i.id.equals(Design.PLAY) && now.on ? "pause" : i.id, cx, cy, .8f * u, has ? 0xff14191c : i.grow > .5f ? ink() : pale);
                continue;
            }
            pill(c, i, i.x, i.y, i.w, i.h);
            boolean on = i.grow > .5f;
            int front = on ? ink() : pale;
            if (!wide(i)) {
                glyph(c, i.id, i.x + i.w / 2, i.y + i.h / 2, 1.15f * u, front);
                continue;
            }
            boolean net = i.id.equals(Design.WIFI), blue = net && !now.net.equals("Offline");
            String big = net ? now.net.equals("Ethernet") ? "Network" : "Wi-Fi" : i.id.equals(Design.AUDIO) ? "Audio" : i.id.equals(Design.REST) ? "Clock" : "Wallpaper";
            String small = net ? now.net : i.id.equals(Design.AUDIO) ? now.audio : i.id.equals(Design.REST) ? "Start now" : now.wall;
            shaderPaint(null);
            fill.setColor(blue ? 0xff000000 | d.tone("pcolor", 0x0a84ff) : front & 0xffffff | 0x30000000);
            c.drawCircle(i.x + 3.35f * u, i.y + i.h / 2, 2 * u, fill);
            glyph(c, i.id, i.x + 3.35f * u, i.y + i.h / 2, .9f * u, blue ? 0xfff7faf9 : front);
            plainText(c, big, i.x + 6.1f * u, i.y + 2.95f * u, 1.4f * u, Paint.Align.LEFT, front);
            plainText(c, clip(small, i.w - 7.4f * u, 1.15f * u), i.x + 6.1f * u, i.y + 4.55f * u, 1.15f * u, Paint.Align.LEFT, front & 0xffffff | 0xc8000000);
        }
        if (d.on("p_space", true)) {
            glassPiece(c, "space", x, foot, x + 30 * u, foot + 2.5f * u, 1.25f * u, smoke);
            plainText(c, now.space, x + 15 * u, foot + 1.67f * u, 1.2f * u, Paint.Align.CENTER, pale);
        }
    }

    /** Now playing: a white card, or dark glass when nothing is. */
    private void drawCard(Canvas c, float x, float y, float half, float deep, boolean has, int smoke, int pale) {
        if (has) {
            shaderPaint(null);
            fill.setColor(0xf5ffffff);
            r.set(x, y, x + half, y + deep);
            c.drawRoundRect(r, 2.2f * u, 2.2f * u, fill);
        } else glassPiece(c, "media", x, y, x + half, y + deep, 2.2f * u, smoke);
        int dark = has ? 0xff14191c : pale, dim = has ? 0xff5d686d : pale & 0xffffff | 0xbe000000;
        if (now.art != null) picture(c, now.art, x + u, y + u, 4.4f * u, 4.4f * u, .8f * u);
        else {
            shaderPaint(null);
            fill.setColor(has ? 0x1f14191c : 0x24ffffff);
            r.set(x + u, y + u, x + 5.4f * u, y + 5.4f * u);
            c.drawRoundRect(r, .8f * u, .8f * u, fill);
            glyph(c, Design.MUSIC, x + 3.2f * u, y + 3.2f * u, 1.05f * u, dim);
        }
        plainText(c, clip(has ? now.title : "Nothing playing", half - 2 * u, 1.35f * u), x + u, y + 10.75f * u, 1.35f * u, Paint.Align.LEFT, dark);
        plainText(c, clip(has ? now.artist : "Start music on the TV", half - 2 * u, 1.1f * u), x + u, y + 12.2f * u, 1.1f * u, Paint.Align.LEFT, dim);
        if (now.progress >= 0) {
            shaderPaint(null);
            fill.setColor(0x2614191c);
            r.set(x + u, y + 12.85f * u, x + half - u, y + 13.1f * u);
            c.drawRoundRect(r, .13f * u, .13f * u, fill);
            fill.setColor(0xff5d686d);
            r.right = r.left + (half - 2 * u) * now.progress;
            c.drawRoundRect(r, .13f * u, .13f * u, fill);
        }
    }

    /** The colour and strength of the buttons' glass. */
    private int smoke() { return (int) (2.5f * Math.max(0, Math.min(100, d.num("bdark", 52)))) << 24 | d.tone("bcolor", 0x26323b); }

    private int tone() { return 0xff000000 | d.tone("ink", 0xf7faf9); }

    /** Dark or light writing, whichever can be read on the focus colour. */
    private int ink() {
        int a = d.accent;
        return (a >> 16 & 255) * 3 + (a >> 8 & 255) * 6 + (a & 255) > 1300 ? 0xff14191c : 0xffffffff;
    }

    /** A glass pill that fills with the focus colour when chosen. */
    private void pill(Canvas c, Item i, float x, float y, float w, float h) {
        float rad = h / 2 * d.num("bround", 100) / 100;
        glassPiece(c, "p" + i.id, x, y, x + w, y + h, rad, smoke());
        if (i.grow <= .02f) return;
        float s = .3f * u * i.grow;
        shaderPaint(null);
        fill.setColor(d.accent & 0xffffff | (int) (250 * i.grow) << 24);
        r.set(x - s, y - s, x + w + s, y + h + s);
        c.drawRoundRect(r, rad + s, rad + s, fill);
    }

    // ---------- All apps and search ----------
    private void openAll() {
        if (caps.isEmpty()) {
            for (char k : "abcdefghijklmnopqrstuvwxyz0123456789".toCharArray()) caps.add(cap(String.valueOf(k), String.valueOf(k).toUpperCase(Locale.UK)));
            caps.add(cap(" ", "Space"));
            caps.add(cap("\b", "Delete"));
            caps.add(cap("\0", "Clear"));
        }
        over = new Layer();
        over.search = true;
        query = "";
        found = new ArrayList<>();
        for (Item a : every) found.add(a.copy()); // copies, because both layers move their own tiles
        filter();
        over.sel = found.isEmpty() ? 0 : caps.size();
        invalidate();
    }

    private static Item cap(String id, String name) {
        Item i = Item.of(id, name);
        i.cap = true;
        return i;
    }

    private void type(String k) {
        Item was = selected();
        if (k.equals("\b")) query = query.isEmpty() ? "" : query.substring(0, query.length() - 1);
        else if (k.equals("\0")) query = "";
        else if (query.length() < 20 && !(k.equals(" ") && query.isEmpty())) query += k.toLowerCase(Locale.ROOT);
        filter();
        int at = over.all.indexOf(was);
        over.sel = at >= 0 ? at : Math.min(caps.size(), over.all.size() - 1);
        invalidate();
    }

    /** Names that start with the text first, then names that contain it. Most used stays first in both. */
    private void filter() {
        String q = plain(query).trim();
        List<Item> first = new ArrayList<>(), rest = new ArrayList<>();
        for (Item i : found) {
            String n = " " + plain(i.name);
            if (n.contains(" " + q)) first.add(i);
            else if (n.contains(q)) rest.add(i);
        }
        over.all = new ArrayList<>(caps);
        over.all.addAll(first);
        over.all.addAll(rest);
        over.scroll = 0;
    }

    static String plain(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT).replace('\u0142', 'l'), Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", " ");
    }

    private void placeAll(Layer l) {
        float kw = 3.7f * u, step = 4.06f * u, H = getHeight();
        Item cur = l.sel < l.all.size() ? l.all.get(l.sel) : null;
        l.top = 9.4f * u;
        l.bottom = H;
        float tw = 11 * u, th = 7.4f * u, sx = 12.75f * u, sy = 11.8f * u, wantY = 0;
        int n = l.all.size() - caps.size(), rows = (n + 4) / 5, at = l.sel - caps.size();
        float most = Math.max(0, rows * sy - (H - 11 * u));
        if (at >= 0) wantY = Math.max(0, Math.min(most, (at / 5) * sy - sy * .9f));
        else wantY = Math.min(l.scroll, most);
        l.scroll = ease(l.scroll, wantY, l.fresh, .5f);
        for (int k = 0; k < l.all.size(); k++) {
            Item i = l.all.get(k);
            if (k < caps.size()) {
                boolean wide = k >= 36;
                i.w = wide ? (24 * u - .72f * u) / 3 : kw;
                i.h = kw;
                i.x = 5 * u + (wide ? (k - 36) * (i.w + .36f * u) : (k % CAPS) * step);
                i.y = 17 * u + (wide ? 6 : k / CAPS) * step;
            } else {
                int p = k - caps.size();
                i.w = tw;
                i.h = th;
                i.x = 33 * u + (p % 5) * sx;
                i.y = 11 * u + (p / 5) * sy - l.scroll;
            }
            i.grow = ease(i.grow, i == cur ? 1 : 0, l.fresh, .02f);
        }
        l.fresh = false;
    }

    private void moveAll(int dx, int dy) {
        Layer l = over;
        placeAll(l);
        Item cur = l.all.get(l.sel), next = null;
        float best = Float.MAX_VALUE, cx = cur.x + cur.w / 2, cy = cur.y + cur.h / 2;
        for (Item i : l.all) {
            float mx = i.x + i.w / 2 - cx, my = i.y + i.h / 2 - cy, ahead = mx * dx + my * dy, aside = Math.abs(dx != 0 ? my : mx);
            if (i == cur || ahead < .5f * u || dy != 0 && i.cap != cur.cap) continue;
            if (dx != 0 && i.cap == cur.cap && aside > .5f * u) continue;
            // Going from the keys to the apps, aim for the nearest one that is on the screen.
            if (dx != 0 && i.cap != cur.cap && (i.y < l.top || i.y + i.h > getHeight())) continue;
            float cost = ahead + aside * 2;
            if (cost < best) {
                best = cost;
                next = i;
            }
        }
        if (next == null) return;
        l.sel = l.all.indexOf(next);
        invalidate();
    }

    private void drawAll(Canvas c) {
        float W = getWidth(), H = getHeight();
        blit(c, veil, 0, 0, W, H);
        placeAll(over);
        plainText(c, "All apps", 5 * u, 7.4f * u, 3 * u, Paint.Align.LEFT, 0xfff7faf9);
        plainText(c, "Most used first. Hold OK on an app to pin it.", 33 * u, 7.2f * u, 1.45f * u, Paint.Align.LEFT, 0xffc3cccd);
        shaderPaint(null);
        fill.setColor(0x33ffffff);
        r.set(5 * u, 10.4f * u, 29 * u, 15 * u);
        c.drawRoundRect(r, 2.3f * u, 2.3f * u, fill);
        plainText(c, query.isEmpty() ? "Search" : query.toUpperCase(Locale.UK) + "|", 6.8f * u, 13.4f * u, 1.9f * u, Paint.Align.LEFT, query.isEmpty() ? 0xffaab5b7 : 0xffffffff);
        c.save();
        c.clipRect(0f, l(), W, H);
        Item cur = selected();
        for (Item i : over.all) if (!i.cap && i != cur && i.y < H && i.y + i.h + 3 * u > l()) app(c, i);
        if (cur != null && !cur.cap) app(c, cur);
        c.restore();
        for (Item i : caps) {
            shaderPaint(null);
            boolean on = i == cur;
            fill.setColor(on ? 0xffffffff : 0x24ffffff);
            r.set(i.x, i.y, i.x + i.w, i.y + i.h);
            c.drawRoundRect(r, .9f * u, .9f * u, fill);
            plainText(c, i.name, i.x + i.w / 2, i.y + i.h / 2 + .6f * u, (i.name.length() > 1 ? 1.35f : 1.7f) * u, Paint.Align.CENTER, on ? 0xff101314 : 0xfff2f5f5);
        }
        if (over.all.size() == caps.size()) plainText(c, query.isEmpty() ? "No apps found on this TV" : "No app matches " + query.toUpperCase(Locale.UK), 33 * u, 16 * u, 1.9f * u, Paint.Align.LEFT, 0xffc3cccd);
    }

    private float l() { return over.top; }

    private void app(Canvas c, Item i) {
        float s = 1 + .08f * i.grow, w = i.w * s, h = i.h * s, x = i.x - (w - i.w) / 2, y = i.y - (h - i.h) / 2, rad = 1.6f * u * s;
        Bitmap b = art(i, "all", i.x, i.y, i.w, i.h, 1.6f * u, 1.08f);
        if (b != null) sharp(c, b, x, y, w, h);
        if (i.pin) dot(c, x + w - 1.2f * u, y + 1.2f * u);
        ring(c, x, y, w, h, rad, i.grow);
        plainText(c, clip(i.name, i.w, 1.35f * u), i.x + i.w / 2, i.y + i.h + (2.05f + .25f * i.grow) * u, 1.35f * u, Paint.Align.CENTER, 0xfff2f5f5);
    }

    private void move(int dx, int dy) {
        Layer l = over != null ? over : base;
        if (l.all.isEmpty()) return;
        if (l.search || l.panel) {
            if (l.search) moveAll(dx, dy);
            else movePanel(dx, dy);
            return;
        }
        int row = -1, col = -1;
        Item cur = l.all.get(Math.min(l.sel, l.all.size() - 1));
        place(l);
        for (int i = 0; i < l.lines.size(); i++) {
            int c = l.lines.get(i).items.indexOf(cur);
            if (c >= 0) { row = i; col = c; }
        }
        if (row < 0) return;
        Item next = null;
        if (dx != 0) {
            List<Item> line = l.lines.get(row).items;
            if (col + dx >= 0 && col + dx < line.size()) next = line.get(col + dx);
        } else if (row + dy >= 0 && row + dy < l.lines.size()) {
            float want = cur.x + cur.w / 2, best = Float.MAX_VALUE;
            for (Item i : l.lines.get(row + dy).items) {
                float gap = Math.abs(i.x + i.w / 2 - want);
                if (gap < best) { best = gap; next = i; }
            }
        }
        if (next != null) {
            l.sel = l.all.indexOf(next);
            invalidate();
        }
    }

    // ---------- layout ----------
    private float tileW() { return d.size * u; }
    private float tileH() { return tileW() / 1.6f; }

    private void place(Layer l) {
        float w = tileW(), h = tileH(), W = getWidth(), H = getHeight();
        List<Line> old = new ArrayList<>(l.lines);
        l.lines.clear();
        boolean folder = l == over, rows = !folder && d.layout.equals("rows"), dock = !folder && d.layout.equals("dock");
        float gap = (dock || rows ? 1.5f : 1.7f) * u, vgap = rows ? 2.7f * u : (folder && d.bare() ? 4.1f : 3.1f) * u, head = rows ? 2.7f * u : 0;
        if (!folder && d.bare()) {
            if (d.liquid()) placeLiquid(l, old, W, H);
            else placeCinema(l, old, W, H);
            return;
        }
        if (rows) {
            List<String> names = new ArrayList<>();
            for (Item i : l.all) if (!i.folder() && !names.contains(i.group)) names.add(i.group);
            for (String n : names) {
                Line line = new Line();
                line.title = n;
                for (Item i : l.all) if (!i.folder() && i.group.equals(n)) line.items.add(i);
                l.lines.add(line);
            }
            Line f = new Line();
            f.title = "Folders";
            for (Item i : l.all) if (i.folder()) f.items.add(i);
            if (!f.items.isEmpty()) l.lines.add(f);
        } else {
            float room = (folder ? 72 : 90) * u;
            int per = dock ? Integer.MAX_VALUE : Math.max(1, (int) ((room + gap) / (w + gap)));
            for (Item i : l.all) {
                Line last = l.lines.isEmpty() ? null : l.lines.get(l.lines.size() - 1);
                if (last == null || last.items.size() >= per) l.lines.add(last = new Line());
                last.items.add(i);
                last.panel = dock;
            }
        }
        float pad = dock ? 1.5f * u : 0, step = head + h + vgap;
        l.height = l.lines.size() * step - vgap + pad * 2 + (dock || rows ? 0 : u);
        l.top = folder ? 9 * u : 16 * u;
        l.bottom = folder ? H - 5 * u : H - 4.4f * u;
        if (folder) {
            float slack = l.bottom - l.top - l.height;
            if (slack > 0) { l.top += slack / 2; l.bottom -= slack / 2; }
        }
        float start = folder ? l.top : Math.max(l.top, l.bottom - l.height);
        Item cur = l.sel < l.all.size() ? l.all.get(l.sel) : null;
        float over = Math.max(0, l.height - (l.bottom - l.top)), wantY = 0;
        for (int i = 0; i < l.lines.size(); i++) {
            Line line = l.lines.get(i);
            line.y = start + pad + i * step + head;
            if (line.items.contains(cur)) wantY = Math.max(0, Math.min(over, line.y + h / 2 - (l.top + l.bottom) / 2));
        }
        l.scroll = ease(l.scroll, wantY, l.fresh, .5f);
        for (int i = 0; i < l.lines.size(); i++) {
            Line line = l.lines.get(i);
            if (i < old.size()) line.scroll = old.get(i).scroll;
            float full = line.items.size() * (w + gap) - gap, room = 90 * u - pad * 2;
            line.width = Math.min(full, room);
            line.x = rows ? 5 * u : (W - line.width) / 2;
            int at = line.items.indexOf(cur);
            float wantX = Math.max(0, Math.min(line.scroll, full - line.width));
            if (at >= 0) {
                float a = at * (w + gap);
                wantX = Math.max(0, Math.min(full - line.width, Math.max(a + w * 1.6f - line.width, Math.min(line.scroll, a - w * .6f))));
            }
            line.scroll = ease(line.scroll, wantX, l.fresh, .5f);
            line.y -= l.scroll;
            for (int k = 0; k < line.items.size(); k++) {
                Item t = line.items.get(k);
                t.x = line.x + k * (w + gap) - line.scroll;
                t.y = line.y;
                t.w = w;
                t.h = h;
                t.grow = ease(t.grow, t == cur ? 1 : 0, l.fresh, .01f);
            }
        }
        l.fresh = false;
    }

    private void placeCinema(Layer l, List<Line> old, float W, float H) {
        Line quick = new Line(), apps = new Line(), cards = new Line();
        for (Item i : l.all) (i.quick ? quick : i.card ? cards : apps).items.add(i);
        quick.iw = quick.ih = 4.4f * u;
        quick.gap = .3f * u;
        quick.y = 2.5f * u;
        apps.iw = tileW();
        apps.ih = apps.iw * .82f;
        apps.gap = 1.6f * u;
        apps.y = cards.items.isEmpty() ? H - 6 * u - apps.ih : 34 * u - 3.4f * u - apps.ih;
        cards.iw = 21.3f * u;
        cards.ih = 10.6f * u;
        cards.gap = 1.6f * u;
        cards.y = 36.4f * u;
        cards.title = cardsTitle;
        l.top = 0;
        l.bottom = H;
        for (Line line : new Line[]{quick, apps, cards}) if (!line.items.isEmpty()) l.lines.add(line);
        Item cur = l.sel < l.all.size() ? l.all.get(l.sel) : null;
        for (int n = 0; n < l.lines.size(); n++) {
            Line line = l.lines.get(n);
            if (n < old.size()) line.scroll = old.get(n).scroll;
            float step = line.iw + line.gap, full = line.items.size() * step - line.gap;
            line.width = Math.min(full, 90 * u);
            line.x = line == quick ? 95 * u - full : 5 * u;
            float want = Math.max(0, Math.min(line.scroll, full - line.width));
            int at = line.items.indexOf(cur);
            if (at >= 0) want = Math.max(0, Math.min(full - line.width, Math.max(at * step + line.iw * 1.5f - line.width, Math.min(line.scroll, at * step - line.iw * .5f))));
            line.scroll = ease(line.scroll, want, l.fresh, .5f);
            for (int k = 0; k < line.items.size(); k++) {
                Item t = line.items.get(k);
                t.x = line.x + k * step - line.scroll;
                t.y = line.y;
                t.w = line.iw;
                t.h = line.ih;
                t.grow = ease(t.grow, t == cur ? 1 : 0, l.fresh, .01f);
            }
        }
        l.fresh = false;
    }

    /** Buttons on top, the apps in a glass dock six at a time, more rows below, then Continue watching. */
    private void placeLiquid(Layer l, List<Line> old, float W, float H) {
        Item cur = l.sel < l.all.size() ? l.all.get(l.sel) : null;
        Line quick = new Line(), cards = new Line(), row = null;
        l.lines.add(quick);
        int per = (int) Math.max(3, Math.min(9, d.num("per", 6)));
        float space = d.num("gap", 15) / 10 * u, w = (91.6f * u - space * (per - 1)) / per, h = w * 9 / 16, step = w + space, y = H - 5.67f * u - h - d.num("raise", 0) * u;
        quick.y = 3.1f * u;
        float big = d.num("bsize", 100) / 100, word = 1.4f * u * big;
        quick.ih = 4.2f * u * big;
        for (Item i : l.all) {
            if (i.quick) quick.items.add(i);
            else if (i.card) cards.items.add(i);
            else {
                if (row == null || row.items.size() == per) {
                    l.lines.add(row = new Line());
                    row.panel = l.lines.size() == 2;
                    row.iw = w;
                    row.ih = h;
                    row.gap = space;
                    row.y = y;
                    y += h + space + 1.2f * u;
                }
                row.items.add(i);
            }
        }
        if (!cards.items.isEmpty()) {
            cards.iw = 21.3f * u;
            cards.ih = 10.6f * u;
            cards.gap = 1.6f * u;
            cards.title = cardsTitle;
            cards.y = y + 1.7f * u;
            l.lines.add(cards);
        }
        l.top = 0;
        l.bottom = H;
        // The first row rests at the bottom. Going further down brings each row to the middle.
        float want = 0;
        for (int n = 2; n < l.lines.size(); n++) if (l.lines.get(n).items.contains(cur)) want = l.lines.get(n).y + l.lines.get(n).ih / 2 - H * .52f;
        l.scroll = ease(l.scroll, Math.max(0, want), l.fresh, .5f);
        for (Item i : quick.items) {
            i.w = quick.ih;
            if (i.id.equals(Design.STORE)) i.w += textWidth("Store", word) + 1.5f * u * big;
            if (i.id.equals(Design.WIFI)) i.w += textWidth(clip(now.net, 12 * u, word), word) + 1.5f * u * big;
            i.h = quick.ih;
            i.y = quick.y - l.scroll;
            i.grow = ease(i.grow, i == cur ? 1 : 0, l.fresh, .01f);
        }
        float x = 4.2f * u;
        int lefts = 0;
        for (Item i : quick.items) if (i.id.equals(Design.ALL) || i.id.equals(Design.INPUTS)) {
            i.x = x;
            x += i.w + .8f * u;
            lefts++;
        }
        x = W - 4.2f * u;
        for (int k = quick.items.size() - 1; k >= lefts; k--) {
            quick.items.get(k).x = x - quick.items.get(k).w;
            x -= quick.items.get(k).w + .8f * u;
        }
        for (int n = 1; n < l.lines.size(); n++) {
            Line line = l.lines.get(n);
            float gap = line.iw + line.gap, full = line.items.size() * gap - line.gap;
            line.width = Math.min(full, line == cards ? 91.6f * u : full);
            line.x = line.panel ? (W - full) / 2 : line == cards ? 4.2f * u : (W - per * step + space) / 2;
            if (line == cards) {
                if (!old.isEmpty()) line.scroll = old.get(old.size() - 1).scroll;
                int at = line.items.indexOf(cur);
                float to = Math.max(0, Math.min(line.scroll, full - line.width));
                if (at >= 0) to = Math.max(0, Math.min(full - line.width, Math.max(at * gap + line.iw * 1.5f - line.width, Math.min(line.scroll, at * gap - line.iw * .5f))));
                line.scroll = ease(line.scroll, to, l.fresh, .5f);
            }
            line.y -= l.scroll;
            for (int k = 0; k < line.items.size(); k++) {
                Item t = line.items.get(k);
                t.x = line.x + k * gap - line.scroll;
                t.y = line.y;
                t.w = line.iw;
                t.h = line.ih;
                t.grow = ease(t.grow, t == cur ? 1 : 0, l.fresh, .01f);
            }
        }
        l.fresh = false;
    }

    private float textWidth(String s, float size) {
        text.setTypeface(medium);
        text.setTextSize(size);
        return text.measureText(s);
    }

    private void drawLiquid(Canvas c) {
        float W = getWidth(), H = getHeight();
        place(base);
        float away = resting ? 0 : Math.min(1, base.scroll / (12 * u));
        fade = ease(fade, panelOpen() ? .3f : 1, false, .02f); // the panel sits over part of the clock
        drawFace(c, (1 - away) * fade);
        float dateY = (d.on("dbelow", false) ? (d.photo.cy + d.photo.tall) * H + 1.6f * u + 1.6f * u * d.num("dsize", 100) / 100 : Math.max(2 * u, d.photo.cy * H - 1.2f * u)) - base.scroll;
        if (away < 1 || resting) drawDate(c, d.photo.cx * W, resting ? dateY + base.scroll : dateY);
        if (resting) return;
        if (away > 0) {
            shaderPaint(null);
            fill.setColor((int) (120 * away) << 24);
            r.set(0, 0, W, H);
            c.drawRect(r, fill);
        }
        Item cur = base.sel < base.all.size() ? base.all.get(base.sel) : null;
        for (Line line : base.lines) {
            if (line.items.isEmpty() || line.y > H) continue;
            if (line.items.get(0).quick) {
                if (base.scroll < 9 * u) for (Item i : line.items) button(c, i);
                continue;
            }
            float p = 1.2f * u;
            if (line.panel && line.y + line.ih + p > 0 && d.on("dockglass", true)) {
                float up = base.scroll;
                c.save();
                c.translate(0, -up);
                glassPiece(c, "dock", line.x - p, line.y + up - p, line.x + line.width + p, line.y + up + line.ih + p, (d.radius + 1.1f) * u, (int) (2.5f * d.num("dockdark", 0)) << 24 | d.tone("dockcolor", 0x000000));
                c.restore();
            }
            if (line.title != null) write(c, line.title, line.x, line.y - .9f * u, 1.6f * u, medium, Paint.Align.LEFT);
            for (Item i : line.items) if (i != cur && i.y + i.h > 0) tile(c, i, base);
            if (line.items.contains(cur)) tile(c, cur, base);
        }
    }

    private void button(Canvas c, Item i) {
        boolean open = panelOpen() && i.id.equals(Design.PANEL);
        float grow = i.grow, up = base.scroll;
        if (open) i.grow = 1;
        else if (over != null) i.grow = 0;
        c.save();
        c.translate(0, -up);
        pill(c, i, i.x, i.y + up, i.w, i.h);
        int ink = i.grow > .5f ? ink() : tone();
        float big = d.num("bsize", 100) / 100, mid = i.y + up + i.h / 2;
        glyph(c, i.id, i.x + i.h / 2, mid, .92f * u * big, ink);
        String s = i.id.equals(Design.STORE) ? "Store" : i.id.equals(Design.WIFI) ? clip(now.net, 12 * u, 1.4f * u * big) : "";
        if (!s.isEmpty()) plainText(c, s, i.x + i.h, mid + .5f * u * big, 1.4f * u * big, Paint.Align.LEFT, ink);
        c.restore();
        i.grow = grow;
    }

    private void drawDate(Canvas c, float cx, float y) {
        String day = d.date ? dateText : "", air = d.weather && !temp.isEmpty() ? temp + " " + sky : "";
        if (d.memory && !mem.isEmpty()) air += (air.isEmpty() ? "" : "   ") + mem + " free";
        float size = 1.6f * u * d.num("dsize", 100) / 100, a = day.isEmpty() ? 0 : textWidth(day, size), b = air.isEmpty() ? 0 : textWidth(air, size), icon = d.weather && !temp.isEmpty() ? 2 * size : a > 0 && b > 0 ? .9f * size : 0;
        float x = cx - (a + icon + b) / 2;
        inkColor = tone();
        if (a > 0) write(c, day, x, y, size, medium, Paint.Align.LEFT);
        if (icon > 1.5f * size) glyph(c, sky.equals("Clear") ? night() ? "moon" : "sun" : "cloud", x + a + icon * .52f, y - .35f * size, .39f * size, tone());
        if (b > 0) write(c, air, x + a + icon, y, size, medium, Paint.Align.LEFT);
        inkColor = 0xfff7faf9;
    }

    private boolean night() {
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return hour < 7 || hour >= 20;
    }

    // ---------- the glass clock ----------
    private void drawFace(Canvas c, float show) {
        if (!d.clock || clockText.isEmpty()) return;
        if (!making && (!clockText.equals(faceText) || faceScene != scene)) makeFace(clockText);
        if (face == null || faceScene != scene || show <= 0) return;
        shaderPaint(null);
        src.set(0, 0, face.getWidth(), face.getHeight());
        r.set(faceX, faceY, faceX + faceW, faceY + faceH);
        fill.setAlpha((int) (255 * show));
        c.drawBitmap(face, src, r, fill);
        fill.setAlpha(255);
    }

    /** Works out the glass once a minute, away from the screen thread. */
    private void makeFace(final String time) {
        final int W = getWidth(), H = getHeight();
        final int font = Math.max(0, Math.min(3, (int) d.num("font", 0)));
        final float high = Math.max(0, d.num("high", 40)), tall = d.photo.tall * H, k = tall / (100 + high), line = d.num("thick", 16.5f), stretch = d.num("wide", 100) / 100, space = Lens.SPACE + Math.max(0, line - 16.5f) + d.num("space", 0);
        final int pad = Math.round(k * 30);
        final Bitmap on = scene;
        if (behind == null || faceScene != on) {
            // Room for the widest time, so this part is only read once per picture.
            int w = Math.min(W, Math.round(Lens.width(font, "00:00", space) * k * stretch) + 2 * pad), h = Math.min(H, Math.round(tall) + 2 * pad);
            faceW = w;
            faceH = h;
            faceX = Math.max(0, Math.min(W - w, Math.round(d.photo.cx * W - w / 2f)));
            faceY = Math.max(0, Math.min(H - h, Math.round(d.photo.cy * H) - pad));
            behind = new int[w * h];
            on.getPixels(behind, 0, w, faceX, faceY, w, h);
            before = null;
            if (d.front != null && d.on("behind", true)) {
                Bitmap part = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas to = new Canvas(part);
                to.translate(-faceX, -faceY);
                blit(to, d.front, 0, 0, W, H);
                int[] p = new int[w * h];
                part.getPixels(p, 0, w, 0, 0, w, h);
                before = new byte[w * h];
                for (int i = 0; i < p.length; i++) before[i] = (byte) (p[i] >> 8);
                d.front = null; // only this part of it was needed
            }
            face = null;
            faceScene = on;
        }
        final int w = faceW, h = faceH, top = Math.round(d.photo.cy * H) - faceY;
        final int[] back = behind;
        final byte[] front = before;
        final float left = d.photo.cx * W - Lens.width(font, time, space) * k * stretch / 2 - faceX;
        final Lens.Look look = new Lens.Look();
        look.milk = d.num("milk", 20) / 100;
        look.bend = d.num("bend", 60) / 100;
        look.edge = d.num("edge", 30) / 100;
        look.shine = d.num("shine", 70) / 100;
        look.frost = d.num("frost", 15) / 100;
        look.rainbow = d.num("rainbow", 10) / 100;
        look.shadow = d.num("shadow", 10) / 100;
        look.round = d.num("round", 12) / 100;
        look.crisp = d.num("crisp", 50) / 100;
        look.tint = d.tone("ctint", -1);
        making = true;
        new Thread(() -> {
            Bitmap done = null;
            try {
                Bitmap flat = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas to = new Canvas(flat);
                to.translate(left, top);
                to.scale(k * stretch, k);
                Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
                pen.setColor(0xffffffff);
                for (int n = 0; n < time.length(); n++) {
                    int g = Lens.glyph(time.charAt(n));
                    boolean dot = g == 10, solid = font == Lens.SERIF && !dot;
                    float wide = solid ? Math.max(0, line - 16.5f) * .7f : dot ? line * 1.12f : line;
                    pen.setStyle(!solid ? Paint.Style.STROKE : wide > 0 ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL);
                    pen.setStrokeWidth(wide);
                    pen.setStrokeCap(dot || font == Lens.ROUNDED ? Paint.Cap.ROUND : Paint.Cap.BUTT);
                    pen.setStrokeJoin(font == Lens.ROUNDED || solid ? Paint.Join.ROUND : Paint.Join.MITER);
                    to.drawPath(path(Lens.SHAPES[font][g], g, high), pen);
                    to.translate(Lens.WIDE[font][g] + space, 0);
                }
                int[] p = new int[w * h];
                flat.getPixels(p, 0, w, 0, 0, w, h);
                byte[] shape = new byte[w * h];
                for (int i = 0; i < p.length; i++) shape[i] = (byte) (p[i] >>> 24);
                done = Bitmap.createBitmap(Lens.render(back, shape, front, w, h, k * 100, look), w, h, Bitmap.Config.ARGB_8888);
            } catch (RuntimeException | OutOfMemoryError e) {
                android.util.Log.w("GlassTv", "clock", e);
            }
            final Bitmap ready = done;
            post(() -> {
                making = false;
                if (faceScene == on && behind == back) {
                    face = ready;
                    faceText = time;
                }
                invalidate();
            });
        }).start();
    }

    private static Path path(String s, int glyph, float high) {
        Path p = new Path();
        int at = 0;
        while (at < s.length()) {
            char what = s.charAt(at++);
            int end = at;
            while (end < s.length() && "MLCQZ".indexOf(s.charAt(end)) < 0) end++;
            String[] v = s.substring(at, end).split(" ");
            at = end;
            if (what == 'Z') {
                p.close();
                continue;
            }
            float[] f = new float[v.length];
            for (int i = 0; i < f.length; i++) f[i] = i % 2 == 0 ? Float.parseFloat(v[i]) : Lens.stretch(glyph, Float.parseFloat(v[i]), high);
            if (what == 'M') p.moveTo(f[0], f[1]);
            else if (what == 'L') p.lineTo(f[0], f[1]);
            else if (what == 'Q') p.quadTo(f[0], f[1], f[2], f[3]);
            else p.cubicTo(f[0], f[1], f[2], f[3], f[4], f[5]);
        }
        return p;
    }

    /** All the small line icons. s is about half their height. */
    private void glyph(Canvas c, String what, float x, float y, float s, int color) {
        shaderPaint(null);
        fill.setColor(color);
        switch (what) {
            case Design.ALL:
                for (int k = 0; k < 4; k++) {
                    float gx = x + (k % 2 == 0 ? -.92f : .14f) * s, gy = y + (k / 2 == 0 ? -.92f : .14f) * s;
                    r.set(gx, gy, gx + .78f * s, gy + .78f * s);
                    c.drawRoundRect(r, .2f * s, .2f * s, fill);
                }
                return;
            case Design.PLAY: tri(c, x + .1f * s, y, s * .95f, 1); return;
            case "pause": bar(c, x - .42f * s, y, .34f * s, .8f * s); bar(c, x + .42f * s, y, .34f * s, .8f * s); return;
            case Design.NEXT: tri(c, x - .15f * s, y, s * .8f, 1); bar(c, x + .72f * s, y, .22f * s, .66f * s); return;
            case Design.PREV: tri(c, x + .15f * s, y, s * .8f, -1); bar(c, x - .72f * s, y, .22f * s, .66f * s); return;
            case "moon":
            case Design.REST: {
                Path p = new Path();
                r.set(x - s * .95f, y - s * .95f, x + s * .95f, y + s * .95f);
                p.arcTo(r, -70, -220, true);
                p.cubicTo(x + .1f * s, y + .55f * s, x - .25f * s, y - .35f * s, x + .325f * s, y - .893f * s);
                p.close();
                c.drawPath(p, fill);
                return;
            }
            case "cloud":
                c.drawCircle(x - .5f * s, y + .2f * s, .5f * s, fill);
                c.drawCircle(x + .1f * s, y - .2f * s, .65f * s, fill);
                c.drawCircle(x + .7f * s, y + .25f * s, .45f * s, fill);
                r.set(x - .5f * s, y + .1f * s, x + .7f * s, y + .7f * s);
                c.drawRect(r, fill);
                return;
            case Design.PANEL:
                for (int k = 0; k < 2; k++) {
                    float cy = y + (k == 0 ? -.52f : .52f) * s, dot = x + (k == 0 ? .5f : -.5f) * s;
                    fill.setStyle(Paint.Style.STROKE);
                    fill.setStrokeWidth(.2f * s);
                    r.set(x - s, cy - .4f * s, x + s, cy + .4f * s);
                    c.drawRoundRect(r, .4f * s, .4f * s, fill);
                    fill.setStyle(Paint.Style.FILL);
                    c.drawCircle(dot, cy, .24f * s, fill);
                }
                return;
            default:
        }
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.24f * s);
        fill.setStrokeCap(Paint.Cap.ROUND);
        switch (what) {
            case Design.WIFI:
                for (int k = 1; k <= 3; k++) {
                    float a = k * .52f * s;
                    r.set(x - a, y + .72f * s - a, x + a, y + .72f * s + a);
                    if (k > 1) c.drawArc(r, 225, 90, false, fill);
                }
                fill.setStyle(Paint.Style.FILL);
                c.drawCircle(x, y + .62f * s, .2f * s, fill);
                break;
            case Design.INPUTS:
                r.set(x - s, y - .78f * s, x + s, y + .55f * s);
                c.drawRoundRect(r, .2f * s, .2f * s, fill);
                c.drawLine(x - .45f * s, y + .95f * s, x + .45f * s, y + .95f * s, fill);
                break;
            case Design.STORE:
                r.set(x - .75f * s, y - .4f * s, x + .75f * s, y + .95f * s);
                c.drawRoundRect(r, .22f * s, .22f * s, fill);
                r.set(x - .38f * s, y - .95f * s, x + .38f * s, y + .1f * s);
                c.drawArc(r, 180, 180, false, fill);
                break;
            case Design.MUSIC:
                c.drawLine(x - .4f * s, y + .65f * s, x - .4f * s, y - .8f * s, fill);
                c.drawLine(x - .4f * s, y - .8f * s, x + .75f * s, y - .95f * s, fill);
                c.drawLine(x + .75f * s, y - .95f * s, x + .75f * s, y + .45f * s, fill);
                fill.setStyle(Paint.Style.FILL);
                c.drawCircle(x - .68f * s, y + .68f * s, .33f * s, fill);
                c.drawCircle(x + .47f * s, y + .5f * s, .33f * s, fill);
                break;
            case Design.AUDIO: {
                Path p = new Path();
                p.moveTo(x - .95f * s, y - .3f * s);
                p.lineTo(x - .5f * s, y - .3f * s);
                p.lineTo(x, y - .8f * s);
                p.lineTo(x, y + .8f * s);
                p.lineTo(x - .5f * s, y + .3f * s);
                p.lineTo(x - .95f * s, y + .3f * s);
                p.close();
                fill.setStyle(Paint.Style.FILL);
                c.drawPath(p, fill);
                fill.setStyle(Paint.Style.STROKE);
                for (float a = .5f; a < 1; a += .42f) {
                    r.set(x - a * s, y - a * s, x + a * s, y + a * s);
                    c.drawArc(r, -42, 84, false, fill);
                }
                break;
            }
            case Design.WALL:
                r.set(x - s, y - .8f * s, x + s, y + .8f * s);
                c.drawRoundRect(r, .25f * s, .25f * s, fill);
                c.drawLine(x - .85f * s, y + .55f * s, x - .25f * s, y - .1f * s, fill);
                c.drawLine(x - .25f * s, y - .1f * s, x + .25f * s, y + .4f * s, fill);
                c.drawLine(x + .25f * s, y + .4f * s, x + .5f * s, y + .15f * s, fill);
                c.drawLine(x + .5f * s, y + .15f * s, x + .85f * s, y + .5f * s, fill);
                break;
            case Design.FIND:
                c.drawCircle(x - .15f * s, y - .15f * s, .62f * s, fill);
                c.drawLine(x + .32f * s, y + .32f * s, x + .85f * s, y + .85f * s, fill);
                break;
            case Design.ACCESS:
                fill.setStrokeWidth(.18f * s);
                c.drawCircle(x, y, s, fill);
                c.drawLine(x - .5f * s, y - .2f * s, x + .5f * s, y - .2f * s, fill);
                c.drawLine(x, y - .2f * s, x, y + .15f * s, fill);
                c.drawLine(x, y + .15f * s, x - .28f * s, y + .62f * s, fill);
                c.drawLine(x, y + .15f * s, x + .28f * s, y + .62f * s, fill);
                fill.setStyle(Paint.Style.FILL);
                c.drawCircle(x, y - .52f * s, .15f * s, fill);
                break;
            default: { // settings, and the sun with its rays standing off
                boolean sun = what.equals("sun");
                if (sun) {
                    fill.setStyle(Paint.Style.FILL);
                    c.drawCircle(x, y, .48f * s, fill);
                    fill.setStyle(Paint.Style.STROKE);
                } else {
                    fill.setStrokeWidth(.3f * s);
                    c.drawCircle(x, y, .52f * s, fill);
                }
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    float px = (float) Math.cos(a), py = (float) Math.sin(a), from = sun ? .78f : .68f;
                    c.drawLine(x + px * from * s, y + py * from * s, x + px * s, y + py * s, fill);
                }
            }
        }
        fill.setStrokeCap(Paint.Cap.BUTT);
        fill.setStyle(Paint.Style.FILL);
    }

    private void tri(Canvas c, float x, float y, float s, int way) {
        Path p = new Path();
        p.moveTo(x + .75f * s * way, y);
        p.lineTo(x - .55f * s * way, y - .8f * s);
        p.lineTo(x - .55f * s * way, y + .8f * s);
        p.close();
        c.drawPath(p, fill);
    }

    private void bar(Canvas c, float x, float y, float w, float half) {
        r.set(x - w / 2, y - half, x + w / 2, y + half);
        c.drawRoundRect(r, .1f * w, .1f * w, fill);
    }

    private float ease(float from, float to, boolean jump, float near) {
        if (jump || Math.abs(to - from) < near) return to;
        moving = true;
        return from + (to - from) * .28f;
    }

    // ---------- drawing ----------
    @Override
    protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        if (W == 0 || H == 0) return;
        u = W / 100f;
        moving = false;
        frameStart = System.nanoTime();
        made = 0;
        if (sceneOf != d || scene == null) makeScene((int) W, (int) H);
        if (over != null && over.search) {
            drawAll(c);
            if (moving) postInvalidateOnAnimation();
            return;
        }
        blit(c, scene, 0, 0, W, H);
        if (d.liquid()) {
            drawLiquid(c);
            if (panelOpen()) drawPanel(c);
            if (over == null || over.panel) {
                if (moving) postInvalidateOnAnimation();
                return;
            }
        } else drawTop(c);
        place(base);
        if (over != null) for (Item i : base.all) if (i.grow > 0 && base.sel < base.all.size() && i != base.all.get(base.sel)) i.grow = 0;
        if (!d.liquid()) drawLayer(c, base, d.cinema() ? 0 : 14.4f * u);
        if (over != null) {
            shaderPaint(null);
            fill.setColor(0x73000000);
            r.set(0, 0, W, H);
            c.drawRect(r, fill);
            place(over);
            float w = 0;
            for (Line l : over.lines) w = Math.max(w, l.width);
            float x = (W - w) / 2 - 2.6f * u;
            glassPiece(c, "folder", x, over.top - 6.4f * u, W - x, over.bottom + 2 * u, (d.radius + 1.6f) * u, 0xff12171a);
            write(c, overTitle, W / 2, over.top - 2.6f * u, 2 * u, medium, Paint.Align.CENTER);
            drawLayer(c, over, over.top - 1.4f * u);
        }
        if (moving) postInvalidateOnAnimation();
    }

    /** The wallpaper with its shading, and a dark blurred copy for the All apps screen. */
    private void makeScene(int W, int H) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        if (d.wall != null) blit(c, d.wall, 0, 0, W, H); // already cut to the screen's shape by the PC
        else if (sceneOf == d && scene != null) blit(c, scene, 0, 0, W, H);
        else {
            stretch(backdrop, 0, 0, W, H);
            r.set(0, 0, W, H);
            c.drawRect(r, fill);
        }
        if (d.shade > 0 && (sceneOf != d || scene == null)) {
            stretch(dusk, 0, 0, W, H);
            fill.setColor((int) (255 * Math.min(1, d.shade)) << 24 | 0xffffff);
            r.set(0, 0, W, H);
            c.drawRect(r, fill);
        }
        scene = b;
        veil = Bitmap.createBitmap(W / 4, H / 4, Bitmap.Config.ARGB_8888);
        c = new Canvas(veil);
        blit(c, d.glass != null ? d.glass : b, 0, 0, W / 4f, H / 4f);
        shaderPaint(null);
        fill.setColor(0xb8090c0e);
        r.set(0, 0, W / 4f, H / 4f);
        c.drawRect(r, fill);
        sceneOf = d;
        d.wall = null; // the finished scene replaces it, so don't keep both in memory
        art.clear();
    }

    private void blit(Canvas c, Bitmap b, float x, float y, float x2, float y2) {
        shaderPaint(null);
        src.set(0, 0, b.getWidth(), b.getHeight());
        r.set(x, y, x2, y2);
        c.drawBitmap(b, src, r, fill);
    }

    /** Copies a picture on whole pixels when it already has the right size, so nothing is softened. */
    private void sharp(Canvas c, Bitmap b, float x, float y, float w, float h) {
        if (Math.abs(b.getWidth() - w) < 1.5f && Math.abs(b.getHeight() - h) < 1.5f) {
            x = Math.round(x);
            y = Math.round(y);
            w = b.getWidth();
            h = b.getHeight();
        }
        blit(c, b, x, y, x + w, y + h);
    }

    /** A fixed piece of glass, drawn once and then copied. */
    private void glassPiece(Canvas c, String name, float x, float y, float x2, float y2, float rad, int color) {
        int w = (int) Math.ceil(x2 - x), h = (int) Math.ceil(y2 - y);
        String key = name + "/" + (int) x + "/" + (int) y + "/" + w + "/" + h;
        Bitmap b = art.get(key);
        if (b == null) {
            b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas to = new Canvas(b);
            to.translate(-x, -y);
            glass(to, x, y, x2, y2, rad, color);
            art.put(key, b);
        }
        blit(c, b, x, y, x + w, y + h);
    }

    /** The finished tile picture, pixel for pixel: one for resting tiles and a bigger one when focused. Null while it waits its turn. */
    private Bitmap art(Item i, String where, float x, float y, float w, float h, float rad, float big) {
        boolean focused = i.grow > .4f;
        String name = where + "/" + (i.folder() ? "f:" + i.group : i.id) + "/" + (int) w, key = name + (focused ? "+" : "");
        Bitmap b = art.get(key);
        if (b != null) return b;
        if (made > 0 && System.nanoTime() - frameStart > 9000000L) { // spread the work over a few frames
            moving = true;
            return art.get(name + (focused ? "" : "+"));
        }
        float s = focused ? big : 1;
        b = Bitmap.createBitmap(Math.round(w * s), Math.round(h * s), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(b.getWidth() / w, b.getHeight() / h);
        c.translate(-x, -y);
        paintTile(c, i, x, y, w, h, rad, where.equals("all"));
        made++;
        art.put(key, b);
        return b;
    }

    private void drawTop(Canvas c) {
        float x = 5 * u, y = 4.4f * u;
        if (d.cinema()) {
            if (d.clock) write(c, clockText, x, 5.8f * u, 3.3f * u, medium, Paint.Align.LEFT);
            String line = d.date ? dateText : "";
            if (d.weather && !temp.isEmpty()) line += (line.isEmpty() ? "" : "   ") + temp + " " + sky;
            if (d.memory && !mem.isEmpty()) line += (line.isEmpty() ? "" : "   ") + mem + " free";
            write(c, line, x, (d.clock ? 8.4f : 5.4f) * u, 1.6f * u, medium, Paint.Align.LEFT);
            return;
        }
        if (d.clock) {
            write(c, clockText, x, y + 5.7f * u, 6.6f * u, light, Paint.Align.LEFT);
            y += 7.3f * u;
        }
        if (d.date) write(c, dateText, x, y + 1.6f * u, 1.7f * u, medium, Paint.Align.LEFT);
        float right = 95 * u;
        if (d.memory && !mem.isEmpty()) right = widget(c, right, mem, "free memory") - 1.2f * u;
        if (d.weather && !temp.isEmpty()) widget(c, right, temp, sky);
    }

    private float widget(Canvas c, float right, String big, String small) {
        text.setTypeface(medium);
        text.setTextSize(2.5f * u);
        float w = text.measureText(big);
        text.setTextSize(1.4f * u);
        w = Math.max(w, text.measureText(small)) + 3.2f * u;
        float x = right - w, y = 4.4f * u;
        glassPiece(c, "widget", x, y, right, y + 7.2f * u, d.radius * u, 0);
        write(c, big, x + 1.6f * u, y + 3.4f * u, 2.5f * u, medium, Paint.Align.LEFT);
        write(c, small, x + 1.6f * u, y + 5.6f * u, 1.4f * u, medium, Paint.Align.LEFT);
        return x;
    }

    private void drawLayer(Canvas c, Layer l, float clipTop) {
        c.save();
        c.clipRect(0f, clipTop, (float) getWidth(), over == l ? l.bottom + 1.9f * u : (float) getHeight());
        Item cur = l.sel < l.all.size() ? l.all.get(l.sel) : null;
        for (Line line : l.lines) {
            if (line.y > getHeight() || line.y + Math.max(line.ih, tileH()) < 0) continue;
            float p = 1.5f * u;
            if (line.panel) glassPiece(c, "dock", line.x - p, line.y - p, line.x + line.width + p, line.y + tileH() + p, (d.radius + 1.3f) * u, 0);
            if (d.cinema() && l == base && line.items.get(0).quick) glassPiece(c, "quick", line.x - .5f * u, line.y - .3f * u, line.x + line.width + .5f * u, line.y + line.ih + .3f * u, 3 * u, 0);
            if (line.title != null) write(c, line.title, line.x, line.y - .9f * u, 1.6f * u, medium, Paint.Align.LEFT);
            c.save();
            if (line.panel) c.clipRect(line.x - p, line.y - p, line.x + line.width + p, line.y + tileH() + p);
            for (Item i : line.items) if (i != cur) tile(c, i, l);
            if (line.items.contains(cur)) tile(c, cur, l);
            c.restore();
        }
        c.restore();
    }

    private void tile(Canvas c, Item i, Layer l) {
        if (i.x > getWidth() || i.x + i.w < 0) return;
        float s = 1 + (i.card ? .04f : .1f) * i.grow, w = i.w * s, h = i.h * s, x = i.x - (w - i.w) / 2, y = i.y - (h - i.h) / 2, rad = d.radius * u * s;
        if (i.quick) {
            quick(c, i, x, y, w, h);
            return;
        }
        float rest = i.x;
        for (Line line : l.lines) if (line.items.contains(i)) rest = Math.min(i.x + line.scroll, getWidth() - i.w);
        Bitmap b = art(i, l == over ? "over" : "home", rest, i.y, i.w, i.h, d.radius * u, i.card ? 1.04f : 1.1f);
        if (i.grow > .05f) {
            shaderPaint(null);
            for (int k = 1; k <= 3; k++) {
                fill.setColor(((int) (30 * i.grow)) << 24);
                r.set(x - k * .45f * u, y + (.5f - k * .3f) * u, x + w + k * .45f * u, y + h + (.4f + k * .5f) * u);
                c.drawRoundRect(r, rad + k * .45f * u, rad + k * .45f * u, fill);
            }
        }
        if (b != null) sharp(c, b, x, y, w, h);
        if (i.card) cardText(c, i, x, y, w, h);
        if (i.pin && l == over) dot(c, x + w - 1.1f * u, y + 1.1f * u);
        ring(c, x, y, w, h, rad, i.grow);
    }

    private void dot(Canvas c, float x, float y) {
        shaderPaint(null);
        fill.setColor(d.accent);
        c.drawCircle(x, y, .55f * u, fill);
        fill.setColor(0xff101314);
        c.drawCircle(x, y, .22f * u, fill);
    }

    private void ring(Canvas c, float x, float y, float w, float h, float rad, float grow) {
        if (grow <= .02f) return;
        shaderPaint(null);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.28f * u);
        fill.setColor((d.accent & 0xffffff) | ((int) (255 * grow)) << 24);
        r.set(x - .14f * u, y - .14f * u, x + w + .14f * u, y + h + .14f * u);
        c.drawRoundRect(r, rad, rad, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    /** Everything on a tile that never changes. Only called when its picture is first made. */
    private void paintTile(Canvas c, Item i, float x, float y, float w, float h, float rad, boolean simple) {
        if (i.card) {
            if (i.pic != null) picture(c, i.pic, x, y, w, h, rad);
            else {
                shaderPaint(null);
                fill.setColor(i.color);
                r.set(x, y, x + w, y + h);
                c.drawRoundRect(r, rad, rad, fill);
            }
            return;
        }
        if (d.cinema() && !i.folder() || simple && i.icon != null || d.liquid() && !i.folder() && (i.pic == null || !i.own && d.on("greytiles", false))) {
            dark(c, i, x, y, w, h, rad, simple);
            return;
        }
        if (i.pic != null) picture(c, i.pic, x, y, w, h, rad);
        else {
            Shader keep = glassShader;
            if (simple) glassShader = null;
            glass(c, x, y, x + w, y + h, rad, i.color);
            glassShader = keep;
        }
        if (i.folder()) {
            float gap = .45f * u, mw = (w * .62f - gap) / 2, mh = (h * .66f - gap) / 2, mx = x + w * .19f, my = y + h * .17f;
            for (int k = 0; k < Math.min(4, i.kids.size()); k++) {
                Item kid = i.kids.get(k);
                float kx = mx + (k % 2) * (mw + gap), ky = my + (k / 2) * (mh + gap);
                if (kid.pic != null) picture(c, kid.pic, kx, ky, mw, mh, .5f * u);
                else {
                    shaderPaint(null);
                    fill.setColor(kid.color);
                    r.set(kx, ky, kx + mw, ky + mh);
                    c.drawRoundRect(r, .5f * u, .5f * u, fill);
                }
            }
        } else if (i.pic == null) label(c, i.name, x + w / 2, y + h / 2, w * .88f, w * .17f);
    }

    /** Cinema tile: clear glass with a grey icon, or the name when the app has none. */
    private void dark(Canvas c, Item i, float x, float y, float w, float h, float rad, boolean simple) {
        Shader keep = glassShader;
        if (simple) glassShader = null;
        glass(c, x, y, x + w, y + h, rad, 0);
        glassShader = keep;
        shaderPaint(null);
        fill.setColor(0x33000000);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, rad, rad, fill);
        if (i.id.equals(Design.ALL)) {
            squares(c, x + w / 2, y + h * .4f, 1.45f * u);
            label(c, "All apps", x + w / 2, y + h * .8f, w * .84f, 1.35f * u);
            return;
        }
        if (i.own) picture(c, i.pic, x, y, w, h, rad);
        else if (i.icon != null) {
            float side = Math.min(w, h) * .46f, k = Math.min(w * .62f / i.icon.getWidth(), side / i.icon.getHeight());
            float iw = i.icon.getWidth() * k, ih = i.icon.getHeight() * k;
            shaderPaint(null);
            r.set(x + (w - iw) / 2, y + (h - ih) / 2, x + (w + iw) / 2, y + (h + ih) / 2);
            Bitmap logo = i.icon;
            // Halve big icons step by step: one big jump would leave jagged edges.
            while (logo.getWidth() > iw * 2.4f && logo.getHeight() > ih * 2.4f) logo = Bitmap.createScaledBitmap(logo, logo.getWidth() / 2, logo.getHeight() / 2, true);
            c.drawBitmap(logo, new Rect(0, 0, logo.getWidth(), logo.getHeight()), r, fill);
        } else label(c, i.name, x + w / 2, y + h / 2, w * .84f, 1.7f * u);
    }

    private void cardText(Canvas c, Item i, float x, float y, float w, float h) {
        if (i.progress >= 0) {
            float by = y + h + .55f * u, bh = .35f * u;
            shaderPaint(null);
            fill.setColor(0x40ffffff);
            r.set(x, by, x + w, by + bh);
            c.drawRoundRect(r, bh / 2, bh / 2, fill);
            fill.setColor(0xffffffff);
            r.set(x, by, x + Math.max(bh, w * Math.min(1, i.progress)), by + bh);
            c.drawRoundRect(r, bh / 2, bh / 2, fill);
        }
        float ty = i.y + i.h + 3.2f * u + .5f * u * i.grow;
        plainText(c, clip(i.name, i.w, 1.6f * u), i.x, ty, 1.6f * u, Paint.Align.LEFT, 0xfff7faf9);
        if (!i.sub.isEmpty()) {
            plainText(c, clip(i.sub, i.w, 1.3f * u), i.x, ty + 2 * u, 1.3f * u, Paint.Align.LEFT, 0xffd9dfe0);
        }
    }

    private String clip(String s, float room, float size) {
        String key = s + "/" + (int) room + "/" + (int) size, done = clipped.get(key);
        if (done == null) clipped.put(key, done = cut(s, room, size));
        return done;
    }

    private String cut(String s, float room, float size) {
        text.setTypeface(medium);
        text.setTextSize(size);
        if (text.measureText(s) <= room) return s;
        int n = s.length();
        while (n > 1 && text.measureText(s.substring(0, n) + "\u2026") > room) n--;
        return s.substring(0, n).trim() + "\u2026";
    }

    private void squares(Canvas c, float cx, float cy, float s) {
        shaderPaint(null);
        fill.setColor(0xfff2f5f5);
        for (int k = 0; k < 4; k++) {
            float gx = cx + (k % 2 == 0 ? -.9f : .12f) * s, gy = cy + (k / 2 == 0 ? -.9f : .12f) * s;
            r.set(gx, gy, gx + .78f * s, gy + .78f * s);
            c.drawRoundRect(r, .18f * s, .18f * s, fill);
        }
    }

    private void quick(Canvas c, Item i, float x, float y, float w, float h) {
        float cx = x + w / 2, cy = y + h / 2, s = .95f * u;
        shaderPaint(null);
        if (i.grow > .02f) {
            fill.setColor((d.accent & 0xffffff) | (int) (56 * i.grow) << 24);
            c.drawCircle(cx, cy, w / 2, fill);
        }
        fill.setColor(0xfff2f5f5);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.26f * s);
        if (i.id.equals(Design.WIFI)) {
            for (int k = 1; k <= 3; k++) {
                float a = k * .52f * s;
                r.set(cx - a, cy + .75f * s - a, cx + a, cy + .75f * s + a);
                c.drawArc(r, 225, 90, false, fill);
            }
            fill.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy + .75f * s, .17f * s, fill);
        } else if (i.id.equals(Design.INPUTS)) {
            r.set(cx - s, cy - .72f * s, cx + s, cy + .72f * s);
            c.drawRoundRect(r, .2f * s, .2f * s, fill);
            c.drawLine(cx - .95f * s, cy, cx + .3f * s, cy, fill);
            c.drawLine(cx - .1f * s, cy - .36f * s, cx + .3f * s, cy, fill);
            c.drawLine(cx - .1f * s, cy + .36f * s, cx + .3f * s, cy, fill);
        } else {
            c.drawCircle(cx, cy, .55f * s, fill);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                float px = (float) Math.cos(a), py = (float) Math.sin(a);
                c.drawLine(cx + px * .6f * s, cy + py * .6f * s, cx + px * .95f * s, cy + py * .95f * s, fill);
            }
        }
        fill.setStyle(Paint.Style.FILL);
    }

    /**
     * Liquid glass. The rim is drawn as nested rings that each show the wallpaper a little more
     * squeezed towards the middle, which is how a thick lens bends what is behind it.
     */
    private void glass(Canvas c, float x, float y, float x2, float y2, float rad, int color) {
        rad = Math.min(rad, (y2 - y) / 2);
        if (glassShader != null) {
            float w = x2 - x, h = y2 - y, band = Math.min(h * .3f, 1.7f * u), sx = getWidth() / (float) d.glass.getWidth(), sy = getHeight() / (float) d.glass.getHeight();
            int rings = 7;
            for (int k = 0; k < rings; k++) {
                float t = 1 - k / (rings - 1f), in = band * (1 - t), bend = band * 1.5f * t * t;
                float qx = 1 / (1 + bend / (w / 2)), qy = 1 / (1 + bend / (h / 2));
                m.setScale(sx * qx, sy * qy);
                m.postTranslate((x + x2) / 2 * (1 - qx), (y + y2) / 2 * (1 - qy));
                glassShader.setLocalMatrix(m);
                shaderPaint(glassShader);
                r.set(x + in, y + in, x2 - in, y2 - in);
                float rr = Math.max(rad - in, rad * .35f);
                c.drawRoundRect(r, rr, rr, fill);
            }
        }
        r.set(x, y, x2, y2);
        shaderPaint(null);
        fill.setColor(0x1f000000);
        c.drawRoundRect(r, rad, rad, fill);
        if (color != 0) {
            shaderPaint(null);
            fill.setColor(color >>> 24 == 255 ? (color & 0xffffff) | 0x80000000 : color);
            c.drawRoundRect(r, rad, rad, fill);
        }
        if (sheen != null) {
            stretch(sheen, x, y, x2 - x, y2 - y);
            c.drawRoundRect(r, rad, rad, fill);
        }
        float s = .13f * u;
        r.set(x + s / 2, y + s / 2, x2 - s / 2, y2 - s / 2);
        stretch(edge, x, y, x2 - x, y2 - y);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(s);
        c.drawRoundRect(r, rad, rad, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    private void picture(Canvas c, Bitmap b, float x, float y, float w, float h, float rad) {
        // Halve big pictures step by step: one big jump skips pixels and looks rough.
        while (b.getWidth() > w * 2 && b.getHeight() > h * 2) b = Bitmap.createScaledBitmap(b, (b.getWidth() + 1) / 2, (b.getHeight() + 1) / 2, true);
        BitmapShader s = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float k = Math.max(w / b.getWidth(), h / b.getHeight());
        m.setScale(k, k);
        m.postTranslate(x + (w - b.getWidth() * k) / 2, y + (h - b.getHeight() * k) / 2);
        s.setLocalMatrix(m);
        shaderPaint(s);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, rad, rad, fill);
    }

    private void label(Canvas c, String s, float cx, float cy, float room, float size) {
        text.setTypeface(medium);
        text.setTextSize(size);
        String a = s, b = "";
        if (text.measureText(s) > room && s.indexOf(' ') > 0) {
            int cut = -1;
            for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1))
                if (cut < 0 || Math.abs(i - s.length() / 2) < Math.abs(cut - s.length() / 2)) cut = i;
            a = s.substring(0, cut);
            b = s.substring(cut + 1);
        }
        float wide = Math.max(text.measureText(a), text.measureText(b));
        if (wide > room) size *= room / wide;
        if (b.isEmpty()) write(c, a, cx, cy + size * .35f, size, medium, Paint.Align.CENTER);
        else {
            write(c, a, cx, cy - size * .2f, size, medium, Paint.Align.CENTER);
            write(c, b, cx, cy + size * .92f, size, medium, Paint.Align.CENTER);
        }
    }

    private void write(Canvas c, String s, float x, float y, float size, Typeface face, Paint.Align align) {
        text.setTypeface(face);
        text.setTextSize(size);
        text.setTextAlign(align);
        text.setColor(inkColor);
        text.setShadowLayer(.5f * u, 0, .1f * u, 0x80000000);
        c.drawText(s, x, y, text);
        text.clearShadowLayer();
        text.setTextAlign(Paint.Align.LEFT);
    }

    /** Text without a shadow: shadows are slow, and dark backgrounds don't need them. */
    private void plainText(Canvas c, String s, float x, float y, float size, Paint.Align align, int color) {
        text.setTypeface(medium);
        text.setTextSize(size);
        text.setTextAlign(align);
        text.setColor(color);
        c.drawText(s, x, y, text);
        text.setTextAlign(Paint.Align.LEFT);
    }

    private void stretch(Shader s, float x, float y, float w, float h) {
        m.setScale(w, h);
        m.postTranslate(x, y);
        s.setLocalMatrix(m);
        shaderPaint(s);
    }

    private void shaderPaint(Shader s) {
        fill.setColor(0xffffffff);
        fill.setShader(s);
    }

    private static int white(float a) { return ((int) (255 * Math.max(0, Math.min(1, a)))) << 24 | 0xffffff; }
}
