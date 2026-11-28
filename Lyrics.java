package dev.shadowclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Formatting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** LRC-based synced lyrics. Press start at the same moment as the song; fine-tune with the offset. */
public final class Lyrics {
    private Lyrics() {}

    public record Line(long t, String text) {}

    public static final List<Line> lines = new ArrayList<>();
    public static boolean playing = false;
    private static long startMs = 0;
    private static final Pattern TS = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]");

    public static Path dir() {
        Path d = FabricLoader.getInstance().getGameDir().resolve("shadowclient").resolve("lyrics");
        try { Files.createDirectories(d); } catch (IOException ignored) {}
        return d;
    }

    public static List<String> files() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir())) {
            s.map(p -> p.getFileName().toString())
             .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".lrc"))
             .sorted().forEach(out::add);
        } catch (IOException ignored) {}
        return out;
    }

    public static boolean load(String file) {
        lines.clear();
        try {
            for (String raw : Files.readAllLines(dir().resolve(file), StandardCharsets.UTF_8)) {
                Matcher m = TS.matcher(raw);
                List<Long> times = new ArrayList<>();
                int end = 0;
                while (m.find()) {
                    long min = Long.parseLong(m.group(1));
                    long sec = Long.parseLong(m.group(2));
                    long ms = 0;
                    if (m.group(3) != null) ms = Long.parseLong((m.group(3) + "00").substring(0, 3));
                    times.add(min * 60000 + sec * 1000 + ms);
                    end = m.end();
                }
                if (times.isEmpty()) continue;
                String text = raw.substring(end).trim();
                for (long t : times) lines.add(new Line(t, text));
            }
            lines.sort(Comparator.comparingLong(Line::t));
        } catch (Throwable t) {
            return false;
        }
        return !lines.isEmpty();
    }

    public static void start() {
        List<String> files = files();
        String f = Config.I.lyricsFile;
        if ((f == null || f.isEmpty() || !files.contains(f)) && !files.isEmpty()) f = files.get(0);
        if (f == null || f.isEmpty()) {
            ShadowClient.chat("Lyrics: keine .lrc-Datei in .minecraft/shadowclient/lyrics/ gefunden.", Formatting.RED);
            return;
        }
        if (!load(f)) {
            ShadowClient.chat("Lyrics: '" + f + "' konnte nicht gelesen werden.", Formatting.RED);
            return;
        }
        startMs = System.currentTimeMillis();
        playing = true;
        ShadowClient.chat("Lyrics gestartet: " + f, Formatting.GREEN);
    }

    public static void stop() {
        playing = false;
    }

    public static long pos() {
        return System.currentTimeMillis() - startMs + Config.I.lyricsOffset;
    }

    public static int index(long pos) {
        int idx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).t() <= pos) idx = i; else break;
        }
        return idx;
    }
}
