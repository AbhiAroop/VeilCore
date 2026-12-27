package com.server.entities.mobs.modeled;

import java.util.List;
import java.util.function.BiConsumer;

import org.bukkit.Particle;
import org.bukkit.entity.EntityType;

import com.server.Main;
import com.server.entities.CustomEntityManager;
import com.server.entities.MobType;
import com.server.entities.mobs.CustomMob;
import com.server.entities.mobs.modeled.ModeledMob.Ability;
import com.server.entities.mobs.modeled.ModeledMob.Impact;
import com.server.entities.mobs.modeled.ModeledMob.Theme;

import static com.server.entities.mobs.modeled.ModeledMob.Shape.*;

public final class ModeledMobRoster {
    private ModeledMobRoster() {}

    public static void register(Main plugin, CustomEntityManager manager, BiConsumer<String, CustomMob> add) {
        var roster = new ModeledMobRoster.Registration(plugin, manager, add);
        roster.add("emberclaw_crab", "Emberclaw Crab", MobType.NORMAL, 3, EntityType.SPIDER, Theme.FIRE,
                ring("slam", 3.0), ring("ember_burst", 4.0, Impact.BURN));
        roster.add("thornspine_beetle", "Thornspine Beetle", MobType.NORMAL, 4, EntityType.SPIDER, Theme.NATURE,
                arc("toss", 3.2, Impact.LAUNCH), dash("charge", 7.0));
        roster.add("ashveil_wisp", "Ashveil Wisp", MobType.NORMAL, 5, EntityType.HUSK, Theme.FIRE,
                ring("ring_blast", 4.0), line("tendril_lash", 6.0, 0.8, Impact.BURN));
        roster.add("bramblehide_boar", "Bramblehide Boar", MobType.NORMAL, 5, EntityType.SPIDER, Theme.NATURE,
                dash("charge", 8.0), ring("thorn_burst", 3.8));
        roster.add("gutterfang_skulker", "Gutterfang Skulker", MobType.NORMAL, 6, EntityType.HUSK, Theme.VENOM,
                multi("flurry", ARC, 3.0, 1.0, Impact.NONE, .32, .58, .80),
                area("poison_flask", 9.0, 2.2, Impact.POISON), dash("leap", 6.5));
        roster.add("gilded_mimic", "Gilded Mimic", MobType.NORMAL, 7, EntityType.SPIDER, Theme.GOLD,
                line("tongue_lash", 5.0, 0.85, Impact.PULL), line("coin_spit", 9.0, 1.0, Impact.NONE),
                ring("box_slam", 3.6, Impact.PUSH));

        roster.add("hollow_shambler", "Hollow Shambler", MobType.ELITE, 8, EntityType.HUSK, Theme.SHADOW,
                multi("double_slam", RING, 3.8, 0, Impact.NONE, .41, .74), ring("scream", 5.0, Impact.WEAKEN));
        roster.add("mireborn_lurker", "Mireborn Lurker", MobType.ELITE, 9, EntityType.SPIDER, Theme.VENOM,
                line("tongue", 6.0, 0.8, Impact.PULL), ring("belly_slam", 4.2, Impact.PUSH));
        roster.add("duskfang_stalker", "Duskfang Stalker", MobType.ELITE, 10, EntityType.WOLF, Theme.SHADOW,
                arc("bite", 3.2, Impact.NONE), dash("pounce", 8.0), dash("shadow_dash", 10.0));
        roster.add("sunscourge_scorpion", "Sunscourge Scorpion", MobType.ELITE, 11, EntityType.SPIDER, Theme.VENOM,
                line("tail_sting", 4.5, 0.9, Impact.POISON), cone("venom_spray", 6.0, Impact.POISON),
                area("burrow_strike", 9.0, 2.8, Impact.LAUNCH));
        roster.add("dreadhelm_knight", "Dreadhelm Knight", MobType.ELITE, 12, EntityType.HUSK, Theme.STONE,
                arc("cleave", 4.2, Impact.NONE), arc("shield_bash", 3.2, Impact.PUSH),
                multi("whirlwind", RING, 4.8, 0, Impact.NONE, .42, .73), stance("guard", Impact.GUARD));
        roster.add("veilweeper_banshee", "Veilweeper Banshee", MobType.ELITE, 12, EntityType.HUSK, Theme.SHADOW,
                cone("wail", 8.0, Impact.WEAKEN), dash("phase_dash", 8.0),
                line("soul_drain", 10.0, 1.3, Impact.DRAIN));
        roster.add("frostmaw_yeti", "Frostmaw Yeti", MobType.ELITE, 13, EntityType.IRON_GOLEM, Theme.FROST,
                ring("ground_pound", 4.7, Impact.PUSH), area("boulder_throw", 11.0, 2.5, Impact.NONE),
                cone("frost_breath", 7.0, Impact.SLOW));
        roster.add("cryptbound_pharaoh", "Cryptbound Pharaoh", MobType.ELITE, 14, EntityType.HUSK, Theme.GOLD,
                multi("soul_beam", LINE, 11, 1.2, Impact.NONE, .48, .72),
                area("scarab_swarm", 9.0, 2.8, Impact.SLOW), ring("sandstorm", 6.0, Impact.BLIND));
        roster.add("voidwing_manta", "Voidwing Manta", MobType.ELITE, 14, EntityType.SPIDER, Theme.SHADOW,
                dash("dive_slam", 9.0), line("star_beam", 12.0, 1.4, Impact.NONE),
                ring("void_pulse", 5.0, Impact.PUSH));

        roster.add("stoneshell_guardian", "Stoneshell Guardian", MobType.MINIBOSS, 15, EntityType.RAVAGER, Theme.STONE,
                ring("stomp", 4.8, Impact.PUSH), arc("tail_swing", 5.2, Impact.LAUNCH),
                ring("rune_pulse", 6.0), stance("guard", Impact.GUARD));
        roster.add("ironhide_brute", "Ironhide Brute", MobType.MINIBOSS, 16, EntityType.IRON_GOLEM, Theme.STONE,
                ring("overhead_slam", 5.0, Impact.LAUNCH), arc("punch", 4.2, Impact.PUSH),
                ring("roar", 6.0, Impact.WEAKEN));
        roster.add("gloomsilk_broodmother", "Gloomsilk Broodmother", MobType.MINIBOSS, 16, EntityType.SPIDER, Theme.VENOM,
                arc("leg_stab", 4.4, Impact.NONE), area("web_shot", 10.0, 2.8, Impact.SLOW),
                dash("pounce", 8.0), move("hatch", SUMMON, 8.0, 0, Impact.NONE));
        roster.add("brasswork_sentinel", "Brasswork Sentinel", MobType.MINIBOSS, 17, EntityType.IRON_GOLEM, Theme.GOLD,
                line("cannon", 12.0, 1.4, Impact.PUSH), ring("steam_vent", 5.0, Impact.BURN),
                move("overdrive", RING, 4.5, 0, Impact.HASTE));
        roster.add("hollowroot_treant", "Hollowroot Treant", MobType.MINIBOSS, 18, EntityType.IRON_GOLEM, Theme.NATURE,
                arc("slam", 5.8, Impact.LAUNCH), area("root_eruption", 11.0, 3.0, Impact.SLOW),
                cone("leaf_storm", 8.0, Impact.NONE), ring("stomp", 5.0, Impact.PUSH));
        roster.add("stormfeather_roc", "Stormfeather Roc", MobType.MINIBOSS, 18, EntityType.SPIDER, Theme.STORM,
                dash("talon_dive", 11.0), cone("wing_gust", 7.0, Impact.PUSH),
                area("lightning_call", 13.0, 3.0, Impact.NONE));

        roster.add("sporemother", "Sporemother", MobType.BOSS, 20, EntityType.IRON_GOLEM, Theme.VENOM,
                arc("tentacle_slam", 7.0, Impact.LAUNCH), ring("spore_burst", 7.0, Impact.POISON),
                multi("gas", AREA, 13.0, 3.8, Impact.POISON, .43, .68, .88));
        roster.add("abyssal_leviathan", "Abyssal Leviathan", MobType.BOSS, 22, EntityType.RAVAGER, Theme.WATER,
                arc("sweep", 8.0, Impact.PUSH), multi("water_beam", LINE, 15, 1.7, Impact.NONE, .45, .66, .82),
                ring("tail_slam", 7.5, Impact.LAUNCH), ring("roar", 8.0, Impact.WEAKEN));
        roster.add("ashen_titan", "Ashen Titan", MobType.BOSS, 23, EntityType.IRON_GOLEM, Theme.FIRE,
                ring("ground_slam", 7.0, Impact.LAUNCH), cone("lava_breath", 10.0, Impact.BURN),
                multi("shard_volley", LINE, 13, 1.6, Impact.NONE, .38, .63, .83),
                area("eruption", 13.0, 4.0, Impact.BURN), ring("stomp", 5.5, Impact.PUSH));
        roster.add("tidebreaker_crab", "Tidebreaker Crab", MobType.BOSS, 23, EntityType.RAVAGER, Theme.WATER,
                multi("double_slam", RING, 6.5, 0, Impact.LAUNCH, .41, .75), arc("sweep", 6.5, Impact.PUSH),
                multi("bubble_barrage", AREA, 12, 3.2, Impact.SLOW, .4, .63, .84));
        roster.add("blightcoil_hydra", "Blightcoil Hydra", MobType.BOSS, 25, EntityType.RAVAGER, Theme.VENOM,
                multi("triple_bite", ARC, 6.0, 0, Impact.NONE, .32, .56, .80),
                cone("acid_breath", 10.0, Impact.POISON), arc("neck_sweep", 7.0, Impact.PUSH),
                ring("tail_sweep", 6.5, Impact.PUSH), ring("stomp", 6.0, Impact.LAUNCH),
                move("roar", "roar", RING, 8.0, 0, Impact.WEAKEN));
    }

