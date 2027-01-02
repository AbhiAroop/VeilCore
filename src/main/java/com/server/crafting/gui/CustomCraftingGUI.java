package com.server.crafting.gui;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.server.crafting.manager.CustomCraftingManager;
import com.server.gui.GUIItems;
import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;

/**
 * GUI for the custom crafting table
 */
public class CustomCraftingGUI {
    
    public static final String GUI_TITLE = ChatColor.DARK_GRAY + "✦ " + ChatColor.GOLD + "Crafting Table" + ChatColor.DARK_GRAY + " ✦";
    
    // Slot positions for the 3x3 crafting grid (centered in the GUI)
    public static final int[] CRAFTING_SLOTS = {
        10, 11, 12,  // Top row
        19, 20, 21,  // Middle row
        28, 29, 30   // Bottom row
    };

    // Output slot position
    public static final int OUTPUT_SLOT = 25;

    // Arrow decor slots
    private static final int[] ARROW_SLOTS = {22, 23};

    // Auto-craft button slots
    private static final int[] AUTO_CRAFT_SLOTS = {45, 46, 47, 48};

    // Advanced button slots
    private static final int[] ADVANCED_SLOTS = {50, 51, 52, 53};

    // Info slot
    private static final int INFO_SLOT = 49;
    
    // Store active crafting inventories for each player
    private static final Map<Player, Inventory> activeCraftingGUIs = new HashMap<>();
    
    /**
     * Open the custom crafting table for a player
     */
    public static void openCraftingTable(Player player) {
        // Create 6 row inventory (54 slots) with font-glyph title
        Inventory gui = GUIItems.create(GUIType.CRAFTING);

        // Create the decorative border and layout
        createCraftingLayout(gui);

        // Store the GUI for this player
        activeCraftingGUIs.put(player, gui);

        // Open the inventory
        player.openInventory(gui);
    }
    
    /**
     * Create the crafting table layout with borders and indicators
     */
    private static void createCraftingLayout(Inventory gui) {
        // Clear the crafting grid slots (make them available for items)
        for (int slot : CRAFTING_SLOTS) {
            gui.setItem(slot, null);
        }

        // Clear the output slot initially and place barrier
        gui.setItem(OUTPUT_SLOT, createOutputBarrier());

        // Add decorative elements
        addDecorativeElements(gui);

        // Fill remaining empty slots with blank items
        GUIItems.fillBlank(gui);
    }

    /**
     * Add decorative elements to make the GUI more appealing
     */
    private static void addDecorativeElements(Inventory gui) {
        // Add arrow decor pointing to output
        ItemStack arrow = new ItemStack(Material.PAPER);
        ItemMeta arrowMeta = arrow.getItemMeta();
        arrowMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        arrowMeta.setDisplayName(ChatColor.GREEN + "Result");
        arrowMeta.setLore(Arrays.asList(
            ChatColor.GRAY + "Your crafted item appears here",
            "",
            ChatColor.YELLOW + "Click to take 1 item",
            ChatColor.YELLOW + "Shift-click for bulk crafting"
        ));
        arrow.setItemMeta(arrowMeta);
        for (int slot : ARROW_SLOTS) {
            gui.setItem(slot, arrow.clone());
        }

        // Add AUTO-CRAFTING navigation button
        ItemStack autoCraftArrow = new ItemStack(Material.PAPER);
        ItemMeta autoCraftMeta = autoCraftArrow.getItemMeta();
        autoCraftMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        autoCraftMeta.setDisplayName(ChatColor.AQUA + "⚡ Auto Crafting");
        autoCraftMeta.setLore(Arrays.asList(
            ChatColor.GRAY + "Automatically craft items from",
            ChatColor.GRAY + "your current inventory!",
            "",
            ChatColor.YELLOW + "• Shows all craftable items",
            ChatColor.YELLOW + "• Click to craft instantly",
            ChatColor.YELLOW + "• Supports custom recipes",
            "",
            ChatColor.AQUA + "Click to open!"
        ));
        autoCraftArrow.setItemMeta(autoCraftMeta);
        for (int slot : AUTO_CRAFT_SLOTS) {
            gui.setItem(slot, autoCraftArrow.clone());
        }

        // Add navigation button to 4x4 crafting
        ItemStack advancedArrow = new ItemStack(Material.PAPER);
        ItemMeta advancedMeta = advancedArrow.getItemMeta();
        advancedMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        advancedMeta.setDisplayName(ChatColor.AQUA + "→ Advanced 4x4 Crafting");
        advancedMeta.setLore(Arrays.asList(
            ChatColor.GRAY + "Access the advanced crafting table",
            ChatColor.GRAY + "with 4x4 grid and multiple outputs",
            "",
            ChatColor.YELLOW + "Click to switch!"
        ));
        advancedArrow.setItemMeta(advancedMeta);
        for (int slot : ADVANCED_SLOTS) {
            gui.setItem(slot, advancedArrow.clone());
        }

        // Add info icon
        ItemStack craftingIcon = new ItemStack(Material.PAPER);
        ItemMeta iconMeta = craftingIcon.getItemMeta();
        iconMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        iconMeta.setDisplayName(ChatColor.GOLD + "✦ Crafting Table ✦");
        iconMeta.setLore(Arrays.asList(
            ChatColor.GRAY + "Place items in the 3x3 grid",
            ChatColor.GRAY + "to craft new items!",
            "",
            ChatColor.YELLOW + "• Supports all vanilla recipes",
            ChatColor.YELLOW + "• Shift-click for bulk crafting",
            ChatColor.YELLOW + "• Custom recipes available!"
        ));
        craftingIcon.setItemMeta(iconMeta);
        gui.setItem(INFO_SLOT, craftingIcon);
    }

