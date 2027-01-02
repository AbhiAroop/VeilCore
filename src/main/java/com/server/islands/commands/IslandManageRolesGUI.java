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
 * GUI for managing island roles (promote/demote/kick)
 */
public class IslandManageRolesGUI {

    private static final int[] HEAD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int MEMBERS_PER_PAGE = HEAD_SLOTS.length;

    public static void open(Player player, IslandManager islandManager) {
        open(player, islandManager, 1);
    }

    public static void open(Player player, IslandManager islandManager, int page) {
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) return;

            // Check if player has permission to manage roles (ADMIN+)
            islandManager.getMemberRole(islandId, player.getUniqueId()).thenAccept(role -> {
                if (role == null || !role.hasPermission(IslandMember.IslandRole.ADMIN)) {
                    player.sendMessage(Component.text("✗ ", net.kyori.adventure.text.format.NamedTextColor.RED, net.kyori.adventure.text.format.TextDecoration.BOLD)
                        .append(Component.text("You need to be at least an Admin to manage roles!", net.kyori.adventure.text.format.NamedTextColor.RED)));
                    return;
                }

                islandManager.getMembers(islandId).thenAccept(members -> {
                    Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                        Inventory gui = GUIItems.create(GUIType.ISLAND_ROLES);

                        // Filter out owner
                        List<IslandMember> manageable = new ArrayList<>();
                        for (IslandMember member : members) {
                            if (member.getRole() != IslandMember.IslandRole.OWNER) {
                                manageable.add(member);
                            }
                        }

                        int totalPages = Math.max(1, (int) Math.ceil((double) manageable.size() / MEMBERS_PER_PAGE));
                        int currentPage = Math.max(1, Math.min(page, totalPages));
                        int startIndex = (currentPage - 1) * MEMBERS_PER_PAGE;
                        int endIndex = Math.min(startIndex + MEMBERS_PER_PAGE, manageable.size());

                        int slotIdx = 0;
                        for (int i = startIndex; i < endIndex; i++) {
                            IslandMember member = manageable.get(i);

                            String playerName = Bukkit.getOfflinePlayer(member.getPlayerUuid()).getName();
                            if (playerName == null) playerName = "Unknown";

                            ItemStack skull = new ItemStack(Material.PAPER);
                            ItemMeta meta = skull.getItemMeta();
                            meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

                            String roleColor = getRoleColor(member.getRole());
                            meta.displayName(Component.text(roleColor + "§l" + playerName)
                                .decoration(TextDecoration.ITALIC, false));

                            List<Component> lore = new ArrayList<>();
                            lore.add(Component.text("§7Current Role: " + roleColor + member.getRole().getDisplayName())
                                .decoration(TextDecoration.ITALIC, false));
                            lore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                            lore.add(Component.text("§eLeft-Click §7to promote").decoration(TextDecoration.ITALIC, false));
                            lore.add(Component.text("§eRight-Click §7to demote").decoration(TextDecoration.ITALIC, false));
                            lore.add(Component.text("§eShift+Right-Click §7to kick").decoration(TextDecoration.ITALIC, false));

                            meta.lore(lore);
                            skull.setItemMeta(meta);

                            gui.setItem(HEAD_SLOTS[slotIdx], skull);
                            slotIdx++;
                        }

                        // Header - region: header [4]
                        gui.setItem(4, createHeaderItem(manageable.size(), currentPage, totalPages));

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

                        fillEmpty(gui);
                        player.openInventory(gui);
                    });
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

    private static ItemStack createHeaderItem(int memberCount, int currentPage, int totalPages) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("§c§lManage Roles").decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("§7Manageable Members: §e" + memberCount).decoration(TextDecoration.ITALIC, false));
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
        lore.add(Component.text("§7Left-Click to promote").decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7Right-Click to demote").decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7Shift+Right-Click to kick").decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static void fillEmpty(Inventory gui) {
        GUIItems.applyBorder(gui, "cyan");
        GUIItems.fillEmpty(gui);
    }
}
