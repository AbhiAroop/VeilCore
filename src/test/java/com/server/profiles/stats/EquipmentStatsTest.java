package com.server.profiles.stats;

import com.server.items.ItemStatData;
import com.server.items.VanillaEquipment;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.Test;

import static org.junit.Assert.*;

public class EquipmentStatsTest {
    private static final double EPS = .00001;

    @Test public void repeatedScansDoNotStackOrRefillResources() {
        PlayerStats stats = new PlayerStats();
        var bonuses = new ItemStatData.Stats();
        bonuses.health = 300;
        bonuses.mana = 20;
        bonuses.armor = 30;
        bonuses.size = .5;
        stats.applyEquipment(bonuses);
        stats.setCurrentHealth(323);
        stats.setMana(114);
        stats.setFoodLevel(8);
        stats.setExpLevel(27);
        for (int i = 0; i < 50; i++) stats.applyEquipment(bonuses);
        assertEquals(400, stats.getHealth());
        assertEquals(30, stats.getArmor());
        assertEquals(1.5, stats.getSize(), EPS);
        assertEquals(323, stats.getCurrentHealth(), EPS);
        assertEquals(114, stats.getMana());
        assertEquals(8, stats.getFoodLevel());
        assertEquals(27, stats.getExpLevel());

        stats.applyEquipment(new ItemStatData.Stats());
        assertEquals(100, stats.getCurrentHealth(), EPS);
        assertEquals(100, stats.getMana());
        assertEquals(0, stats.getArmor());
        stats.setCurrentHealth(.5);
        stats.setMana(0);
        stats.applyEquipment(bonuses);
        assertEquals(.5, stats.getCurrentHealth(), EPS);
        assertEquals(0, stats.getMana());
    }

    @Test public void attributesRebuildFromPermanentRewardsAndCurrentEquipment() {
        PlayerStats stats = new PlayerStats();
        stats.increaseDefaultMiningSpeed(.1);
        stats.increaseDefaultArmor(3);
        stats.grantStatReward("mining_fortune", 1.5);
        stats.grantStatReward("physical_damage", 2);
        var gear = VanillaEquipment.stats(Material.DIAMOND_PICKAXE);
        gear.add(VanillaEquipment.stats(Material.IRON_HELMET));
        gear.add(VanillaEquipment.stats(Material.IRON_CHESTPLATE));
        stats.applyEquipment(gear);
        assertEquals(14, stats.getPhysicalDamage());
        assertEquals(11, stats.getArmor());
        assertEquals(.8, stats.getMiningSpeed(), EPS);
        assertEquals(2.5, stats.getMiningFortune(), EPS);
        stats.setTemporaryAttackSpeed(.3);
        stats.applyEquipment(VanillaEquipment.stats(Material.FISHING_ROD));
        assertEquals(7, stats.getPhysicalDamage());
        assertEquals(3, stats.getArmor());
        assertEquals(.6, stats.getMiningSpeed(), EPS);
        assertEquals(.8, stats.getAttackSpeed(), EPS);
        assertEquals(1, stats.getFishingFortune(), EPS);
        stats.setTemporaryAttackSpeed(0);
        stats.applyEquipment(VanillaEquipment.stats(Material.DIAMOND_HOE));
        assertEquals(1.0, stats.getAttackSpeed(), EPS);
        assertEquals(0, stats.getFishingFortune(), EPS);
        assertEquals(4, stats.getFarmingFortune(), EPS);
        stats.applyEquipment(new ItemStatData.Stats());
        assertEquals(.5, stats.getAttackSpeed(), EPS);
        assertEquals(0, stats.getFarmingFortune(), EPS);
        assertEquals(7, VanillaEquipment.stats(Material.DIAMOND_PICKAXE).physicalDamage);
        assertEquals(0, VanillaEquipment.stats(Material.DIAMOND_PICKAXE).armor);
    }

    @Test public void movementHasAPositiveBaseAndBonusesNeverStackOnRescan() {
        var stats = new PlayerStats();
        assertEquals(.1, stats.getSpeed(), EPS);
        var boots = new ItemStatData.Stats();
        boots.movementSpeed = .02;
        var equipped = new ItemStatData.Stats();
        equipped.add(boots);
        for (int i = 0; i < 10; i++) stats.applyEquipment(equipped);
        assertEquals(.12, stats.getSpeed(), EPS);
        stats.grantStatReward("speed", .01);
        stats.applyEquipment(equipped);
        assertEquals(.13, stats.getSpeed(), EPS);
        stats.applyEquipment(new ItemStatData.Stats());
        assertEquals(.11, stats.getSpeed(), EPS);
        stats.grantStatReward("speed", -1);
        stats.resetToDefaults();
        assertEquals(.1, stats.getDefaultSpeed(), EPS);
        assertEquals(.1, stats.getSpeed(), EPS);
        for (double invalid : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            stats.setSpeed(invalid);
            assertEquals(.1, stats.getSpeed(), EPS);
        }
    }

    @Test public void onlyMatchingSlotsProvideBonuses() {
        assertTrue(VanillaEquipment.fits(Material.ELYTRA, EquipmentSlot.CHEST));
        assertTrue(VanillaEquipment.fits(Material.TURTLE_HELMET, EquipmentSlot.HEAD));
        assertTrue(VanillaEquipment.fits(Material.SHIELD, EquipmentSlot.OFF_HAND));
        assertFalse(VanillaEquipment.fits(Material.DIAMOND_HELMET, EquipmentSlot.HAND));
        assertFalse(VanillaEquipment.fits(Material.DIAMOND_HELMET, EquipmentSlot.CHEST));
        assertFalse(VanillaEquipment.fits(Material.IRON_SWORD, EquipmentSlot.OFF_HAND));
        assertFalse(VanillaEquipment.fits(Material.IRON_SWORD, EquipmentSlot.HEAD));
        assertFalse(VanillaEquipment.supports(Material.DIAMOND_HORSE_ARMOR));
        assertFalse(VanillaEquipment.supports(Material.STICK));
    }

    @Test public void allPlayerArmorAndToolTiersAreCovered() {
        for (String tier : new String[]{"LEATHER","GOLDEN","CHAINMAIL","IRON","DIAMOND","NETHERITE"}) {
            for (String part : new String[]{"HELMET","CHESTPLATE","LEGGINGS","BOOTS"}) {
                var material = Material.valueOf(tier + "_" + part);
                assertTrue(material.name(), VanillaEquipment.stats(material).armor > 0);
            }
        }
        for (String tier : new String[]{"WOODEN","GOLDEN","STONE","IRON","DIAMOND","NETHERITE"}) {
            for (String part : new String[]{"SWORD","AXE","PICKAXE","SHOVEL","HOE"}) {
                var material = Material.valueOf(tier + "_" + part);
                assertTrue(material.name(), VanillaEquipment.stats(material).physicalDamage > 0);
            }
        }
        assertTrue(VanillaEquipment.stats(Material.TRIDENT).rangedDamage > 0);
        assertTrue(VanillaEquipment.stats(Material.CROSSBOW).rangedDamage > 0);
        assertTrue(VanillaEquipment.stats(Material.MACE).physicalDamage > 0);
    }
}
