package com.server.items;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.Material;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** All equipment uses explicit text decorations. Minecraft otherwise italicizes lore by default. */
public final class EquipmentLore {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final String ENCHANTMENTS = "⚔ Enchantments";
    private static final TextColor LABEL = TextColor.color(0xD3DAE6);
    private static final TextColor MUTED = TextColor.color(0x96A3BA);
    private static final TextColor GOLD = TextColor.color(0xFFD27A);
    private static final TextColor MANA = TextColor.color(0x7BD9FF);
    private static final Component DOT = Component.text("  •  ", TextColor.color(0x626E86));
    private static final Component GAP = Component.empty().decoration(TextDecoration.ITALIC, false);

    private EquipmentLore() {}

    static Component upright(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public static Component upright(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    static Component badge(ItemRarity rarity, String kind) {
        int color = switch (rarity) {
            case BASIC -> 0xBCC7D9;
            case ENHANCED -> 0x7BE6A1;
            case RARE -> 0x79ABFF;
            case ARCANE -> 0xBD92FF;
            case CELESTIAL -> 0xFFD27A;
            case ETHEREAL -> 0xFF9CDB;
            case ASCENDANT -> 0xFF7777;
        };
        return upright("", MUTED)
                .append(Component.text(rarity.name(), TextColor.color(color), TextDecoration.BOLD))
                .append(DOT).append(Component.text(kind));
    }

    static boolean hasBadge(Component line) {
        String text = PLAIN.serialize(line);
        for (ItemRarity rarity : ItemRarity.values()) {
            if (text.startsWith(rarity.name() + "  •  ")) return true;
        }
        return false;
    }

    static String kind(Material type) {
        String name = type.name();
        if (name.endsWith("_HELMET")) return "Head Armor";
        if (name.endsWith("_CHESTPLATE")) return "Chest Armor";
        if (name.endsWith("_LEGGINGS")) return "Leg Armor";
        if (name.endsWith("_BOOTS")) return "Foot Armor";
        if (name.endsWith("_SWORD") || name.endsWith("_SPEAR") || name.endsWith("_AXE") || type == Material.MACE) return "Melee";
        return switch (type) {
            case BOW, CROSSBOW -> "Ranged";
            case TRIDENT -> "Hybrid";
            case SHIELD -> "Shield";
            case ELYTRA -> "Wings";
            case FISHING_ROD -> "Fishing";
            default -> name.endsWith("_PICKAXE") ? "Mining" : name.endsWith("_HOE") ? "Farming" : "Tool";
        };
    }

    static List<Component> lines(ItemRarity rarity, String kind, ItemStatData.Stats stats) {
        List<Component> lines = new ArrayList<>();
        lines.add(badge(rarity, kind));
        lines.add(GAP);
        stat(lines, "❤", "Health", stats.health, 0xFF737D);
        stat(lines, "❈", "Armor", stats.armor, 0x73EDA0);
        stat(lines, "✧", "Magic Resist", stats.magicResist, 0x84C2FF);
        stat(lines, "⚔", "Physical Damage", stats.physicalDamage, 0xFF826C);
        stat(lines, "➶", "Ranged Damage", stats.rangedDamage, 0xFFAD72);
        stat(lines, "✦", "Magic Damage", stats.magicDamage, 0xB89CFF);
        stat(lines, "✎", "Mana", stats.mana, 0x7BD9FF);
        stat(lines, "➤", "Movement Speed", stats.movementSpeed, 0x78E2CE);
        stat(lines, "⚡", "Attack Speed", stats.attackSpeed, 0xFFDD76);
        stat(lines, "↔", "Attack Range", stats.attackRange, 0xFFDD76);
        stat(lines, "↕", "Size", stats.size, 0xFFDD76);
        stat(lines, "♥", "Lifesteal", stats.lifeSteal, 0xFF8FBD);
        stat(lines, "♥", "Omnivamp", stats.omnivamp, 0xE89AFF);
        stat(lines, "⛏", "Mining Speed", stats.miningSpeed, 0x8FBDFF);
        stat(lines, "◆", "Mining Fortune", stats.miningFortune, 0xFFD27A);
        stat(lines, "☘", "Farming Fortune", stats.farmingFortune, 0xA1ED81);
        stat(lines, "≈", "Fishing Fortune", stats.fishingFortune, 0x67E1E6);
        stat(lines, "≈", "Lure Potency", stats.lurePotency, 0x67E1E6);
        return lines;
    }

    private static void stat(List<Component> lines, String icon, String label, double value, int rgb) {
        if (value == 0) return;
        String number = (value > 0 ? "+" : "") + BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
        if (label.equals("Lifesteal") || label.equals("Omnivamp")) number += "%";
        var accent = TextColor.color(rgb);
        lines.add(upright(icon + " ", accent).append(Component.text(label + ": ", LABEL))
                .append(Component.text(number, accent)));
    }

    static void ability(List<Component> lore, String name, int mana, int seconds, String... details) {
        lore.add(GAP);
        lore.add(upright("✦ " + name, GOLD).append(DOT)
                .append(Component.text(mana > 0 ? "Right-click" : "Passive", MUTED)));
        for (String detail : details) lore.add(upright(detail));
        if (mana > 0) {
            lore.add(upright(mana + " Mana", MANA).append(DOT).append(Component.text(seconds + "s cooldown", GOLD)));
        }
    }

    static void description(List<Component> lore, String description) {
        if (lore.size() > 2) lore.add(GAP);
        for (String line : description.split("\\n")) {
            lore.add(Component.text(line, MUTED).decoration(TextDecoration.ITALIC, true));
        }
    }

    public static void enchantmentHeading(List<Component> lore) {
        lore.add(GAP);
        lore.add(upright(ENCHANTMENTS, GOLD));
    }

    // Older headers used strikethrough spaces on both sides. Each entry has a bullet and an indented detail.
    // Limit changes to those lines so notes following the enchantments survive another enchant or anvil use.
    private static int enchantmentEnd(List<Component> lore, int header) {
        int end = header + 1;
        while (end < lore.size() && PLAIN.serialize(lore.get(end)).startsWith("• ")) {
            end++;
            if (end < lore.size() && PLAIN.serialize(lore.get(end)).startsWith("  ")) end++;
        }
        return end;
    }

    public static void removeEnchantments(List<Component> lore) {
        for (int i = lore.size() - 1; i >= 0; i--) {
            if (!PLAIN.serialize(lore.get(i)).trim().equals(ENCHANTMENTS)) continue;
            int start = i > 0 && PLAIN.serialize(lore.get(i - 1)).isBlank() ? i - 1 : i;
            lore.subList(start, enchantmentEnd(lore, i)).clear();
            i = start;
        }
    }

    static void appendExtra(List<Component> lore, List<Component> extra) {
        for (int i = 0; i < extra.size(); i++) {
            if (!PLAIN.serialize(extra.get(i)).trim().equals(ENCHANTMENTS)) {
                lore.add(extra.get(i));
                continue;
            }
            if (!lore.isEmpty() && PLAIN.serialize(lore.getLast()).isBlank()) lore.removeLast();
            enchantmentHeading(lore);
            int end = enchantmentEnd(extra, i);
            while (i + 1 < end) lore.add(extra.get(++i).decoration(TextDecoration.ITALIC, false));
        }
    }

    /** Keep the NPCs' older display-text reader compatible with both versions of stat rows. */
    public static String statText(Component line) {
        String text = PLAIN.serialize(line).trim();
        return text.length() > 2 && text.charAt(1) == ' ' && !Character.isLetterOrDigit(text.charAt(0))
                ? text.substring(2) : text;
    }
}
