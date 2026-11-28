package dev.shadowclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.Formatting;

import java.util.*;

/** Heuristic alt check: players in the tab list whose names look like variants of each other. */
public final class AltCheck {
    private AltCheck() {}

    public static void run() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        if (nh == null) {
            ShadowClient.chat("Alt-Check: nicht auf einem Server.", Formatting.RED);
            return;
        }
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (PlayerListEntry e : nh.getPlayerList()) {
            String name = e.getProfile().getName();
            String key = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
            if (key.length() < 3) continue;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(name);
        }
        int found = 0;
        for (List<String> g : groups.values()) {
            if (g.size() > 1) {
                found++;
                ShadowClient.chat("Mögliche Alts: " + String.join(", ", g), Formatting.YELLOW);
            }
        }
        if (found == 0) ShadowClient.chat("Alt-Check: keine auffälligen Namen gefunden.", Formatting.GREEN);
    }
}
