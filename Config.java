package dev.shadowclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Config {
    public static Config I = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // General
    public boolean watermark = true;

    // Anticheat
    public boolean reachDisplay = true;
    public boolean reachOnlyFlagged = false;
    public float reachFlag = 3.1f;
    public boolean cpsCheck = true;
    public int cpsFlag = 18;
    public boolean antiVanish = true;

    // Secret
    public boolean modHider = true;
    public boolean ipHider = true;

    // Quality of Life
    public boolean entityHider = false;
    public int entityLimit = 100;
    public boolean hideItems = false;
    public boolean hideArmorStands = false;
    public boolean hideMobs = false;

    // Pack mixer: category -> zip file name
    public Map<String, String> mix = new HashMap<>();

    // Lyrics
    public boolean lyrics = true;
    public String lyricsMode = "SKY";
    public String lyricsFont = "default";
    public String lyricsFile = "";
    public int lyricsOffset = 0;
    public float lyricsScale = 1.0f;

    // Appearance
    public int c1 = 0x8FB8FF;
    public int c2 = 0xC9A7FF;
    public boolean gradient = true;
    public float glass = 1.0f;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("shadowclient.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                Config c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Config.class);
                if (c != null) {
                    if (c.mix == null) c.mix = new HashMap<>();
                    if (c.lyricsMode == null) c.lyricsMode = "SKY";
                    if (c.lyricsFont == null) c.lyricsFont = "default";
                    if (c.lyricsFile == null) c.lyricsFile = "";
                    I = c;
                }
            }
        } catch (Throwable t) {
            System.err.println("[ShadowClient] Config konnte nicht geladen werden, nutze Standardwerte: " + t);
            I = new Config();
        }
        save();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(I), StandardCharsets.UTF_8);
        } catch (Throwable t) {
            System.err.println("[ShadowClient] Config konnte nicht gespeichert werden: " + t);
        }
    }
}
