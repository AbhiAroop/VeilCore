package com.server.items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import com.server.Main;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** Both item creation and tooltip upgrades use the same definitions and stored stat values. */
public final class CustomItems {
    private static final NamespacedKey LORE_VERSION = new NamespacedKey("veilcore", "equipment_lore");
    private static final int VERSION = 2;

    private enum Gear {
        HAT(Material.CARVED_PUMPKIN, 120001, "§5§lWitch's Hat", ItemRarity.RARE, "Cosmetic",
                "A faint smell of smoke clings to the brim.", null, null),
        EDGE(Material.CARROT_ON_A_STICK, 210001, "§7§lApprentice's Edge", ItemRarity.BASIC, "Sword",
                "The first blade an apprentice learns to sharpen.", null, b -> b.physicalDamage(5)),
        STAFF(Material.CARROT_ON_A_STICK, 240001, "§c§lEmberwood Staff", ItemRarity.BASIC, "Staff",
                "The emberwood stays warm, even in the rain.", "fire_beam", b -> b.mana(20)),
        ARCLOOM(Material.CARROT_ON_A_STICK, 250001, "§b§lArcloom", ItemRarity.ARCANE, "Trident",
                "Lightning always finds its way home.", "lightning_throw", b -> b.physicalDamage(35).attackRange(1)),
        CROWN(Material.GOLDEN_HELMET, 230001, "§a§lCrown of Magnus", ItemRarity.ENHANCED, "Head Armor",
                "The crown of the giant king Magnus\nstill remembers his stature.", null, b -> b.health(300).armor(30).magicResist(20).size(.5)),
        FANG(Material.CARROT_ON_A_STICK, 210002, "§c§lSiphon Fang", ItemRarity.BASIC, "Dagger",
                "The fang still feeds with every strike.", null, b -> b.physicalDamage(7).lifeSteal(3)),
        FLESHRAKE(Material.CARROT_ON_A_STICK, 220001, "§4§lFleshrake", ItemRarity.RARE, "Scythe",
                "The runes on its blade pulse like a heartbeat.", "blood_harvest", b -> b.physicalDamage(25).omnivamp(10)),
        SHELL(Material.CARROT_ON_A_STICK, 213001, "§7§lShattered Shell Pickaxe", ItemRarity.BASIC, "Pickaxe",
                "Seashell edges cut clean through stone.", null, b -> b.physicalDamage(3).miningSpeed(.1)),
        HOOD(Material.LEATHER_HELMET, 230002, "§6§lWanderer's Weave Hood", ItemRarity.BASIC, "Head Armor",
                "Threads of silver shimmer in the rain.", null, b -> b.health(3).armor(1)),
        TUNIC(Material.LEATHER_CHESTPLATE, 231001, "§6§lWanderer's Weave Tunic", ItemRarity.BASIC, "Chest Armor",
                "The weave shifts with every step.", null, b -> b.health(3).armor(1)),
        PANTS(Material.LEATHER_LEGGINGS, 232001, "§6§lWanderer's Weave Pants", ItemRarity.BASIC, "Leg Armor",
                "A thousand miles and not a single fray.", null, b -> b.health(3).armor(1)),
        BOOTS(Material.LEATHER_BOOTS, 233001, "§6§lWanderer's Weave Boots", ItemRarity.BASIC, "Foot Armor",
                "The soles seem to know the trail.", null, b -> b.health(3).armor(1)),
        RUSTY(Material.CARROT_ON_A_STICK, 213002, "§7§lRusty-Crumbled Pickaxe", ItemRarity.BASIC, "Pickaxe",
                "Rust flakes off with every swing.", null, b -> b.miningSpeed(.1).miningFortune(1)),
        ROOT(Material.CARROT_ON_A_STICK, 213003, "§7§lRoot-Cracked Pickaxe", ItemRarity.BASIC, "Pickaxe",
                "Roots wind around the cracked handle.", null, b -> b.miningSpeed(.2).miningFortune(2)),
        COPPER(Material.CARROT_ON_A_STICK, 213004, "§7§lCopperhead Pickaxe", ItemRarity.BASIC, "Pickaxe",
                "A vein of copper gleams along the edge.", null, b -> b.physicalDamage(5).miningSpeed(.3).miningFortune(5)),
        FORGED(Material.CARROT_ON_A_STICK, 213005, "§7§lForged Copper Pickaxe", ItemRarity.BASIC, "Pickaxe",
                "Perfectly balanced after a hundred blows\non the smith’s anvil.", null, b -> b.physicalDamage(7).miningSpeed(.3).miningFortune(7)),
        BAMBOO(Material.FISHING_ROD, 240001, "§a§lBamboo Rod", ItemRarity.BASIC, "Fishing Rod",
                "The bamboo bends until the line sings.", null, b -> b.physicalDamage(3).lurePotency(1));

