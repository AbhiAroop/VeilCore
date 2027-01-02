package com.server.entities.mobs;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Cow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.server.Main;
import com.server.entities.CustomEntityManager;
import com.server.entities.CustomEntityManager.AnimState;
import com.server.entities.CustomMobStats;
import com.server.entities.MobType;
import com.veilcoremodels.api.VeilCoreModelsAPI;

/** Passive previews of Caelora residents and creatures. Attack clips are visual only. */
public final class CaeloraMob extends CustomMob {
    private record Resident(String id, String name, MobType type, String gesture, List<String> actions) {
        Resident(String id, String name, String signature) {
            this(id, name, MobType.NORMAL, signature, List.of("greet", "talk", signature));
        }
        // The first creature action doubles as its sneak-click shortcut.
        Resident(String id, String name, MobType type, String... actions) {
            this(id, name, type, actions[0], List.of(actions));
        }
    }
    private static final List<Resident> RESIDENTS = List.of(
            new Resident("vask", "Vask", "listen"),
            new Resident("tavi", "Tavi", "count_coins"),
            new Resident("ilari", "Ilari", "bloom"),
            new Resident("olt", "Olt", "resonate"),
            new Resident("seli", "Seli", "fold_sails"),
            new Resident("miconid", "Mi’conid", "offer_pear"),
            new Resident("waiting", "The Waiting", "pour_tea"),
            new Resident("nemi", "Nemi", "light_lantern"),
            new Resident("wreckgrin", "Wreckgrin", MobType.ELITE, "attack", "bite", "stagger", "double_clang"),
            new Resident("wickle", "Wickle", MobType.NORMAL, "shelter", "beacon", "sniff", "attack"),
            new Resident("sailshank", "Sailshank", MobType.NORMAL, "windbreak", "whistle", "preen", "attack"),
            new Resident("gableback", "Gableback", MobType.NORMAL, "lift_tiles", "graze", "greet", "attack"),
            new Resident("mendwing", "Mendwing", MobType.NORMAL, "stitch", "inspect", "unspool", "attack"),
            new Resident("coat_rack", "The Coat Rack", MobType.NORMAL, "salute", "inspect", "attack", "cut_cords"),
            new Resident("tolljaw", "Tolljaw", MobType.NORMAL, "bridge_lure", "attack", "jammed", "tail_sweep"),
            new Resident("skeinhound", "Skeinhound", MobType.NORMAL, "tripline", "snared", "release_shadow", "attack"),
            new Resident("drychoir", "Drychoir", MobType.NORMAL, "three_channels", "attack", "flood", "open_shells"),
            new Resident("stillmill", "Stillmill", MobType.BOSS, "reverse_pull", "axle_jam", "marsh_leap", "attack", "uphill_spill"),
            new Resident("bailiff", "Bailiff of Orison", MobType.BOSS, "seal_slam", "track_ticket", "attack", "print_names", "steam_burst", "expose_stamp"),
            new Resident("lady_of_salt", "Lady of Salt", MobType.BOSS, "dissolve_crown", "attack", "right_smash", "salt_spray", "tail_sweep", "stagger"),
            new Resident("undertide", "Undertide", MobType.BOSS, "tail_breach", "find_signal", "move_signal", "remember_signal", "safe_harbour", "attack"));

    private final Resident resident;

    static void register(Main plugin, CustomEntityManager manager, BiConsumer<String, CustomMob> add) {
        for (Resident resident : RESIDENTS) {
            add.accept(resident.id(), new CaeloraMob(plugin, manager, resident));
        }
    }

    private CaeloraMob(Main plugin, CustomEntityManager manager, Resident resident) {
        super(plugin, manager);
        this.resident = resident;
    }

    @Override public String getModelId() { return "caelora_" + resident.id(); }
    @Override public String getCustomName() { return resident.name(); }
    @Override public String getMetadataKey() { return getModelId(); }
    @Override public EntityType getEntityType() { return EntityType.COW; }

    public Set<String> clips() {
        var api = plugin.getServer().getServicesManager().load(VeilCoreModelsAPI.class);
        var blueprint = api == null ? null : api.getBlueprint(getModelId());
        return blueprint == null ? Set.of() : blueprint.getAnimations().keySet();
    }

