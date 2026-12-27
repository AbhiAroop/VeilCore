package com.server.profiles.skills.rewards.rewards;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import com.server.Main;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.profiles.skills.data.SkillReward;
import com.server.profiles.skills.rewards.SkillRewardType;
import com.server.profiles.stats.PlayerStats;

/**
 * A reward that boosts a player's stats
 */
public class StatReward extends SkillReward {
    private final String statName;
    private final double amount;
    
    public StatReward(String statName, double amount) {
        super(SkillRewardType.STAT_BOOST, "+" + amount + " " + formatStatName(statName));
        this.statName = statName;
        this.amount = amount;
    }
    
    @Override
    public void grantTo(Player player) {
        // Get the player's active profile
        Integer slot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        if (slot == null) return;
        
        PlayerProfile profile = ProfileManager.getInstance().getProfiles(player.getUniqueId())[slot];
        if (profile == null) return;
        
        // Get the player's stats
        PlayerStats stats = profile.getStats();
        
        if (!stats.grantStatReward(statName.toLowerCase(java.util.Locale.ROOT), amount)) return;
        Main.getInstance().getStatScanManager().scanAndUpdatePlayerStats(player);
        player.sendMessage(ChatColor.GREEN + "Skill Reward: " + getDescription());
    }

    /**
     * Format a stat name for display
     */
    private static String formatStatName(String statName) {
        switch (statName.toLowerCase()) {
            case SkillRewardType.HEALTH:
                return "Health";
            case SkillRewardType.ARMOR:
                return "Armor";
            case SkillRewardType.MAGIC_RESIST:
                return "Magic Resist";
            case SkillRewardType.PHYSICAL_DAMAGE:
                return "Physical Damage";
            case SkillRewardType.MAGIC_DAMAGE:
                return "Magic Damage";
            case SkillRewardType.MANA:
                return "Mana";
            case SkillRewardType.SPEED:
                return "Speed";
            case SkillRewardType.CRITICAL_DAMAGE:
                return "Critical Damage";
            case SkillRewardType.CRITICAL_CHANCE:
                return "Critical Chance";
            case SkillRewardType.COOLDOWN_REDUCTION:
                return "Cooldown Reduction";
            case SkillRewardType.LIFE_STEAL:
                return "Life Steal";
                
            // Fortune stats
            case SkillRewardType.MINING_FORTUNE:
                return "Mining Fortune";
            case SkillRewardType.FARMING_FORTUNE:
                return "Farming Fortune";
            case SkillRewardType.LOOTING_FORTUNE:
                return "Looting Fortune";
            case SkillRewardType.FISHING_FORTUNE:
                return "Fishing Fortune";
                
            // Other stats
            case SkillRewardType.LUCK:
                return "Luck";
                
            default:
                return capitalizeWords(statName.replace('_', ' '));
        }
    }
    
    /**
     * Capitalize each word in a string
     */
    private static String capitalizeWords(String input) {
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        
        for (char c : input.toCharArray()) {
            if (Character.isWhitespace(c)) {
                capitalizeNext = true;
                result.append(c);
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }
        
        return result.toString();
    }
}
