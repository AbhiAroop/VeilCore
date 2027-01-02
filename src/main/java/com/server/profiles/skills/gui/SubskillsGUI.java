package com.server.profiles.skills.gui;

import static java.lang.String.format;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.server.profiles.skills.data.SkillLevel;
import com.server.profiles.skills.tokens.SkillToken;

/**
 * GUI for displaying subskills for a main skill
 */
public class SubskillsGUI {

    private static final Map<String, Material> SUBSKILL_ICONS = new HashMap<>();
    
    static {
        // Mining subskills
        SUBSKILL_ICONS.put("ore_extraction", Material.IRON_ORE);
        SUBSKILL_ICONS.put("gem_carving", Material.DIAMOND);
        SUBSKILL_ICONS.put("ore_efficiency", Material.REDSTONE);
        SUBSKILL_ICONS.put("rare_finds", Material.GOLD_NUGGET);
        SUBSKILL_ICONS.put("stone_breaker", Material.COBBLESTONE);
        
        // Excavating subskills
        SUBSKILL_ICONS.put("treasure_hunter", Material.CHEST);
        SUBSKILL_ICONS.put("soil_master", Material.DIRT);
        SUBSKILL_ICONS.put("archaeologist", Material.BONE);
        
        // Fishing subskills
        SUBSKILL_ICONS.put("fisherman", Material.COD);
        SUBSKILL_ICONS.put("aquatic_treasures", Material.PRISMARINE_CRYSTALS);
        SUBSKILL_ICONS.put("master_angler", Material.TROPICAL_FISH);
        
        // Farming subskills
        SUBSKILL_ICONS.put("crop_growth", Material.WHEAT);
        SUBSKILL_ICONS.put("animal_breeder", Material.EGG);
        SUBSKILL_ICONS.put("harvester", Material.HAY_BLOCK);
        
        // Combat subskills
        SUBSKILL_ICONS.put("swordsmanship", Material.DIAMOND_SWORD);
        SUBSKILL_ICONS.put("archery", Material.BOW);
        SUBSKILL_ICONS.put("defense", Material.SHIELD);
    }
    
    /**
     * Open the subskills menu for a player
     */
    public static void openSubskillsMenu(Player player, Skill mainSkill) {
        if (!mainSkill.isMainSkill()) {
            player.sendMessage(ChatColor.RED + "Only main skills have subskills!");
            return;
        }

        List<Skill> subskills = mainSkill.getSubskills();
        if (subskills.isEmpty()) {
            player.sendMessage(ChatColor.RED + "This skill doesn't have any subskills yet!");
            return;
        }

        // Create inventory (6 rows / 54 slots with font-glyph title)
        Inventory gui = GUIItems.create(GUIType.SUBSKILLS);

        // Get player profile
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        if (activeSlot == null) {
            player.sendMessage(ChatColor.RED + "You need to select a profile first!");
            return;
        }

        PlayerProfile profile = ProfileManager.getInstance().getProfiles(player.getUniqueId())[activeSlot];
        if (profile == null) return;

        // Subskill 1 (slots 0,1,2,9,10,11,18,19,20,27,28,29 - icon at 10)
        // Subskill 1 level (slots 36,37,38)
        if (subskills.size() > 0) {
            Skill sub = subskills.get(0);
            SkillLevel lvl = profile.getSkillData().getSkillLevel(sub);
            Material icon = SUBSKILL_ICONS.getOrDefault(sub.getId(), Material.PAPER);
            gui.setItem(10, createSubskillItem(sub, lvl, icon));
        }

        // Subskill 2 (slots 3,4,5,12,13,14,21,22,23,30,31,32 - icon at 13)
        // Subskill 2 level (slots 39,40,41)
        if (subskills.size() > 1) {
            Skill sub = subskills.get(1);
            SkillLevel lvl = profile.getSkillData().getSkillLevel(sub);
            Material icon = SUBSKILL_ICONS.getOrDefault(sub.getId(), Material.PAPER);
            gui.setItem(13, createSubskillItem(sub, lvl, icon));
        }

        // Subskill 3 (slots 6,7,8,15,16,17,24,25,26,33,34,35 - icon at 16)
        // Subskill 3 level (slots 42,43,44)
        if (subskills.size() > 2) {
            Skill sub = subskills.get(2);
            SkillLevel lvl = profile.getSkillData().getSkillLevel(sub);
            Material icon = SUBSKILL_ICONS.getOrDefault(sub.getId(), Material.PAPER);
            gui.setItem(16, createSubskillItem(sub, lvl, icon));
        }

        // Skill info (slots 48,49,50 - icon at 49)
        SkillLevel mainSkillLevel = profile.getSkillData().getSkillLevel(mainSkill);
        ItemStack mainSkillItem = createMainSkillItem(mainSkill, mainSkillLevel);
        gui.setItem(49, mainSkillItem);

        // Back button (slot 45)
        ItemStack backButton = createBackButton(mainSkill);
        gui.setItem(45, backButton);

        // Help button (slot 53)
        ItemStack helpButton = createHelpButton();
        gui.setItem(53, helpButton);

        // Fill remaining slots with blank items
        GUIItems.fillBlank(gui);

        // Open inventory
        player.openInventory(gui);
    }

