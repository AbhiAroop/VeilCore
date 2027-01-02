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
import com.server.islands.data.IslandType;
import com.server.islands.managers.IslandManager;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * GUI for creating/purchasing a new island.
 * Shows 3 island types with costs and descriptions.
 */
public class IslandCreateGUI {
    
    private static final String GUI_TITLE = "§6§l✦ §e§lCreate Island §6§l✦";
    
    /**
     * Opens the island creation GUI for a player
     */
    public static void open(Player player, IslandManager islandManager) {
        // Check if player already has an island
        islandManager.getIslandByOwner(player.getUniqueId()).thenAccept(existingIsland -> {
            if (existingIsland != null) {
                player.sendMessage(Component.text("✗ ", NamedTextColor.RED, TextDecoration.BOLD)
                    .append(Component.text("You already have an island!", NamedTextColor.RED)));
                return;
            }
            
            // Open GUI on main thread
            Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                Inventory gui = GUIItems.create(GUIType.ISLAND_CREATE);
                
                // Get player's currency
                PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
                int playerUnits = (profile != null) ? profile.getUnits() : 0;
                
                // SKY Island - region: type_sky [0,1,2,9,10,11,18,19,20]
                ItemStack skyItem = createIslandItem(IslandType.SKY, playerUnits);
                for (int s : new int[]{0, 1, 2, 9, 10, 11, 18, 19, 20}) gui.setItem(s, skyItem);

                // OCEAN Island - region: type_ocean [3,4,5,12,13,14,21,22,23]
                ItemStack oceanItem = createIslandItem(IslandType.OCEAN, playerUnits);
                for (int s : new int[]{3, 4, 5, 12, 13, 14, 21, 22, 23}) gui.setItem(s, oceanItem);

                // FOREST Island - region: type_forest [6,7,8,15,16,17,24,25,26]
                ItemStack forestItem = createIslandItem(IslandType.FOREST, playerUnits);
                for (int s : new int[]{6, 7, 8, 15, 16, 17, 24, 25, 26}) gui.setItem(s, forestItem);

                // Balance info - region: balance [28,29,30,31,32,33,34]
                ItemStack balanceItem = createInfoItem(playerUnits);
                for (int s : new int[]{28, 29, 30, 31, 32, 33, 34}) gui.setItem(s, balanceItem);
                
                // Fill empty slots with glass panes
                fillEmptySlots(gui);
                
                player.openInventory(gui);
            });
        });
    }
    
    /**
     * Creates an island type item for the GUI
     */
    private static ItemStack createIslandItem(IslandType type, int playerUnits) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        // Title
        meta.displayName(Component.text(type.getDisplayName(), getTypeColor(type), TextDecoration.BOLD));
        
        // Lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text(type.getDescription(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Cost: ", NamedTextColor.YELLOW)
            .append(Component.text(formatNumber(type.getCost()) + " Units", NamedTextColor.GOLD, TextDecoration.BOLD)));
        lore.add(Component.empty());
        
        // Can afford?
        if (playerUnits >= type.getCost()) {
            lore.add(Component.text("✓ Click to purchase!", NamedTextColor.GREEN, TextDecoration.BOLD));
        } else {
            lore.add(Component.text("✗ Not enough units!", NamedTextColor.RED, TextDecoration.BOLD));
            lore.add(Component.text("Need: " + formatNumber(type.getCost() - playerUnits) + " more", NamedTextColor.DARK_RED));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Creates the info item at the bottom
     */
    private static ItemStack createInfoItem(int playerUnits) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        meta.displayName(Component.text("ℹ Your Currency", NamedTextColor.AQUA, TextDecoration.BOLD));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Balance: ", NamedTextColor.GRAY)
            .append(Component.text(formatNumber(playerUnits) + " Units", NamedTextColor.GOLD, TextDecoration.BOLD)));
        lore.add(Component.empty());
        lore.add(Component.text("Choose an island type above!", NamedTextColor.YELLOW));
        
        meta.lore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Fills empty slots with gray glass panes
     */
    private static void fillEmptySlots(Inventory gui) {
        GUIItems.fillEmpty(gui);
    }
    
    /**
     * Handles clicking on an island type
     */
    public static void handleClick(Player player, IslandType type, IslandManager islandManager) {
        player.closeInventory();
        
        player.sendMessage(Component.text("Preparing your island...", NamedTextColor.YELLOW));
        islandManager.createIsland(player, type).thenAccept(island -> {
            if (!player.isOnline()) return;
            if (island == null) {
                player.sendMessage(Component.text(
                        "Could not create an island. Check your balance and whether you already have an island, or try again shortly.",
                        NamedTextColor.RED));
                return;
            }
            player.sendMessage(Component.text("Your " + type.getDisplayName() + " is ready!", NamedTextColor.GREEN));
            islandManager.teleportToIsland(player, island).thenAccept(success -> {
                if (!player.isOnline()) return;
                player.sendMessage(success
                        ? Component.text("Welcome to your new island!", NamedTextColor.GREEN)
                        : Component.text("Your island is saved. Try /island home to travel there.", NamedTextColor.RED));
            });
        });
    }
    
    /**
     * Gets the color for an island type
     */
    private static NamedTextColor getTypeColor(IslandType type) {
        switch (type) {
            case SKY:
                return NamedTextColor.AQUA;
            case OCEAN:
                return NamedTextColor.BLUE;
            case FOREST:
                return NamedTextColor.GREEN;
            default:
                return NamedTextColor.WHITE;
        }
    }
    
    /**
     * Formats a number with commas
     */
    private static String formatNumber(int number) {
        return String.format("%,d", number);
    }
}
