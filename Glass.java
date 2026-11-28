package dev.shadowclient;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Liquid-Glass drawing helpers: rounded translucent panels, specular rims, soft shadows. */
public final class Glass {
    private Glass() {}

    private static int ch(int c, int shift) { return (c >>> shift) & 255; }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int out = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int x = ch(a, s), y = ch(b, s);
            out |= (Math.max(0, Math.min(255, Math.round(x + (y - x) * t)))) << s;
        }
        return out;
    }

    public static int sa(int argb, float k) {
        int a = Math.max(0, Math.min(255, Math.round((argb >>> 24) * k)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Opaque accent colour at position t (0..1). */
    public static int accent(float t) {
        Config c = Config.I;
        int a = 0xFF000000 | (c.c1 & 0xFFFFFF);
        if (!c.gradient) return a;
        return lerp(a, 0xFF000000 | (c.c2 & 0xFFFFFF), t);
    }

    public static int accentA(int alpha, float t) {
        return (alpha << 24) | (accent(t) & 0xFFFFFF);
    }

    private static int inset(int row, int h, int r) {
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        double dy = r - d - 0.5;
        double dx = Math.sqrt(Math.max(0, (double) r * r - dy * dy));
        return (int) Math.round(r - dx);
    }

    public static void fillRound(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            float t = h <= 1 ? 0f : (float) i / (h - 1);
            c.fill(x + in, y + i, x + w - in, y + i + 1, lerp(top, bottom, t));
        }
    }

    public static void outlineRound(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        if (w < 4 || h < 4) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int o = inset(i, h, r);
            float t = (float) i / (h - 1);
            int col = lerp(top, bottom, t);
            if (i == 0 || i == h - 1) {
                c.fill(x + o, y + i, x + w - o, y + i + 1, col);
                continue;
            }
            int in = inset(i - 1, h - 2, Math.max(0, r - 1)) + 1;
            if (in <= o) in = o + 1;
            c.fill(x + o, y + i, x + in, y + i + 1, col);
            c.fill(x + w - in, y + i, x + w - o, y + i + 1, col);
        }
    }

    /** Full liquid-glass panel. */
    public static void panel(DrawContext c, int x, int y, int w, int h, int r) {
        float k = Config.I.glass;
        fillRound(c, x - 3, y - 3, w + 6, h + 6, r + 3, sa(0x0C000000, k), sa(0x1C000000, k));
        fillRound(c, x - 1, y - 1, w + 2, h + 2, r + 1, sa(0x10000000, k), sa(0x22000000, k));
        fillRound(c, x, y, w, h, r, sa(0x40FFFFFF, k), sa(0x1EC8DCFF, k));
        fillRound(c, x + 1, y + h - h / 3, w - 2, h / 3 - 1, Math.max(2, r - 1), accentA(0, 0f), accentA(Math.round(0x2E * Math.min(k, 1.4f)), 1f));
        fillRound(c, x + 2, y + 2, w - 4, Math.max(6, h / 5), Math.max(2, r - 2), sa(0x34FFFFFF, k), 0x00FFFFFF);
        outlineRound(c, x, y, w, h, r, sa(0xB0FFFFFF, k), sa(0x34FFFFFF, k));
        c.fill(x + r, y + 1, x + w - r, y + 2, sa(0x80FFFFFF, k));
    }

    public static void gradientText(DrawContext c, TextRenderer tr, String s, int x, int y, boolean shadow) {
        int cx = x;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            String g = s.substring(i, i + 1);
            c.drawText(tr, g, cx, y, accent(n <= 1 ? 0f : i / (float) (n - 1)), shadow);
            cx += tr.getWidth(g);
        }
    }
}
