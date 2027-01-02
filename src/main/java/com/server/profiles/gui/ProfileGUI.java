package com.server.profiles.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import com.server.gui.GUIHolder;
import com.server.gui.GUIHolder.GUIType;
import com.server.gui.GUIItems;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.utils.CurrencyFormatter;

/**
 * GUI for profile management and player menu
 */
public class ProfileGUI {
    
    // Legacy title constants kept for any external references
    @Deprecated public static final String PLAYER_MENU_TITLE = "Player Menu";
    @Deprecated public static final String PROFILE_SELECTION_TITLE = "Profile Selection";
    
    /**
     * Open the profile selector GUI
     */
    public static void openProfileSelector(Player player) {
        // Create inventory using font-based GUI system (54 slots / 6 rows)
        Inventory gui = GUIItems.create(GUIType.PROFILE_SELECTION);

        // Get player profiles
        PlayerProfile[] profiles = ProfileManager.getInstance().getProfiles(player.getUniqueId());
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());

        // Profile head items in 2nd row centre column of each profile area
        // Profile 1 area: slots [0,1,2,9,10,11,18,19,20,27,28,29,36,37,38] -> head in slot 10
        // Profile 2 area: slots [3,4,5,12,13,14,21,22,23,30,31,32,39,40,41] -> head in slot 13
        // Profile 3 area: slots [6,7,8,15,16,17,24,25,26,33,34,35,42,43,44] -> head in slot 16
        int[] profileHeadSlots = {10, 13, 16};
        for (int i = 0; i < 3; i++) {
            if (profiles[i] != null) {
                gui.setItem(profileHeadSlots[i], createProfileItem(profiles[i], activeSlot != null && i == activeSlot));
            } else {
                gui.setItem(profileHeadSlots[i], createEmptyProfileSlot(i + 1));
            }
        }

        // Add help button (slot 53)
        ItemStack helpButton = new ItemStack(Material.PAPER);
        ItemMeta helpMeta = helpButton.getItemMeta();
        helpMeta.setItemModel(INVISIBLE);
        helpMeta.setDisplayName(ChatColor.YELLOW + "Help & Information");

        List<String> helpLore = new ArrayList<>();
        helpLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        helpLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Click on a profile to select it");
        helpLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Click on an empty slot to create a new profile");
        helpLore.add(ChatColor.GRAY + "• " + ChatColor.RED + "Shift + Right click" + ChatColor.WHITE + " to delete a profile");
        helpLore.add("");
        helpLore.add(ChatColor.GRAY + "You can have up to 3 separate profiles");
        helpLore.add(ChatColor.GRAY + "Each with their own progress and inventory.");

        helpMeta.setLore(helpLore);
        helpButton.setItemMeta(helpMeta);
        gui.setItem(53, helpButton);

        // Add back button (slot 45)
        ItemStack backButton = new ItemStack(Material.PAPER);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setItemModel(INVISIBLE);
        backMeta.setDisplayName(ChatColor.RED + "« Back to Menu");
        backButton.setItemMeta(backMeta);
        gui.setItem(45, backButton);

        // Fill empty slots with blank items
        GUIItems.fillBlank(gui);

