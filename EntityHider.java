package dev.shadowclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.*;

/** Hides non-player entities: by type and/or everything except the nearest N. */
public final class EntityHider {
    private EntityHider() {}

    private static final Set<Integer> HIDDEN = new HashSet<>();

    public static void tick(MinecraftClient mc) {
        Config cfg = Config.I;
        HIDDEN.clear();
        if (!cfg.entityHider || mc.world == null || mc.player == null) return;

        List<Entity> candidates = new ArrayList<>();
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || e instanceof PlayerEntity) continue;
            if (cfg.hideItems && e instanceof ItemEntity) { HIDDEN.add(e.getId()); continue; }
            if (cfg.hideArmorStands && e instanceof ArmorStandEntity) { HIDDEN.add(e.getId()); continue; }
            if (cfg.hideMobs && e instanceof LivingEntity) { HIDDEN.add(e.getId()); continue; }
            candidates.add(e);
        }
        if (candidates.size() > cfg.entityLimit) {
            candidates.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(mc.player)));
            for (int i = cfg.entityLimit; i < candidates.size(); i++) HIDDEN.add(candidates.get(i).getId());
        }
    }

    public static boolean shouldHide(Entity e) {
        return !HIDDEN.isEmpty() && HIDDEN.contains(e.getId());
    }
}
