package com.server.islands.commands;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;
import com.server.islands.managers.IslandManager;

/**
 * Listener for Island Info GUI interactions
 */
public class IslandInfoGUIListener implements Listener {
    
    private final IslandManager islandManager;
    
    public IslandInfoGUIListener(IslandManager islandManager) {
        this.islandManager = islandManager;
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        Inventory clickedInventory = event.getClickedInventory();
        if (clickedInventory == null) {
            return;
        }
        
        // Check if it's the Island Information GUI
        if (!GUIHolder.isType(event.getInventory(), GUIType.ISLAND_INFO)) {
            return;
        }
        
        event.setCancelled(true);
        
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= clickedInventory.getSize()) {
            return;
        }
        
        ItemStack clickedItem = clickedInventory.getItem(slot);
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }
        
        // Handle back button - back [45] or help [53]
        if ((slot == 45 || slot == 53) && clickedItem.getType() == Material.PAPER) {
            player.closeInventory();
            IslandMenuGUI.open(player, islandManager);
        }
    }
}
