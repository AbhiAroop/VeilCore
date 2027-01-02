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
 * GUI for transferring island ownership
 */
public class IslandTransferGUI {

    private static final int[] HEAD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int MEMBERS_PER_PAGE = HEAD_SLOTS.length;

    public static void open(Player player, IslandManager islandManager) {
        open(player, islandManager, 1);
    }

    public static void open(Player player, IslandManager islandManager, int page) {
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) return;

            islandManager.getMembers(islandId).thenAccept(members -> {
                Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                    Inventory gui = GUIItems.create(GUIType.ISLAND_TRANSFER);

                    // Filter out owner
                    List<IslandMember> transferable = new ArrayList<>();
                    for (IslandMember member : members) {
                        if (member.getRole() != IslandMember.IslandRole.OWNER) {
                            transferable.add(member);
                        }
                    }

                    int totalPages = Math.max(1, (int) Math.ceil((double) transferable.size() / MEMBERS_PER_PAGE));
                    int currentPage = Math.max(1, Math.min(page, totalPages));
                    int startIndex = (currentPage - 1) * MEMBERS_PER_PAGE;
                    int endIndex = Math.min(startIndex + MEMBERS_PER_PAGE, transferable.size());

                    int slotIdx = 0;
                    for (int i = startIndex; i < endIndex; i++) {
                        IslandMember member = transferable.get(i);

                        String playerName = Bukkit.getOfflinePlayer(member.getPlayerUuid()).getName();
                        if (playerName == null) playerName = "Unknown";

                        ItemStack skull = new ItemStack(Material.PAPER);
                        ItemMeta meta = skull.getItemMeta();
                        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

                        meta.displayName(Component.text("§6§l" + playerName)
                            .decoration(TextDecoration.ITALIC, false));

                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("§7Current Role: §e" + member.getRole().getDisplayName())
                            .decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("§7Transfer ownership to this player").decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("§7You will become Co-Owner").decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                        lore.add(Component.text("§eClick to transfer!").decoration(TextDecoration.ITALIC, false));

                        meta.lore(lore);
                        skull.setItemMeta(meta);

                        gui.setItem(HEAD_SLOTS[slotIdx], skull);
                        slotIdx++;
                    }

                    // Header - region: header [4]
                    ItemStack warning = new ItemStack(Material.PAPER);
                    ItemMeta warningMeta = warning.getItemMeta();
                    warningMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
                    warningMeta.displayName(Component.text("§6§lOwnership Transfer")
                        .decoration(TextDecoration.ITALIC, false));
                    List<Component> warningLore = new ArrayList<>();
                    warningLore.add(Component.text("§7Select a member to transfer").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("§7your island ownership to.").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("§eYou will become Co-Owner").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("§eand can then leave the island").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
                    warningLore.add(Component.text("§7Page: §e" + currentPage + "§7/§e" + totalPages).decoration(TextDecoration.ITALIC, false));
                    warningMeta.lore(warningLore);
                    warning.setItemMeta(warningMeta);
                    gui.setItem(4, warning);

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
        lore.add(Component.text("§7Click a member to transfer").decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7island ownership to them.").decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("§7You will become Co-Owner.").decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static void fillEmpty(Inventory gui) {
        GUIItems.applyBorder(gui, "cyan");
        GUIItems.fillEmpty(gui);
    }
}
