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
import com.server.islands.data.PlayerIsland;
import com.server.islands.managers.IslandManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Main island menu GUI - hub for all island commands
 */
public class IslandMenuGUI {
    
    private static final String GUI_TITLE = "🏝 Island Menu";
    
    public static void open(Player player, IslandManager islandManager) {
        Inventory gui = GUIItems.create(GUIType.ISLAND_MENU);
        
        // Get player's island ID (works for both owners and members)
        islandManager.getPlayerIslandId(player.getUniqueId()).thenAccept(islandId -> {
            if (islandId == null) {
                return;
            }
            
            // Load the island by ID
            islandManager.loadIsland(islandId).thenAccept(island -> {
                if (island == null) {
                    return;
                }
                
                // Get player's role on this island
                islandManager.getMemberRole(islandId, player.getUniqueId()).thenAccept(role -> {
                    Bukkit.getScheduler().runTask(islandManager.getPlugin(), () -> {
                        populateGUI(gui, player, island, role, islandManager);
                        player.openInventory(gui);
                    });
                });
            });
        });
    }
    
    private static void populateGUI(Inventory gui, Player player, PlayerIsland island, 
                                    com.server.islands.data.IslandMember.IslandRole role, IslandManager islandManager) {
        // Island Home - region: home [3,4,5,12,13,14]
        ItemStack homeItem = createMenuItem(
            Material.OAK_DOOR,
            "§b§lIsland Home",
            "§7Click to teleport to",
            "§7your island",
            "",
            "§eClick to teleport!"
        );
        for (int s : new int[]{3, 4, 5, 12, 13, 14}) gui.setItem(s, homeItem);

        // Island Info - region: info [0,1,9,10]
        ItemStack infoItem = createMenuItem(
            Material.PAPER,
            "§a§lIsland Information",
            "§7View detailed information",
            "§7about your island",
            "",
            "§7Type: §e" + island.getIslandType().getDisplayName(),
            "§7Size: §e" + island.getCurrentSize() + "x" + island.getCurrentSize(),
            "",
            "§eClick to view details!"
        );
        for (int s : new int[]{0, 1, 9, 10}) gui.setItem(s, infoItem);

        // Island Challenges - region: challenges [6,7,8,15,16,17]
        ItemStack challengesItem = createMenuItem(
            Material.WRITABLE_BOOK,
            "§6§lIsland Challenges",
            "§7Complete challenges to earn",
            "§bIsland Tokens §7for upgrades!",
            "",
            "§710 challenge categories",
            "§7100s of challenges to complete",
            "",
            "§eClick to view challenges!"
        );
        for (int s : new int[]{6, 7, 8, 15, 16, 17}) gui.setItem(s, challengesItem);

        // Island Upgrades - region: upgrades [18,19,27,28]
        ItemStack upgradesItem = createMenuItem(
            Material.EXPERIENCE_BOTTLE,
            "§6§lIsland Upgrades",
            "§7Upgrade your island's",
            "§7size, redstone, and more!",
            "",
            "§eClick to open upgrades!"
        );
        for (int s : new int[]{18, 19, 27, 28}) gui.setItem(s, upgradesItem);

        // Island Shop - region: shop [20,21,29,30]
        ItemStack shopItem = createMenuItem(
            Material.EMERALD,
            "§b§lIsland Shop",
            "§7Purchase special items",
            "§7using Island Tokens!",
            "",
            "§aBalance: §e" + island.getIslandTokens() + " Tokens",
            "",
            "§eClick to browse!"
        );
        for (int s : new int[]{20, 21, 29, 30}) gui.setItem(s, shopItem);

        // Visit Island - region: visit [23,24,32,33]
        ItemStack visitItem = createMenuItem(
            Material.ENDER_PEARL,
            "§5§lVisit Island",
            "§7Visit another player's",
            "§7island",
            "",
            "§eClick to visit!"
        );
        for (int s : new int[]{23, 24, 32, 33}) gui.setItem(s, visitItem);

        // Island Settings - region: settings [25,26,34,35] - ADMIN+
        if (role != null && role.hasPermission(com.server.islands.data.IslandMember.IslandRole.ADMIN)) {
            ItemStack settingsItem = createMenuItem(
                Material.COMPARATOR,
                "§e§lIsland Settings",
                "§7Configure island options",
                "§7and permissions",
                "",
                "§7Required: §6Admin",
                "",
                "§eClick to configure!"
            );
            for (int s : new int[]{25, 26, 34, 35}) gui.setItem(s, settingsItem);
        } else {
            ItemStack settingsItem = createMenuItem(
                Material.GRAY_DYE,
                "§8§lIsland Settings",
                "§7Configure island options",
                "§7and permissions",
                "",
                "§cRequired: Admin+",
                "",
                "§c✗ Insufficient permissions"
            );
            for (int s : new int[]{25, 26, 34, 35}) gui.setItem(s, settingsItem);
        }

        // Island Members - region: members [36,37,45,46]
        ItemStack membersItem = createMenuItem(
            Material.PLAYER_HEAD,
            "§d§lIsland Members",
            "§7Manage your island team",
            "§7View roles and permissions",
            "",
            "§eClick to manage members!"
        );
        for (int s : new int[]{36, 37, 45, 46}) gui.setItem(s, membersItem);

        // Invite Player - region: invite [38,39,47,48] - MOD+
        if (role != null && role.hasPermission(com.server.islands.data.IslandMember.IslandRole.MOD)) {
            ItemStack inviteItem = createMenuItem(
                Material.WRITABLE_BOOK,
                "§2§lInvite Player",
                "§7Invite someone to join",
                "§7your island",
                "",
                "§7Required: §aModerator",
                "",
                "§eClick to invite!"
            );
            for (int s : new int[]{38, 39, 47, 48}) gui.setItem(s, inviteItem);
        } else {
            ItemStack inviteItem = createMenuItem(
                Material.GRAY_DYE,
                "§8§lInvite Player",
                "§7Invite someone to join",
                "§7your island",
                "",
                "§cRequired: Moderator+",
                "",
                "§c✗ Insufficient permissions"
            );
            for (int s : new int[]{38, 39, 47, 48}) gui.setItem(s, inviteItem);
        }

        // Manage Roles - region: roles [41,42,50,51] - ADMIN+
        if (role != null && role.hasPermission(com.server.islands.data.IslandMember.IslandRole.ADMIN)) {
            ItemStack rolesItem = createMenuItem(
                Material.NAME_TAG,
                "§3§lManage Roles",
                "§7Promote, demote, or kick",
                "§7island members",
                "",
                "§7Required: §6Admin",
                "",
                "§eClick to manage!"
            );
            for (int s : new int[]{41, 42, 50, 51}) gui.setItem(s, rolesItem);
        } else {
            ItemStack rolesItem = createMenuItem(
                Material.GRAY_DYE,
                "§8§lManage Roles",
                "§7Promote, demote, or kick",
                "§7island members",
                "",
                "§cRequired: Admin+",
                "",
                "§c✗ Insufficient permissions"
            );
            for (int s : new int[]{41, 42, 50, 51}) gui.setItem(s, rolesItem);
        }

        // Transfer Ownership - region: transfer [43] - OWNER only
        if (role == com.server.islands.data.IslandMember.IslandRole.OWNER) {
            gui.setItem(43, createMenuItem(
                Material.GOLDEN_APPLE,
                "§6§lTransfer Ownership",
                "§7Transfer island ownership",
                "§7to another member",
                "",
                "§7You will become Co-Owner",
                "",
                "§eClick to transfer!"
            ));
        }

        // Leave Island - region: leave [44] - Non-owners only
        if (role != com.server.islands.data.IslandMember.IslandRole.OWNER) {
            gui.setItem(44, createMenuItem(
                Material.BARRIER,
                "§c§lLeave Island",
                "§7Leave your current island",
                "",
                "§cThis cannot be undone!",
                "",
                "§eClick to leave!"
            ));
        }

        // Help - region: help [52]
        gui.setItem(52, createMenuItem(
            Material.BOOK,
            "§f§lIsland Help",
            "§7View all island commands",
            "§7and their usage",
            "",
            "§eClick for help!"
        ));

        // Delete Island - region: delete [53] - OWNER only
        if (role == com.server.islands.data.IslandMember.IslandRole.OWNER) {
            gui.setItem(53, createMenuItem(
                Material.TNT,
                "§4§lDelete Island",
                "§7Permanently delete your island",
                "",
                "§c⚠ THIS CANNOT BE UNDONE!",
                "§cAll members will be removed!",
                "",
                "§eClick to delete!"
            ));
        }

        // Your Role - region: your_role [31]
        if (role != null) {
            gui.setItem(31, createMenuItem(
                Material.DIAMOND,
                "§b§lYour Role",
                "§7Current Role: " + getRoleColor(role) + role.getDisplayName(),
                "",
                "§7Permissions:",
                getRolePermissions(role)
            ));
        }
        
        // Decoration
        GUIItems.applyBorder(gui, "cyan");
        GUIItems.fillEmpty(gui);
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
    
    private static String getRoleColor(com.server.islands.data.IslandMember.IslandRole role) {
        switch (role) {
            case OWNER: return "§6";
            case CO_OWNER: return "§e";
            case ADMIN: return "§c";
            case MOD: return "§9";
            case MEMBER: return "§a";
            default: return "§7";
        }
    }
    
    private static String getRolePermissions(com.server.islands.data.IslandMember.IslandRole role) {
        switch (role) {
            case OWNER:
                return "§a✓ §7Full access to everything";
            case CO_OWNER:
                return "§a✓ §7Manage members, settings\n§a✓ §7Invite players\n§a✓ §7Can leave island";
            case ADMIN:
                return "§a✓ §7Manage members\n§a✓ §7Invite players\n§a✓ §7Kick lower ranks";
            case MOD:
                return "§a✓ §7Invite players\n§a✓ §7Build on island";
            case MEMBER:
                return "§a✓ §7Build on island\n§a✓ §7Use facilities";
            default:
                return "§7No permissions";
        }
    }
}
