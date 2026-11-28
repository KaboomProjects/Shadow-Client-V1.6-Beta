package dev.shadowclient.ui;

import dev.shadowclient.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.*;

/** Liquid-glass menu: translucent rounded panels, specular rims, accent gradients. */
public class ShadowScreen extends Screen {
    private static final String[] TABS = {"Anticheat", "Secret", "Quality of Life", "Pack Mixer", "Lyrics", "Appearance"};
    private static int lastTab = 0;

    private int tab = lastTab;
    private float scroll = 0;
    private int contentH = 0;
    private final List<Ctl> ctls = new ArrayList<>();
    private Ctl active;
    private int px, py, pw, ph, cx, cy, cw, ch;
    private static final int SIDE = 118;

    public ShadowScreen() {
        super(Text.literal("Shadow Client"));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 20, 560);
        ph = Math.min(height - 20, 340);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + SIDE + 12;
        cy = py + 42;
        cw = pw - SIDE - 24;
        ch = ph - 42 - 20;
        build();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }

    // ------------------------------------------------------------------ tabs

    private void build() {
        ctls.clear();
        scroll = 0;
        Config c = Config.I;
        switch (tab) {
            case 0 -> {
                ctls.add(new Section("Client-Side Anticheat"));
                ctls.add(new Toggle("Reach-Anzeige im Chat", () -> c.reachDisplay, v -> c.reachDisplay = v));
                ctls.add(new Toggle("Nur auffälligen Reach zeigen", () -> c.reachOnlyFlagged, v -> c.reachOnlyFlagged = v));
                ctls.add(new Slider("Reach-Grenze", 2.8, 6.0, 0.1, () -> c.reachFlag, v -> c.reachFlag = (float) v, "%.1f"));
                ctls.add(new Toggle("CPS-Check", () -> c.cpsCheck, v -> c.cpsCheck = v));
                ctls.add(new Slider("CPS-Grenze", 10, 30, 1, () -> c.cpsFlag, v -> c.cpsFlag = (int) Math.round(v), "%.0f"));
                ctls.add(new Section("Vanish"));
                ctls.add(new Toggle("Anti-Vanish (Vanish / Unvanish in der Nähe)", () -> c.antiVanish, v -> c.antiVanish = v));
                ctls.add(new Info(() -> "Hinweis: Reach wird aus der Blickrichtung des Angreifers geschätzt (Client-Daten, nicht exakt)."));
            }
            case 1 -> {
                ctls.add(new Section("Secret"));
                ctls.add(new Toggle("IP Hider (IPs im Chat maskieren)", () -> c.ipHider, v -> c.ipHider = v));
                ctls.add(new Button("Alt-Check ausführen", () -> {
                    AltCheck.run();
                    if (client != null) client.setScreen(null);
                }));
                ctls.add(new Info(() -> "Der Alt-Check vergleicht ähnliche Namen in der Tabliste."));
            }
            case 2 -> {
                ctls.add(new Section("Entity Hider"));
                ctls.add(new Toggle("Entity Hider aktiv", () -> c.entityHider, v -> c.entityHider = v));
                ctls.add(new Slider("Nur die nächsten N Entities", 10, 500, 10, () -> c.entityLimit, v -> c.entityLimit = (int) Math.round(v), "%.0f"));
                ctls.add(new Toggle("Items ausblenden", () -> c.hideItems, v -> c.hideItems = v));
                ctls.add(new Toggle("Armor Stands ausblenden", () -> c.hideArmorStands, v -> c.hideArmorStands = v));
                ctls.add(new Toggle("Mobs ausblenden", () -> c.hideMobs, v -> c.hideMobs = v));
                ctls.add(new Toggle("HUD-Watermark", () -> c.watermark, v -> c.watermark = v));
            }
            case 3 -> {
                ctls.add(new Section("Texture Pack Mixer"));
                List<String> packs = PackMixer.options();
                for (String cat : PackMixer.CATS) {
                    ctls.add(new Cycle(cat, () -> packs, () -> c.mix.getOrDefault(cat, PackMixer.NONE), v -> c.mix.put(cat, v)));
                }
                ctls.add(new Button("ShadowMix.zip bauen", () -> ShadowClient.chat(PackMixer.build())));
                ctls.add(new Info(() -> "Lege Packs als .zip in den resourcepacks-Ordner. Danach ShadowMix im Resource-Pack-Menü aktivieren (ganz oben)."));
            }
            case 4 -> {
                ctls.add(new Section("Lyrics"));
                ctls.add(new Toggle("Lyrics anzeigen", () -> c.lyrics, v -> c.lyrics = v));
                ctls.add(new Cycle("Anzeige", () -> List.of("SKY", "HUD", "HOTBAR"), () -> c.lyricsMode, v -> c.lyricsMode = v));
                ctls.add(new Cycle("Schriftart", () -> List.of("default", "uniform", "alt", "illageralt"), () -> c.lyricsFont, v -> c.lyricsFont = v));
                ctls.add(new Slider("Größe", 0.6, 2.5, 0.1, () -> c.lyricsScale, v -> c.lyricsScale = (float) v, "%.1f"));
                List<String> files = Lyrics.files();
                if (files.isEmpty()) {
                    ctls.add(new Info(() -> "Keine .lrc-Dateien. Lege sie in .minecraft/shadowclient/lyrics/ ab (Format: [mm:ss.xx]Text)."));
                } else {
                    ctls.add(new Cycle("Song", () -> files, () -> files.contains(c.lyricsFile) ? c.lyricsFile : files.get(0), v -> c.lyricsFile = v));
                }
                ctls.add(new Button("Start (zeitgleich mit dem Song)", Lyrics::start));
                ctls.add(new Button("Stop", Lyrics::stop));
                ctls.add(new Info(() -> "Sync-Offset: " + c.lyricsOffset + " ms  (+ = Text früher, - = später)"));
                ctls.add(new Button("Offset -250 ms", () -> c.lyricsOffset -= 250));
                ctls.add(new Button("Offset +250 ms", () -> c.lyricsOffset += 250));
                ctls.add(new Button("Offset zurücksetzen", () -> c.lyricsOffset = 0));
            }
            default -> {
                ctls.add(new Section("Farben"));
                ctls.add(new Toggle("Verlauf (Gradient)", () -> c.gradient, v -> c.gradient = v));
                ctls.add(new Swatch());
                ctls.add(new Button("Preset: Ice", () -> { c.c1 = 0x8FB8FF; c.c2 = 0xC9A7FF; c.gradient = true; }));
                ctls.add(new Button("Preset: Sunset", () -> { c.c1 = 0xFF9E7A; c.c2 = 0xFF5E9C; c.gradient = true; }));
                ctls.add(new Button("Preset: Mint", () -> { c.c1 = 0x7CFFD4; c.c2 = 0x6AB7FF; c.gradient = true; }));
                colorSliders("Farbe 1", () -> c.c1, v -> c.c1 = v);
                colorSliders("Farbe 2", () -> c.c2, v -> c.c2 = v);
                ctls.add(new Section("Glas"));
                ctls.add(new Slider("Glas-Stärke", 0.4, 1.6, 0.05, () -> c.glass, v -> c.glass = (float) v, "%.2f"));
            }
        }
    }

    private void colorSliders(String n, IntSupplier g, IntConsumer s) {
        ctls.add(new Slider(n + " - Rot", 0, 255, 1, () -> (g.getAsInt() >> 16) & 255, v -> s.accept((g.getAsInt() & 0x00FFFF) | ((int) v << 16)), "%.0f"));
        ctls.add(new Slider(n + " - Grün", 0, 255, 1, () -> (g.getAsInt() >> 8) & 255, v -> s.accept((g.getAsInt() & 0xFF00FF) | ((int) v << 8)), "%.0f"));
        ctls.add(new Slider(n + " - Blau", 0, 255, 1, () -> g.getAsInt() & 255, v -> s.accept((g.getAsInt() & 0xFFFF00) | (int) v), "%.0f"));
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        Glass.panel(c, px, py, pw, ph, 16);

        Glass.gradientText(c, textRenderer, "Shadow Client", px + 16, py + 14, false);
        c.drawText(textRenderer, "Liquid Glass", px + pw - 16 - textRenderer.getWidth("Liquid Glass"), py + 14, 0x99FFFFFF, false);
        c.fill(px + 14, py + 31, px + pw - 14, py + 32, 0x26FFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int ty = py + 42 + i * 24;
            int tx = px + 10, tw = SIDE - 6;
            boolean sel = i == tab;
            boolean hov = mx >= tx && mx < tx + tw && my >= ty && my < ty + 20;
            if (sel) {
                Glass.fillRound(c, tx, ty, tw, 20, 9, Glass.accentA(0x70, 0f), Glass.accentA(0x34, 1f));
                Glass.outlineRound(c, tx, ty, tw, 20, 9, 0xB0FFFFFF, 0x30FFFFFF);
            } else if (hov) {
                Glass.fillRound(c, tx, ty, tw, 20, 9, 0x2AFFFFFF, 0x12FFFFFF);
            }
            c.drawText(textRenderer, TABS[i], tx + 10, ty + 6, sel ? 0xFFFFFFFF : 0xFFC4D0EA, false);
        }
        c.fill(px + SIDE + 4, py + 42, px + SIDE + 5, py + ph - 14, 0x1EFFFFFF);

        c.enableScissor(cx, cy, cx + cw, cy + ch);
        int y = cy - (int) scroll;
        int total = 0;
        for (Ctl k : ctls) {
            int used = k.draw(c, cx, y, cw - 8, mx, my);
            y += used + 5;
            total += used + 5;
        }
        contentH = total;
        c.disableScissor();

        float max = Math.max(0, contentH - ch);
        if (scroll > max) scroll = max;
        if (max > 0) {
            int trackH = ch;
            int barH = Math.max(16, (int) (trackH * (ch / (float) contentH)));
            int barY = cy + (int) ((trackH - barH) * (scroll / max));
            Glass.fillRound(c, cx + cw - 4, barY, 3, barH, 1, Glass.accentA(0xC0, 0f), Glass.accentA(0xC0, 1f));
        }

        String hint = "ESC zum Schließen  |  Menü-Taste in den Steuerungen änderbar";
        c.drawText(textRenderer, hint, px + (pw - textRenderer.getWidth(hint)) / 2, py + ph - 12, 0x88FFFFFF, false);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (int i = 0; i < TABS.length; i++) {
            int ty = py + 42 + i * 24;
            if (mx >= px + 10 && mx < px + 10 + SIDE - 6 && my >= ty && my < ty + 20) {
                tab = i;
                lastTab = i;
                build();
                return true;
            }
        }
        if (mx >= cx && mx < cx + cw && my >= cy && my < cy + ch) {
            for (Ctl k : ctls) {
                if (k.hit(mx, my) && k.click(mx, my, btn)) return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (active != null) {
            active.drag(mx);
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        active = null;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        float max = Math.max(0, contentH - ch);
        scroll = Math.max(0, Math.min(max, scroll - (float) vAmount * 20f));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ShadowClient.menuKey != null && ShadowClient.menuKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ------------------------------------------------------------------ controls

    private abstract class Ctl {
        int bx, by, bw, bh;

        abstract int draw(DrawContext c, int x, int y, int w, int mx, int my);

        boolean click(double mx, double my, int btn) { return false; }

        void drag(double mx) {}

        boolean hit(double mx, double my) {
            return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        }

        void place(int x, int y, int w, int h) { bx = x; by = y; bw = w; bh = h; }

        void row(DrawContext c, int x, int y, int w, int h, boolean hover) {
            Glass.fillRound(c, x, y, w, h, 8, hover ? 0x34FFFFFF : 0x22FFFFFF, hover ? 0x1AFFFFFF : 0x0EFFFFFF);
            Glass.outlineRound(c, x, y, w, h, 8, hover ? 0x70FFFFFF : 0x4CFFFFFF, 0x18FFFFFF);
        }

        boolean over(int mx, int my) { return hit(mx, my); }
    }

    private class Section extends Ctl {
        final String title;
        Section(String t) { title = t; }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, 0, 0);
            Glass.gradientText(c, textRenderer, title.toUpperCase(Locale.ROOT), x + 2, y + 3, false);
            return 14;
        }
    }

    private class Info extends Ctl {
        final Supplier<String> text;
        Info(Supplier<String> t) { text = t; }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, 0, 0);
            List<OrderedText> ls = textRenderer.wrapLines(Text.literal(text.get()), w - 6);
            int yy = y + 1;
            for (OrderedText l : ls) {
                c.drawText(textRenderer, l, x + 3, yy, 0xFFAFBDDA, false);
                yy += 10;
            }
            return ls.size() * 10 + 2;
        }
    }

    private class Toggle extends Ctl {
        final String label;
        final BooleanSupplier get;
        final Consumer<Boolean> set;
        Toggle(String l, BooleanSupplier g, Consumer<Boolean> s) { label = l; get = g; set = s; }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, w, 22);
            row(c, x, y, w, 22, over(mx, my));
            c.drawText(textRenderer, label, x + 9, y + 7, 0xFFEAF1FF, false);
            boolean on = get.getAsBoolean();
            int sw = 30, sh = 12, sx = x + w - sw - 8, sy = y + 5;
            if (on) Glass.fillRound(c, sx, sy, sw, sh, 6, Glass.accentA(0xF0, 0f), Glass.accentA(0xF0, 1f));
            else Glass.fillRound(c, sx, sy, sw, sh, 6, 0x58FFFFFF, 0x30FFFFFF);
            Glass.outlineRound(c, sx, sy, sw, sh, 6, 0xA0FFFFFF, 0x40FFFFFF);
            Glass.fillRound(c, on ? sx + sw - sh + 1 : sx + 1, sy + 1, sh - 2, sh - 2, 5, 0xFFFFFFFF, 0xFFD6E2FF);
            return 22;
        }
        boolean click(double mx, double my, int btn) {
            if (btn != 0) return false;
            set.accept(!get.getAsBoolean());
            return true;
        }
    }

    private class Slider extends Ctl {
        final String label, fmt;
        final double min, max, step;
        final DoubleSupplier get;
        final DoubleConsumer set;
        Slider(String l, double mn, double mxv, double st, DoubleSupplier g, DoubleConsumer s, String f) {
            label = l; min = mn; max = mxv; step = st; get = g; set = s; fmt = f;
        }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, w, 28);
            row(c, x, y, w, 28, over(mx, my) || active == this);
            double v = get.getAsDouble();
            String val = String.format(Locale.ROOT, fmt, v);
            c.drawText(textRenderer, label, x + 9, y + 6, 0xFFEAF1FF, false);
            c.drawText(textRenderer, val, x + w - 9 - textRenderer.getWidth(val), y + 6, 0xFFC4D0EA, false);
            int tx = x + 10, tw = w - 20, ty = y + 20;
            float f = (float) Math.max(0, Math.min(1, (v - min) / (max - min)));
            Glass.fillRound(c, tx, ty, tw, 3, 1, 0x48FFFFFF, 0x30FFFFFF);
            Glass.fillRound(c, tx, ty, Math.max(2, (int) (tw * f)), 3, 1, Glass.accentA(0xFF, 0f), Glass.accentA(0xFF, f));
            Glass.fillRound(c, tx + (int) (tw * f) - 4, ty - 3, 8, 8, 4, 0xFFFFFFFF, 0xFFD6E2FF);
            return 28;
        }
        boolean click(double mx, double my, int btn) {
            if (btn != 0) return false;
            active = this;
            drag(mx);
            return true;
        }
        void drag(double mx) {
            double t = Math.max(0, Math.min(1, (mx - (bx + 10)) / (double) (bw - 20)));
            double v = min + (max - min) * t;
            v = Math.round(v / step) * step;
            set.accept(Math.max(min, Math.min(max, v)));
        }
    }

    private class Cycle extends Ctl {
        final String label;
        final Supplier<List<String>> options;
        final Supplier<String> get;
        final Consumer<String> set;
        Cycle(String l, Supplier<List<String>> o, Supplier<String> g, Consumer<String> s) { label = l; options = o; get = g; set = s; }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, w, 22);
            row(c, x, y, w, 22, over(mx, my));
            c.drawText(textRenderer, label, x + 9, y + 7, 0xFFEAF1FF, false);
            String v = "< " + get.get() + " >";
            int max = w / 2 - 6;
            while (textRenderer.getWidth(v) > max && v.length() > 6) v = v.substring(0, v.length() - 4) + "..";
            c.drawText(textRenderer, v, x + w - 9 - textRenderer.getWidth(v), y + 7, Glass.accent(0.5f), false);
            return 22;
        }
        boolean click(double mx, double my, int btn) {
            List<String> o = options.get();
            if (o.isEmpty()) return true;
            int i = Math.max(0, o.indexOf(get.get()));
            if (btn == 0) i = (i + 1) % o.size();
            else if (btn == 1) i = (i - 1 + o.size()) % o.size();
            else return false;
            set.accept(o.get(i));
            return true;
        }
    }

    private class Button extends Ctl {
        final String label;
        final Runnable action;
        Button(String l, Runnable a) { label = l; action = a; }
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, w, 22);
            boolean hov = over(mx, my);
            Glass.fillRound(c, x, y, w, 22, 9, Glass.accentA(hov ? 0x78 : 0x50, 0f), Glass.accentA(hov ? 0x5A : 0x34, 1f));
            Glass.outlineRound(c, x, y, w, 22, 9, hov ? 0xE0FFFFFF : 0xA0FFFFFF, 0x34FFFFFF);
            c.fill(x + 9, y + 1, x + w - 9, y + 2, 0x60FFFFFF);
            c.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + 7, 0xFFFFFFFF, false);
            return 22;
        }
        boolean click(double mx, double my, int btn) {
            if (btn != 0) return false;
            action.run();
            return true;
        }
    }

    private class Swatch extends Ctl {
        int draw(DrawContext c, int x, int y, int w, int mx, int my) {
            place(x, y, 0, 0);
            int sw = Math.max(1, w - 4);
            for (int i = 0; i < sw; i++) {
                int col = Glass.accent(i / (float) sw);
                c.fill(x + 2 + i, y, x + 3 + i, y + 12, col);
            }
            Glass.outlineRound(c, x + 1, y - 1, sw + 2, 14, 4, 0xA0FFFFFF, 0x40FFFFFF);
            return 14;
        }
    }
}
