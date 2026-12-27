package com.server.entities.mobs.modeled;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.CaveSpider;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import com.server.Main;
import com.server.entities.CustomEntityManager;
import com.server.entities.CustomEntityManager.AnimState;
import com.server.entities.CustomMobStats;
import com.server.entities.MobType;
import com.server.entities.mobs.CustomMob;

final class ModeledMob extends CustomMob {
    enum Shape { ARC, CONE, RING, LINE, AREA, DASH, SUMMON, STANCE }
    enum Impact { NONE, BURN, POISON, SLOW, BLIND, WEAKEN, PUSH, PULL, LAUNCH, DRAIN, GUARD, HASTE }
    enum Theme {
        FIRE(Particle.FLAME, Sound.ITEM_FIRECHARGE_USE),
        VENOM(Particle.WITCH, Sound.ENTITY_SPIDER_HURT),
        NATURE(Particle.HAPPY_VILLAGER, Sound.BLOCK_ROOTED_DIRT_BREAK),
        SHADOW(Particle.SOUL_FIRE_FLAME, Sound.ENTITY_PHANTOM_HURT),
        GOLD(Particle.WAX_ON, Sound.BLOCK_AMETHYST_BLOCK_HIT),
        FROST(Particle.SNOWFLAKE, Sound.BLOCK_GLASS_BREAK),
        STONE(Particle.CRIT, Sound.ENTITY_IRON_GOLEM_ATTACK),
        STORM(Particle.ELECTRIC_SPARK, Sound.ENTITY_LIGHTNING_BOLT_IMPACT),
        WATER(Particle.SPLASH, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED);

        final Particle particle;
        final Sound impactSound;

        Theme(Particle particle, Sound impactSound) {
            this.particle = particle;
            this.impactSound = impactSound;
        }
    }

    record Ability(String animation, Shape shape, double range, double width, Impact impact,
                   int cooldown, double multiplier, List<Double> impacts) {
        boolean canCast(double distance) {
            double minimum = switch (shape) {
                case DASH -> 2.8;
                case LINE, AREA -> 2.0;
                default -> 0;
            };
            return distance >= minimum && distance <= range;
        }
    }

    private static final String ALLY = "veilcore_modeled_mob_ally";
    private static final double AGGRO_RANGE = 17;
    private static final double LEASH_RANGE = 30;
    private static final int THINK_INTERVAL = 5;
    private static final int RECOVERY_TICKS = 14;

    private final String modelId;
    private final String name;
    private final EntityType carrier;
    private final MobType tier;
    private final int level;
    private final Theme theme;
    private final List<Ability> specials;
    private final Ability basic;

    ModeledMob(Main plugin, CustomEntityManager manager, String modelId, String name, EntityType carrier,
               MobType tier, int level, Theme theme, List<Ability> specials) {
        super(plugin, manager);
        this.modelId = modelId;
        this.name = name;
        this.carrier = carrier;
        this.tier = tier;
        this.level = level;
        this.theme = theme;
        this.specials = specials;
        double reach = switch (tier) {
            case NORMAL -> 2.8;
            case ELITE -> 3.3;
            case MINIBOSS -> 4.2;
            case BOSS -> 5.5;
        };
        basic = new Ability("attack", Shape.ARC, reach, 0, Impact.NONE, 30, 1, List.of(.53));
    }

    @Override
    public LivingEntity spawn(Location location) {
        LivingEntity entity = entityManager.spawnCustomMob(carrier, location, modelId, name);
        if (entity == null) return null;
        if (!(entity instanceof Mob mob)) {
            entityManager.removeTracking(entity.getUniqueId());
            entity.remove();
            return null;
        }

        try {
            CustomMobStats stats = createStats();
            applyBaseEntityModifications(mob, stats);
            mob.setPersistent(false);
            mob.setLootTable(null);
            mob.setCanPickupItems(false);
            plugin.getServer().getMobGoals().removeAllGoals(mob);
            var speed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(switch (tier) {
                case NORMAL -> .25;
                case ELITE -> .27;
                case MINIBOSS -> .22;
                case BOSS -> .20;
            });

            String idle = modelId.equals("gilded_mimic") ? "disguise" : "idle";
            String movement = entityManager.animationTicks(mob, "run") > 0 ? "run" : "walk";
            entityManager.registerAnimNames(mob, Map.of(AnimState.IDLE, idle, AnimState.WALK, movement));
            entityManager.registerMobStats(mob.getUniqueId(), stats);
            entityManager.updateEntityNameplate(mob);
            initializeBehavior(mob, stats);
            return mob;
        } catch (RuntimeException e) {
            entityManager.removeTracking(mob.getUniqueId());
            mob.remove();
            throw e;
        }
    }

