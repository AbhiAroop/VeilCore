package com.server.items;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** The holder's client can read its own cooldown. Observers need the frame on a display-only copy. */
public final class WeaponAnimations implements Listener {
    private final Plugin plugin;

    public WeaponAnimations(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void swing(PlayerArmSwingEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || player.isHandRaised()) return;
        ItemStack held = player.getInventory().getItemInMainHand();
        StarterWeapon weapon = CustomItems.starterWeapon(held);
        if (weapon == null || weapon.attackTicks == 0 || weapon.needsUpgrade(held)
                || player.getCooldown(weapon.model) > 0) return;

        player.setCooldown(weapon.model, weapon.attackTicks);
        if (player.getTrackedBy().isEmpty()) return;
        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            if (!player.isOnline() || player.isDead()) {
                task.cancel();
                return;
            }
            ItemStack current = player.getInventory().getItemInMainHand();
            int remaining = player.getCooldown(weapon.model);
            ItemStack visible = current;
            if (remaining <= 0 || CustomItems.starterWeapon(current) != weapon) {
                task.cancel();
            } else {
                visible = current.clone();
                visible.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData()
                        .addFloat(weapon.id).addFloat(weapon.attackTicks - remaining + 1));
            }
            for (Player viewer : player.getTrackedBy()) {
                if (viewer != player) viewer.sendEquipmentChange(player, EquipmentSlot.HAND, visible);
            }
        }, 1L, 1L);
    }

    @EventHandler(ignoreCancelled = true)
    public void preventConsumption(PlayerItemConsumeEvent event) {
        StarterWeapon weapon = CustomItems.starterWeapon(event.getItem());
        if (weapon != null && weapon.attackTicks > 0) event.setCancelled(true);
    }
}
