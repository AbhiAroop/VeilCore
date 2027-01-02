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
 * Confirmation GUI for leaving island
 */
public class IslandLeaveConfirmGUI {
    
    public static void open(Player player, IslandManager islandManager) {
        Inventory gui = GUIItems.create(GUIType.ISLAND_LEAVE);
        
        // Confirm button - region: confirm [0,1,2,9,10,11,18,19,20]
        ItemStack confirm = new ItemStack(Material.PAPER);
        ItemMeta confirmMeta = confirm.getItemMeta();
        confirmMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        confirmMeta.displayName(net.kyori.adventure.text.Component.text("§a§lCONFIRM LEAVE").decoration(TextDecoration.ITALIC, false));
        List<Component> confirmLore = new ArrayList<>();
        confirmLore.add(Component.text("§7Click to leave your island").decoration(TextDecoration.ITALIC, false));
        confirmLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
        confirmLore.add(Component.text("§cThis cannot be undone!").decoration(TextDecoration.ITALIC, false));
        confirmMeta.lore(confirmLore);
        confirm.setItemMeta(confirmMeta);
        for (int s : new int[]{0, 1, 2, 9, 10, 11, 18, 19, 20}) gui.setItem(s, confirm);

        // Cancel button - region: cancel [6,7,8,15,16,17,24,25,26]
        ItemStack cancel = new ItemStack(Material.PAPER);
        ItemMeta cancelMeta = cancel.getItemMeta();
        cancelMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        cancelMeta.displayName(net.kyori.adventure.text.Component.text("§c§lCANCEL").decoration(TextDecoration.ITALIC, false));
        List<Component> cancelLore = new ArrayList<>();
        cancelLore.add(Component.text("§7Return to island menu").decoration(TextDecoration.ITALIC, false));
        cancelMeta.lore(cancelLore);
        cancel.setItemMeta(cancelMeta);
        for (int s : new int[]{6, 7, 8, 15, 16, 17, 24, 25, 26}) gui.setItem(s, cancel);
        
        // Warning sign
        ItemStack warning = new ItemStack(Material.PAPER);
        ItemMeta warningMeta = warning.getItemMeta();
        warningMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        warningMeta.displayName(Component.text("§c§lWARNING").decoration(TextDecoration.ITALIC, false));
        List<Component> warningLore = new ArrayList<>();
        warningLore.add(Component.text("§7You are about to leave").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§7your current island!").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§eYou can create or join").decoration(TextDecoration.ITALIC, false));
        warningLore.add(Component.text("§eanother island afterwards.").decoration(TextDecoration.ITALIC, false));
        warningMeta.lore(warningLore);
        warning.setItemMeta(warningMeta);
        gui.setItem(13, warning);
        
        fillEmpty(gui);
        player.openInventory(gui);
    }
    
    private static void fillEmpty(Inventory gui) {
        GUIItems.applyBorder(gui, "gold");
        GUIItems.fillEmpty(gui);
    }
}
