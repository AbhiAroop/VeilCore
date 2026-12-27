package com.server.items;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.server.crafting.fuel.FuelData;
import com.server.crafting.fuel.FuelRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class ItemManager {
    
    public static ItemStack applyRarity(ItemStack item) {
        if (item == null || item.getType().isAir()) return item;
        if (VanillaEquipment.supports(item.getType()) || CustomItems.needsLore(item)) {
            return applyFuelLoreIfApplicable(VanillaEquipment.enhance(item));
        }
        if (hasRarity(item)) return applyFuelLoreIfApplicable(item);
        ItemStack result = item.clone();
        ItemMeta meta = result.getItemMeta();
        if (meta == null) return result;
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(0, EquipmentLore.upright(ChatColor.GRAY + "Rarity: " + getItemRarity(item.getType()).getFormattedName()));
        meta.lore(lore);
        result.setItemMeta(meta);
        return applyFuelLoreIfApplicable(result);
    }

    /**
     * Apply fuel lore to items that are valid fuels - NEW METHOD
     * This ensures all fuel items always display their properties
     */
    public static ItemStack applyFuelLoreIfApplicable(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return item;
        }
        
        // Check if this item is a valid fuel
        FuelData fuelData = FuelRegistry.getInstance().getFuelData(item);
        if (fuelData != null) {
            // Apply fuel lore using the existing method from FuelData
            return FuelData.applyFuelLore(item, fuelData);
        }
        
        return item;
    }
    
    /**
     * Enhanced method to apply fuel properties to any item - PUBLIC ACCESS
     * This can be called from anywhere to ensure fuel items have proper lore
     */
    public static ItemStack enhanceItemWithAllProperties(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return item;
        }
        
        return applyRarity(item);
    }

    /**
     * Check if an item is a fuel and needs fuel lore - NEW METHOD
     */
    public static boolean needsFuelLore(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        
        // Check if it's a fuel
        FuelData fuelData = FuelRegistry.getInstance().getFuelData(item);
        if (fuelData == null) {
            return false;
        }
        
        // Check if it already has fuel lore
        if (!item.hasItemMeta() || !item.getItemMeta().hasLore()) {
            return true;
        }
        
        List<String> lore = item.getItemMeta().getLore();
        boolean hasFuelLore = lore.stream().anyMatch(line -> 
            line.contains("Fuel Temperature:") || line.contains("Burn Time:"));
        
        return !hasFuelLore;
    }

    // Add method to check if item already has rarity
    public static boolean hasRarity(ItemStack item) {
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasLore()) return false;
        
        List<Component> lore = meta.lore();
        var plain = PlainTextComponentSerializer.plainText();
        return !lore.isEmpty() && (EquipmentLore.hasBadge(lore.getFirst())
                || lore.stream().anyMatch(line -> plain.serialize(line).startsWith("Rarity:")));
    }

    private static ItemRarity getItemRarity(Material material) {
        // Enhanced rarity detection for fuel items
        if (FuelRegistry.getInstance().isFuel(new ItemStack(material))) {
            FuelData fuelData = FuelRegistry.getInstance().getFuelData(new ItemStack(material));
            if (fuelData != null) {
                int temperature = fuelData.getTemperature();
                
                // Assign rarity based on fuel temperature
                if (temperature >= 1500) return ItemRarity.ARCANE;      // Very high temp fuels
                if (temperature >= 800) return ItemRarity.RARE;        // High temp fuels  
                if (temperature >= 400) return ItemRarity.ENHANCED;    // Medium temp fuels
                return ItemRarity.BASIC;                               // Low temp fuels
            }
        }
        
        // For non-fuel items, return BASIC for all vanilla items
        return ItemRarity.BASIC;
    }

}
