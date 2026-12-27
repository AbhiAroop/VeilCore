package com.server.items;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** Material definitions supply both the displayed lines and the actual bonuses. */
public final class VanillaEquipment {
    private static final NamespacedKey MARKER = new NamespacedKey("veilcore", "vanilla_equipment");
    private static final String VERSION = "2/";
    private static final Map<Material, ItemStatData.Stats> VALUES = new EnumMap<>(Material.class);
    private static final Pattern STAT_LINE = Pattern.compile(
            "(Physical Damage|Ranged Damage|Attack Speed|Armor|Mining Speed|Farming Fortune|Fishing Fortune): \\+\\d+(?:\\.\\d+)?");
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    static {
        tools("WOODEN", 4, .05);
        tools("GOLDEN", 4, .3);
        tools("STONE", 5, .1);
        tools("COPPER", 5, .125);
        tools("IRON", 6, .15);
        tools("DIAMOND", 7, .2);
        tools("NETHERITE", 8, .25);
        armor("LEATHER", 1, 3, 2, 1);
        armor("COPPER", 2, 4, 3, 1);
        armor("GOLDEN", 2, 5, 3, 1);
        armor("CHAINMAIL", 2, 5, 4, 1);
        armor("IRON", 2, 6, 5, 2);
        armor("DIAMOND", 3, 8, 6, 3);
        armor("NETHERITE", 3, 8, 6, 3);
        register(Material.TURTLE_HELMET).armor = 2;
        register(Material.ELYTRA).armor = 1;
        register(Material.SHIELD).armor = 2;
        register(Material.BOW).rangedDamage = 5;
        register(Material.CROSSBOW).rangedDamage = 7;
        register(Material.MACE).physicalDamage = 6;
        ItemStatData.Stats trident = register(Material.TRIDENT);
        trident.physicalDamage = 9;
        trident.rangedDamage = 8;
        register(Material.FISHING_ROD).fishingFortune = 1;
        register(Material.SHEARS).miningSpeed = .1;
        for (Material tool : List.of(Material.BRUSH, Material.FLINT_AND_STEEL,
                Material.CARROT_ON_A_STICK, Material.WARPED_FUNGUS_ON_A_STICK)) {
            register(tool).physicalDamage = 1;
        }
    }

    private VanillaEquipment() {}

    private static ItemStatData.Stats register(Material material) {
        var stats = new ItemStatData.Stats();
        VALUES.put(material, stats);
        return stats;
    }

    private static void tools(String tier, int damage, double miningSpeed) {
        // Spears retain their native charge, range and kinetic weapon components.
        var spear = register(Material.valueOf(tier + "_SPEAR"));
        spear.physicalDamage = damage - 3;
        spear.attackSpeed = .5;
        for (String kind : List.of("SWORD", "AXE", "PICKAXE", "SHOVEL", "HOE")) {
            var stats = register(Material.valueOf(tier + "_" + kind));
            stats.physicalDamage = damage;
            stats.attackSpeed = .5;
            if (kind.equals("HOE")) stats.farmingFortune = damage - 3;
            else if (!kind.equals("SWORD")) stats.miningSpeed = miningSpeed;
        }
    }

    private static void armor(String tier, int head, int chest, int legs, int feet) {
        register(Material.valueOf(tier + "_HELMET")).armor = head;
        register(Material.valueOf(tier + "_CHESTPLATE")).armor = chest;
        register(Material.valueOf(tier + "_LEGGINGS")).armor = legs;
        register(Material.valueOf(tier + "_BOOTS")).armor = feet;
    }

    public static boolean supports(Material type) {
        return VALUES.containsKey(type);
    }

    public static ItemStatData.Stats stats(Material type) {
        var result = new ItemStatData.Stats();
        if (supports(type)) result.add(VALUES.get(type));
        return result;
    }

    public static boolean fits(Material type, EquipmentSlot slot) {
        String name = type.name();
        if (name.endsWith("_HELMET") || name.endsWith("_HEAD") || name.endsWith("_SKULL")
                || type == Material.CARVED_PUMPKIN) return slot == EquipmentSlot.HEAD;
        if (name.endsWith("_CHESTPLATE") || type == Material.ELYTRA) return slot == EquipmentSlot.CHEST;
        if (name.endsWith("_LEGGINGS")) return slot == EquipmentSlot.LEGS;
        if (name.endsWith("_BOOTS")) return slot == EquipmentSlot.FEET;
        return slot == EquipmentSlot.HAND || (slot == EquipmentSlot.OFF_HAND && type == Material.SHIELD);
    }

