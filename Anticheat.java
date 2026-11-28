package dev.shadowclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Client-side checks: reach of other players + suspicious click speed. */
public final class Anticheat {
    private Anticheat() {}

    private static final Map<UUID, ArrayDeque<Long>> SWINGS = new HashMap<>();
    private static final Map<UUID, Long> LAST_CPS_FLAG = new HashMap<>();

    public static void clear() {
        SWINGS.clear();
        LAST_CPS_FLAG.clear();
    }

    public static void tick(MinecraftClient mc) {
        Config cfg = Config.I;
        if (mc.world == null || mc.player == null) {
            clear();
            return;
        }
        if (!cfg.reachDisplay && !cfg.cpsCheck) return;

        List<? extends PlayerEntity> players = mc.world.getPlayers();
        for (PlayerEntity p : players) {
            if (p == mc.player) continue;
            if (!(p.handSwinging && p.handSwingTicks == 0)) continue;

            long now = System.currentTimeMillis();
            String name = p.getName().getString();

            if (cfg.cpsCheck) {
                ArrayDeque<Long> q = SWINGS.computeIfAbsent(p.getUuid(), k -> new ArrayDeque<>());
                q.addLast(now);
                while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
                if (q.size() >= cfg.cpsFlag) {
                    long last = LAST_CPS_FLAG.getOrDefault(p.getUuid(), 0L);
                    if (now - last > 3000) {
                        LAST_CPS_FLAG.put(p.getUuid(), now);
                        ShadowClient.chat(name + ": " + q.size() + " CPS (verdächtig)", Formatting.RED);
                    }
                }
            }

            if (cfg.reachDisplay) {
                double r = reach(p, players);
                if (r > 0) {
                    boolean flag = r >= cfg.reachFlag;
                    if (flag || !cfg.reachOnlyFlagged) {
                        ShadowClient.chat(String.format(Locale.ROOT, "%s Reach: %.2f", name, r),
                                flag ? Formatting.RED : Formatting.GRAY);
                    }
                }
            }
        }
    }

    private static double reach(PlayerEntity attacker, List<? extends PlayerEntity> players) {
        Vec3d eye = attacker.getEyePos();
        Vec3d end = eye.add(attacker.getRotationVec(1.0f).multiply(6.5));
        double best = -1;
        for (PlayerEntity t : players) {
            if (t == attacker) continue;
            Optional<Vec3d> hit = t.getBoundingBox().raycast(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceTo(hit.get());
                if (best < 0 || d < best) best = d;
            }
        }
        return best;
    }
}
