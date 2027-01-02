package com.server.profiles.skills.abilities.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.server.gui.GUIItems;
import com.server.gui.GUIHolder.GUIType;
import com.server.profiles.skills.abilities.AbilityRegistry;
import com.server.profiles.skills.core.Skill;

/**
 * GUI for browsing passive and active abilities for a skill
 */
public class AbilitiesGUI {
    
    // Keep title prefix the same to maintain compatibility with GUI listeners
    public static final String GUI_TITLE_PREFIX = "Abilities: ";
    
    /**
     * Open the abilities selector menu for a skill
     * 
     * @param player The player to show the GUI to
     * @param skill The skill to show abilities for
     */
    public static void openAbilitiesMenu(Player player, Skill skill) {
        // Create inventory with 36 slots for a better layout
        Inventory gui = GUIItems.create(GUIType.ABILITIES);
        
        // Create decorative border
        createBorder(gui);
        
        // Create skill info item for the top center
        ItemStack skillInfoItem = createSkillInfoItem(skill, player);
        gui.setItem(4, skillInfoItem);
        
        // Create passive abilities item with enhanced design
        ItemStack passiveItem = createTypeItem(
            Material.REDSTONE_TORCH,
            "✦ Passive Abilities",
            "Abilities that are always active or\ncan be toggled on/off",
            skill.getId(),
            player,
            "PASSIVE"
        );
        gui.setItem(11, passiveItem);
        
        // Create active abilities item with enhanced design
        ItemStack activeItem = createTypeItem(
            Material.BLAZE_POWDER,
            "✦ Active Abilities",
            "Abilities that you can trigger\non demand with special effects",
            skill.getId(),
            player,
            "ACTIVE"
        );
        gui.setItem(15, activeItem);
        
        // Add help/tips item in the center
        ItemStack tipsItem = createTipsItem();
        gui.setItem(22, tipsItem);
        
        // Add back button with improved design
        ItemStack backButton = new ItemStack(Material.PAPER);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        backMeta.setDisplayName(ChatColor.RED + "« Back to Skill Details");
        
        // Add hidden data to identify which skill to go back to
        List<String> backLore = new ArrayList<>();
        backLore.add(ChatColor.GRAY + "Return to skill details screen");
        backLore.add("");
        backLore.add(ChatColor.BLACK + "SKILL:" + skill.getId());
        backMeta.setLore(backLore);
        
        backButton.setItemMeta(backMeta);
        gui.setItem(27, backButton);
        
        // Fill empty slots with glass panes
        fillEmptySlots(gui);
        
        // Open the inventory
        player.openInventory(gui);
    }
    
