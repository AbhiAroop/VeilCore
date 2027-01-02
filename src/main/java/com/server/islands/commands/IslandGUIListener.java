package com.server.islands.commands;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;
import com.server.gui.GUIItems;
import com.server.islands.data.IslandChallenge.ChallengeCategory;
import com.server.islands.data.IslandType;
import com.server.islands.data.TreeGridPosition;
import com.server.islands.gui.ChallengeCategoryTreeGUI;
import com.server.islands.managers.ChallengeManager;
import com.server.islands.managers.IslandManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Handles all island GUI click events.
 */
public class IslandGUIListener implements Listener {
    
    private final IslandManager islandManager;
    private final ChallengeManager challengeManager;
    
    public IslandGUIListener(IslandManager islandManager, ChallengeManager challengeManager) {
        this.islandManager = islandManager;
        this.challengeManager = challengeManager;
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        GUIType type = GUIHolder.getType(event.getInventory());
        if (type == null) return;

        switch (type) {
            case ISLAND_MENU:
                event.setCancelled(true);
                if (GUIItems.isBlank(event.getCurrentItem())) return;
                handleIslandMenuClick(player, event.getSlot(), event.getCurrentItem());
                break;
            case ISLAND_CREATE:
                event.setCancelled(true);
                handleCreateGUIClick(player, event.getSlot(), event.getCurrentItem());
                break;
            case ISLAND_UPGRADES:
                event.setCancelled(true);
                handleUpgradeGUIClick(player, event.getSlot());
                break;
            case ISLAND_INFO:
                event.setCancelled(true);
                if (event.getSlot() == 45 || event.getSlot() == 53) {
                    player.closeInventory();
                    IslandMenuGUI.open(player, islandManager);
                }
                break;
            case ISLAND_CHALLENGES:
                event.setCancelled(true);
                handleChallengesGUIClick(player, event.getSlot());
                break;
            case CHALLENGE_ROUTE:
                event.setCancelled(true);
                handleTreeGUIClick(player, event.getSlot());
                break;
            case ISLAND_SETTINGS:
            case ISLAND_MEMBERS:
            case ISLAND_VISIT:
            case ISLAND_INVITE:
            case ISLAND_ROLES:
            case ISLAND_TRANSFER:
            case ISLAND_LEAVE:
            case ISLAND_DELETE:
            case ISLAND_SHOP:
                event.setCancelled(true);
                break;
            default:
                return;
        }
    }

