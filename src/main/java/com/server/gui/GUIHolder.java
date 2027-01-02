package com.server.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class GUIHolder implements InventoryHolder {

    public enum GUIType {
        PLAYER_MENU, PROFILE_SELECTION, STATS, COSMETICS,
        SKILLS, SKILL_MINING, SKILL_EXCAVATING, SKILL_FISHING, SKILL_FARMING, SKILL_COMBAT,
        SUBSKILLS, SUBSKILL_CODEX, SKILL_TREE, REWARDS, RESET_TREE,
        ABILITIES, ABILITY_LIST_PASSIVE, ABILITY_LIST_ACTIVE, ABILITY_CONFIG,
        CRAFTING, ADVANCED_CRAFTING, AUTO_CRAFTING,
        STONE_FURNACE, CLAY_KILN, IRON_FORGE, STEEL_FURNACE, MAGMATIC_FORGE, ARCANE_CRUCIBLE, VOID_EXTRACTOR,
        ANVIL, ENCHANTMENT_ALTAR,
        CROP_BREEDER,
        ISLAND_MENU, ISLAND_CREATE, ISLAND_INFO, ISLAND_UPGRADES, ISLAND_SETTINGS,
        ISLAND_CHALLENGES, CHALLENGE_BOARD, CHALLENGE_ROUTE,
        ISLAND_SHOP, ISLAND_MEMBERS, ISLAND_VISIT, ISLAND_INVITE,
        ISLAND_ROLES, ISLAND_TRANSFER, ISLAND_LEAVE, ISLAND_DELETE
    }

    private final GUIType type;

    public GUIHolder(GUIType type) {
        this.type = type;
    }

    public GUIType getType() {
        return type;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    public static boolean isType(Inventory inv, GUIType type) {
        return inv.getHolder() instanceof GUIHolder h && h.type == type;
    }

    public static GUIType getType(Inventory inv) {
        return inv.getHolder() instanceof GUIHolder h ? h.type : null;
    }
}
