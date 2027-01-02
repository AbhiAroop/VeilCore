package com.server.profiles.skills.gui;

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
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.profiles.skills.core.Skill;
import com.server.profiles.skills.core.SkillRegistry;
import com.server.profiles.skills.core.SkillType;
import com.server.profiles.skills.data.SkillLevel;

/**
 * GUI for displaying skills and their levels
 */
public class SkillsGUI {

    /**
     * Open the skills menu for a player
     */
    public static void openSkillsMenu(Player player) {
        // Create inventory (6 rows / 54 slots with font-glyph title)
        Inventory gui = GUIItems.create(GUIType.SKILLS);

        // Get player profile
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        if (activeSlot == null) {
            player.sendMessage(ChatColor.RED + "You need to select a profile first!");
            return;
        }

        PlayerProfile profile = ProfileManager.getInstance().getProfiles(player.getUniqueId())[activeSlot];
        if (profile == null) return;

        // Combat skill (slots 3,4,5,12,13,14)
        Skill combatSkill = SkillRegistry.getInstance().getSkill(SkillType.COMBAT);
        if (combatSkill != null) {
            SkillLevel combatLevel = profile.getSkillData().getSkillLevel(combatSkill);
            ItemStack combatItem = createSkillItem(player, profile, combatSkill, combatLevel, Material.DIAMOND_SWORD);
            for (int s : new int[]{3, 4, 5, 12, 13, 14}) gui.setItem(s, combatItem);
        }

        // Mining skill (slots 9,10,11,18,19,20)
        Skill miningSkill = SkillRegistry.getInstance().getSkill(SkillType.MINING);
        if (miningSkill != null) {
            SkillLevel miningLevel = profile.getSkillData().getSkillLevel(miningSkill);
            ItemStack miningItem = createSkillItem(player, profile, miningSkill, miningLevel, Material.DIAMOND_PICKAXE);
            for (int s : new int[]{9, 10, 11, 18, 19, 20}) gui.setItem(s, miningItem);
        }

        // Excavating skill (slots 15,16,17,24,25,26)
        Skill excavatingSkill = SkillRegistry.getInstance().getSkill(SkillType.EXCAVATING);
        if (excavatingSkill != null) {
            SkillLevel excavatingLevel = profile.getSkillData().getSkillLevel(excavatingSkill);
            ItemStack excavatingItem = createSkillItem(player, profile, excavatingSkill, excavatingLevel, Material.DIAMOND_SHOVEL);
            for (int s : new int[]{15, 16, 17, 24, 25, 26}) gui.setItem(s, excavatingItem);
        }

        // Fishing skill (slots 28,29,30,37,38,39)
        Skill fishingSkill = SkillRegistry.getInstance().getSkill(SkillType.FISHING);
        if (fishingSkill != null) {
            SkillLevel fishingLevel = profile.getSkillData().getSkillLevel(fishingSkill);
            ItemStack fishingItem = createSkillItem(player, profile, fishingSkill, fishingLevel, Material.FISHING_ROD);
            for (int s : new int[]{28, 29, 30, 37, 38, 39}) gui.setItem(s, fishingItem);
        }

        // Farming skill (slots 32,33,34,41,42,43)
        Skill farmingSkill = SkillRegistry.getInstance().getSkill(SkillType.FARMING);
        if (farmingSkill != null) {
            SkillLevel farmingLevel = profile.getSkillData().getSkillLevel(farmingSkill);
            ItemStack farmingItem = createSkillItem(player, profile, farmingSkill, farmingLevel, Material.DIAMOND_HOE);
            for (int s : new int[]{32, 33, 34, 41, 42, 43}) gui.setItem(s, farmingItem);
        }

        // Player summary (slot 22)
        ItemStack infoItem = createInfoItem(player, profile);
        gui.setItem(22, infoItem);

        // Back button (slot 45)
        ItemStack backButton = new ItemStack(Material.PAPER);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        backMeta.setDisplayName(ChatColor.RED + "« Back to Menu");
        List<String> backLore = new ArrayList<>();
        backLore.add(ChatColor.GRAY + "Return to the main menu");
        backMeta.setLore(backLore);
        backButton.setItemMeta(backMeta);
        gui.setItem(45, backButton);

        // Help button (slot 53)
        ItemStack helpButton = new ItemStack(Material.PAPER);
        ItemMeta helpMeta = helpButton.getItemMeta();
        helpMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        helpMeta.setDisplayName(ChatColor.YELLOW + "How Skills Work");
        List<String> helpLore = new ArrayList<>();
        helpLore.add(ChatColor.GRAY + "Click for a quick tutorial");
        helpLore.add(ChatColor.GRAY + "on how the skill system works");
        helpMeta.setLore(helpLore);
        helpButton.setItemMeta(helpMeta);
        gui.setItem(53, helpButton);

        // Fill remaining slots with blank items
        GUIItems.fillBlank(gui);

        // Open inventory
        player.openInventory(gui);
    }
    
    /**
     * Create an item representing a skill
     */
    private static ItemStack createSkillItem(Player player, PlayerProfile profile, Skill skill, SkillLevel level, Material icon) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

        // Set display name with level indicator
        meta.setDisplayName(ChatColor.GOLD + "✦ " + skill.getDisplayName() + " " + 
                ChatColor.YELLOW + "[Lvl " + level.getLevel() + "]");
        
        // Create lore
        List<String> lore = new ArrayList<>();
        
