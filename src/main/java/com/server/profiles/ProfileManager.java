package com.server.profiles;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import com.server.Main;

public class ProfileManager {
    private static ProfileManager instance;
    private final Map<UUID, PlayerProfile[]> profiles;
    private final Map<UUID, Integer> activeProfiles; // Track active profile for each player

    private ProfileManager() {
        profiles = new HashMap<>();
        activeProfiles = new HashMap<>();
    }

    public static ProfileManager getInstance() {
        if (instance == null) {
            instance = new ProfileManager();
        }
        return instance;
    }

    public PlayerProfile[] getProfiles(UUID uuid) {
        return profiles.computeIfAbsent(uuid, k -> new PlayerProfile[3]);
    }

    /**
     * Create a new profile for a player
     */
    public boolean createProfile(Player player, int slot, String name) {
        if (slot < 0 || slot >= 3 || player.isDead()) return false;
        PlayerProfile[] slots = getProfiles(player.getUniqueId());
        if (slots[slot] != null) {
            player.sendMessage(ChatColor.RED + "A profile already exists in slot #" + (slot + 1));
            return false;
        }
        if (!canSwitch(player)) return false;
        boolean first = java.util.Arrays.stream(slots).allMatch(java.util.Objects::isNull);
        leaveProfile(player);
        PlayerProfile next = new PlayerProfile(player.getUniqueId(), slot, name);
        slots[slot] = next;
        activeProfiles.put(player.getUniqueId(), slot);
        // On first registration retain any existing vanilla inventory. Additional characters start empty.
        if (!first) next.loadInventory(player);
        next.getStats().applyToPlayerWithoutHealth(player);
        next.resume(player);
        if (!first) player.teleport(player.getWorld().getSpawnLocation());
        next.saveProfile(player);
        if (Main.getInstance().getScoreboardManager() != null) Main.getInstance().getScoreboardManager().startTracking(player);
        return true;
    }

    private boolean canSwitch(Player player) {
        if (player.getItemOnCursor().isEmpty()) return true;
        player.sendMessage(ChatColor.RED + "Put down the item on your cursor before changing profiles.");
        return false;
    }

    private void leaveProfile(Player player) {
        PlayerProfile current = getActivePlayerProfile(player.getUniqueId());
        if (current != null) {
            Main.getInstance().getStatScanManager().ensureCurrent(player);
            current.saveProfile(player);
            current.endPlaytimeSession();
        }
        Main.getInstance().getStatScanManager().stopScanning(player);
    }

    public boolean selectProfile(Player player, int slot) {
        if (slot < 0 || slot >= 3 || player.isDead()) return false;
        PlayerProfile next = getProfiles(player.getUniqueId())[slot];
        if (next == null) {
            player.sendMessage(ChatColor.RED + "No profile exists in slot #" + (slot + 1));
            return false;
        }
        if (next == getActivePlayerProfile(player.getUniqueId())) {
            Main.getInstance().getStatScanManager().scanAndUpdatePlayerStats(player);
            return true;
        }
        if (!canSwitch(player)) return false;
        leaveProfile(player);
        activeProfiles.put(player.getUniqueId(), slot);
        next.loadProfile(player);
        if (Main.getInstance().getScoreboardManager() != null) Main.getInstance().getScoreboardManager().startTracking(player);
        player.sendMessage(ChatColor.GREEN + "Selected profile '" + ChatColor.GOLD + next.getName()
                + ChatColor.GREEN + "' from slot #" + (slot + 1));
        return true;
    }

    public boolean deleteProfile(Player player, int slot) {
        if (slot < 0 || slot >= 3) return false;
        
        PlayerProfile[] playerProfiles = getProfiles(player.getUniqueId());
        if (playerProfiles[slot] == null) {
            player.sendMessage(ChatColor.RED + "No profile exists in slot #" + (slot + 1));
            return false;
        }

        // Count existing profiles
        int profileCount = 0;
        for (PlayerProfile profile : playerProfiles) {
            if (profile != null) profileCount++;
        }

        // Prevent deleting last profile
        if (profileCount <= 1) {
            player.sendMessage(ChatColor.RED + "You cannot delete your last profile!");
            return false;
        }

        // If deleting active profile, clear active profile
        if (Integer.valueOf(slot).equals(activeProfiles.get(player.getUniqueId()))) {
            if (!canSwitch(player)) return false;
            leaveProfile(player);
            activeProfiles.remove(player.getUniqueId());
            player.getInventory().clear();
        }

        String profileName = playerProfiles[slot].getName();
        playerProfiles[slot] = null;
        player.sendMessage(ChatColor.YELLOW + "Deleted profile '" + 
                         ChatColor.GOLD + profileName + ChatColor.YELLOW + "' from slot #" + (slot + 1));
        return true;
    }

    public Integer getActiveProfile(UUID playerUUID) {
        return activeProfiles.get(playerUUID);
    }
    
    /**
     * Gets the currently active PlayerProfile for a player, or null if none.
     */
    public PlayerProfile getActivePlayerProfile(UUID playerUUID) {
        Integer slot = getActiveProfile(playerUUID);
        if (slot == null) {
            return null;
        }
        PlayerProfile[] profiles = getProfiles(playerUUID);
        return profiles[slot];
    }

    /** Keep only the selected slot for reconnect. No scan session or modifiers survive. */
    public void handlePlayerDisconnect(Player player) {
        leaveProfile(player);
    }
}
