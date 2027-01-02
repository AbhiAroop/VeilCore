package com.server.items;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import io.papermc.paper.datacomponent.item.UseCooldown;
import io.papermc.paper.datacomponent.item.UseEffects;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** The numeric ID is still used by VeilCore. The client resolves only the namespaced item model. */
enum StarterWeapon {
    GREATSWORD(Material.IRON_SWORD, 210003, "recruits_greatsword", 25),
    DAGGER(Material.IRON_SWORD, 210004, "cutpurse_dagger", 19),
    AXE(Material.IRON_AXE, 211001, "woodcutters_axe", 24),
    MALLET(Material.IRON_AXE, 211002, "mossrock_mallet", 29),
    SCYTHE(Material.IRON_HOE, 220002, "farmhands_scythe", 27),
    BOW(Material.BOW, 241001, "greenwood_bow", 0),
    CROSSBOW(Material.CROSSBOW, 241002, "tinkers_crossbow", 0);

    final Material material;
    final int id;
    final Key model;
    final int attackTicks;

    StarterWeapon(Material material, int id, String name, int attackTicks) {
        this.material = material;
        this.id = id;
        this.model = Key.key("starter_weapons", name);
        this.attackTicks = attackTicks;
    }

    boolean needsUpgrade(ItemStack item) {
        return item.getType() != material || !model.equals(item.getData(DataComponentTypes.ITEM_MODEL))
                || (attackTicks > 0 && (!item.hasData(DataComponentTypes.CONSUMABLE)
                || !item.hasData(DataComponentTypes.USE_COOLDOWN)));
    }

    ItemStack apply(ItemStack item) {
        if (item.getType() != material) item = item.withType(material);
        item.setData(DataComponentTypes.ITEM_MODEL, model);
        if (attackTicks > 0) {
            // Supply using_item/use_duration without an eating pose, slowdown or particles.
            item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()
                    .consumeSeconds(9999).animation(ItemUseAnimation.NONE)
                    .hasConsumeParticles(false).sound(Key.key("minecraft", "intentionally_empty")));
            item.setData(DataComponentTypes.USE_EFFECTS, UseEffects.useEffects()
                    .canSprint(true).speedMultiplier(1).interactVibrations(false));
            item.setData(DataComponentTypes.ATTACK_ANIMATION, SwingAnimation.swingAnimation()
                    .type(SwingAnimation.Animation.NONE).duration(attackTicks));
            item.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(attackTicks / 20f)
                    .cooldownGroup(model));
        }
        return VanillaEquipment.withoutVanillaBonuses(item, false);
    }
}