        // Add divider
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        
        // Description with improved formatting
        for (String line : skill.getDescription().split("\\.")) {
            if (!line.trim().isEmpty()) {
                lore.add(ChatColor.GRAY + line.trim() + ".");
            }
        }
        
        lore.add("");
        
        // Level progress section with fancy formatting
        if (level.getLevel() < skill.getMaxLevel()) {
            double xpForNextLevel = skill.getXpForLevel(level.getLevel() + 1);
            double progress = level.getProgressPercentage(xpForNextLevel);
            
            lore.add(ChatColor.YELLOW + "» Progress to Level " + (level.getLevel() + 1) + ":");
            lore.add(createProgressBar(progress));
            lore.add(ChatColor.WHITE + "XP: " + ChatColor.AQUA + String.format("%.1f", level.getCurrentXp()) + 
                    ChatColor.GRAY + "/" + ChatColor.AQUA + String.format("%.1f", xpForNextLevel) + 
                    ChatColor.GRAY + " (" + ChatColor.GREEN + String.format("%.1f", progress * 100) + "%" + 
                    ChatColor.GRAY + ")");
        } else {
            lore.add(ChatColor.GREEN + "» MAXIMUM LEVEL REACHED!" + ChatColor.GOLD + " ✦");
            lore.add(ChatColor.WHITE + "Total XP Earned: " + ChatColor.AQUA + String.format("%.1f", level.getTotalXp()));
        }
        
        lore.add("");
        
        // Add bonuses section
        lore.add(ChatColor.YELLOW + "» Current Bonuses:");
        // This would be skill-specific and can be expanded
        lore.add(ChatColor.GRAY + "• +5% " + skill.getDisplayName() + " XP Gain");
        if (level.getLevel() >= 10) {
            lore.add(ChatColor.GRAY + "• +10% Drop Rate");
        }
        if (level.getLevel() >= 25) {
            lore.add(ChatColor.GRAY + "• +15% Resource Efficiency");
        }
        
        lore.add("");
        
        // Add subskills with improved formatting
        if (skill.isMainSkill() && !skill.getSubskills().isEmpty()) {
            List<Skill> subskills = skill.getSubskills();
            lore.add(ChatColor.YELLOW + "» Subskills " + ChatColor.GRAY + "(" + subskills.size() + "):");
            
            for (Skill subskill : subskills) {
                SkillLevel subskillLevel = profile.getSkillData().getSkillLevel(subskill);
                
                // Color code based on level
                ChatColor levelColor = ChatColor.RED;
                if (subskillLevel.getLevel() > 20) levelColor = ChatColor.GREEN;
                else if (subskillLevel.getLevel() > 10) levelColor = ChatColor.YELLOW;
                else if (subskillLevel.getLevel() > 5) levelColor = ChatColor.GOLD;
                
                lore.add(ChatColor.AQUA + "• " + ChatColor.WHITE + subskill.getDisplayName() + " " + 
                        levelColor + "[Lvl " + subskillLevel.getLevel() + "]");
            }
        }
        
        lore.add("");
        lore.add(ChatColor.YELLOW + "Click to view skill details");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Create info item with player stats
     */
    private static ItemStack createInfoItem(Player player, PlayerProfile profile) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "✦ " + player.getName() + "'s Skills ✦");
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "Skills improve as you perform actions");
        lore.add(ChatColor.GRAY + "related to each skill type.");
        lore.add("");
        
        // Calculate total skill level
        int totalLevel = 0;
        int totalMaxLevel = 0;
        
        for (SkillType type : SkillType.values()) {
            Skill skill = SkillRegistry.getInstance().getSkill(type);
            if (skill != null && skill.isMainSkill()) {
                SkillLevel level = profile.getSkillData().getSkillLevel(skill);
                totalLevel += level.getLevel();
                totalMaxLevel += skill.getMaxLevel();
            }
        }
        
        double completionPercent = (double) totalLevel / totalMaxLevel * 100;
        
        lore.add(ChatColor.YELLOW + "» Total Level: " + ChatColor.GREEN + totalLevel + "/" + totalMaxLevel);
        lore.add(ChatColor.YELLOW + "» Completion: " + ChatColor.GREEN + String.format("%.1f", completionPercent) + "%");
        lore.add(createProgressBar(completionPercent / 100));
        lore.add("");
        lore.add(ChatColor.GRAY + "Each skill grants different bonuses");
        lore.add(ChatColor.GRAY + "and has unique subskills to master!");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Create a visual progress bar
     */
    private static String createProgressBar(double progress) {
        StringBuilder bar = new StringBuilder();
        int barLength = 24;
        int filledBars = (int) Math.round(progress * barLength);
        
        // Start with bracket
        bar.append(ChatColor.GRAY + "[");
        
        // Add graduated color based on fill percentage
        for (int i = 0; i < barLength; i++) {
            if (i < filledBars) {
                if (progress < 0.25) {
                    bar.append(ChatColor.RED);
                } else if (progress < 0.5) {
                    bar.append(ChatColor.GOLD);
                } else if (progress < 0.75) {
                    bar.append(ChatColor.YELLOW);
                } else {
                    bar.append(ChatColor.GREEN);
                }
                bar.append("■");
            } else {
                bar.append(ChatColor.DARK_GRAY).append("■");
            }
        }
        
        // Close bracket
        bar.append(ChatColor.GRAY + "]");
        
        return bar.toString();
    }
    
}