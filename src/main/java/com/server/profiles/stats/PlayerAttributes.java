package com.server.profiles.stats;

import java.util.List;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/** One transient modifier per stat. Leave potion, equipment and third-party modifiers intact. */
final class PlayerAttributes {
    private record Binding(Attribute attribute, NamespacedKey key, UUID legacyId) {
        Binding(Attribute attribute, String name) {
            this(attribute, new NamespacedKey("veilcore", "stats/" + name), null);
        }

        Binding(Attribute attribute, String name, int legacyId) {
            this(attribute, new NamespacedKey("veilcore", "stats/" + name),
                    UUID.fromString("10000000-0000-0000-0000-00000000000" + legacyId));
        }

        void set(Player player, double target) {
            var instance = player.getAttribute(attribute);
            if (instance == null) return;
            // Paper's generic defaults differ from player bases (movement 0.7 vs 0.1, damage 2 vs 1).
            // Using the unmodified base also keeps sprint, potion and other plugins' modifiers independent.
            double amount = target - instance.getBaseValue();
            var old = instance.getModifier(key);
            boolean needed = Double.isFinite(amount) && Math.abs(amount) > 1e-7;
            if (old != null && needed && old.getAmount() == amount
                    && old.getOperation() == AttributeModifier.Operation.ADD_NUMBER) return;
            if (old != null) instance.removeModifier(key);
            if (needed) {
                instance.addTransientModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_NUMBER));
            }
        }

        void clear(Player player) {
            var instance = player.getAttribute(attribute);
            if (instance == null) return;
            instance.removeModifier(key);
            if (legacyId == null) return;
            // Older versions used UUID-based, saved modifiers and changed a few base values.
            for (var modifier : instance.getModifiers()) {
                if (modifier.getKey().getKey().equals(legacyId.toString()) || modifier.getName().startsWith("veilcore.")) {
                    instance.removeModifier(modifier);
                }
            }
            double base = instance.getBaseValue();
            if (((attribute == Attribute.ATTACK_SPEED || attribute == Attribute.BLOCK_BREAK_SPEED) && base == .5)
                    || (attribute == Attribute.BLOCK_INTERACTION_RANGE && base == 5)) {
                instance.setBaseValue(instance.getDefaultValue());
            }
        }
    }

    private static final Binding HEALTH = new Binding(Attribute.MAX_HEALTH, "health", 1);
    private static final Binding SIZE = new Binding(Attribute.SCALE, "size", 2);
    private static final Binding REACH = new Binding(Attribute.ENTITY_INTERACTION_RANGE, "attack_range", 3);
    private static final Binding ATTACK = new Binding(Attribute.ATTACK_SPEED, "attack_speed", 4);
    private static final Binding MINING = new Binding(Attribute.BLOCK_BREAK_SPEED, "mining_speed", 5);
    private static final Binding BUILD = new Binding(Attribute.BLOCK_INTERACTION_RANGE, "build_range", 6);
    private static final Binding STEP = new Binding(Attribute.STEP_HEIGHT, "step_height", 7);
    private static final Binding JUMP = new Binding(Attribute.JUMP_STRENGTH, "jump_strength", 8);
    private static final Binding MOVE = new Binding(Attribute.MOVEMENT_SPEED, "movement_speed", 9);
    private static final Binding DAMAGE = new Binding(Attribute.ATTACK_DAMAGE, "physical_damage");
    private static final Binding ARMOR = new Binding(Attribute.ARMOR, "armor");
    private static final Binding LUCK = new Binding(Attribute.LUCK, "luck");
    private static final List<Binding> ALL = List.of(HEALTH, SIZE, REACH, ATTACK, MINING, BUILD, STEP, JUMP,
            MOVE, DAMAGE, ARMOR, LUCK);

    static void clear(Player player) {
        ALL.forEach(binding -> binding.clear(player));
    }

    static void apply(Player player, PlayerStats stats) {
        double health = player.getHealth();
        HEALTH.set(player, stats.getHealth());
        SIZE.set(player, stats.getSize());
        REACH.set(player, stats.getAttackRange());
        ATTACK.set(player, stats.getAttackSpeed());
        DAMAGE.set(player, stats.getPhysicalDamage());
        ARMOR.set(player, stats.getArmor());
        LUCK.set(player, stats.getLuck());
        MINING.set(player, stats.getMiningSpeed());
        BUILD.set(player, stats.getBuildRange());
        STEP.set(player, .6 * stats.getSize());
        JUMP.set(player, .42 * Math.sqrt(stats.getSize()));
        MOVE.set(player, stats.getSpeed());
        if (!player.isHealthScaled() || player.getHealthScale() != 20) player.setHealthScale(20);
        if (!player.isDead()) {
            double cap = player.getAttribute(Attribute.MAX_HEALTH).getValue();
            if (health > cap) player.setHealth(cap);
            stats.setCurrentHealth(player.getHealth());
        }
    }
}