    @Override
    public void initializeBehavior(LivingEntity entity, CustomMobStats stats) {
        if (!(entity instanceof Mob mob)) return;
        var behavior = new Encounter(mob, stats);
        entityManager.trackBehavior(mob, behavior.runTaskTimer(plugin, 1, 1));
    }

    private final class Encounter extends BukkitRunnable {
        private final Mob mob;
        private final CustomMobStats stats;
        private final Location home;
        private final Map<Ability, Long> cooldowns = new HashMap<>();
        private final List<Ability> moves;
        private long tick;
        private long actionEnds;
        private long nextAttack;
        private int nextMove;
        private boolean revealed = !modelId.equals("gilded_mimic");
        private Cast cast;

        Encounter(Mob mob, CustomMobStats stats) {
            this.mob = mob;
            this.stats = stats;
            home = mob.getLocation();
            moves = specials.stream().filter(a -> entityManager.animationTicks(mob, a.animation()) > 0).toList();
            if (!revealed) {
                entityManager.stopAnimation(mob, "idle");
                entityManager.playAnimation(mob, "disguise");
            } else {
                startClip("spawn");
            }
        }

        @Override
        public void run() {
            if (!mob.isValid() || mob.isDead() || !entityManager.isCustomMob(mob)) {
                cancel();
                return;
            }
            tick++;
            if (cast != null) advanceCast();
            if (tick < actionEnds) return;
            if (entityManager.getAnimState(mob) == AnimState.ATTACK) {
                mob.getPathfinder().stopPathfinding();
                entityManager.setAnimState(mob, AnimState.IDLE);
            }
            if (tick % THINK_INTERVAL == 0) think();
        }

        private void think() {
            var position = mob.getLocation();
            entityManager.updateMovementAnimation(mob);
            if (position.getWorld() != home.getWorld()) {
                entityManager.setFacingTarget(mob, null);
                mob.getPathfinder().stopPathfinding();
                return;
            }
            Player player = position.distanceSquared(home) > LEASH_RANGE * LEASH_RANGE
                    ? null : nearestPlayer(position);

            entityManager.setFacingTarget(mob, player);
            if (player == null) {
                if (!modelId.equals("sporemother") && revealed && position.distanceSquared(home) > 4
                        && !mob.getPathfinder().hasPath()) {
                    mob.getPathfinder().moveTo(home, 1.0);
                }
                return;
            }

            Location target = player.getLocation();
            double distance = position.distance(target);
            boolean visible = mob.hasLineOfSight(player);
            if (!revealed && distance <= 3.8 && visible) {
                revealed = true;
                startClip("reveal");
                entityManager.registerAnimNames(mob, Map.of(AnimState.IDLE, "idle", AnimState.WALK, "walk"));
                return;
            }
            if (!revealed) return;

            if (visible && tick >= nextAttack && castAt(position, target, distance)) return;
            if (modelId.equals("sporemother") || (visible && distance <= basic.range() * .8)) {
                mob.getPathfinder().stopPathfinding();
            } else if (tick % 10 == 0 || !mob.getPathfinder().hasPath()) {
                mob.getPathfinder().moveTo(target, 1.12);
            }
        }

        private Player nearestPlayer(Location position) {
            Player nearest = null;
            double best = AGGRO_RANGE * AGGRO_RANGE;
            for (Player player : position.getNearbyPlayers(AGGRO_RANGE)) {
                if (!canHit(player) || player.getLocation().distanceSquared(home) > LEASH_RANGE * LEASH_RANGE) continue;
                double distance = position.distanceSquared(player.getLocation());
                if (distance < best) {
                    best = distance;
                    nearest = player;
                }
            }
            return nearest;
        }

