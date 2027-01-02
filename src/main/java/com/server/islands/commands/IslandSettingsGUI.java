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

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * GUI for managing island settings
 */
public class IslandSettingsGUI {
    
    private static final String GUI_TITLE = "⚙ Island Settings";
    
    public static void open(Player player, IslandManager islandManager) {
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) {
                player.sendMessage(Component.text("✗ ", NamedTextColor.RED, TextDecoration.BOLD)
                    .append(Component.text("You don't have an island!", NamedTextColor.RED)));
                return;
            }
            
            // Check if player is owner or co-owner
            islandManager.getMemberRole(islandId, player.getUniqueId()).thenAccept(role -> {
                if (role == null || !role.hasPermission(com.server.islands.data.IslandMember.IslandRole.CO_OWNER)) {
                    player.sendMessage(Component.text("✗ ", NamedTextColor.RED, TextDecoration.BOLD)
                        .append(Component.text("Only the owner or co-owner can change island settings!", NamedTextColor.RED)));
                    return;
                }
                
                // Load island
                islandManager.loadIsland(islandId).thenAccept(island -> {
                    if (island == null) {
                        player.sendMessage(Component.text("✗ ", NamedTextColor.RED, TextDecoration.BOLD)
                            .append(Component.text("Failed to load island data!", NamedTextColor.RED)));
                        return;
                    }
                    
                    // Debug logging
                    islandManager.getPlugin().getLogger().info("[Island] [Settings GUI] Opening for player " + player.getName() + ", visitorsEnabled=" + island.isVisitorsEnabled() + ", pvpEnabled=" + island.isPvpEnabled());
                    
                    Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                        Inventory gui = GUIItems.create(GUIType.ISLAND_SETTINGS);
                        
                        // Add borders
                        addBorders(gui);
                        
                        // Island Name - region: rename [0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17]
                        ItemStack nameItem = createNameChangeItem(island);
                        for (int s : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17}) gui.setItem(s, nameItem);

                        // PVP Toggle - region: pvp [18,19,20,21,27,28,29,30,36,37,38,39]
                        ItemStack pvpItem = createPvPToggleItem(island);
                        for (int s : new int[]{18, 19, 20, 21, 27, 28, 29, 30, 36, 37, 38, 39}) gui.setItem(s, pvpItem);

                        // Visitor Access Toggle - region: visitors [23,24,25,26,32,33,34,35,41,42,43,44]
                        ItemStack visitorItem = createVisitorToggleItem(island);
                        for (int s : new int[]{23, 24, 25, 26, 32, 33, 34, 35, 41, 42, 43, 44}) gui.setItem(s, visitorItem);
                        islandManager.getPlugin().getLogger().info("[Island] [Settings GUI] Set visitor region to material=" + visitorItem.getType() + " for visitorsEnabled=" + island.isVisitorsEnabled());

                        // Back button - region: back [45]
                        gui.setItem(45, createBackButton());

                        // Help - region: help [53]
                        gui.setItem(53, createBackButton());
                        
                        // Fill empty slots
                        fillEmptySlots(gui);
                        
                        player.openInventory(gui);
                    });
                });
            });
        });
    }
    
    private static ItemStack createNameChangeItem(PlayerIsland island) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        meta.displayName(Component.text("✏ Change Island Name", NamedTextColor.GOLD, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7Current name: §f" + island.getIslandName()).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("§7Click to change your island's name", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7(Max 32 characters)", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("§e➤ Click to rename", NamedTextColor.YELLOW)
            .decoration(TextDecoration.ITALIC, false));
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createPvPToggleItem(PlayerIsland island) {
        boolean pvpEnabled = island.isPvpEnabled();

        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        String status = pvpEnabled ? "§a§lENABLED" : "§c§lDISABLED";
        meta.displayName(Component.text("⚔ Island PVP", NamedTextColor.GOLD, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7Status: " + status).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("§7When enabled, island members", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7can fight each other on the island", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        
        if (pvpEnabled) {
            lore.add(Component.text("§c✗ Click to DISABLE PVP", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        } else {
            lore.add(Component.text("§a✓ Click to ENABLE PVP", NamedTextColor.GREEN)
                .decoration(TextDecoration.ITALIC, false));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createVisitorToggleItem(PlayerIsland island) {
        boolean visitorsEnabled = island.isVisitorsEnabled();
        
        // Debug logging
        org.bukkit.Bukkit.getLogger().info("[Island] [Settings GUI] createVisitorToggleItem called with visitorsEnabled=" + visitorsEnabled);
        
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        
        String status = visitorsEnabled ? "§a§lALLOWED" : "§c§lBLOCKED";
        meta.displayName(Component.text("🚪 Visitor Access", NamedTextColor.GOLD, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7Status: " + status).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("§7When enabled, other players", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7can visit your island", NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        
        if (visitorsEnabled) {
            lore.add(Component.text("§c✗ Click to BLOCK visitors", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        } else {
            lore.add(Component.text("§a✓ Click to ALLOW visitors", NamedTextColor.GREEN)
                .decoration(TextDecoration.ITALIC, false));
        }
        
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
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
    
    private static void addBorders(Inventory gui) {
        GUIItems.applyBorder(gui, "cyan");
    }
    
    private static void fillEmptySlots(Inventory gui) {
        GUIItems.fillEmpty(gui);
    }
}
