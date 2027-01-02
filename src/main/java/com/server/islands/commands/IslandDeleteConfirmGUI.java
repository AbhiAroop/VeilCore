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
import com.server.islands.managers.IslandManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Confirmation GUI for deleting island
 */
public class IslandDeleteConfirmGUI {
    
    public static void open(Player player, IslandManager islandManager) {
        Inventory gui = GUIItems.create(GUIType.ISLAND_DELETE);
        
        // Confirm button - region: confirm [0,1,2,9,10,11,18,19,20]
        ItemStack confirm = new ItemStack(Material.PAPER);
        ItemMeta confirmMeta = confirm.getItemMeta();
        confirmMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        confirmMeta.displayName(Component.text("§4§lCONFIRM DELETE").decoration(TextDecoration.ITALIC, false));
        List<Component> confirmLore = new ArrayList<>();
        confirmLore.add(Component.text("§7Permanently delete your island").decoration(TextDecoration.ITALIC, false));
        confirmLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
        confirmLore.add(Component.text("§c⚠ THIS CANNOT BE UNDONE!").decoration(TextDecoration.ITALIC, false));
        confirmLore.add(Component.text("§cAll members will be removed!").decoration(TextDecoration.ITALIC, false));
        confirmMeta.lore(confirmLore);
        confirm.setItemMeta(confirmMeta);
        for (int s : new int[]{0, 1, 2, 9, 10, 11, 18, 19, 20}) gui.setItem(s, confirm);

        // Cancel button - region: cancel [6,7,8,15,16,17,24,25,26]
        ItemStack cancel = new ItemStack(Material.PAPER);
        ItemMeta cancelMeta = cancel.getItemMeta();
        cancelMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        cancelMeta.displayName(net.kyori.adventure.text.Component.text("§a§lCANCEL").decoration(TextDecoration.ITALIC, false));
        List<Component> cancelLore = new ArrayList<>();
        cancelLore.add(Component.text("§7Return to island menu").decoration(TextDecoration.ITALIC, false));
        cancelLore.add(Component.text("§7Keep your island safe").decoration(TextDecoration.ITALIC, false));
        cancelMeta.lore(cancelLore);
        cancel.setItemMeta(cancelMeta);
        for (int s : new int[]{6, 7, 8, 15, 16, 17, 24, 25, 26}) gui.setItem(s, cancel);
        
        // Warning
        ItemStack warning = new ItemStack(Material.PAPER);
        ItemMeta warningMeta = warning.getItemMeta();
        warningMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        warningMeta.displayName(Component.text("§4§lDANGER!").decoration(TextDecoration.ITALIC, false));
        List<Component> warningLore = new ArrayList<>();
        warningLore.add(Component.text("§cDeleting your island will:").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§7• Remove all blocks").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§7• Kick all members").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§7• Delete all progress").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§4This is PERMANENT!").decoration(TextDecoration.ITALIC, false));
        warningMeta.lore(warningLore);
        warning.setItemMeta(warningMeta);
        gui.setItem(13, warning);
        
        fillEmpty(gui);
        player.openInventory(gui);
    }
    
    private static void fillEmpty(Inventory gui) {
        GUIItems.applyBorder(gui);
        GUIItems.fillEmpty(gui);
    }
}