    private void handleIslandMenuClick(Player player, int slot, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;

        String name = item.getItemMeta().getDisplayName();
        if (name == null || name.isEmpty()) {
            Component displayComp = item.getItemMeta().displayName();
            if (displayComp == null) return;
            name = PlainTextComponentSerializer.plainText().serialize(displayComp);
        }
        String stripped = ChatColor.stripColor(name);

        if (stripped.contains("Island Home")) {
            player.closeInventory();
            player.performCommand("island home");
        }
        else if (stripped.contains("Island Information")) {
            player.closeInventory();
            IslandInfoGUI.open(player, player.getUniqueId(), islandManager);
        }
        else if (stripped.contains("Island Challenges")) {
            player.closeInventory();
            IslandChallengesGUI.open(player, islandManager, challengeManager);
        }
        else if (stripped.contains("Island Upgrades")) {
            player.closeInventory();
            islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
                if (islandId == null) return;
                islandManager.loadIsland(islandId).thenAccept(island -> {
                    if (island == null) return;
                    org.bukkit.Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                        IslandUpgradeGUI.open(player, island, islandManager);
                    });
                });
            });
        }
        else if (stripped.contains("Island Shop")) {
            player.closeInventory();
            player.performCommand("island shop");
        }
        else if (stripped.contains("Visit Island")) {
            player.closeInventory();
            player.performCommand("island visit");
        }
        else if (stripped.contains("Island Settings")) {
            if (stripped.contains("§8") || name.contains("§8")) return;
            player.closeInventory();
            player.performCommand("island settings");
        }
        else if (stripped.contains("Island Members")) {
            player.closeInventory();
            player.performCommand("island members");
        }
        else if (stripped.contains("Invite Player")) {
            if (name.contains("§8")) return;
            player.closeInventory();
            player.performCommand("island invite");
        }
        else if (stripped.contains("Manage Roles")) {
            if (name.contains("§8")) return;
            player.closeInventory();
            player.performCommand("island roles");
        }
        else if (stripped.contains("Transfer Ownership")) {
            player.closeInventory();
            player.performCommand("island transfer");
        }
        else if (stripped.contains("Leave Island")) {
            player.closeInventory();
            player.performCommand("island leave");
        }
        else if (stripped.contains("Island Help")) {
            player.closeInventory();
            player.performCommand("island help");
        }
        else if (stripped.contains("Delete Island")) {
            player.closeInventory();
            player.performCommand("island delete");
        }
    }
    
    /**
     * Handles clicks in the Create Island GUI
     */
    private void handleCreateGUIClick(Player player, int slot, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return;
        }
        
        Component displayName = item.getItemMeta().displayName();
        if (displayName == null) {
            return;
        }
        
        String itemName = PlainTextComponentSerializer.plainText().serialize(displayName);
        
        // Determine which island type was clicked
        IslandType type = null;
        if (itemName.contains("Sky Island")) {
            type = IslandType.SKY;
        } else if (itemName.contains("Ocean Island")) {
            type = IslandType.OCEAN;
        } else if (itemName.contains("Forest Island")) {
            type = IslandType.FOREST;
        }
        
        if (type != null) {
            IslandCreateGUI.handleClick(player, type, islandManager);
        }
    }
    
    /**
     * Handles clicks in the Upgrade GUI
     */
    private void handleUpgradeGUIClick(Player player, int slot) {
        // Get the player's island ID (works for both owners and members)
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) {
                return;
            }
            
            // Handle back button first (doesn't need island data) - back [45] or help [53]
            if (slot == 45 || slot == 53) {
                // Back button - return to island menu
                org.bukkit.Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                    player.closeInventory();
                    IslandMenuGUI.open(player, islandManager);
                });
                return;
            }

            // For upgrade clicks, load the island
            // size [0,1,2,9,10,11], player_limit [3,4,5,12,13,14], redstone [6,7,8,15,16,17]
            // crop_growth [18,19,20,27,28,29], weather [24,25,26,33,34,35]
            java.util.Set<Integer> upgradeSlots = java.util.Set.of(
                0, 1, 2, 9, 10, 11,       // size
                3, 4, 5, 12, 13, 14,       // player_limit
                6, 7, 8, 15, 16, 17,       // redstone
                18, 19, 20, 27, 28, 29,    // crop_growth
                24, 25, 26, 33, 34, 35     // weather
            );
            if (upgradeSlots.contains(slot)) {
                islandManager.loadIsland(islandId).thenAccept(island -> {
                    if (island == null) {
                        return;
                    }
                    IslandUpgradeGUI.handleUpgradeClick(player, island, slot, islandManager);
                });
            }
        });
    }
    
    /**
     * Handles clicks in the Island Challenges menu
     */
    private void handleChallengesGUIClick(Player player, int slot) {
        ChallengeCategory category = null;

        // Map all region slots to categories (from slots.json island_challenges)
        java.util.Set<Integer> farmingSlots = java.util.Set.of(0, 1, 9, 10);
        java.util.Set<Integer> miningSlots = java.util.Set.of(2, 3, 11, 12);
        java.util.Set<Integer> combatSlots = java.util.Set.of(5, 6, 14, 15);
        java.util.Set<Integer> buildingSlots = java.util.Set.of(7, 8, 16, 17);
        java.util.Set<Integer> craftingSlots = java.util.Set.of(18, 19, 27, 28);
        java.util.Set<Integer> explorationSlots = java.util.Set.of(20, 21, 29, 30);
        java.util.Set<Integer> economySlots = java.util.Set.of(23, 24, 32, 33);
        java.util.Set<Integer> socialSlots = java.util.Set.of(25, 26, 34, 35);
        java.util.Set<Integer> progressionSlots = java.util.Set.of(36, 37, 45, 46);
        java.util.Set<Integer> specialSlots = java.util.Set.of(43, 44, 52, 53);

        if (farmingSlots.contains(slot)) category = ChallengeCategory.FARMING;
        else if (miningSlots.contains(slot)) category = ChallengeCategory.MINING;
        else if (combatSlots.contains(slot)) category = ChallengeCategory.COMBAT;
        else if (buildingSlots.contains(slot)) category = ChallengeCategory.BUILDING;
        else if (craftingSlots.contains(slot)) category = ChallengeCategory.CRAFTING;
        else if (explorationSlots.contains(slot)) category = ChallengeCategory.EXPLORATION;
        else if (economySlots.contains(slot)) category = ChallengeCategory.ECONOMY;
        else if (socialSlots.contains(slot)) category = ChallengeCategory.SOCIAL;
        else if (progressionSlots.contains(slot)) category = ChallengeCategory.PROGRESSION;
        else if (specialSlots.contains(slot)) category = ChallengeCategory.SPECIAL;
        else if (slot == 49) {
            // Back button
            org.bukkit.Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                player.closeInventory();
                IslandMenuGUI.open(player, islandManager);
            });
            return;
        } else {
            return;
        }
        
        if (category != null) {
            // Open the tree GUI for this category
            ChallengeCategoryTreeGUI.openChallengeTreeGUI(player, category, challengeManager, islandManager);
        }
    }
    
    /**
     * Handles clicks in the Challenge Tree GUI
     */
    private void handleTreeGUIClick(Player player, int slot) {
        ChallengeCategory category = ChallengeCategoryTreeGUI.getPlayerCategory(player);
        if (category == null) return;

        TreeGridPosition currentPos = ChallengeCategoryTreeGUI.getPlayerViewPosition(player);
        if (currentPos == null) {
            currentPos = new TreeGridPosition(0, 0);
        }

        // Navigation buttons (vertical only) - pan_up [17], pan_down [35]
        if (slot == 17) {
            ChallengeCategoryTreeGUI.openChallengeTreeAtPosition(player, category,
                currentPos.getX(), currentPos.getY() + 1, challengeManager, islandManager);
        } else if (slot == 35) {
            ChallengeCategoryTreeGUI.openChallengeTreeAtPosition(player, category,
                currentPos.getX(), currentPos.getY() - 1, challengeManager, islandManager);
        } else if (slot == 45) {
            ChallengeCategoryTreeGUI.clearPlayerViewPosition(player);
            IslandChallengesGUI.open(player, islandManager, challengeManager);
        }
        else if (slot >= 9 && slot <= 44) {
            player.sendMessage(Component.text("§7Challenge clicked at slot " + slot));
        }
    }
}