    /**
     * Create back button - FIXED to link to parent skill details
     */
    private static ItemStack createBackButton(Skill parentSkill) {
        ItemStack backButton = new ItemStack(Material.PAPER);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        backMeta.setDisplayName(ChatColor.RED + "« Back to Skill Details");
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Return to " + parentSkill.getDisplayName() + " details");
        
        // Store parent skill ID for click handler in a fixed format that matches what the handler expects
        lore.add(ChatColor.BLACK + "PARENT_SKILL:" + parentSkill.getId());
        
        backMeta.setLore(lore);
        backButton.setItemMeta(backMeta);
        return backButton;
    }
    
    
    /**
     * Create an item for the main skill with enhanced visuals
     */
    private static ItemStack createMainSkillItem(Skill skill, SkillLevel level) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

        // Set display name with enhanced formatting
        meta.setDisplayName(ChatColor.GOLD + "✦ " + skill.getDisplayName() + " ✦");
        
        // Create lore with decorative elements
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + skill.getDescription());
        lore.add("");
        
        // Add level information with color coding
        ChatColor levelColor = ChatColor.RED;
        if (level.getLevel() >= skill.getMaxLevel()) levelColor = ChatColor.AQUA;
        else if (level.getLevel() > 50) levelColor = ChatColor.GREEN;
        else if (level.getLevel() > 25) levelColor = ChatColor.YELLOW;
        else if (level.getLevel() > 10) levelColor = ChatColor.GOLD;
        
        lore.add(ChatColor.YELLOW + "Skill Level: " + levelColor + level.getLevel() + ChatColor.GRAY + "/" + skill.getMaxLevel());
        
        if (level.getLevel() < skill.getMaxLevel()) {
            double xpForNextLevel = skill.getXpForLevel(level.getLevel() + 1);
            double progress = level.getProgressPercentage(xpForNextLevel);
            
            lore.add("");
            lore.add(ChatColor.YELLOW + "Progress to Level " + (level.getLevel() + 1) + ":");
            lore.add(createProgressBar(progress));
            lore.add(ChatColor.WHITE + "XP: " + ChatColor.AQUA + String.format("%,.1f", level.getCurrentXp()) + 
                    ChatColor.GRAY + "/" + ChatColor.AQUA + String.format("%,.1f", xpForNextLevel) + 
                    ChatColor.GRAY + " (" + ChatColor.GREEN + String.format("%.1f%%", progress * 100) + ChatColor.GRAY + ")");
        } else {
            lore.add("");
            lore.add(ChatColor.GREEN + "✦ MAXIMUM LEVEL REACHED! ✦");
            lore.add(ChatColor.GRAY + "Total XP Earned: " + ChatColor.AQUA + String.format("%,.1f", level.getTotalXp()));
        }
        
        // Add subskill count with styling
        lore.add("");
        lore.add(ChatColor.AQUA + "» Subskills: " + ChatColor.YELLOW + skill.getSubskills().size());
        lore.add(ChatColor.GRAY + "Choose a subskill below to view details");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Create a category header item
     */
    private static ItemStack createCategoryHeader(String title, String description) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.setDisplayName(ChatColor.YELLOW + "» " + title + " «");
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + description);
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
    
    /**
     * Create an item for a subskill with enhanced visuals
     */
    private static ItemStack createSubskillItem(Skill subskill, SkillLevel level, Material icon) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));

        // Set display name with level
        meta.setDisplayName(ChatColor.AQUA + "✦ " + subskill.getDisplayName() + " " + 
                        ChatColor.YELLOW + "[Lvl " + level.getLevel() + "]");
        
        List<String> lore = new ArrayList<>();
        
        // Add divider
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        
        // Description
        for (String line : subskill.getDescription().split("\n")) {
            lore.add(ChatColor.GRAY + line);
        }
        lore.add("");
        
        // Progress information
        if (level.getLevel() < subskill.getMaxLevel()) {
            double xpCurrent = level.getCurrentXp();
            double xpNeeded = subskill.getXpForLevel(level.getLevel() + 1);
            double progress = xpCurrent / xpNeeded;
            
            lore.add(ChatColor.YELLOW + "» Level: " + ChatColor.WHITE + level.getLevel() + "/" + subskill.getMaxLevel());
            lore.add(ChatColor.YELLOW + "» Progress: " + createProgressBar(progress));
            lore.add(ChatColor.YELLOW + "» XP: " + ChatColor.WHITE + 
                    format("%.0f", xpCurrent) + "/" + format("%.0f", xpNeeded));
        } else {
            lore.add(ChatColor.GOLD + "» MAX LEVEL REACHED!");
            lore.add(ChatColor.GOLD + "» All abilities unlocked");
        }
        
        lore.add("");
        
        // Milestones
        String nextMilestone = getNextMilestone(subskill, level.getLevel());
        if (nextMilestone != null) {
            lore.add(ChatColor.AQUA + "» Next Milestone: " + ChatColor.YELLOW + nextMilestone);
            
            // Show what the next milestone will award
            int nextMilestoneLevel = Integer.parseInt(nextMilestone.replaceAll("[^0-9]", ""));
            int tokenReward = calculateTokensForLevel(nextMilestoneLevel);
            if (tokenReward > 0) {
                SkillToken.TokenInfo tokenInfo = SkillToken.getTokenInfo(subskill.getParentSkill());
                lore.add(ChatColor.GRAY + "  Rewards: " + ChatColor.GOLD + tokenReward + " " + 
                        tokenInfo.color + tokenInfo.displayName + " Token" + 
                        (tokenReward > 1 ? "s" : ""));
            }
        } else {
            lore.add(ChatColor.AQUA + "» " + ChatColor.GREEN + "All Milestones Completed!");
        }
        
        // UPDATED: Add interaction instructions
        lore.add("");
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GREEN + "Left-click" + ChatColor.GRAY + " for skill details");
        lore.add(ChatColor.GREEN + "Right-click" + ChatColor.GRAY + " for specialized info");
        lore.add("");
        lore.add(ChatColor.GRAY + "Tokens from this subskill contribute to");
        lore.add(ChatColor.GRAY + "your " + ChatColor.YELLOW + subskill.getParentSkill().getDisplayName() + 
                ChatColor.GRAY + " skill tree progression.");
        
        // Add subskill ID for click handler
        lore.add(ChatColor.BLACK + "SUBSKILL_ID:" + subskill.getId());
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Calculate tokens for a specific level (helper method)
     */
    private static int calculateTokensForLevel(int level) {
        // Special milestones get more tokens
        if (level % 25 == 0) {
            return 5; // Every 25 levels: 25, 50, 75, 100
        } else if (level % 10 == 0) {
            return 3; // Every 10 levels: 10, 20, 30, etc. (except those already covered)
        } else if (level % 5 == 0) {
            return 2; // Every 5 levels: 5, 15, etc. (except those already covered)
        } else {
            return 1; // All other levels
        }
    }
        
    /**
     * Get the next milestone level for a skill
     */
    private static String getNextMilestone(Skill skill, int currentLevel) {
        for (int milestoneLevel : skill.getMilestones()) {
            if (milestoneLevel > currentLevel) {
                return "Level " + milestoneLevel;
            }
        }
        return null; // No more milestones
    }
    
    /**
     * Creates a progress bar visualization with color gradients
     */
    private static String createProgressBar(double progress) {
        StringBuilder bar = new StringBuilder();
        int barLength = 20;
        int filledBars = (int) Math.round(progress * barLength);
        
        // Start with bracket
        bar.append(ChatColor.GRAY + "[");
        
        // Create gradient of colors based on fill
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
    
    /**
     * Create help button
     */
    private static ItemStack createHelpButton() {
        ItemStack helpButton = new ItemStack(Material.PAPER);
        ItemMeta helpMeta = helpButton.getItemMeta();
        helpMeta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        helpMeta.setDisplayName(ChatColor.YELLOW + "Information");
        
        List<String> helpLore = new ArrayList<>();
        helpLore.add(ChatColor.GRAY + "This screen shows all subskills");
        helpLore.add(ChatColor.GRAY + "available for this skill category.");
        helpLore.add("");
        helpLore.add(ChatColor.YELLOW + "• " + ChatColor.WHITE + "Each subskill has unique bonuses");
        helpLore.add(ChatColor.YELLOW + "• " + ChatColor.WHITE + "Level them up separately");
        helpLore.add(ChatColor.YELLOW + "• " + ChatColor.WHITE + "Upgrades are now in the main skill tree");
        helpLore.add("");
        helpLore.add(ChatColor.GREEN + "Left-click" + ChatColor.GRAY + " any subskill to view details");
        
        helpMeta.setLore(helpLore);
        helpButton.setItemMeta(helpMeta);
        return helpButton;
    }
    
}