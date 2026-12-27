package com.server.entities.npc;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

/** Play the native hurt effect without modifying entity metadata or health. */
public final class NPCDamageEffects {
    private NPCDamageEffects() {}

    public static void applyRedDamageEffect(Entity entity) {
        if (entity instanceof LivingEntity living) {
            living.broadcastHurtAnimation(living.getTrackedBy());
        }
    }
}