        final Material material;
        final int model;
        final String name;
        final ItemRarity rarity;
        final String kind;
        final String description;
        final String ability;
        final UnaryOperator<ItemStatData.Builder> stats;

        Gear(Material material, int model, String name, ItemRarity rarity, String kind,
                String description, String ability, UnaryOperator<ItemStatData.Builder> stats) {
            this.material = material;
            this.model = model;
            this.name = name;
            this.rarity = rarity;
            this.kind = kind;
            this.description = description;
            this.ability = ability;
            this.stats = stats;
        }

        ItemStack create() {
            ItemStack item = new ItemStack(material);
            var meta = item.getItemMeta();
            meta.setCustomModelData(model);
            meta.displayName(EquipmentLore.upright(name));
            var tags = meta.getPersistentDataContainer();
            if (this == EDGE) {
                tags.set(new NamespacedKey(Main.getInstance(), "hit_counter"), PersistentDataType.INTEGER, 0);
            }
            if (ability != null) {
                tags.set(new NamespacedKey(Main.getInstance(), "ability_id"), PersistentDataType.STRING, ability);
                tags.set(new NamespacedKey(Main.getInstance(), "cooldown"), PersistentDataType.LONG, 0L);
            }
            item.setItemMeta(meta);
            if (stats != null) item = stats.apply(new ItemStatData.Builder(item)).build();
            writeLore(item, List.of());
            return item;
        }

        void writeLore(ItemStack item, List<Component> extra) {
            var lore = EquipmentLore.lines(rarity, kind, ItemStatData.getStats(item));
            switch (this) {
                case HAT -> lore.add(EquipmentLore.upright("§7Equip with §f/cosmetics"));
                case EDGE -> EquipmentLore.ability(lore, "Precision Strike", 0, 0,
                        "§7Every fifth hit deals §c+3 physical damage§7.");
                case STAFF -> EquipmentLore.ability(lore, "Fire Beam", 30, 20,
                        "§7Fire a beam up to §f10 blocks§7, burning",
                        "§7enemies for §b3 magic damage §7per second.");
                case ARCLOOM -> EquipmentLore.ability(lore, "Lightning Throw", 20, 10,
                        "§7Pierce enemies for §c10 §7plus §c10% §7of your",
                        "§7physical damage. Returns after §f2 seconds§7.");
                case FLESHRAKE -> EquipmentLore.ability(lore, "Blood Harvest", 40, 10,
                        "§7Sweep a cone for §b50 magic damage§7.",
                        "§7Hit §f3+ targets §7to deal §b80 §7to each.");
                case BAMBOO -> EquipmentLore.ability(lore, "Quick Cast", 0, 0,
                        "§7Reduces the wait for a bite.");
                default -> { }
            }
            EquipmentLore.description(lore, description);
            EquipmentLore.appendExtra(lore, extra);
            var meta = item.getItemMeta();
            meta.lore(lore);
            meta.getPersistentDataContainer().set(LORE_VERSION, PersistentDataType.INTEGER, VERSION);
            item.setItemMeta(meta);
        }
    }