        private boolean castAt(Location position, Location target, double distance) {
            for (int step = 0; step < moves.size(); step++) {
                int index = (nextMove + step) % moves.size();
                Ability move = moves.get(index);
                if (move.canCast(distance) && tick >= cooldowns.getOrDefault(move, 0L)) {
                    nextMove = (index + 1) % moves.size();
                    beginCast(move, position, target);
                    return true;
                }
            }
            if (!basic.canCast(distance) || tick < cooldowns.getOrDefault(basic, 0L)) return false;
            beginCast(basic, position, target);
            return true;
        }

        private void beginCast(Ability ability, Location position, Location target) {
            AttackVolume volume = AttackVolume.aimed(ability, position, target);
            Vector facing = volume.forward();
            entityManager.setFacingTarget(mob, null);
            mob.getPathfinder().stopPathfinding();
            mob.setRotation((float) Math.toDegrees(Math.atan2(-facing.getX(), facing.getZ())), 0);
            int length = startClip(ability.animation());
            cast = new Cast(volume, Math.max(length, 12), tick);
            actionEnds = tick + Math.max(cast.length, cast.impacts[cast.impacts.length - 1] + 1);
            nextAttack = actionEnds + RECOVERY_TICKS;
            cooldowns.put(ability, actionEnds + ability.cooldown());
            volume.outline(Particle.SMOKE);
        }

        private int startClip(String animation) {
            int length = entityManager.animationTicks(mob, animation);
            if (length > 0) {
                entityManager.setAnimState(mob, AnimState.ATTACK);
                mob.getPathfinder().stopPathfinding();
                entityManager.playAnimation(mob, animation);
                actionEnds = tick + length;
            }
            return length;
        }

        private void advanceCast() {
            Ability ability = cast.volume.ability();
            long elapsed = tick - cast.start;

            if (ability.shape() == Shape.DASH && elapsed == Math.round(cast.length * .38)) {
                Location end = cast.volume.origin().clone().add(
                        cast.volume.forward().clone().multiply(cast.volume.dashDistance()));
                mob.getPathfinder().moveTo(end, 2.6);
            }

            if (cast.nextImpact < cast.impacts.length) {
                if (elapsed >= cast.impacts[cast.nextImpact]) {
                    if (ability.shape() == Shape.DASH) mob.getPathfinder().stopPathfinding();
                    double reach = ability.shape() == Shape.DASH
                            ? cast.volume.forward().dot(mob.getLocation().toVector().subtract(cast.volume.origin().toVector()))
                                    + ability.width()
                            : ability.range();
                    land(cast.volume, reach);
                    cast.nextImpact++;
                } else if (elapsed % 6 == 0) {
                    cast.volume.outline(Particle.SMOKE);
                }
            }

            if (tick >= actionEnds) {
                entityManager.stopAnimation(mob, ability.animation());
                cast = null;
            }
        }

