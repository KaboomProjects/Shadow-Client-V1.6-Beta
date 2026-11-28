package dev.shadowclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Formatting;

import java.util.*;

/** Detects players that exist in the world but are missing from the tab list (vanish) and when they reappear (unvanish). */
public final class VanishDetector {
    private VanishDetector() {}

    private static final Map<UUID, String> VANISHED = new HashMap<>();

    public static void clear() {
        VANISHED.clear();
    }

    public static void tick(MinecraftClient mc) {
        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        if (!Config.I.antiVanish || mc.world == null || mc.player == null || nh == null) {
            VANISHED.clear();
            return;
        }

        Set<UUID> present = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            UUID id = p.getUuid();
            present.add(id);
            boolean inTab = nh.getPlayerListEntry(id) != null;
            String name = p.getName().getString();

            if (!inTab) {
                if (!VANISHED.containsKey(id)) {
                    VANISHED.put(id, name);
                    ShadowClient.chat("Vanish erkannt: " + name + " (nicht in der Tabliste, aber in der Nähe)", Formatting.AQUA);
                }
            } else if (VANISHED.containsKey(id)) {
                VANISHED.remove(id);
                ShadowClient.chat("Unvanish: " + name, Formatting.GREEN);
            }
        }
        VANISHED.keySet().removeIf(id -> !present.contains(id));
    }

    public static int count() {
        return VANISHED.size();
    }
}