    private static final Gear[] GEAR = Gear.values();

    // The Bamboo Rod and Emberwood Staff share a model number, so both fields matter.
    private static Gear find(ItemStack item) {
        var model = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (model == null || model.floats().isEmpty()) return null;
        float id = model.floats().getFirst();
        for (Gear gear : GEAR) {
            if (item.getType() == gear.material && id == gear.model) return gear;
        }
        return null;
    }

    static boolean needsLore(ItemStack item) {
        return find(item) != null && (!item.hasData(DataComponentTypes.LORE)
                || item.getPersistentDataContainer().getOrDefault(LORE_VERSION, PersistentDataType.INTEGER, 0) != VERSION);
    }

    static ItemStack upgradeLore(ItemStack item) {
        if (!needsLore(item)) return item;
        Gear gear = find(item);
        var meta = item.getItemMeta();
        List<Component> extra = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        // Older templates ended with a dark gray flavor paragraph followed by an empty line.
        // Keep any extra lines, including the enchantment section, as original components.
        var plain = PlainTextComponentSerializer.plainText();
        if (!extra.isEmpty() && plain.serialize(extra.getFirst()).equals("Rarity: " + gear.rarity.getDisplayName())) {
            var old = meta.getLore();
            int end = 0;
            for (int i = 1; i < old.size(); i++) {
                if (old.get(i).contains("Enchantments")) break;
                if (!old.get(i).startsWith("§8")) continue;
                end = i;
                while (end < old.size() && old.get(end).startsWith("§8")) end++;
                if (end < old.size() && old.get(end).isBlank()) end++;
                break;
            }
            extra.subList(0, end).clear();
        }
        ItemStack result = item.clone();
        if (gear.stats != null && !ItemStatData.hasStoredStats(item)) result = withLegacyStats(result);
        if (gear.name.equals(meta.getDisplayName())) {
            var updated = result.getItemMeta();
            updated.displayName(EquipmentLore.upright(gear.name));
            result.setItemMeta(updated);
        }
        gear.writeLore(result, extra);
        return result;
    }

    static ItemStack withLegacyStats(ItemStack item) {
        Gear gear = find(item);
        if (gear == null || gear.stats == null) return item;
        return gear.stats.apply(new ItemStatData.Builder(item)).build();
    }

    public static ItemStack createWitchHat() { return Gear.HAT.create(); }
    public static ItemStack createApprenticeEdge() { return Gear.EDGE.create(); }
    public static ItemStack createEmberwoodStaff() { return Gear.STAFF.create(); }
    public static ItemStack createArcloom() { return Gear.ARCLOOM.create(); }
    public static ItemStack createCrownOfMagnus() { return Gear.CROWN.create(); }
    public static ItemStack createSiphonFang() { return Gear.FANG.create(); }
    public static ItemStack createFleshrake() { return Gear.FLESHRAKE.create(); }
    public static ItemStack createShatteredShellPickaxe() { return Gear.SHELL.create(); }
    public static ItemStack createWanderersWeaveHood() { return Gear.HOOD.create(); }
    public static ItemStack createWanderersWeaveTunic() { return Gear.TUNIC.create(); }
    public static ItemStack createWanderersWeaveLeggings() { return Gear.PANTS.create(); }
    public static ItemStack createWanderersWeaveBoots() { return Gear.BOOTS.create(); }
    public static ItemStack createRustyCrumbledPickaxe() { return Gear.RUSTY.create(); }
    public static ItemStack createRootCrackedPickaxe() { return Gear.ROOT.create(); }
    public static ItemStack createCopperheadPickaxe() { return Gear.COPPER.create(); }
    public static ItemStack createForgedCopperPickaxe() { return Gear.FORGED.create(); }
    public static ItemStack createBambooRod() { return Gear.BAMBOO.create(); }
}