    @Override public CustomMobStats createStats() {
        CustomMobStats stats = new CustomMobStats();
        stats.setName(getCustomName());
        stats.setMobType(resident.type());
        stats.setPhysicalDamage(0);
        stats.setExpReward(0);
        stats.setMinGoldDrop(0);
        stats.setMaxGoldDrop(0);
        return stats;
    }

    @Override public LivingEntity spawn(Location location) {
        return spawn(location, "spawn");
    }

    public LivingEntity spawn(Location location, String clip) {
        LivingEntity entity = entityManager.spawnCustomMob(getEntityType(), location, getModelId(), getCustomName());
        if (entity == null) return null;
        try {
            Cow body = (Cow) entity;
            body.setAdult();
            body.setAgeLock(true);
            body.setLootTable(null);
            body.setCanPickupItems(false);
            body.setCollidable(false);
            plugin.getServer().getMobGoals().removeAllGoals(body);
            // The server blueprint supplies the visible character's interaction volume.
            body.getAttribute(Attribute.SCALE).setBaseValue(.8);
            CustomMobStats stats = createStats();
            applyBaseEntityModifications(body, stats);
            entityManager.registerMobStats(body.getUniqueId(), stats);
            entityManager.updateEntityNameplate(body);
            if ("death".equals(clip)) {
                entityManager.handleDeath(body);
                body.remove();
            } else {
                startBehavior(body, clip);
            }
            return body;
        } catch (RuntimeException ex) {
            entityManager.removeTracking(entity.getUniqueId());
            entity.remove();
            throw ex;
        }
    }

    @Override public void initializeBehavior(LivingEntity entity, CustomMobStats stats) {
        startBehavior((Mob) entity, "spawn");
    }

    private void startBehavior(Mob mob, String clip) {
        Behavior behavior = new Behavior(mob);
        entityManager.registerInteraction(mob, behavior);
        entityManager.trackBehavior(mob, behavior.runTaskTimer(plugin, 1, 1));
        if (!"idle".equals(clip)) behavior.play(clip);
    }

    private final class Behavior extends BukkitRunnable implements CustomEntityManager.InteractiveBehavior {
        private final Mob mob;
        private final Location home;
        private int ticks;
        private int actionEnds;
        private String action;
        private int nextAction;

        Behavior(Mob mob) {
            this.mob = mob;
            this.home = mob.getLocation();
        }

        @Override public void interact(Player player) {
            if (action != null) return;
            entityManager.setFacingTarget(mob, player);
            if (player.isSneaking()) {
                play(resident.gesture());
                return;
            }
            play(resident.actions().get(nextAction));
            nextAction = (nextAction + 1) % resident.actions().size();
        }

        @Override public void hurt() {
            if (action != null) entityManager.stopAnimation(mob, action);
            play("hurt");
        }

        private void play(String clip) {
            int duration = entityManager.animationTicks(mob, clip);
            if (duration == 0) return;
            mob.getPathfinder().stopPathfinding();
            // The manager reserves ATTACK for exclusive clips. It pauses movement
            // and retires the previous loop without starting a combat animation.
            entityManager.setAnimState(mob, AnimState.ATTACK);
            entityManager.playAnimation(mob, clip);
            action = clip;
            actionEnds = ticks + duration;
        }

        @Override public void run() {
            if (!mob.isValid() || mob.isDead() || !entityManager.isCustomMob(mob)) {
                cancel();
                return;
            }
            ticks++;
            if (action != null) {
                if (ticks < actionEnds) return;
                entityManager.stopAnimation(mob, action);
                action = null;
                entityManager.setAnimState(mob, AnimState.IDLE);
            }
            if (ticks % 5 != 0) return;
            entityManager.updateMovementAnimation(mob);
            Location here = mob.getLocation();
            if (here.getWorld() != home.getWorld()) return;
            // Hold the placement chosen by the builder. Walk back if displaced.
            if (here.distanceSquared(home) > 2.25) {
                entityManager.setFacingTarget(mob, null);
                if (ticks % 20 == 0 && !mob.getPathfinder().hasPath()) mob.getPathfinder().moveTo(home, 1);
                return;
            }
            Player closest = null;
            double distance = 25;
            for (Player player : here.getNearbyPlayers(5)) {
                if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;
                double d = player.getLocation().distanceSquared(here);
                if (d < distance) {
                    closest = player;
                    distance = d;
                }
            }
            entityManager.setFacingTarget(mob, closest);
        }
    }
}
