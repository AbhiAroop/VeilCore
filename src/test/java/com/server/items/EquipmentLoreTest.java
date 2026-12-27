package com.server.items;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.junit.Test;
import static org.junit.Assert.*;

public class EquipmentLoreTest {
    private final PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

    @Test public void copperGearAndSpearsHaveStats() {
        assertEquals(4, VanillaEquipment.stats(Material.COPPER_CHESTPLATE).armor, .0001);
        assertEquals(.125, VanillaEquipment.stats(Material.COPPER_PICKAXE).miningSpeed, .0001);
        for (var item : Material.values()) {
            if (item.name().endsWith("_SPEAR")) {
                assertEquals("Melee", EquipmentLore.kind(item));
                assertTrue(VanillaEquipment.stats(item).physicalDamage > 0);
                assertTrue(VanillaEquipment.stats(item).attackSpeed > 0);
            }
        }
    }

    @Test public void leggingsHaveOneCompactBadgeAndOneStat() {
        var type = Material.GOLDEN_LEGGINGS;
        var lines = EquipmentLore.lines(ItemRarity.BASIC, EquipmentLore.kind(type), VanillaEquipment.stats(type));
        assertEquals(List.of("BASIC  •  Leg Armor", "", "❈ Armor: +3"), lines.stream().map(plain::serialize).toList());
        assertEquals("Armor: +3", EquipmentLore.statText(lines.getLast()));
        for (Component line : lines) assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC));
        assertNotEquals(lines.getLast().children().getFirst().color(), lines.getLast().children().getLast().color());
    }

    @Test public void legacyEnchantmentsUpgradeWithoutChangingNotes() {
        var base = EquipmentLore.lines(ItemRarity.RARE, "Scythe", VanillaEquipment.stats(Material.IRON_AXE));
        var lines = new java.util.ArrayList<>(base);
        Component note = Component.text("Owner's note").decoration(TextDecoration.ITALIC, true);
        EquipmentLore.appendExtra(lines, List.of(Component.empty(), Component.text("          ⚔ Enchantments          "),
                Component.text("• Arc Nexus I [Rare]"), Component.text("  Grants affinity."), note));
        for (Component line : lines.subList(base.size(), lines.size() - 1)) {
            assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC));
        }
        assertEquals("⚔ Enchantments", plain.serialize(lines.get(base.size() + 1)));
        EquipmentLore.removeEnchantments(lines);
        base.add(note);
        assertEquals(base, lines);
    }

    @Test public void onlyFlavorTextIsItalic() {
        var lines = EquipmentLore.lines(ItemRarity.RARE, "Scythe", VanillaEquipment.stats(Material.IRON_AXE));
        EquipmentLore.ability(lines, "Blood Harvest", 40, 10, "§7Sweep a cone for §b50 magic damage§7.");
        for (Component line : lines) assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC));
        assertEquals("40 Mana  •  10s cooldown", plain.serialize(lines.getLast()));
        EquipmentLore.description(lines, "First line\nSecond line");
        assertEquals(TextDecoration.State.TRUE, lines.getLast().decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE, lines.get(lines.size()-2).decoration(TextDecoration.ITALIC));
    }
}
