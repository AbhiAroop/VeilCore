package com.server.events;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;
import com.server.gui.GUIItems;
import com.server.profiles.ProfileManager;
import com.server.profiles.gui.ProfileGUI;
import com.server.profiles.gui.StatsGUI;
import com.server.profiles.skills.gui.SkillsGUI;

/**
 * Listener for GUI interactions
 */
public class GUIListener implements Listener {
    
    // Reference to main plugin for debugging
    private final Main plugin;
    
    public GUIListener(Main plugin) {
        this.plugin = plugin;
    }
    
   @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        GUIType type = GUIHolder.getType(event.getInventory());

        if (type == null) return;

        // Debug the click to help troubleshoot
        if (plugin.isDebugEnabled(DebugSystem.GUI)) {
            plugin.debugLog(DebugSystem.GUI,"GUI Click: " + player.getName() +
                                   ", Type: " + type +
                                   ", Slot: " + event.getSlot() +
                                   ", Item: " + (event.getCurrentItem() != null ?
                                               event.getCurrentItem().getType().name() : "null"));
        }

        // Cancel clicks in all menu GUIs
        event.setCancelled(true);

        // Process click based on GUI type
        if (type == GUIType.PLAYER_MENU) {
            if (GUIItems.isBlank(event.getCurrentItem())) return;
            handleMainMenuClick(event);
        } else if (type == GUIType.PROFILE_SELECTION) {
            if (event.getClickedInventory() == event.getView().getTopInventory()) handleProfileSelection(event);
        } else if (type == GUIType.STATS) {
            if (GUIItems.isBlank(event.getCurrentItem())) return;
            handleStatsClick(event);
        } else {
            if (GUIItems.isBlank(event.getCurrentItem())) return;
        }
    }

    /**
     * Handle clicks in the main menu
     */
    private void handleMainMenuClick(InventoryClickEvent event) {
        if (event.getCurrentItem() == null) return;
        
        Player player = (Player) event.getWhoClicked();
        
        // Check item name and handle accordingly
        if (event.getCurrentItem().hasItemMeta() && event.getCurrentItem().getItemMeta().hasDisplayName()) {
            String itemName = ChatColor.stripColor(event.getCurrentItem().getItemMeta().getDisplayName());
            
            if (itemName.contains("Profile Selection")) {
                player.closeInventory();
                ProfileGUI.openProfileSelector(player);
            }
            else if (itemName.contains("Player Stats")) {
                player.closeInventory();
                StatsGUI.openStatsMenu(player);
            }
            else if (itemName.contains("Skills Menu")) {
                player.closeInventory();
                SkillsGUI.openSkillsMenu(player);
            }
            else if (itemName.contains("Cosmetics")) {
                player.closeInventory();
                com.server.cosmetics.CosmeticGUI.openCosmeticMenu(player);
            }
            else if (itemName.contains("Island Menu")) {
                player.closeInventory();
                player.performCommand("island");
            }
            else if (itemName.contains("Close")) {
                player.closeInventory();
            }
        }
    }

    /**
     * Handle clicks in the stats menu
     */
    private void handleStatsClick(InventoryClickEvent event) {
        if (event.getCurrentItem() == null) return;

        Player player = (Player) event.getWhoClicked();

        if (event.getCurrentItem().hasItemMeta() && event.getCurrentItem().getItemMeta().hasDisplayName()) {
            String itemName = ChatColor.stripColor(event.getCurrentItem().getItemMeta().getDisplayName());

            if (itemName.contains("Back to Menu")) {
                player.closeInventory();
                ProfileGUI.openMainMenu(player);
            }
            else if (itemName.contains("How Stats Work")) {
                player.closeInventory();
                player.sendMessage(ChatColor.GREEN + "=== " + ChatColor.GOLD + "Stats Guide" + ChatColor.GREEN + " ===");
                player.sendMessage(ChatColor.YELLOW + "• Stats are calculated from your base values + equipment");
                player.sendMessage(ChatColor.YELLOW + "• Green numbers show bonuses from gear");
                player.sendMessage(ChatColor.YELLOW + "• Hover over each section for detailed breakdowns");
                player.sendMessage(ChatColor.YELLOW + "• Fortune stats affect drop rates for skills");
            }
        }
    }

    /**
     * Handle clicks in the profile selection menu
     */
    private void handleProfileSelection(InventoryClickEvent event) {
        if (event.getCurrentItem() == null) return;
        
        Player player = (Player) event.getWhoClicked();
        int slot = event.getSlot();
        
        // Debug slot information
        if (plugin.isDebugEnabled(DebugSystem.GUI)) {
            plugin.debugLog(DebugSystem.GUI,"Profile selection click: Player=" + player.getName() + 
                                   ", Slot=" + slot + 
                                   ", Item=" + event.getCurrentItem().getType().name());
        }
        
        // Handle back button (slot 45)
        if (slot == 45) {
            player.closeInventory();
            ProfileGUI.openMainMenu(player);
            return;
        }

        // Handle profile slots — each profile is a 3-wide column, head items at row-2 center:
        // Profile 1: slots 0-2,9-11,18-20,27-29,36-38 → head at 10
        // Profile 2: slots 3-5,12-14,21-23,30-32,39-41 → head at 13
        // Profile 3: slots 6-8,15-17,24-26,33-35,42-44 → head at 16
        int profileSlot = -1;
        int[] profile1 = {0,1,2,9,10,11,18,19,20,27,28,29,36,37,38};
        int[] profile2 = {3,4,5,12,13,14,21,22,23,30,31,32,39,40,41};
        int[] profile3 = {6,7,8,15,16,17,24,25,26,33,34,35,42,43,44};
        for (int s : profile1) if (s == slot) { profileSlot = 0; break; }
        if (profileSlot < 0) for (int s : profile2) if (s == slot) { profileSlot = 1; break; }
        if (profileSlot < 0) for (int s : profile3) if (s == slot) { profileSlot = 2; break; }

        if (profileSlot >= 0) {
            
            if (plugin.isDebugEnabled(DebugSystem.GUI)) {
                plugin.debugLog(DebugSystem.GUI,"Profile slot calculation: " + slot + " -> Profile #" + profileSlot);
            }
            
            if (profileSlot < 0 || profileSlot >= 3) return;
            
            ProfileManager profileManager = ProfileManager.getInstance();
            
            if (event.isShiftClick() && event.isRightClick()) {
                // Delete profile
                profileManager.deleteProfile(player, profileSlot);
                player.closeInventory();
                ProfileGUI.openProfileSelector(player);
            } else {
                // Logic to create or select profile
                if (profileManager.getProfiles(player.getUniqueId())[profileSlot] == null) {
                    // Create new profile
                    if (plugin.isDebugEnabled(DebugSystem.GUI)) {
                        plugin.debugLog(DebugSystem.GUI,"Creating new profile for " + player.getName() + " in slot " + profileSlot);
                    }
                    
                    boolean success = profileManager.createProfile(player, profileSlot, "Profile " + (profileSlot + 1));
                    
                    if (success) {
                        player.sendMessage(ChatColor.GREEN + "Created new profile in slot #" + (profileSlot + 1));
                    } else {
                        player.sendMessage(ChatColor.RED + "Failed to create profile. Please try again.");
                    }
                    
                    player.closeInventory();
                } else {
                    // Select existing profile
                    profileManager.selectProfile(player, profileSlot);
                    player.closeInventory();
                }
            }
        }
    }
}
