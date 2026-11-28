package dev.shadowclient;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Builds resourcepacks/ShadowMix.zip from individual textures of several imported .zip packs. */
public final class PackMixer {
    private PackMixer() {}

    public static final String NONE = "- Original -";
    public static final String[] CATS = {"Armor", "Swords & Tools", "Totems", "PvP Items", "Important Blocks"};
    private static final String OUT = "ShadowMix.zip";

    private static Path dir() {
        Path d = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
        try { Files.createDirectories(d); } catch (IOException ignored) {}
        return d;
    }

    public static List<String> options() {
        List<String> out = new ArrayList<>();
        out.add(NONE);
        try (Stream<Path> s = Files.list(dir())) {
            s.map(p -> p.getFileName().toString())
             .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".zip") && !n.equals(OUT))
             .sorted().forEach(out::add);
        } catch (IOException ignored) {}
        return out;
    }

    private static boolean any(String n, String... parts) {
        for (String p : parts) if (n.contains(p)) return true;
        return false;
    }

    private static boolean matches(String cat, String p) {
        String n = p.substring(p.lastIndexOf('/') + 1);
        boolean item = p.startsWith("assets/minecraft/textures/item/");
        boolean block = p.startsWith("assets/minecraft/textures/block/");
        switch (cat) {
            case "Armor":
                return p.startsWith("assets/minecraft/textures/entity/equipment/")
                    || p.startsWith("assets/minecraft/textures/models/armor/")
                    || (item && any(n, "_helmet", "_chestplate", "_leggings", "_boots"));
            case "Swords & Tools":
                return item && any(n, "_sword", "_axe", "_pickaxe", "_shovel", "_hoe", "mace", "trident", "bow", "shield");
            case "Totems":
                return item && n.startsWith("totem_of_undying");
            case "PvP Items":
                return (item && any(n, "end_crystal", "golden_apple", "ender_pearl", "experience_bottle", "potion",
                        "arrow", "fishing_rod", "cobweb", "wind_charge", "firework", "elytra"))
                    || p.startsWith("assets/minecraft/textures/entity/end_crystal/");
            case "Important Blocks":
                return block && any(n, "obsidian", "respawn_anchor", "anvil", "glowstone", "cobweb", "tnt", "bedrock", "sea_lantern");
            default:
                return false;
        }
    }

    public static String build() {
        Path d = dir();
        Set<String> written = new HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(d.resolve(OUT)))) {
            for (String cat : CATS) {
                String pack = Config.I.mix.get(cat);
                if (pack == null || pack.isEmpty() || pack.equals(NONE)) continue;
                Path zp = d.resolve(pack);
                if (!Files.exists(zp)) continue;
                try (ZipFile zf = new ZipFile(zp.toFile())) {
                    Enumeration<? extends ZipEntry> en = zf.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry e = en.nextElement();
                        if (e.isDirectory()) continue;
                        String name = e.getName().replace('\\', '/');
                        String low = name.toLowerCase(Locale.ROOT);
                        String base = low.endsWith(".mcmeta") ? low.substring(0, low.length() - 7) : low;
                        if (!base.endsWith(".png") || !matches(cat, base)) continue;
                        if (!written.add(name)) continue;
                        zos.putNextEntry(new ZipEntry(name));
                        try (InputStream in = zf.getInputStream(e)) { in.transferTo(zos); }
                        zos.closeEntry();
                    }
                } catch (IOException ex) {
                    return "Fehler bei " + pack + ": " + ex.getMessage();
                }
            }
            zos.putNextEntry(new ZipEntry("pack.mcmeta"));
            zos.write("{\"pack\":{\"pack_format\":46,\"description\":\"Shadow Client Mix\"}}".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        } catch (IOException ex) {
            return "Fehler: " + ex.getMessage();
        }
        return OUT + " erstellt (" + written.size() + " Dateien). Aktiviere es im Resource-Pack-Menü.";
    }
}