    public static boolean needsUpdate(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        if (item.hasData(DataComponentTypes.CUSTOM_MODEL_DATA)) return CustomItems.needsLore(item);
        if (!supports(item.getType())) return false;
        return !(VERSION + item.getType().name()).equals(item.getPersistentDataContainer().get(MARKER, PersistentDataType.STRING))
                || !item.hasData(DataComponentTypes.LORE);
    }

    /** Return the original instance when unchanged so inventory writes never feed back into slot events. */
    public static ItemStack enhance(ItemStack item) {
        if (item == null || item.getType().isAir()) return item;
        if (item.hasData(DataComponentTypes.CUSTOM_MODEL_DATA)) item = CustomItems.upgradeLore(item);
        if (!supports(item.getType())) return item;
        String previous = item.getPersistentDataContainer().get(MARKER, PersistentDataType.STRING);
        String version = VERSION + item.getType().name();
        ItemMeta meta = item.getItemMeta();
        boolean stored = ItemStatData.hasStoredStats(item);
        if (meta.hasCustomModelData() || stored) {
            if (!stored) {
                ItemStack upgraded = CustomItems.withLegacyStats(item);
                if (upgraded == item) return item;
                item = upgraded;
            }
            return withoutVanillaBonuses(item, false);
        }

        List<Component> lore = meta.lore();
        lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
        List<Component> header = EquipmentLore.lines(ItemRarity.BASIC, EquipmentLore.kind(item.getType()),
                VALUES.get(item.getType()));
        if (version.equals(previous) && lore.size() >= header.size()
                && lore.subList(0, header.size()).equals(header)) {
            return withoutVanillaBonuses(item, false);
        }

        // Replace just our own block, including the earlier "Rarity / Physical Damage: +7.0" format.
        boolean legacy = previous == null && !lore.isEmpty() && PLAIN.serialize(lore.getFirst()).equals("Rarity: Basic");
        if (previous != null && previous.startsWith(VERSION)) {
            // Smithing transfers the original item's header to the new material.
            if (!lore.isEmpty() && PLAIN.serialize(lore.getFirst()).startsWith("BASIC  •  ")) {
                lore.removeFirst();
                if (!lore.isEmpty() && PLAIN.serialize(lore.getFirst()).isBlank()) lore.removeFirst();
                while (!lore.isEmpty() && STAT_LINE.matcher(EquipmentLore.statText(lore.getFirst())).matches()) {
                    lore.removeFirst();
                }
            }
        } else if (previous != null || legacy) {
            if (!lore.isEmpty() && PLAIN.serialize(lore.getFirst()).startsWith("Rarity: ")) lore.removeFirst();
            if (previous != null && !lore.isEmpty() && PLAIN.serialize(lore.getFirst()).isBlank()) lore.removeFirst();
            if (!lore.isEmpty() && PLAIN.serialize(lore.getFirst()).equals("Stats:")) lore.removeFirst();
            while (!lore.isEmpty() && STAT_LINE.matcher(PLAIN.serialize(lore.getFirst())).matches()) lore.removeFirst();
        }
        EquipmentLore.appendExtra(header, lore);
        meta.lore(header);
        meta.getPersistentDataContainer().set(MARKER, PersistentDataType.STRING, version);
        ItemStack result = item.clone();
        result.setItemMeta(meta);
        return withoutVanillaBonuses(result, legacy);
    }

    // VeilCore handles damage, armor and attack speed. Keep other effects such as knockback resistance.
    private static ItemStack withoutVanillaBonuses(ItemStack item, boolean legacy) {
        var attributes = item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (attributes == null || attributes.modifiers().isEmpty()) return item;
        var kept = ItemAttributeModifiers.itemAttributes();
        boolean changed = false;
        for (var entry : attributes.modifiers()) {
            var key = entry.modifier().getKey();
            boolean vanilla = key.getNamespace().equals("minecraft") && (key.getKey().equals("base_attack_speed")
                    || key.getKey().equals("base_attack_damage") || (key.getKey().startsWith("armor.")
                    && (entry.attribute() == Attribute.ARMOR || entry.attribute() == Attribute.ARMOR_TOUGHNESS)));
            boolean oldSpeed = legacy && entry.attribute() == Attribute.ATTACK_SPEED
                    && entry.modifier().getOperation() == AttributeModifier.Operation.ADD_NUMBER
                    && entry.modifier().getAmount() == .5 && key.getKey().length() == 36;
            if (vanilla || oldSpeed) {
                changed = true;
            } else {
                kept.addModifier(entry.attribute(), entry.modifier(), entry.getGroup());
            }
        }
        if (!changed) return item;
        ItemStack result = item.clone();
        // Tooltip visibility lives on the item in TOOLTIP_DISPLAY and survives the clone.
        result.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, kept);
        return result;
    }
}
