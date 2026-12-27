package com.server.events;

import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

import com.server.items.ItemManager;
import com.server.items.VanillaEquipment;

/** Use actual results (including repairs, dyes, enchants and trims), never a recipe template. */
public class ItemListener implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST)
    public void prepareCraft(PrepareItemCraftEvent event) {
        ItemStack item = event.getInventory().getResult();
        ItemStack updated = VanillaEquipment.enhance(item);
        if (updated != item) event.getInventory().setResult(updated);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void prepareSmith(PrepareSmithingEvent event) {
        ItemStack item = event.getResult();
        ItemStack updated = VanillaEquipment.enhance(item);
        if (updated != item) event.setResult(updated);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        ItemStack item = event.getCurrentItem();
        ItemStack updated = ItemManager.applyRarity(item);
        if (updated != item) event.setCurrentItem(updated);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        ItemStack item = event.getItem().getItemStack();
        ItemStack updated = ItemManager.applyRarity(item);
        if (updated != item) event.getItem().setItemStack(updated);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        event.getDrops().replaceAll(ItemListener::enhanceDrop);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getCaught() instanceof Item drop) drop.setItemStack(enhanceDrop(drop.getItemStack()));
    }

    private static ItemStack enhanceDrop(ItemStack item) {
        return ItemManager.needsFuelLore(item) ? ItemManager.applyRarity(item) : VanillaEquipment.enhance(item);
    }
}