        private void land(AttackVolume volume, double reach) {
            Ability ability = volume.ability();
            Location center = volume.center();
            center.getWorld().playSound(center, theme.impactSound, .9f, tier == MobType.BOSS ? .65f : 1.1f);
            volume.outline(theme.particle);
            if (ability.shape() == Shape.SUMMON) {
                summonBrood();
                return;
            }
            if (ability.impact() == Impact.GUARD) {
                mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 55, 1));
                return;
            }
            if (ability.impact() == Impact.HASTE) {
                mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 110, 1));
            }

            double damage = stats.getPhysicalDamage() * ability.multiplier() / ability.impacts().size();
            String prettyAbility = com.server.events.DeathMessageManager.prettifyAbility(ability.animation());
            double radius = volume.radius();
            for (LivingEntity target : center.getWorld().getNearbyLivingEntities(center, radius + 1, 3, radius + 1)) {
                if (!canHit(target) || !volume.contains(target.getLocation(), reach) || !mob.hasLineOfSight(target)) continue;
                com.server.events.DeathMessageManager.tagAttack(target, name, prettyAbility);
                double before = target.getHealth() + target.getAbsorptionAmount();
                target.damage(damage, mob);
                if (!target.isDead() && target.getHealth() + target.getAbsorptionAmount() < before) {
                    applyImpact(ability.impact(), target, center);
                }
            }
        }

        private boolean canHit(LivingEntity entity) {
            return entity.isValid() && !entity.isDead() && !entity.equals(mob) && !(entity instanceof ArmorStand)
                    && !entity.hasMetadata(ALLY) && !entityManager.isCustomMob(entity)
                    && (!(entity instanceof Player p) || (p.getGameMode() == GameMode.SURVIVAL
                            || p.getGameMode() == GameMode.ADVENTURE));
        }

        private void applyImpact(Impact impact, LivingEntity target, Location center) {
            switch (impact) {
                case BURN -> target.setFireTicks(Math.max(40, target.getFireTicks()));
                case POISON -> target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 65, 0));
                case SLOW -> target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 65, 1));
                case BLIND -> target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 45, 0));
                case WEAKEN -> target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 75, 0));
                case PUSH, PULL, LAUNCH -> {
                    Vector direction = target.getLocation().subtract(center).toVector().setY(0);
                    if (direction.lengthSquared() > 1.0e-6) direction.normalize().multiply(impact == Impact.PULL ? -.8 : .65);
                    target.setVelocity(direction.setY(impact == Impact.LAUNCH ? .75 : .28));
                }
                case DRAIN -> mob.setHealth(Math.min(stats.getMaxHealth(), mob.getHealth() + stats.getPhysicalDamage() * .35));
                default -> { }
            }
        }

        private void summonBrood() {
            Location location = mob.getLocation();
            for (int index = 0; index < 3; index++) {
                double angle = index * Math.TAU / 3;
                Location spawn = location.clone().add(Math.cos(angle) * 1.8, 0, Math.sin(angle) * 1.8);
                if (!spawn.getBlock().isPassable()) continue;
                var spider = location.getWorld().spawn(spawn, CaveSpider.class, ally -> {
                    ally.setPersistent(false);
                    ally.setLootTable(null);
                    ally.setMetadata(ALLY, new FixedMetadataValue(plugin, true));
                });
                Player target = nearestPlayer(location);
                if (target != null) spider.setTarget(target);
                entityManager.trackSummon(mob, spider);
            }
        }
    }

    private static final class Cast {
        final AttackVolume volume;
        final int length;
        final long start;
        final int[] impacts;
        int nextImpact;

        Cast(AttackVolume volume, int length, long start) {
            this.volume = volume;
            this.length = length;
            this.start = start;
            impacts = new int[volume.ability().impacts().size()];
            for (int i = 0; i < impacts.length; i++) {
                int desired = (int) Math.round(length * volume.ability().impacts().get(i));
                // Separate pulses so a normal target's damage immunity doesn't swallow the next hit.
                impacts[i] = i == 0 ? desired : Math.max(desired, impacts[i - 1] + 11);
            }
        }
    }

    @Override public EntityType getEntityType() { return carrier; }
    @Override public String getModelId() { return modelId; }
    @Override public String getCustomName() { return name; }
    @Override public String getMetadataKey() { return modelId; }

    @Override
    public CustomMobStats createStats() {
        CustomMobStats stats = new CustomMobStats();
        int health = switch (tier) {
            case NORMAL -> 22 + 6 * level;
            case ELITE -> 65 + 8 * level;
            case MINIBOSS -> 160 + 14 * level;
            case BOSS -> 330 + 22 * level;
        };
        stats.setMaxHealth(health);
        stats.setHealth(health);
        stats.setName(name);
        stats.setLevel(level);
        stats.setMobType(tier);
        stats.setPhysicalDamage(4 + level + 3 * tier.ordinal());
        stats.setArmor(level * 2);
        stats.setMagicResist(level);
        stats.setExpReward(5 + level);
        stats.setMinGoldDrop(level);
        stats.setMaxGoldDrop(level * 2);
        stats.setHasCustomAbilities(true);
        return stats;
    }
}