    /**
     * Check if a slot is the auto-crafting navigation slot
     */
    public static boolean isAutoCraftingNavigationSlot(int slot) {
        for (int s : AUTO_CRAFT_SLOTS) {
            if (s == slot) return true;
        }
        return false;
    }

    /**
     * Check if a slot is the navigation arrow to advanced crafting
     */
    public static boolean isAdvancedNavigationSlot(int slot) {
        for (int s : ADVANCED_SLOTS) {
            if (s == slot) return true;
        }
        return false;
    }
    
    /**
     * Create the barrier item for empty output slot
     */
    public static ItemStack createOutputBarrier() {
        ItemStack barrier = new ItemStack(Material.PAPER);
        ItemMeta meta = barrier.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.setDisplayName(ChatColor.RED + "No Recipe");
        meta.setLore(Arrays.asList(
            ChatColor.GRAY + "Place items in the crafting grid",
            ChatColor.GRAY + "to see the result here."
        ));
        barrier.setItemMeta(meta);
        return barrier;
    }
    
    /**
     * Check if a slot is part of the crafting grid
     */
    public static boolean isCraftingSlot(int slot) {
        for (int craftingSlot : CRAFTING_SLOTS) {
            if (craftingSlot == slot) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Check if a slot is the output slot
     */
    public static boolean isOutputSlot(int slot) {
        return slot == OUTPUT_SLOT;
    }
    
    /**
     * Get the crafting grid contents from the GUI
     */
    public static ItemStack[] getCraftingGrid(Inventory gui) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < CRAFTING_SLOTS.length; i++) {
            grid[i] = gui.getItem(CRAFTING_SLOTS[i]);
        }
        return grid;
    }
    
    /**
     * Set the output slot item
     */
    public static void setOutputSlot(Inventory gui, ItemStack result) {
        if (result == null || result.getType() == Material.AIR) {
            gui.setItem(OUTPUT_SLOT, createOutputBarrier());
        } else {
            gui.setItem(OUTPUT_SLOT, result);
        }
    }
    
    /**
     * Update the crafting result based on the current crafting grid
     */
    public static void updateCraftingResult(Inventory inventory, Player player) {
        // Get crafting grid items
        ItemStack[] craftingGrid = new ItemStack[9];
        for (int i = 0; i < CRAFTING_SLOTS.length; i++) {
            craftingGrid[i] = inventory.getItem(CRAFTING_SLOTS[i]);
            if (craftingGrid[i] == null) {
                craftingGrid[i] = new ItemStack(Material.AIR);
            }
        }
        
        // Check for recipe match - NOW USING PLAYER-AWARE METHOD
        ItemStack result = CustomCraftingManager.getInstance().getRecipeResult(craftingGrid, player);
        
        if (result != null) {
            inventory.setItem(OUTPUT_SLOT, result);
        } else {
            inventory.setItem(OUTPUT_SLOT, createOutputBarrier());
        }
    }
    
    /**
     * Get the active crafting GUI for a player
     */
    public static Inventory getActiveCraftingGUI(Player player) {
        return activeCraftingGUIs.get(player);
    }
    
    /**
     * Remove a player's active crafting GUI
     */
    public static void removeActiveCraftingGUI(Player player) {
        activeCraftingGUIs.remove(player);
    }
    
    /**
     * Check if an inventory is a custom crafting GUI
     */
    public static boolean isCustomCraftingGUI(Inventory inventory) {
        return GUIHolder.isType(inventory, GUIType.CRAFTING);
    }
    
    /**
     * Clear the crafting grid for a player
     */
    public static void clearCraftingGrid(Inventory gui, Player player) {
        for (int slot : CRAFTING_SLOTS) {
            ItemStack item = gui.getItem(slot);
            if (item != null && item.getType() != Material.AIR) {
                // Return items to player inventory
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
                // Drop any items that don't fit
                for (ItemStack drop : leftover.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
                gui.setItem(slot, null);
            }
        }
        // Update the result
        updateCraftingResult(gui, player);
    }

    
}