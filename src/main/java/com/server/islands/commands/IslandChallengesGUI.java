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
import com.server.islands.data.IslandChallenge.ChallengeCategory;
import com.server.islands.managers.ChallengeManager;
import com.server.islands.managers.IslandManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Main challenges menu showing all challenge categories.
 */
public class IslandChallengesGUI {
    
    private static final String GUI_TITLE = "🏆 Island Challenges";
    
    /**
     * Opens the main challenges menu for a player.
     */
    public static void open(Player player, IslandManager islandManager, ChallengeManager challengeManager) {
        // Get player's island first
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) {
                player.sendMessage(Component.text("§c✗ §cYou need an island to view challenges!"));
                return;
            }
            
            // Load island to show token count
            islandManager.loadIsland(islandId).thenAccept(island -> {
                if (island == null) return;
                
                Bukkit.getScheduler().runTask(challengeManager.getPlugin(), () -> {
                    Inventory gui = GUIItems.create(GUIType.ISLAND_CHALLENGES);
                    
                    // Island Tokens Display - region: tokens [38,39,40,41,42]
                    ItemStack tokensItem = createMenuItem(
                        Material.NETHER_STAR,
                        "§b§lIsland Tokens",
                        "§7Your island's currency for upgrades",
                        "",
                        "§fCurrent Balance: §6§l" + island.getIslandTokens() + " ⭐",
                        "",
                        "§7Complete challenges to earn tokens!",
                        "§7Use tokens to purchase island upgrades"
                    );
                    for (int s : new int[]{38, 39, 40, 41, 42}) gui.setItem(s, tokensItem);

                    // Farming - region: farming [0,1,9,10]
                    ItemStack farmingItem = createMenuItem(
                        Material.GOLDEN_HOE,
                        "§a§l" + ChallengeCategory.FARMING.getIcon() + " Farming",
                        "§7" + ChallengeCategory.FARMING.getDescription(),
                        "",
                        "§7Plant crops, breed animals",
                        "§7and grow your farm!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{0, 1, 9, 10}) gui.setItem(s, farmingItem);

                    // Mining - region: mining [2,3,11,12]
                    ItemStack miningItem = createMenuItem(
                        Material.DIAMOND_PICKAXE,
                        "§8§l" + ChallengeCategory.MINING.getIcon() + " Mining",
                        "§7" + ChallengeCategory.MINING.getDescription(),
                        "",
                        "§7Mine ores, stone, and gather",
                        "§7resources from the earth!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{2, 3, 11, 12}) gui.setItem(s, miningItem);

                    // Combat - region: combat [5,6,14,15]
                    ItemStack combatItem = createMenuItem(
                        Material.DIAMOND_SWORD,
                        "§c§l" + ChallengeCategory.COMBAT.getIcon() + " Combat",
                        "§7" + ChallengeCategory.COMBAT.getDescription(),
                        "",
                        "§7Defeat mobs and prove your",
                        "§7strength in battle!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{5, 6, 14, 15}) gui.setItem(s, combatItem);

                    // Building - region: building [7,8,16,17]
                    ItemStack buildingItem = createMenuItem(
                        Material.BRICKS,
                        "§6§l" + ChallengeCategory.BUILDING.getIcon() + " Building",
                        "§7" + ChallengeCategory.BUILDING.getDescription(),
                        "",
                        "§7Place blocks and create",
                        "§7amazing structures!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{7, 8, 16, 17}) gui.setItem(s, buildingItem);

                    // Crafting - region: crafting [18,19,27,28]
                    ItemStack craftingItem = createMenuItem(
                        Material.CRAFTING_TABLE,
                        "§e§l" + ChallengeCategory.CRAFTING.getIcon() + " Crafting",
                        "§7" + ChallengeCategory.CRAFTING.getDescription(),
                        "",
                        "§7Craft tools, items, and",
                        "§7useful equipment!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{18, 19, 27, 28}) gui.setItem(s, craftingItem);

                    // Exploration - region: exploration [20,21,29,30]
                    ItemStack explorationItem = createMenuItem(
                        Material.COMPASS,
                        "§3§l" + ChallengeCategory.EXPLORATION.getIcon() + " Exploration",
                        "§7" + ChallengeCategory.EXPLORATION.getDescription(),
                        "",
                        "§7Visit other islands and",
                        "§7explore the world!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{20, 21, 29, 30}) gui.setItem(s, explorationItem);

                    // Economy - region: economy [23,24,32,33]
                    ItemStack economyItem = createMenuItem(
                        Material.EMERALD,
                        "§2§l" + ChallengeCategory.ECONOMY.getIcon() + " Economy",
                        "§7" + ChallengeCategory.ECONOMY.getDescription(),
                        "",
                        "§7Trade with villagers and",
                        "§7build your wealth!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{23, 24, 32, 33}) gui.setItem(s, economyItem);

                    // Social - region: social [25,26,34,35]
                    ItemStack socialItem = createMenuItem(
                        Material.PLAYER_HEAD,
                        "§d§l" + ChallengeCategory.SOCIAL.getIcon() + " Social",
                        "§7" + ChallengeCategory.SOCIAL.getDescription(),
                        "",
                        "§7Invite members and grow",
                        "§7your island community!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{25, 26, 34, 35}) gui.setItem(s, socialItem);

                    // Progression - region: progression [36,37,45,46]
                    ItemStack progressionItem = createMenuItem(
                        Material.EXPERIENCE_BOTTLE,
                        "§b§l" + ChallengeCategory.PROGRESSION.getIcon() + " Progression",
                        "§7" + ChallengeCategory.PROGRESSION.getDescription(),
                        "",
                        "§7Level up your island and",
                        "§7reach new milestones!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{36, 37, 45, 46}) gui.setItem(s, progressionItem);

                    // Special - region: special [43,44,52,53]
                    ItemStack specialItem = createMenuItem(
                        Material.DRAGON_EGG,
                        "§5§l" + ChallengeCategory.SPECIAL.getIcon() + " Special",
                        "§7" + ChallengeCategory.SPECIAL.getDescription(),
                        "",
                        "§7Unique and rare challenges",
                        "§7with special rewards!",
                        "",
                        "§eClick to view challenges!"
                    );
                    for (int s : new int[]{43, 44, 52, 53}) gui.setItem(s, specialItem);

                    // Back to Island Menu - region: back [49]
                    gui.setItem(49, createBackButton());
                    
                    // Border and filler decoration
                    GUIItems.applyBorder(gui, "cyan");
                    GUIItems.fillEmpty(gui);
                    
                    player.openInventory(gui);
                });
            });
        });
    }
    
    private static ItemStack createMenuItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text(name).decoration(TextDecoration.ITALIC, false));

        List<Component> loreList = new ArrayList<>();
        for (String line : lore) {
            loreList.add(Component.text(line).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(loreList);

        item.setItemMeta(meta);
        return item;
    }
    
    private static ItemStack createBackButton() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();

        meta.setItemModel(NamespacedKey.fromString("veilcore:blank"));
        meta.displayName(Component.text("❌ Back", net.kyori.adventure.text.format.NamedTextColor.RED, net.kyori.adventure.text.format.TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Return to island menu", net.kyori.adventure.text.format.NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