    private record Registration(Main plugin, CustomEntityManager manager, BiConsumer<String, CustomMob> register) {
        void add(String id, String name, MobType tier, int level, EntityType carrier, Theme theme, Ability... abilities) {
            register.accept(id, new ModeledMob(plugin, manager, id, name, carrier, tier, level, theme, List.of(abilities)));
        }
    }

    private static Ability ring(String name, double radius) {
        return ring(name, radius, Impact.NONE);
    }

    private static Ability ring(String name, double radius, Impact impact) {
        return move(name, RING, radius, 0, impact);
    }

    private static Ability arc(String name, double range, Impact impact) {
        return move(name, ARC, range, 0, impact);
    }

    private static Ability cone(String name, double range, Impact impact) {
        return move(name, CONE, range, 0, impact);
    }

    private static Ability line(String name, double range, double halfWidth, Impact impact) {
        return move(name, LINE, range, halfWidth, impact);
    }

    private static Ability area(String name, double range, double radius, Impact impact) {
        return move(name, AREA, range, radius, impact);
    }

    private static Ability dash(String name, double range) {
        return new Ability("attack_" + name, DASH, range, 1.4, Impact.PUSH, 110, 1.25, List.of(.76));
    }

    private static Ability stance(String name, Impact impact) {
        return move(name, name, STANCE, 5.0, 0, impact);
    }

    private static Ability multi(String name, ModeledMob.Shape shape, double range, double width, Impact impact,
                                 Double... hits) {
        return new Ability("attack_" + name, shape, range, width, impact, 125, 1.6, List.of(hits));
    }

    private static Ability move(String name, ModeledMob.Shape shape, double range, double width, Impact impact) {
        return move(name, "attack_" + name, shape, range, width, impact);
    }

    private static Ability move(String name, String animation, ModeledMob.Shape shape, double range, double width,
                                Impact impact) {
        double fraction = switch (shape) {
            case LINE, CONE, ARC -> .51;
            case AREA, RING, SUMMON -> .63;
            default -> .4;
        };
        // The clip name follows the blueprint even when a move uses the same hit shape as another mob.
        return new Ability(animation, shape, range, width, impact, shape == STANCE ? 170 : 95,
                shape == RING || shape == AREA ? 1.35 : 1.2, List.of(fraction));
    }
}
