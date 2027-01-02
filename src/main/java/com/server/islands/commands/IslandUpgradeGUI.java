package com.server.islands.commands;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.server.gui.GUIItems;
import com.server.gui.GUIHolder.GUIType;
import com.server.islands.data.PlayerIsland;
import com.server.islands.managers.IslandManager;
import com.server.islands.managers.IslandUpgradeManager;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * GUI for upgrading islands.
 * Shows all 5 upgrade types with current levels and costs.
 */
public class IslandUpgradeGUI {
    
    private static final String GUI_TITLE = "§6§l⚒ §e§lIsland Upgrades §6§l⚒";
    
    /**
     * Opens the island upgrade GUI for a player
     */
    public static void open(Player player, PlayerIsland island, IslandManager islandManager) {
        Inventory gui = GUIItems.create(GUIType.ISLAND_UPGRADES);
        
        IslandUpgradeManager upgradeManager = islandManager.getUpgradeManager();
        
        // Get player's currency
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        int playerUnits = (profile != null) ? profile.getUnits() : 0;
        int islandTokens = island.getIslandTokens();
        
        // Add cyan borders first
        addBorders(gui);
        
        // Size Upgrade - region: size [0,1,2,9,10,11]
        ItemStack sizeItem = createSizeUpgradeItem(island, playerUnits, islandTokens);
        for (int s : new int[]{0, 1, 2, 9, 10, 11}) gui.setItem(s, sizeItem);

        // Player Limit Upgrade - region: player_limit [3,4,5,12,13,14]
        ItemStack playerLimitItem = createPlayerLimitUpgradeItem(island, playerUnits, islandTokens);
        for (int s : new int[]{3, 4, 5, 12, 13, 14}) gui.setItem(s, playerLimitItem);

        // Redstone Limit Upgrade - region: redstone [6,7,8,15,16,17]
        ItemStack redstoneItem = createRedstoneLimitUpgradeItem(island, playerUnits, islandTokens);
        for (int s : new int[]{6, 7, 8, 15, 16, 17}) gui.setItem(s, redstoneItem);

        // Crop Growth Upgrade - region: crop_growth [18,19,20,27,28,29]
        ItemStack cropItem = createCropGrowthUpgradeItem(island, playerUnits, islandTokens);
        for (int s : new int[]{18, 19, 20, 27, 28, 29}) gui.setItem(s, cropItem);

        // Weather Control - region: weather [24,25,26,33,34,35]
        ItemStack weatherItem = createWeatherControlItem(island, playerUnits, islandTokens);
        for (int s : new int[]{24, 25, 26, 33, 34, 35}) gui.setItem(s, weatherItem);

        // Currency Info - region: balance_units [37,38,39] + balance_tokens [41,42,43]
        ItemStack currencyItem = createCurrencyInfoItem(playerUnits, islandTokens);
        for (int s : new int[]{37, 38, 39, 41, 42, 43}) gui.setItem(s, currencyItem);

        // Back button - region: back [45]
        gui.setItem(45, createBackButton());

        // Help - region: help [53]
        gui.setItem(53, createBackButton());
        
        // Fill empty slots
        fillEmptySlots(gui);
        
        player.openInventory(gui);
    }
    
    /**
     * Calculate island token cost for an upgrade based on level
     * Tokens scale with level to match challenge rewards progression
     * Lower costs for early game to encourage progression
     */
    private static int calculateTokenCost(String upgradeType, int currentLevel) {
        switch (upgradeType.toLowerCase()) {
            case "size":
                // Size: 1-1-2-3-5-8-10-15-20-30-40-50+ tokens (progressive, low early game)
                if (currentLevel < 3) return 1;
                if (currentLevel < 5) return 2;
                if (currentLevel < 10) return 3;
                if (currentLevel < 15) return 5;
                if (currentLevel < 25) return 8;
                if (currentLevel < 40) return 10;
                if (currentLevel < 60) return 15;
                if (currentLevel < 80) return 20;
                if (currentLevel < 120) return 30;
                if (currentLevel < 180) return 40;
                return 50;
            case "player_limit":
                // Player limit: 5-10-20-30-50 tokens (5 levels, more affordable)
                return 5 + (currentLevel * 5);
            case "redstone":
                // Redstone: 3-8-15-25-40 tokens (5 levels, affordable early)
                return 3 + (currentLevel * 5);
            case "crop_growth":
                // Crop growth: 5-12-20-30-45 tokens (5 levels)
                return 5 + (currentLevel * 7);
            case "weather":
                // Weather control: 50 tokens (unlock, reduced from 100)
                return 50;
            default:
                return 5;
        }
    }
    
