package com.glasstv.home;

import android.graphics.Bitmap;

/** Turns an app icon into a clean light logo: no background plate, no empty edges, no colour. */
final class Grey {
    static Bitmap trim(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] p = new int[w * h];
        b.getPixels(p, 0, w, 0, 0, w, h);
        int[] logo = withoutPlate(p, w, h);
        int[] box = box(logo, w, h);
        if (box == null) return null;
        int nw = box[2] - box[0] + 1, nh = box[3] - box[1] + 1, max = 1;
        long sum = 0, count = 0;
        for (int c : logo) if (c >>> 24 > 128) {
            max = Math.max(max, light(c));
            sum += light(c);
            count++;
        }
        boolean dark = sum < count * 60; // a black logo becomes a white one
        int[] q = new int[nw * nh];
        for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) {
            int c = logo[(y + box[1]) * w + x + box[0]], v = dark ? 245 : Math.min(255, 125 + light(c) * 130 / max);
            q[y * nw + x] = c & 0xff000000 | v << 16 | v << 8 | v;
        }
        Bitmap out = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888);
        out.setPixels(q, 0, nw, 0, 0, nw, nh);
        return out;
    }

    /** Some icons sit on a white or coloured square, circle or rounded box. Finds that plate from its rim and clears it. */
    private static int[] withoutPlate(int[] p, int w, int h) {
        int[] box = box(p, w, h);
        if (box == null) return p;
        int bw = box[2] - box[0] + 1, bh = box[3] - box[1] + 1, solid = 0;
        for (int c : p) if (c >>> 24 > 200) solid++;
        if (solid < bw * bh * .7f) return p; // already a free-standing logo
        if (Math.max(bw, bh) > Math.min(bw, bh) * 1.2f) return p; // plates are square or round, a wide box is the logo itself (YouTube)
        // The rim: solid pixels a little inside the outline.
        int[] rim = new int[4 * w];
        int n = 0, in = Math.max(2, bw / 40);
        for (int k = 0; k < 64; k++) {
            double a = k * Math.PI / 32;
            float dx = (float) Math.cos(a), dy = (float) Math.sin(a), cx = box[0] + bw / 2f, cy = box[1] + bh / 2f;
            for (float t = Math.max(bw, bh) * .75f; t > 0; t--) {
                int x = (int) (cx + dx * t), y = (int) (cy + dy * t);
                if (x < 0 || y < 0 || x >= w || y >= h || p[y * w + x] >>> 24 < 200) continue;
                x = (int) (cx + dx * (t - in));
                y = (int) (cy + dy * (t - in));
                rim[n++] = y * w + x;
                break;
            }
        }
        if (n < 32) return p;
        long red = 0, green = 0, blue = 0;
        for (int k = 0; k < n; k++) {
            int c = p[rim[k]];
            red += c >> 16 & 255;
            green += c >> 8 & 255;
            blue += c & 255;
        }
        int plate = (int) (red / n) << 16 | (int) (green / n) << 8 | (int) (blue / n), same = 0;
        for (int k = 0; k < n; k++) if (far(p[rim[k]], plate) < 110) same++;
        if (same < n * .8f) return p; // a picture, not a plain plate
        // Spread inwards from the rim over everything of nearly the same colour.
        boolean[] gone = new boolean[p.length];
        int[] todo = new int[p.length];
        int head = 0, tail = 0;
        for (int i = 0; i < p.length; i++) if (p[i] >>> 24 < 200) {
            gone[i] = true;
            todo[tail++] = i;
        }
        for (int k = 0; k < n; k++) if (!gone[rim[k]] && far(p[rim[k]], plate) < 110) {
            gone[rim[k]] = true;
            todo[tail++] = rim[k];
        }
        while (head < tail) {
            int i = todo[head++], x = i % w, y = i / w;
            for (int k = 0; k < 4; k++) {
                int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), ny = y + (k == 2 ? 1 : k == 3 ? -1 : 0);
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                int j = ny * w + nx;
                if (gone[j] || far(p[j], plate) > 75 && (p[i] >>> 24 < 200 || far(p[j], p[i]) > 14 || far(p[j], plate) > 200)) continue;
                gone[j] = true;
                todo[tail++] = j;
            }
        }
        int[] out = new int[p.length];
        int left = 0;
        long sum = 0;
        for (int i = 0; i < p.length; i++) {
            if (gone[i]) continue;
            int a = p[i] >>> 24;
            out[i] = a << 24 | p[i] & 0xffffff;
            if (a > 128) {
                left++;
                sum += light(p[i]);
            }
        }
        int hi = Math.max(plate >> 16, Math.max(plate >> 8 & 255, plate & 255)), lo = Math.min(plate >> 16, Math.min(plate >> 8 & 255, plate & 255));
        if (sum < left * 60L && hi - lo > 80) return p; // dark drawing on a colour, like Spotify: the shape itself is the logo
        if (left < solid * .02f || left > solid * .93f) return p;
        smooth(p, out, gone, plate, w, h);
        return out;
    }

    /** Pixels around the edge are a mix of plate and logo. Works out how much of each, so the edge is soft instead of jagged. */
    private static void smooth(int[] p, int[] out, boolean[] gone, int plate, int w, int h) {
        final int reach = 5;
        int[] full = new int[p.length]; // the unmixed logo colour near each edge pixel
        for (int i = 0; i < p.length; i++) {
            if (gone[i]) continue;
            int x = i % w, y = i / w;
            if (!(x > 0 && gone[i - 1] || x < w - 1 && gone[i + 1] || y > 0 && gone[i - w] || y < h - 1 && gone[i + w])) continue;
            int x0 = Math.max(0, x - reach), x1 = Math.min(w - 1, x + reach), y0 = Math.max(0, y - reach), y1 = Math.min(h - 1, y + reach), best = p[i];
            for (int v = y0; v <= y1; v++) for (int u = x0; u <= x1; u++) {
                int j = v * w + u;
                if (!gone[j] && far(p[j], plate) > far(best, plate)) best = p[j];
            }
            for (int v = y0; v <= y1; v++) for (int u = x0; u <= x1; u++) {
                int j = v * w + u;
                if (full[j] == 0 || far(best, plate) > far(full[j], plate)) full[j] = best;
            }
        }
        for (int i = 0; i < p.length; i++) {
            if (full[i] == 0 || p[i] >>> 24 < 200) continue;
            float part = (far(p[i], plate) / (float) Math.max(1, far(full[i], plate)) - .12f) / .8f;
            out[i] = (int) (255 * Math.max(0, Math.min(1, part))) << 24 | full[i] & 0xffffff;
        }
    }

    private static int[] box(int[] p, int w, int h) {
        int l = w, t = h, r = -1, d = -1;
        for (int n = 0; n < p.length; n++) {
            if (p[n] >>> 24 < 40) continue;
            int x = n % w, y = n / w;
            l = Math.min(l, x);
            r = Math.max(r, x);
            t = Math.min(t, y);
            d = Math.max(d, y);
        }
        return r < 0 ? null : new int[]{l, t, r, d};
    }

    private static int far(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
    }

    private static int light(int c) {
        return ((c >> 16 & 255) * 54 + (c >> 8 & 255) * 183 + (c & 255) * 19) >> 8;
    }
}
