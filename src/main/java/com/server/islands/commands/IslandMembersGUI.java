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
import com.server.islands.data.IslandMember;
import com.server.islands.managers.IslandManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * GUI for viewing island members
 */
public class IslandMembersGUI {

    private static final String GUI_TITLE = "👥 Island Members";
    private static final int[] HEAD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int MEMBERS_PER_PAGE = HEAD_SLOTS.length;

    public static void open(Player player, IslandManager islandManager) {
        open(player, islandManager, 1);
    }

    public static void open(Player player, IslandManager islandManager, int page) {
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) {
                player.sendMessage(Component.text("§c✗ You don't have an island!"));
                return;
            }

            islandManager.getMembers(islandId).thenAccept(members -> {
                Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                    Inventory gui = GUIItems.create(GUIType.ISLAND_MEMBERS);

                    int totalPages = Math.max(1, (int) Math.ceil((double) members.size() / MEMBERS_PER_PAGE));
                    int currentPage = Math.max(1, Math.min(page, totalPages));
                    int startIndex = (currentPage - 1) * MEMBERS_PER_PAGE;
                    int endIndex = Math.min(startIndex + MEMBERS_PER_PAGE, members.size());

                    int slotIdx = 0;
                    for (int i = startIndex; i < endIndex; i++) {
                        IslandMember member = members.get(i);

                        String playerName = Bukkit.getOfflinePlayer(member.getPlayerUuid()).getName();
                        if (playerName == null) playerName = "Unknown";

                        ItemStack skull = new ItemStack(Material.PAPER);
                        ItemMeta meta = skull.getItemMeta();

                        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
                        String roleColor = getRoleColor(member.getRole());
                        meta.displayName(Component.text(roleColor + "§l" + playerName)
                            .decoration(TextDecoration.ITALIC, false));

                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("§7Role: " + roleColor + member.getRole().getDisplayName())
                            .decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("§7Joined: §e" + formatTimestamp(member.getAddedAt()))
                            .decoration(TextDecoration.ITALIC, false));

                        if (Bukkit.getOfflinePlayer(member.getPlayerUuid()).isOnline()) {
                            lore.add(Component.text("§a● Online").decoration(TextDecoration.ITALIC, false));
                        } else {
                            lore.add(Component.text("§8● Offline").decoration(TextDecoration.ITALIC, false));
                        }

                        meta.lore(lore);
                        skull.setItemMeta(meta);

                        gui.setItem(HEAD_SLOTS[slotIdx], skull);
                        slotIdx++;
                    }

                    // Header - region: header [4]
                    gui.setItem(4, createHeaderItem(members.size(), currentPage, totalPages));

                    // Back button - region: back [45]
                    gui.setItem(45, createBackButton());

                    // Prev button - region: prev [48]
                    if (currentPage > 1) {
                        gui.setItem(48, createPrevButton(currentPage));
                    }

                    // Next button - region: next [50]
                    if (currentPage < totalPages) {
                        gui.setItem(50, createNextButton(currentPage));
                    }

                    // Help - region: help [53]
                    gui.setItem(53, createHelpButton());

                    // Decoration
                    fillEmpty(gui);

                    player.openInventory(gui);
                });
            });
        });
    }
    
    private static String getRoleColor(IslandMember.IslandRole role) {
        switch (role) {
            case OWNER: return "§6";
            case CO_OWNER: return "§e";
            case ADMIN: return "§c";
            case MOD: return "§9";
            case MEMBER: return "§a";
            default: return "§7";
        }
    }
    
    private static String formatTimestamp(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        long days = diff / (24 * 60 * 60 * 1000);
        if (days > 0) return days + "d ago";
        long hours = diff / (60 * 60 * 1000);
        if (hours > 0) return hours + "h ago";
        long minutes = diff / (60 * 1000);
        return minutes + "m ago";
    }
    
    private static ItemStack createMenuItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text(name).decoration(TextDecoration.ITALIC, false));

        List<Component> loreList = new ArrayList<>();
        for (String line : lore) {
            loreList.add(Component.text(line).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(loreList);

        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createHeaderItem(int memberCount, int currentPage, int totalPages) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("§b§lIsland Members").decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("§7Total Members: §e" + memberCount).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7Page: §e" + currentPage + "§7/§e" + totalPages).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createBackButton() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("❌ Back", net.kyori.adventure.text.format.NamedTextColor.RED, net.kyori.adventure.text.format.TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Return to island menu", net.kyori.adventure.text.format.NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createPrevButton(int currentPage) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("← Previous Page", net.kyori.adventure.text.format.NamedTextColor.YELLOW)
            .decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7Page " + (currentPage - 1)).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createNextButton(int currentPage) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("Next Page →", net.kyori.adventure.text.format.NamedTextColor.YELLOW)
            .decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7Page " + (currentPage + 1)).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createHelpButton() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("§e§lHelp").decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("§7View your island members").decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7and their roles.").decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static void fillEmpty(Inventory gui) {
        GUIItems.applyBorder(gui, "cyan");
        GUIItems.fillEmpty(gui);
    }
}