    private static ItemStack createSizeUpgradeItem(PlayerIsland island, int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        int currentLevel = island.getSizeLevel();
        int currentSize = island.getCurrentSize();
        int maxLevel = island.getMaxSizeLevel();
        int nextUnitCost = island.getSizeUpgradeCost();
        int nextTokenCost = calculateTokenCost("size", currentLevel);
        
        meta.displayName(Component.text("🗺 Island Size", NamedTextColor.GOLD, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Current Size: ", NamedTextColor.GRAY)
            .append(Component.text(currentSize + "x" + currentSize, NamedTextColor.WHITE, TextDecoration.BOLD)));
        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
            .append(Component.text(currentLevel + "/" + maxLevel, NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        
        if (currentLevel < maxLevel) {
            int nextSize = island.getNextSize();
            lore.add(Component.text("Next: ", NamedTextColor.GREEN)
                .append(Component.text(nextSize + "x" + nextSize, NamedTextColor.WHITE))
                .append(Component.text(" (+" + (nextSize - currentSize) + " blocks)", NamedTextColor.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.text("━━━ Cost ━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
                .append(Component.text(formatNumber(nextUnitCost) + " Units", 
                    playerUnits >= nextUnitCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
                .append(Component.text(nextTokenCost + " Island Tokens", 
                    islandTokens >= nextTokenCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.empty());
            lore.add(Component.text("Expands the border on all sides.", NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            
            if (playerUnits >= nextUnitCost && islandTokens >= nextTokenCost) {
                lore.add(Component.text("✓ Click to upgrade!", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                if (playerUnits < nextUnitCost) {
                    lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED));
                }
                if (islandTokens < nextTokenCost) {
                    lore.add(Component.text("✗ Not enough tokens!", NamedTextColor.RED));
                }
            }
        } else {
            lore.add(Component.text("✓ MAX LEVEL (500x500)", NamedTextColor.GREEN, TextDecoration.BOLD));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createPlayerLimitUpgradeItem(PlayerIsland island, int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        int currentLevel = island.getPlayerLimitLevel();
        int currentLimit = island.getCurrentPlayerLimit();
        int nextUnitCost = island.getPlayerLimitUpgradeCost();
        int nextTokenCost = calculateTokenCost("player_limit", currentLevel);
        
        meta.displayName(Component.text("👥 Player Limit", NamedTextColor.AQUA, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Current Limit: ", NamedTextColor.GRAY)
            .append(Component.text(currentLimit + " players", NamedTextColor.WHITE, TextDecoration.BOLD)));
        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
            .append(Component.text(currentLevel + "/5", NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        
        if (currentLevel < 5) {
            int nextLimit = getNextPlayerLimit(currentLevel);
            lore.add(Component.text("Next: ", NamedTextColor.GREEN)
                .append(Component.text(nextLimit + " players", NamedTextColor.WHITE)));
            lore.add(Component.empty());
            lore.add(Component.text("━━━ Cost ━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
                .append(Component.text(formatNumber(nextUnitCost) + " Units", 
                    playerUnits >= nextUnitCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
                .append(Component.text(nextTokenCost + " Island Tokens", 
                    islandTokens >= nextTokenCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.empty());
            
            if (playerUnits >= nextUnitCost && islandTokens >= nextTokenCost) {
                lore.add(Component.text("✓ Click to upgrade!", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                if (playerUnits < nextUnitCost) {
                    lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED));
                }
                if (islandTokens < nextTokenCost) {
                    lore.add(Component.text("✗ Not enough tokens!", NamedTextColor.RED));
                }
            }
        } else {
            lore.add(Component.text("✓ MAX LEVEL", NamedTextColor.GREEN, TextDecoration.BOLD));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createRedstoneLimitUpgradeItem(PlayerIsland island, int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        int currentLevel = island.getRedstoneLimitLevel();
        int currentLimit = island.getCurrentRedstoneLimit();
        int maxLevel = island.getMaxRedstoneLevel();
        int nextCost = island.getRedstoneLimitUpgradeCost();
        
        meta.displayName(Component.text("⚡ Redstone Limit", NamedTextColor.RED, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Current Limit: ", NamedTextColor.GRAY)
            .append(Component.text(currentLimit + " items", NamedTextColor.WHITE, TextDecoration.BOLD)));
        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
            .append(Component.text(currentLevel + "/" + maxLevel, NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        
        if (currentLevel < maxLevel) {
            int nextLimit = island.getNextRedstoneLimit();
            int nextTokenCost = calculateTokenCost("redstone", currentLevel);
            lore.add(Component.text("Next: ", NamedTextColor.GREEN)
                .append(Component.text(nextLimit + " items", NamedTextColor.WHITE))
                .append(Component.text(" (+5)", NamedTextColor.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.text("━━━ Cost ━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
                .append(Component.text(formatNumber(nextCost) + " Units", 
                    playerUnits >= nextCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
                .append(Component.text(nextTokenCost + " Island Tokens", 
                    islandTokens >= nextTokenCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.empty());
            lore.add(Component.text("Tracks redstone dust, torches,", NamedTextColor.DARK_GRAY));
            lore.add(Component.text("repeaters, comparators, etc.", NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            
            if (playerUnits >= nextCost && islandTokens >= nextTokenCost) {
                lore.add(Component.text("✓ Click to upgrade!", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                if (playerUnits < nextCost) {
                    lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED));
                }
                if (islandTokens < nextTokenCost) {
                    lore.add(Component.text("✗ Not enough tokens!", NamedTextColor.RED));
                }
            }
        } else {
            lore.add(Component.text("✓ MAX LEVEL (100 items)", NamedTextColor.GREEN, TextDecoration.BOLD));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createCropGrowthUpgradeItem(PlayerIsland island, int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        int currentLevel = island.getCropGrowthLevel();
        double currentMultiplier = island.getCropGrowthMultiplier();
        int nextCost = island.getCropGrowthUpgradeCost();
        
        meta.displayName(Component.text("🌾 Crop Growth Speed", NamedTextColor.GREEN, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Current Speed: ", NamedTextColor.GRAY)
            .append(Component.text(currentMultiplier + "x", NamedTextColor.WHITE, TextDecoration.BOLD)));
        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
            .append(Component.text(currentLevel + "/4", NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        
        if (currentLevel < 4) {
            double nextMultiplier = getNextCropMultiplier(currentLevel);
            int nextTokenCost = calculateTokenCost("crop_growth", currentLevel);
            lore.add(Component.text("Next: ", NamedTextColor.GREEN)
                .append(Component.text(nextMultiplier + "x", NamedTextColor.WHITE)));
            lore.add(Component.empty());
            lore.add(Component.text("━━━ Cost ━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
                .append(Component.text(formatNumber(nextCost) + " Units", 
                    playerUnits >= nextCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
                .append(Component.text(nextTokenCost + " Island Tokens", 
                    islandTokens >= nextTokenCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.empty());
            
            if (playerUnits >= nextCost && islandTokens >= nextTokenCost) {
                lore.add(Component.text("✓ Click to upgrade!", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                if (playerUnits < nextCost) {
                    lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED));
                }
                if (islandTokens < nextTokenCost) {
                    lore.add(Component.text("✗ Not enough tokens!", NamedTextColor.RED));
                }
            }
        } else {
            lore.add(Component.text("✓ MAX LEVEL", NamedTextColor.GREEN, TextDecoration.BOLD));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createWeatherControlItem(PlayerIsland island, int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        boolean hasWeatherControl = island.hasWeatherControl();
        
        meta.displayName(Component.text("☀ Weather Control", NamedTextColor.YELLOW, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        
        if (hasWeatherControl) {
            lore.add(Component.text("Status: ", NamedTextColor.GRAY)
                .append(Component.text("ENABLED", NamedTextColor.GREEN, TextDecoration.BOLD)));
            lore.add(Component.empty());
            lore.add(Component.text("You can control the weather", NamedTextColor.GRAY));
            lore.add(Component.text("on your island!", NamedTextColor.GRAY));
        } else {
            int weatherTokenCost = calculateTokenCost("weather", 0);
            lore.add(Component.text("Status: ", NamedTextColor.GRAY)
                .append(Component.text("DISABLED", NamedTextColor.RED, TextDecoration.BOLD)));
            lore.add(Component.empty());
            lore.add(Component.text("Purchase to control weather", NamedTextColor.GRAY));
            lore.add(Component.text("on your island!", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("━━━ Cost ━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
                .append(Component.text("50,000 Units", 
                    playerUnits >= 50000 ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
                .append(Component.text(weatherTokenCost + " Island Tokens", 
                    islandTokens >= weatherTokenCost ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.empty());
            
            if (playerUnits >= 50000 && islandTokens >= weatherTokenCost) {
                lore.add(Component.text("✓ Click to purchase!", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                if (playerUnits < 50000) {
                    lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED));
                }
                if (islandTokens < weatherTokenCost) {
                    lore.add(Component.text("✗ Not enough tokens!", NamedTextColor.RED));
                }
            }
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createCurrencyInfoItem(int playerUnits, int islandTokens) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        meta.displayName(Component.text("💰 Your Balance", NamedTextColor.GOLD, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
        lore.add(Component.text("  ⛃ ", NamedTextColor.GOLD)
            .append(Component.text(formatNumber(playerUnits) + " Units", NamedTextColor.YELLOW, TextDecoration.BOLD)));
        lore.add(Component.text("  ⭐ ", NamedTextColor.AQUA)
            .append(Component.text(islandTokens + " Island Tokens", NamedTextColor.AQUA, TextDecoration.BOLD)));
        lore.add(Component.text("━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
        lore.add(Component.empty());
        lore.add(Component.text("All upgrades now require", NamedTextColor.GRAY));
        lore.add(Component.text("both Units and Island Tokens!", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Complete challenges to earn", NamedTextColor.YELLOW));
        lore.add(Component.text("Island Tokens!", NamedTextColor.YELLOW));
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static void fillEmptySlots(Inventory gui) {
        GUIItems.fillEmpty(gui);
    }
    
    /**
     * Adds cyan borders to the GUI
     */
    private static void addBorders(Inventory gui) {
        GUIItems.applyBorder(gui, "cyan");
    }
    
    /**
     * Creates the back button
     */
    private static ItemStack createBackButton() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("❌ Back", NamedTextColor.RED, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Return to island menu", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Handles clicking on an upgrade
     */
    public static void handleUpgradeClick(Player player, PlayerIsland island, int slot, IslandManager islandManager) {
        IslandUpgradeManager upgradeManager = islandManager.getUpgradeManager();
        
        // Determine which upgrade to perform based on region slots
        // Size region: [0,1,2,9,10,11]
        // Player limit region: [3,4,5,12,13,14]
        // Redstone region: [6,7,8,15,16,17]
        // Crop growth region: [18,19,20,27,28,29]
        // Weather region: [24,25,26,33,34,35]
        java.util.Set<Integer> sizeSlots = java.util.Set.of(0, 1, 2, 9, 10, 11);
        java.util.Set<Integer> playerLimitSlots = java.util.Set.of(3, 4, 5, 12, 13, 14);
        java.util.Set<Integer> redstoneSlots = java.util.Set.of(6, 7, 8, 15, 16, 17);
        java.util.Set<Integer> cropSlots = java.util.Set.of(18, 19, 20, 27, 28, 29);
        java.util.Set<Integer> weatherSlots = java.util.Set.of(24, 25, 26, 33, 34, 35);

        if (sizeSlots.contains(slot)) {
            upgradeManager.upgradeSizeLevel(player).thenAccept(result -> {
                handleUpgradeResult(player, island, result, islandManager);
            });
        } else if (playerLimitSlots.contains(slot)) {
            upgradeManager.upgradePlayerLimit(player).thenAccept(result -> {
                handleUpgradeResult(player, island, result, islandManager);
            });
        } else if (redstoneSlots.contains(slot)) {
            upgradeManager.upgradeRedstoneLimit(player).thenAccept(result -> {
                handleUpgradeResult(player, island, result, islandManager);
            });
        } else if (cropSlots.contains(slot)) {
            upgradeManager.upgradeCropGrowth(player).thenAccept(result -> {
                handleUpgradeResult(player, island, result, islandManager);
            });
        } else if (weatherSlots.contains(slot)) {
            upgradeManager.enableWeatherControl(player).thenAccept(result -> {
                handleUpgradeResult(player, island, result, islandManager);
            });
        }
    }
    
    /**
     * Handles the result of an upgrade operation.
     */
    private static void handleUpgradeResult(Player player, PlayerIsland island, IslandUpgradeManager.UpgradeResult result, IslandManager islandManager) {
        if (result.isSuccess()) {
            player.sendMessage(Component.text("✓ ", NamedTextColor.GREEN, TextDecoration.BOLD)
                .append(Component.text(result.getMessage(), NamedTextColor.GREEN)));
            // Reopen GUI with updated values on main thread
            Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                open(player, island, islandManager);
            });
        } else {
            player.sendMessage(Component.text("✗ ", NamedTextColor.RED, TextDecoration.BOLD)
                .append(Component.text(result.getMessage(), NamedTextColor.RED)));
        }
    }
    
    // Helper methods for calculating next values
    private static int getNextPlayerLimit(int currentLevel) {
        switch (currentLevel) {
            case 0: return 5;
            case 1: return 10;
            case 2: return 20;
            case 3: return 50;
            default: return 50;
        }
    }
    
    private static double getNextCropMultiplier(int currentLevel) {
        switch (currentLevel) {
            case 0: return 1.5;
            case 1: return 2.0;
            case 2: return 3.0;
            default: return 3.0;
        }
    }
    
    private static String formatNumber(int number) {
        return String.format("%,d", number);
    }
}

