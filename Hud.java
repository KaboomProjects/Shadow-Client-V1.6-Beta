package dev.shadowclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Hud {
    private Hud() {}

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        Config cfg = Config.I;

        if (cfg.watermark) {
            String t = "Shadow";
            int w = tr.getWidth(t) + 18;
            Glass.fillRound(c, 6, 6, w, 16, 8, 0x40FFFFFF, 0x18C8DCFF);
            Glass.outlineRound(c, 6, 6, w, 16, 8, 0xA0FFFFFF, 0x30FFFFFF);
            c.fill(14, 7, 6 + w - 8, 8, 0x70FFFFFF);
            Glass.gradientText(c, tr, t, 15, 10, false);
        }
        if (cfg.lyrics && Lyrics.playing && !Lyrics.lines.isEmpty()) lyrics(c, tr, cfg);
    }

    private static void lyrics(DrawContext c, TextRenderer tr, Config cfg) {
        long pos = Lyrics.pos();
        int i = Lyrics.index(pos);
        int n = Lyrics.lines.size();
        String cur = i >= 0 ? Lyrics.lines.get(i).text() : "";
        String prev = i > 0 ? Lyrics.lines.get(i - 1).text() : "";
        String next = i + 1 < n ? Lyrics.lines.get(i + 1).text() : (i < 0 ? Lyrics.lines.get(0).text() : "");
        float prog = 0f;
        if (i >= 0) {
            prog = 1f;
            if (i + 1 < n) {
                long a = Lyrics.lines.get(i).t(), b = Lyrics.lines.get(i + 1).t();
                prog = Math.max(0f, Math.min(1f, (pos - a) / (float) Math.max(1, b - a)));
            }
        }

        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        float s = cfg.lyricsScale;
        int ax, y;
        boolean left = false, pill = true;
        switch (cfg.lyricsMode) {
            case "HUD" -> { ax = 10; y = sh - 52; left = true; s *= 0.9f; }
            case "HOTBAR" -> { ax = sw / 2; y = sh - 80; s *= 1.0f; }
            default -> { ax = sw / 2; y = (int) (sh * 0.14f); s *= 1.6f; pill = false; }
        }
        int curH = (int) (9 * s);
        line(c, tr, prev, ax, y - (int) (9 * s * 0.8f) - 8, s * 0.75f, left, 0x70FFFFFF, 0f, false, cfg);
        line(c, tr, cur, ax, y, s, left, 0xFFFFFFFF, prog, pill, cfg);
        line(c, tr, next, ax, y + curH + 8, s * 0.75f, left, 0x70FFFFFF, 0f, false, cfg);
    }

    private static void line(DrawContext c, TextRenderer tr, String text, int ax, int y, float s, boolean left,
                             int color, float prog, boolean pill, Config cfg) {
        if (text == null || text.isEmpty()) return;
        Text t = Text.literal(text).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", cfg.lyricsFont)));
        int w = tr.getWidth(t);
        int pw = (int) (w * s);
        int px = left ? ax : ax - pw / 2;
        int ph = (int) (9 * s);

        if (pill) {
            Glass.fillRound(c, px - 8, y - 5, pw + 16, ph + 9, 9, 0x50FFFFFF, 0x20C8DCFF);
            Glass.outlineRound(c, px - 8, y - 5, pw + 16, ph + 9, 9, 0xA0FFFFFF, 0x30FFFFFF);
        }
        MatrixStack ms = c.getMatrices();
        ms.push();
        ms.translate(px, y, 0);
        ms.scale(s, s, 1f);
        c.drawText(tr, t, 0, 0, color, true);
        ms.pop();

        if (prog > 0f) {
            c.enableScissor(px, y - 4, px + Math.max(1, (int) (pw * prog)), y + ph + 4);
            ms.push();
            ms.translate(px, y, 0);
            ms.scale(s, s, 1f);
            c.drawText(tr, t, 0, 0, Glass.accent(prog), true);
            ms.pop();
            c.disableScissor();
        }
    }
}
