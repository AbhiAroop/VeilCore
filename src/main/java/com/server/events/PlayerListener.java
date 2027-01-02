package com.server.events;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;

import com.server.Main;
import com.server.cosmetics.CosmeticManager;
import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.profiles.gui.ProfileGUI;

/**
 * Handles player-related events like joining, quitting, and profile selection
 */
public class PlayerListener implements Listener {
    private final Main plugin;

    public PlayerListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile != null) {
            profile.resume(player);
            if (player.isDead()) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && player.isDead()) player.spigot().respawn();
                });
            }
        } else {
            plugin.getStatScanManager().stopScanning(player);
            promptIfMissing(player);
        }
        plugin.getHealthRegenerationManager().startTracking(player);
        if (plugin.getScoreboardManager() != null) plugin.getScoreboardManager().startTracking(player);
    }

    private void promptIfMissing(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && !player.isDead()
                    && ProfileManager.getInstance().getActiveProfile(player.getUniqueId()) == null
                    && !GUIHolder.isType(player.getOpenInventory().getTopInventory(), GUIType.PROFILE_SELECTION)) {
                ProfileGUI.openProfileSelector(player);
            }
        });
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && GUIHolder.isType(event.getInventory(), GUIType.PROFILE_SELECTION)) promptIfMissing(player);
    }

    /**
     * Handle cosmetic updates on teleportation
     */
    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        CosmeticManager.getInstance().handlePlayerTeleport(player);
        
        // Check if teleporting between different worlds
        if (!event.getFrom().getWorld().equals(event.getTo().getWorld())) {
            // Update scoreboard after teleport completes (for island detection)
            if (plugin.getScoreboardManager() != null) {
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (!player.isOnline()) return;
                        plugin.getScoreboardManager().updatePlayerScoreboard(player);
                    }
                }.runTaskLater(plugin, 2L); // 2 ticks to ensure teleport is complete
            }
        }
    }

    /**
     * Handle cosmetic updates on world changes
     */
    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        plugin.getStatScanManager().scanAndUpdatePlayerStats(player);
        CosmeticManager.getInstance().updateCosmeticDisplay(player);
        
        // Update scoreboard immediately when changing worlds (for island detection)
        if (plugin.getScoreboardManager() != null) {
            // Run next tick to ensure world change is fully processed
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (!player.isOnline()) return;
                    plugin.getScoreboardManager().updatePlayerScoreboard(player);
                }
            }.runTaskLater(plugin, 1L);
        }
    }

    /**
     * Handle cosmetic updates on respawn
     */
    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        
        promptIfMissing(player);
        // Delay cosmetic update and scoreboard update until after respawn
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) return;
                CosmeticManager.getInstance().updateCosmeticDisplay(player);
                
                // Update scoreboard in case player respawned in a different world
                if (plugin.getScoreboardManager() != null) {
                    plugin.getScoreboardManager().updatePlayerScoreboard(player);
                }
            }
        }.runTaskLater(plugin, 1L);
    }

    /**
    * Handle player quitting the server
    */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Stop tracking health regeneration
        plugin.getHealthRegenerationManager().stopTracking(player);

        // Handle profile playtime tracking
        ProfileManager.getInstance().handlePlayerDisconnect(player);
        
        if (plugin.getScoreboardManager() != null) plugin.getScoreboardManager().stopTracking(player);
    }
}
