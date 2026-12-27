package com.server.events;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.metadata.FixedMetadataValue;

import com.server.Main;
import com.server.items.ItemStatData;
import com.server.items.VanillaEquipment;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;

/** Bind a shot to its launch equipment. Switching weapons in flight cannot change the hit. */
public final class RangedCombatManager implements Listener {
    private final Main plugin;
    private static final String SHOT = "veilcore_shot";

    record Shot(PlayerProfile profile, int damage, double critChance, double critDamage, double lifeSteal) {}

    public RangedCombatManager(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void bow(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player && event.getProjectile() instanceof Projectile arrow) {
            capture(player, arrow, event.getBow());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void trident(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Trident trident && trident.getShooter() instanceof Player player) {
            capture(player, trident, trident.getItemStack());
        }
    }

    private void capture(Player player, Projectile projectile, ItemStack weapon) {
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile == null) return;
        plugin.getStatScanManager().ensureCurrent(player);
        var stats = profile.getStats();
        // A thrown trident may already be missing from the hand. Bows can also fire from the offhand.
        var bonuses = ItemStatData.getStats(weapon);
        for (var slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.OFF_HAND)) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != null && VanillaEquipment.fits(item.getType(), slot)) {
                bonuses.add(ItemStatData.getStats(item));
            }
        }
        var shot = new Shot(profile, Math.max(0, stats.getDefaultRangedDamage() + bonuses.rangedDamage),
                stats.getDefaultCriticalChance() + bonuses.critChance,
                Math.max(1, stats.getDefaultCriticalDamage() + bonuses.critDamage),
                stats.getDefaultLifeSteal() + bonuses.lifeSteal);
        projectile.setMetadata(SHOT, new FixedMetadataValue(plugin, shot));
    }

    Shot getShot(Projectile projectile) {
        for (var value : projectile.getMetadata(SHOT)) {
            if (value.getOwningPlugin() == plugin && value.value() instanceof Shot shot) return shot;
        }
        return null;
    }
}
