package com.server.events;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.scheduler.BukkitRunnable;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;

/**
 * Handles automatic respawning of players when they die
 */
public class AutoRespawnListener implements Listener {
    
    private final Main plugin;
    
    public AutoRespawnListener(Main plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        final Player player = event.getEntity();

        DeathMessageManager.applyDeathMessage(event);

        // Store death location for potential use later
        final double deathX = player.getLocation().getX();
        final double deathY = player.getLocation().getY();
        final double deathZ = player.getLocation().getZ();

        if (plugin.isDebugEnabled(DebugSystem.PROFILE)) {
            plugin.debugLog(DebugSystem.PROFILE,"Player died: " + player.getName() + " at " +
                              deathX + ", " + deathY + ", " + deathZ);
        }
        
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void scheduleRespawn(PlayerDeathEvent event) {
        Player player = event.getEntity();
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile != null) profile.markDead();
        plugin.getStatScanManager().stopScanning(player);
        // Auto respawn after 1 tick (immediately after death processing is complete)
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && player.isDead()) {
                    if (plugin.isDebugEnabled(DebugSystem.PROFILE)) {
                        plugin.debugLog(DebugSystem.PROFILE,"Auto-respawning player: " + player.getName());
                    }
                    
                    // Use the respawn method to properly respawn the player
                    player.spigot().respawn();
                }
            }
        }.runTaskLater(plugin, 1L);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        // An End portal also fires a respawn event. Only a death should refill health.
        Player player = event.getPlayer();
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile == null) return;
        if (event.getRespawnReason() == PlayerRespawnEvent.RespawnReason.DEATH) profile.markDead();
        else if (!player.isDead()) profile.getStats().setCurrentHealth(player.getHealth());
    }

    @EventHandler
    public void afterRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile == null) return;
        profile.resume(player);
    }
}