        // Play sound effect
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.5f, 1.0f);

        // Open inventory
        player.openInventory(gui);
    }

    /**
     * Create an info item for the profile selector
     */
    private static ItemStack createInfoItem(Player player, PlayerProfile[] profiles) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setOwningPlayer(player);
        meta.setDisplayName(ChatColor.GOLD + "✦ " + ChatColor.AQUA + player.getName() + "'s Profiles" + ChatColor.GOLD + " ✦");
        
        // Count active profiles and get active profile level
        int activeProfiles = 0;
        int activeProfileLevel = 1;
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        
        for (PlayerProfile profile : profiles) {
            if (profile != null) {
                activeProfiles++;
                // If this is the active profile, get its level
                if (activeSlot != null && profile.getSlot() == activeSlot) {
                    activeProfileLevel = profile.getProfileLevel();
                }
            }
        }
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "Select a profile to play with");
        lore.add(ChatColor.GRAY + "or create a new one.");
        lore.add("");
        lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Active Profiles: " + 
                ChatColor.GOLD + activeProfiles + "/" + profiles.length);
        lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Current Profile: " + 
                ChatColor.GOLD + getCurrentProfileName(player, profiles));
        
        // NEW: Add current profile level
        if (activeSlot != null) {
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Profile Level: " + 
                    ChatColor.GOLD + activeProfileLevel + "/" + PlayerProfile.getMaxProfileLevel());
        }
        
        meta.setLore(lore);
        // Add glow effect for visual appeal
        meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Get the current profile name for display
     */
    private static String getCurrentProfileName(Player player, PlayerProfile[] profiles) {
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        if (activeSlot != null && profiles[activeSlot] != null) {
            return profiles[activeSlot].getName();
        }
        return "None";
    }

    /**
     * Create a visual progress bar for profile level progress
     */
    private static String createProfileProgressBar(double progress) {
        StringBuilder bar = new StringBuilder();
        int barLength = 10; // Shorter bar for better formatting in lore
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
        
        // Close bracket and add percentage
        bar.append(ChatColor.GRAY + "] " + ChatColor.WHITE + String.format("%.1f%%", progress * 100));
        
        return bar.toString();
    }

    /**
     * Create an item for an empty profile slot
     */
    private static ItemStack createEmptyProfileSlot(int slot) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(INVISIBLE);
        meta.setDisplayName(ChatColor.GREEN + "✦ Create New Profile ✦");
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "Slot #" + slot + " is empty.");
        lore.add("");
        lore.add(ChatColor.YELLOW + "Click to create a new profile!");
        lore.add(ChatColor.GRAY + "This will start a fresh character");
        lore.add(ChatColor.GRAY + "with default stats and equipment.");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Open the main player menu
     */
    public static void openMainMenu(Player player) {
        // Create inventory using font-based GUI system (54 slots / 6 rows)
        Inventory menu = GUIItems.create(GUIType.PLAYER_MENU);

        // Player head item
        ItemStack playerHead = createPlayerHeadItem(player);

        // Create Profile Selection button -> profiles area (primary slot 21)
        ItemStack profileButton = new ItemStack(Material.PAPER);
        ItemMeta profileMeta = profileButton.getItemMeta();
        profileMeta.setItemModel(INVISIBLE);
        profileMeta.setDisplayName(ChatColor.GOLD + "Profile Selection");

        List<String> profileLore = new ArrayList<>();
        profileLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        profileLore.add(ChatColor.GRAY + "Manage your player profiles");

        // Count active profiles
        int activeProfiles = 0;
        PlayerProfile[] profiles = ProfileManager.getInstance().getProfiles(player.getUniqueId());
        for (PlayerProfile profile : profiles) {
            if (profile != null) {
                activeProfiles++;
            }
        }

        profileLore.add(ChatColor.GRAY + "Current Profiles: " + ChatColor.YELLOW + activeProfiles + "/3");
        profileLore.add("");
        profileLore.add(ChatColor.YELLOW + "Click to open profile manager");

        profileMeta.setLore(profileLore);
        profileButton.setItemMeta(profileMeta);

        // Create Stats View button -> stats area (primary slot 3)
        ItemStack statsButton = new ItemStack(Material.PAPER);
        ItemMeta statsMeta = statsButton.getItemMeta();
        statsMeta.setItemModel(INVISIBLE);
        statsMeta.setDisplayName(ChatColor.AQUA + "Player Stats");

        List<String> statsLore = new ArrayList<>();
        statsLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        statsLore.add(ChatColor.GRAY + "View your current profile stats");
        statsLore.add(ChatColor.GRAY + "including:");
        statsLore.add("");
        statsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Combat & Defense");
        statsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Farming & Fishing");
        statsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Mining & Resources");
        statsLore.add("");
        statsLore.add(ChatColor.YELLOW + "Click to view detailed stats");

        statsMeta.setLore(statsLore);
        statsButton.setItemMeta(statsMeta);

        // Create Skills button -> skills area (primary slot 5)
        ItemStack skillsButton = new ItemStack(Material.PAPER);
        ItemMeta skillsMeta = skillsButton.getItemMeta();
        skillsMeta.setItemModel(INVISIBLE);
        skillsMeta.setDisplayName(ChatColor.GREEN + "Skills Menu");

        List<String> skillsLore = new ArrayList<>();
        skillsLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        skillsLore.add(ChatColor.GRAY + "View and manage your skills");
        skillsLore.add("");
        skillsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Level up skills");
        skillsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Unlock abilities");
        skillsLore.add(ChatColor.GRAY + "• " + ChatColor.WHITE + "Earn rewards");
        skillsLore.add("");
        skillsLore.add(ChatColor.YELLOW + "Click to view skills");

        skillsMeta.setLore(skillsLore);
        skillsButton.setItemMeta(skillsMeta);

        // Create Cosmetics button -> cosmetics area (primary slot 7)
        ItemStack cosmeticsButton = new ItemStack(Material.PAPER);
        ItemMeta cosmeticsMeta = cosmeticsButton.getItemMeta();
        cosmeticsMeta.setItemModel(INVISIBLE);
        cosmeticsMeta.setDisplayName(ChatColor.LIGHT_PURPLE + "Cosmetics");

        List<String> cosmeticsLore = new ArrayList<>();
        cosmeticsLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        cosmeticsLore.add(ChatColor.GRAY + "Customize your appearance");
        cosmeticsLore.add("");
        cosmeticsLore.add(ChatColor.YELLOW + "Click to open cosmetics");

        cosmeticsMeta.setLore(cosmeticsLore);
        cosmeticsButton.setItemMeta(cosmeticsMeta);

        // Create Currency Display buttons
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        int units = 0;
        int premiumUnits = 0;
        int essence = 0;
        int bits = 0;

        if (activeSlot != null) {
            PlayerProfile profile = ProfileManager.getInstance().getProfiles(player.getUniqueId())[activeSlot];
            if (profile != null) {
                units = profile.getUnits();
                premiumUnits = profile.getPremiumUnits();
                essence = profile.getEssence();
                bits = profile.getBits();
            }
        }

        // Units button (primary slot 45)
        ItemStack unitsButton = new ItemStack(Material.PAPER);
        ItemMeta unitsMeta = unitsButton.getItemMeta();
        unitsMeta.setItemModel(INVISIBLE);
        unitsMeta.setDisplayName(ChatColor.YELLOW + "Units");
        List<String> unitsLore = new ArrayList<>();
        unitsLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        unitsLore.add(ChatColor.GOLD + "» " + ChatColor.WHITE + CurrencyFormatter.formatUnits(units));
        unitsMeta.setLore(unitsLore);
        unitsButton.setItemMeta(unitsMeta);

        // Premium button (primary slot 47)
        ItemStack premiumButton = new ItemStack(Material.PAPER);
        ItemMeta premiumMeta = premiumButton.getItemMeta();
        premiumMeta.setItemModel(INVISIBLE);
        premiumMeta.setDisplayName(ChatColor.LIGHT_PURPLE + "Premium Units");
        List<String> premiumLore = new ArrayList<>();
        premiumLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        premiumLore.add(ChatColor.LIGHT_PURPLE + "» " + ChatColor.WHITE + CurrencyFormatter.formatPremiumUnits(premiumUnits));
        premiumMeta.setLore(premiumLore);
        premiumButton.setItemMeta(premiumMeta);

        // Essence button (primary slot 49)
        ItemStack essenceButton = new ItemStack(Material.PAPER);
        ItemMeta essenceMeta = essenceButton.getItemMeta();
        essenceMeta.setItemModel(INVISIBLE);
        essenceMeta.setDisplayName(ChatColor.AQUA + "Essence");
        List<String> essenceLore = new ArrayList<>();
        essenceLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        essenceLore.add(ChatColor.AQUA + "» " + ChatColor.WHITE + CurrencyFormatter.formatEssence(essence));
        essenceMeta.setLore(essenceLore);
        essenceButton.setItemMeta(essenceMeta);

        // Bits button (primary slot 51)
        ItemStack bitsButton = new ItemStack(Material.PAPER);
        ItemMeta bitsMeta = bitsButton.getItemMeta();
        bitsMeta.setItemModel(INVISIBLE);
        bitsMeta.setDisplayName(ChatColor.GREEN + "Bits");
        List<String> bitsLore = new ArrayList<>();
        bitsLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        bitsLore.add(ChatColor.GREEN + "» " + ChatColor.WHITE + CurrencyFormatter.formatBits(bits));
        bitsMeta.setLore(bitsLore);
        bitsButton.setItemMeta(bitsMeta);

        // Create Island button
        ItemStack islandButton = new ItemStack(Material.PAPER);
        ItemMeta islandMeta = islandButton.getItemMeta();
        islandMeta.setItemModel(INVISIBLE);
        islandMeta.setDisplayName(ChatColor.GREEN + "Island Menu");
        List<String> islandLore = new ArrayList<>();
        islandLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        islandLore.add(ChatColor.GRAY + "Manage your island");
        islandLore.add("");
        islandLore.add(ChatColor.YELLOW + "Click to open island menu");
        islandMeta.setLore(islandLore);
        islandButton.setItemMeta(islandMeta);

        // Close button
        ItemStack closeButton = new ItemStack(Material.PAPER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        closeMeta.setItemModel(INVISIBLE);
        closeMeta.setDisplayName(ChatColor.RED + "Close");
        closeButton.setItemMeta(closeMeta);

        // Place items in ALL slots of each texture region
        for (int s : new int[]{0,1,2,9,10,11,18,19,20,27,28,29}) menu.setItem(s, playerHead);
        for (int s : new int[]{3,4,12,13}) menu.setItem(s, statsButton);
        for (int s : new int[]{5,6,14,15}) menu.setItem(s, skillsButton);
        for (int s : new int[]{7,8,16,17}) menu.setItem(s, cosmeticsButton);
        for (int s : new int[]{21,22,30,31}) menu.setItem(s, profileButton);
        for (int s : new int[]{23,24,25,26,32,33,34,35}) menu.setItem(s, islandButton);
        for (int s : new int[]{45,46}) menu.setItem(s, unitsButton);
        for (int s : new int[]{47,48}) menu.setItem(s, premiumButton);
        for (int s : new int[]{49,50}) menu.setItem(s, essenceButton);
        for (int s : new int[]{51,52}) menu.setItem(s, bitsButton);
        menu.setItem(53, closeButton);

        // Fill remaining empty slots with blank items
        GUIItems.fillBlank(menu);

        // Play sound effect
        player.playSound(player.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.5f, 1.0f);

        // Open the inventory
        player.openInventory(menu);
    }
    
    /**
     * Create a player head item with player info including real-time playtime
     */
    private static final NamespacedKey INVISIBLE = NamespacedKey.fromString("veilcore:blank");

    private static ItemStack createPlayerHeadItem(Player player) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(INVISIBLE);
        meta.setDisplayName(ChatColor.GOLD + "✦ " + ChatColor.AQUA + player.getName() + "'s Profile" + ChatColor.GOLD + " ✦");
        
        // Get active profile information
        Integer activeSlot = ProfileManager.getInstance().getActiveProfile(player.getUniqueId());
        PlayerProfile activeProfile = null;
        if (activeSlot != null) {
            activeProfile = ProfileManager.getInstance().getProfiles(player.getUniqueId())[activeSlot];
        }
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        
        if (activeProfile != null) {
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Active Profile: " + 
                    ChatColor.GOLD + activeProfile.getName());
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Profile Level: " + 
                    ChatColor.GOLD + activeProfile.getProfileLevel() + "/" + PlayerProfile.getMaxProfileLevel());
            
            // Add progress information if not max level
            if (!activeProfile.isMaxProfileLevel()) {
                double progress = activeProfile.getProfileLevelProgress();
                String progressBar = createProfileProgressBar(progress);
                lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Progress: " + progressBar);
            } else {
                lore.add(ChatColor.YELLOW + "» " + ChatColor.GOLD + "MAX LEVEL REACHED!");
            }
            
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Slot: " + 
                    ChatColor.GOLD + (activeProfile.getSlot() + 1) + "/3");
            
            // NEW: Add profile creation date and playtime
            lore.add("");
            lore.add(ChatColor.GRAY + "▬▬▬▬▬ " + ChatColor.AQUA + "Profile Details" + ChatColor.GRAY + " ▬▬▬▬▬");
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Created: " + 
                    ChatColor.GOLD + activeProfile.getFormattedCreationDate());
            lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Total Playtime: " + 
                    ChatColor.GREEN + activeProfile.getFormattedPlaytime());
            
            // Add session status
            if (activeProfile.isActiveSession()) {
                lore.add(ChatColor.YELLOW + "» " + ChatColor.WHITE + "Status: " + 
                    ChatColor.GREEN + "✦ Currently Playing");
            }
        } else {
            lore.add(ChatColor.RED + "No active profile selected!");
            lore.add(ChatColor.GRAY + "Use " + ChatColor.YELLOW + "/profile" + ChatColor.GRAY + " to select one.");
        }
        
        lore.add("");
        lore.add(ChatColor.GRAY + "Welcome to the MMO Server!");
        lore.add(ChatColor.GRAY + "Use the buttons below to navigate.");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create an item representing a player profile with playtime info
     */
    private static ItemStack createProfileItem(PlayerProfile profile, boolean isActive) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        
        // Add a prefix to show active profile with improved formatting
        ChatColor nameColor = isActive ? ChatColor.GREEN : ChatColor.GOLD;
        String displayName = isActive ? 
            nameColor + "» " + profile.getName() + " " + ChatColor.GREEN + "(Active)" : 
            nameColor + profile.getName();
        meta.setDisplayName(displayName);

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Slot: " + ChatColor.WHITE + (profile.getSlot() + 1));
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Created: " + ChatColor.WHITE + 
                profile.getFormattedCreationDate());
        
        // NEW: Add playtime information
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Total Playtime: " + ChatColor.WHITE + 
                profile.getFormattedPlaytime());
        
        // Add session status for active profile
        if (isActive && profile.isActiveSession()) {
            lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Status: " + ChatColor.GREEN + "Currently Playing");
        }
        
        // NEW: Add profile level information
        lore.add("");
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Profile Level: " + ChatColor.WHITE + 
                profile.getProfileLevel() + "/" + PlayerProfile.getMaxProfileLevel());
        
        // Add progress bar for profile level
        if (!profile.isMaxProfileLevel()) {
            double progress = profile.getProfileLevelProgress();
            String progressBar = createProfileProgressBar(progress);
            lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Progress: " + progressBar);
            lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "XP: " + ChatColor.WHITE + 
                    String.format("%.0f", profile.getProfileCurrentXp()) + "/" + 
                    String.format("%.0f", profile.getXpForNextProfileLevel()));
        } else {
            lore.add(ChatColor.YELLOW + "» " + ChatColor.GOLD + "MAX LEVEL REACHED!");
        }
        
        // Add world and location with better formatting
        lore.add("");
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "World: " + ChatColor.WHITE + profile.getWorldName());
        lore.add(ChatColor.YELLOW + "» " + ChatColor.GRAY + "Location: " + ChatColor.WHITE + 
                String.format("%.0f, %.0f, %.0f", profile.getX(), profile.getY(), profile.getZ()));
        lore.add("");

        // Add appropriate action text based on active status
        if (isActive) {
            lore.add(ChatColor.GREEN + "✓ " + ChatColor.WHITE + "Currently Selected");
            lore.add("");
            lore.add(ChatColor.RED + "Shift + Right Click to delete");
            
            // Add glow effect to active profile
            meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } else {
            lore.add(ChatColor.YELLOW + "Click to select this profile");
            lore.add("");
            lore.add(ChatColor.RED + "Shift + Right Click to delete");
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}