    /**
     * Create tips item to help players understand abilities
     */
    private static ItemStack createTipsItem() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.setDisplayName(ChatColor.GOLD + "✦ About Abilities ✦");

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "Abilities are special powers that");
        lore.add(ChatColor.GRAY + "enhance your skill performance.");
        lore.add("");

        lore.add(ChatColor.GOLD + "» " + ChatColor.YELLOW + "Types of Abilities:");
        lore.add(ChatColor.LIGHT_PURPLE + "• " + ChatColor.WHITE + "Passive: " +
                ChatColor.GRAY + "Always active or toggleable");
        lore.add(ChatColor.LIGHT_PURPLE + "• " + ChatColor.WHITE + "Active: " +
                ChatColor.GRAY + "Trigger manually for effects");
        lore.add("");

        lore.add(ChatColor.GOLD + "» " + ChatColor.YELLOW + "How to Unlock:");
        lore.add(ChatColor.GRAY + "Abilities are unlocked through the");
        lore.add(ChatColor.GRAY + "skill tree or reaching specific levels");

        meta.setLore(lore);
        item.setItemMeta(meta);

        return item;
    }
    
    /**
     * Create item showing information about a skill
     */
    private static ItemStack createSkillInfoItem(Skill skill, Player player) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

        // Set display name with enhanced formatting
        meta.setDisplayName(ChatColor.GOLD + "✦ " + skill.getDisplayName() + " Abilities ✦");
        
        // Create lore with better formatting
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "Browse and manage special abilities");
        lore.add(ChatColor.GRAY + "for your " + ChatColor.YELLOW + skill.getDisplayName() + ChatColor.GRAY + " skill.");
        lore.add("");
        
        // Get counts of unlocked abilities with visual indicators
        AbilityRegistry registry = AbilityRegistry.getInstance();
        int unlockedPassive = registry.getUnlockedPassiveAbilities(player, skill.getId()).size();
        int totalPassive = registry.getPassiveAbilities(skill.getId()).size();
        int unlockedActive = registry.getUnlockedActiveAbilities(player, skill.getId()).size();
        int totalActive = registry.getActiveAbilities(skill.getId()).size();
        
        // Add progress bars for better visual representation
        lore.add(ChatColor.GOLD + "» " + ChatColor.YELLOW + "Passive Abilities:");
        lore.add(createProgressBar(unlockedPassive, totalPassive) + " " + 
                ChatColor.GREEN + unlockedPassive + "/" + totalPassive);
        
        lore.add(ChatColor.GOLD + "» " + ChatColor.YELLOW + "Active Abilities:");
        lore.add(createProgressBar(unlockedActive, totalActive) + " " + 
                ChatColor.GREEN + unlockedActive + "/" + totalActive);
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Create an item for accessing a specific type of abilities
     */
    private static ItemStack createTypeItem(Material icon, String name, String description,
                                          String skillId, Player player, String abilityType) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

        // Set display name with improved formatting
        meta.setDisplayName(ChatColor.GOLD + name);

        // Get counts of unlocked abilities
        AbilityRegistry registry = AbilityRegistry.getInstance();
        int unlocked = 0;
        int total = 0;

        if ("PASSIVE".equals(abilityType)) {
            unlocked = registry.getUnlockedPassiveAbilities(player, skillId).size();
            total = registry.getPassiveAbilities(skillId).size();
        } else if ("ACTIVE".equals(abilityType)) {
            unlocked = registry.getUnlockedActiveAbilities(player, skillId).size();
            total = registry.getActiveAbilities(skillId).size();
        }
        
        // Create lore with better formatting
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        
        // Format description with line breaks
        for (String line : description.split("\n")) {
            lore.add(ChatColor.GRAY + line);
        }
        lore.add("");
        
        // Show progress with visual indicator
        lore.add(ChatColor.GOLD + "» " + ChatColor.YELLOW + "Unlocked Abilities:");
        lore.add(createProgressBar(unlocked, total) + " " + 
                ChatColor.GREEN + unlocked + "/" + total);
        
        lore.add("");
        lore.add(ChatColor.LIGHT_PURPLE + "• " + ChatColor.GREEN + "LEFT-CLICK: " + 
                ChatColor.YELLOW + "View Unlocked Abilities");
        lore.add(ChatColor.LIGHT_PURPLE + "• " + ChatColor.GREEN + "RIGHT-CLICK: " + 
                ChatColor.YELLOW + "View All Abilities");
        
        // Add skill ID and ability type for identification in GUI handler
        lore.add(ChatColor.BLACK + "SKILL:" + skillId);
        lore.add(ChatColor.BLACK + "ABILITY_TYPE:" + abilityType);

        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Create a visual progress bar
     */
    private static String createProgressBar(int value, int max) {
        StringBuilder bar = new StringBuilder();
        int barLength = 10;
        int filledBars = max > 0 ? (int) Math.round((double) value / max * barLength) : 0;
        
        bar.append(ChatColor.GRAY + "[");
        
        // Create gradient color based on progress
        for (int i = 0; i < barLength; i++) {
            if (i < filledBars) {
                if ((double) value / max < 0.33) {
                    bar.append(ChatColor.RED);
                } else if ((double) value / max < 0.66) {
                    bar.append(ChatColor.GOLD);
                } else {
                    bar.append(ChatColor.GREEN);
                }
                bar.append("■");
            } else {
                bar.append(ChatColor.DARK_GRAY).append("■");
            }
        }
        
        bar.append(ChatColor.GRAY + "]");
        
        return bar.toString();
    }
    
    /**
     * Create decorative border for GUI
     */
    private static void createBorder(Inventory gui) {
        GUIItems.applyBorder(gui, "purple");
    }

    /**
     * Fill empty slots with filler panes
     */
    private static void fillEmptySlots(Inventory gui) {
        GUIItems.fillEmpty(gui);
    }
}