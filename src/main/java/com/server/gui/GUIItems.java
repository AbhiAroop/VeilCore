package com.server.gui;

import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.server.gui.GUIHolder.GUIType;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class GUIItems {

    private static final NamespacedKey BLANK_MODEL = NamespacedKey.fromString("veilcore:blank");

    private static final char S1 = 0xF801;
    private static final char S2 = 0xF802;
    private static final char S3 = 0xF803;
    private static final char S4 = 0xF804;
    private static final char S5 = 0xF805;
    private static final char S6 = 0xF806;
    private static final char S7 = 0xF807;
    private static final char S8 = 0xF808;

    private static String patA(char g) { return "" + S6 + S5 + g + S8 + S7 + S3 + S1; }
    private static String patB(char g) { return "" + S6 + S5 + g + S8 + S7 + S4; }
    private static String patC(char g) { return "" + S6 + S5 + g + S8 + S7 + S3 + S2; }
    private static String patD(char g) { return "" + S6 + S5 + g + S8 + S7 + S4 + S3 + S2 + S1; }

    private static final Map<GUIType, String> TITLE_STRINGS = Map.ofEntries(
        Map.entry(GUIType.PLAYER_MENU,          patA((char) 0xE000)),
        Map.entry(GUIType.PROFILE_SELECTION,     patA((char) 0xE001)),
        Map.entry(GUIType.STATS,                 patA((char) 0xE002)),
        Map.entry(GUIType.COSMETICS,             patA((char) 0xE003)),
        Map.entry(GUIType.SKILLS,                patB((char) 0xE004)),
        Map.entry(GUIType.SKILL_MINING,          patB((char) 0xE005)),
        Map.entry(GUIType.SKILL_EXCAVATING,      patB((char) 0xE006)),
        Map.entry(GUIType.SKILL_FISHING,         patB((char) 0xE007)),
        Map.entry(GUIType.SKILL_FARMING,         patB((char) 0xE008)),
        Map.entry(GUIType.SKILL_COMBAT,          patB((char) 0xE009)),
        Map.entry(GUIType.SUBSKILLS,             patB((char) 0xE00A)),
        Map.entry(GUIType.SUBSKILL_CODEX,        patB((char) 0xE00B)),
        Map.entry(GUIType.SKILL_TREE,            patB((char) 0xE00C)),
        Map.entry(GUIType.REWARDS,               patB((char) 0xE00D)),
        Map.entry(GUIType.RESET_TREE,            patB((char) 0xE00E)),
        Map.entry(GUIType.ABILITIES,             patB((char) 0xE00F)),
        Map.entry(GUIType.ABILITY_LIST_PASSIVE,  patB((char) 0xE010)),
        Map.entry(GUIType.ABILITY_LIST_ACTIVE,   patB((char) 0xE011)),
        Map.entry(GUIType.ABILITY_CONFIG,        patB((char) 0xE012)),
        Map.entry(GUIType.CRAFTING,              patB((char) 0xE013)),
        Map.entry(GUIType.ADVANCED_CRAFTING,     patB((char) 0xE014)),
        Map.entry(GUIType.AUTO_CRAFTING,         patB((char) 0xE015)),
        Map.entry(GUIType.STONE_FURNACE,         patB((char) 0xE016)),
        Map.entry(GUIType.CLAY_KILN,             patB((char) 0xE017)),
        Map.entry(GUIType.IRON_FORGE,            patB((char) 0xE018)),
        Map.entry(GUIType.STEEL_FURNACE,         patB((char) 0xE019)),
        Map.entry(GUIType.MAGMATIC_FORGE,        patB((char) 0xE01A)),
        Map.entry(GUIType.ARCANE_CRUCIBLE,       patB((char) 0xE01B)),
        Map.entry(GUIType.VOID_EXTRACTOR,        patB((char) 0xE01C)),
        Map.entry(GUIType.ANVIL,                 patB((char) 0xE01D)),
        Map.entry(GUIType.ENCHANTMENT_ALTAR,     patC((char) 0xE01E)),
        Map.entry(GUIType.CROP_BREEDER,          patC((char) 0xE01F)),
        Map.entry(GUIType.ISLAND_MENU,           patD((char) 0xE020)),
        Map.entry(GUIType.ISLAND_CREATE,         patD((char) 0xE021)),
        Map.entry(GUIType.ISLAND_INFO,           patD((char) 0xE022)),
        Map.entry(GUIType.ISLAND_UPGRADES,       patD((char) 0xE023)),
        Map.entry(GUIType.ISLAND_SETTINGS,       patD((char) 0xE024)),
        Map.entry(GUIType.ISLAND_CHALLENGES,     patD((char) 0xE025)),
        Map.entry(GUIType.CHALLENGE_BOARD,       patD((char) 0xE026)),
        Map.entry(GUIType.CHALLENGE_ROUTE,       patD((char) 0xE027)),
        Map.entry(GUIType.ISLAND_SHOP,           patD((char) 0xE028)),
        Map.entry(GUIType.ISLAND_MEMBERS,        patD((char) 0xE029)),
        Map.entry(GUIType.ISLAND_VISIT,          patD((char) 0xE02A)),
        Map.entry(GUIType.ISLAND_INVITE,         patD((char) 0xE02B)),
        Map.entry(GUIType.ISLAND_ROLES,          patD((char) 0xE02C)),
        Map.entry(GUIType.ISLAND_TRANSFER,       patD((char) 0xE02D)),
        Map.entry(GUIType.ISLAND_LEAVE,          patD((char) 0xE02E)),
        Map.entry(GUIType.ISLAND_DELETE,         patD((char) 0xE02F))
    );

    private static final Map<GUIType, Integer> ROW_COUNTS = Map.ofEntries(
        Map.entry(GUIType.PLAYER_MENU, 6),
        Map.entry(GUIType.PROFILE_SELECTION, 6),
        Map.entry(GUIType.STATS, 6),
        Map.entry(GUIType.COSMETICS, 6),
        Map.entry(GUIType.SKILLS, 6),
        Map.entry(GUIType.SKILL_MINING, 6),
        Map.entry(GUIType.SKILL_EXCAVATING, 6),
        Map.entry(GUIType.SKILL_FISHING, 6),
        Map.entry(GUIType.SKILL_FARMING, 6),
        Map.entry(GUIType.SKILL_COMBAT, 6),
        Map.entry(GUIType.SUBSKILLS, 6),
        Map.entry(GUIType.SUBSKILL_CODEX, 6),
        Map.entry(GUIType.SKILL_TREE, 6),
        Map.entry(GUIType.REWARDS, 6),
        Map.entry(GUIType.RESET_TREE, 3),
        Map.entry(GUIType.ABILITIES, 6),
        Map.entry(GUIType.ABILITY_LIST_PASSIVE, 6),
        Map.entry(GUIType.ABILITY_LIST_ACTIVE, 6),
        Map.entry(GUIType.ABILITY_CONFIG, 5),
        Map.entry(GUIType.CRAFTING, 6),
        Map.entry(GUIType.ADVANCED_CRAFTING, 6),
        Map.entry(GUIType.AUTO_CRAFTING, 6),
        Map.entry(GUIType.STONE_FURNACE, 6),
        Map.entry(GUIType.CLAY_KILN, 6),
        Map.entry(GUIType.IRON_FORGE, 6),
        Map.entry(GUIType.STEEL_FURNACE, 6),
        Map.entry(GUIType.MAGMATIC_FORGE, 6),
        Map.entry(GUIType.ARCANE_CRUCIBLE, 6),
        Map.entry(GUIType.VOID_EXTRACTOR, 6),
        Map.entry(GUIType.ANVIL, 4),
        Map.entry(GUIType.ENCHANTMENT_ALTAR, 6),
        Map.entry(GUIType.CROP_BREEDER, 4),
        Map.entry(GUIType.ISLAND_MENU, 6),
        Map.entry(GUIType.ISLAND_CREATE, 4),
        Map.entry(GUIType.ISLAND_INFO, 6),
        Map.entry(GUIType.ISLAND_UPGRADES, 6),
        Map.entry(GUIType.ISLAND_SETTINGS, 6),
        Map.entry(GUIType.ISLAND_CHALLENGES, 6),
        Map.entry(GUIType.CHALLENGE_BOARD, 6),
        Map.entry(GUIType.CHALLENGE_ROUTE, 6),
        Map.entry(GUIType.ISLAND_SHOP, 6),
        Map.entry(GUIType.ISLAND_MEMBERS, 6),
        Map.entry(GUIType.ISLAND_VISIT, 6),
        Map.entry(GUIType.ISLAND_INVITE, 6),
        Map.entry(GUIType.ISLAND_ROLES, 6),
        Map.entry(GUIType.ISLAND_TRANSFER, 6),
        Map.entry(GUIType.ISLAND_LEAVE, 3),
        Map.entry(GUIType.ISLAND_DELETE, 3)
    );

    public static Component title(GUIType type) {
        String ts = TITLE_STRINGS.get(type);
        if (ts == null) return Component.text("Menu");
        return Component.text(ts)
                .font(Key.key("veilcore", "gui"))
                .color(NamedTextColor.WHITE);
    }

    public static Inventory create(GUIType type) {
        int rows = ROW_COUNTS.getOrDefault(type, 6);
        return Bukkit.createInventory(new GUIHolder(type), rows * 9, title(type));
    }

    public static ItemStack blank() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.empty());
        meta.setItemModel(BLANK_MODEL);
        item.setItemMeta(meta);
        return item;
    }

    public static void fillBlank(Inventory inv) {
        ItemStack b = blank();
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, b);
            }
        }
    }

    @Deprecated
    public static void fillEmpty(Inventory inv) {
        fillBlank(inv);
    }

    @Deprecated
    public static void applyBorder(Inventory inv) {}

    @Deprecated
    public static void applyBorder(Inventory inv, String theme) {}

    @Deprecated
    public static ItemStack filler() { return blank(); }

    @Deprecated
    public static ItemStack divider() { return blank(); }

    @Deprecated
    public static ItemStack borderPurple() { return blank(); }

    @Deprecated
    public static ItemStack corner() { return blank(); }

    @Deprecated
    public static ItemStack confirmButton(String name) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        meta.setItemModel(BLANK_MODEL);
        item.setItemMeta(meta);
        return item;
    }

    @Deprecated
    public static ItemStack cancelButton(String name) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        meta.setItemModel(BLANK_MODEL);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isBlank(ItemStack item) {
        if (item == null) return true;
        if (item.getType() == Material.PAPER && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            NamespacedKey model = meta.getItemModel();
            if (BLANK_MODEL.equals(model)) {
                String name = meta.getDisplayName();
                return name == null || name.isEmpty();
            }
        }
        if (item.getType().name().contains("STAINED_GLASS_PANE")) return true;
        return false;
    }
}
