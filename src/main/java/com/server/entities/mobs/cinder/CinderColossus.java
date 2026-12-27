package com.server.entities.mobs.cinder;

import java.util.Map;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityKnockbackByEntityEvent;
import org.bukkit.event.entity.EntityKnockbackEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.entities.CustomEntityManager;
import com.server.entities.CustomEntityManager.AnimState;
import com.server.entities.CustomMobStats;
import com.server.entities.MobType;
import com.server.entities.mobs.CustomMob;

public class CinderColossus extends CustomMob implements Listener {

    private static final String MODEL_ID = "cinder_colossus";
    private static final String CUSTOM_NAME = "§cCinder Colossus";
    private static final String METADATA_KEY = "cinder_colossus";
    private static final double SLAM_RADIUS = 5.0;
    private static final double SLAM_RADIUS_SQUARED = SLAM_RADIUS * SLAM_RADIUS;
    private static final double WANDER_RADIUS = 12.0;
    private static final double AGGRO_RANGE = 12.0;
    private static final long WANDER_INTERVAL_TICKS = 80L;
    private static final long BEHAVIOR_INTERVAL_TICKS = 5L;
    private static final long SLAM_IMPACT_TICKS = 25L;
    private static final long SLAM_DURATION_TICKS = 40L;
    private static final long SLAM_COOLDOWN_TICKS = 60L;

    public CinderColossus(Main plugin, CustomEntityManager entityManager) {
        super(plugin, entityManager);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSelfDamage(EntityDamageEvent event) {
        Entity victim = event.getEntity();
        if (!victim.hasMetadata(METADATA_KEY)) return;

        var source = event.getDamageSource();
        if (victim.equals(source.getCausingEntity()) || victim.equals(source.getDirectEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onKnockback(EntityKnockbackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!victim.hasMetadata(METADATA_KEY)) return;

        if (!(event instanceof EntityKnockbackByEntityEvent attack)
                || !isOtherMobOrPlayer(victim, attack.getSourceEntity())) {
            event.setCancelled(true);
            return;
        }

        // Burn ticks and reflected damage can have an attacker for attribution.
        EntityDamageEvent damage = victim.getLastDamageCause();
        if (damage != null && attack.getSourceEntity().equals(damage.getDamageSource().getDirectEntity())
                && (DamageType.ON_FIRE.equals(damage.getDamageSource().getDamageType())
                    || damage.getCause() == EntityDamageEvent.DamageCause.THORNS)) {
            event.setCancelled(true);
        }
    }

    private boolean isOtherMobOrPlayer(LivingEntity victim, Entity source) {
        if (source instanceof Projectile projectile) {
            return projectile.getShooter() instanceof LivingEntity shooter && isOtherMobOrPlayer(victim, shooter);
        }
        return !victim.equals(source) && (source instanceof Mob || source instanceof Player);
    }

    @Override
    public LivingEntity spawn(Location location) {
        LivingEntity entity = entityManager.spawnCustomMob(getEntityType(), location, getModelId(), getCustomName());

        if (entity != null) {
            CustomMobStats stats = createStats();

            try {
                applyBaseEntityModifications(entity, stats);

                if (entity instanceof IronGolem golem) {
                    golem.setPlayerCreated(true);
                    // Only the custom behavior should choose a path or a target.
                    plugin.getServer().getMobGoals().removeAllGoals(golem);
                }

                registerDamagePreventionListener(entity);

                if (entity.getAttribute(Attribute.MOVEMENT_SPEED) != null) {
                    entity.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0.20);
                }

                entity.setMetadata("spawn_location", new FixedMetadataValue(plugin,
                        location.getX() + "," + location.getY() + "," + location.getZ()));

                entityManager.registerMobStats(entity.getUniqueId(), stats);
                entityManager.registerAnimNames(entity, Map.of(
                        AnimState.IDLE, "animation.cinder_colossus.idle",
                        AnimState.WALK, "animation.cinder_colossus.walk",
                        AnimState.HURT, "animation.cinder_colossus.roar",
                        AnimState.DEATH, "animation.cinder_colossus.slam"
                ));
                entityManager.updateEntityNameplate(entity);

                initializeBehavior(entity, stats);
            } catch (Exception e) {
                plugin.debugLog(DebugSystem.ENTITY, "Error setting Cinder Colossus attributes: " + e.getMessage());
                if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
                    e.printStackTrace();
                }
            }
        }

        return entity;
    }

    @Override
    public void playIdleAnimation(LivingEntity entity) {
        entityManager.playAnimation(entity, "animation.cinder_colossus.idle");
    }

    @Override
    public void initializeBehavior(LivingEntity entity, CustomMobStats stats) {
        entity.setMetadata("attack_cooldown", new FixedMetadataValue(plugin, false));

        final Location spawnLoc = entity.getLocation().clone();

        behaviorTask = new BukkitRunnable() {
            private long wanderTicks = 0;

            @Override
            public void run() {
                if (!entity.isValid() || entity.isDead() || !entityManager.isCustomMob(entity)
                        || entityManager.getAnimState(entity) == AnimState.DEATH) {
                    this.cancel();
                    return;
                }

                // The attachment follows the original target each render tick.
                // Don't retarget or restart navigation until the slam has finished.
                if (entityManager.getAnimState(entity) == AnimState.ATTACK) return;

                entityManager.updateMovementAnimation(entity);

                boolean onCooldown = entity.hasMetadata("attack_cooldown") &&
                        entity.getMetadata("attack_cooldown").get(0).asBoolean();

                Player targetPlayer = findNearestSurvivalPlayer(entity);
                entityManager.setFacingTarget(entity, targetPlayer);
                double targetDistance = targetPlayer != null ?
                        entity.getLocation().distance(targetPlayer.getLocation()) : Double.MAX_VALUE;

                if (targetPlayer != null && targetDistance <= AGGRO_RANGE) {
                    if (targetDistance <= SLAM_RADIUS && !onCooldown) {
                        performSlam(entity, stats);
                    } else if (entity instanceof Mob mob) {
                        if (targetDistance > 2.0) {
                            mob.getPathfinder().moveTo(targetPlayer.getLocation(), 1.2);
                        } else {
                            mob.getPathfinder().stopPathfinding();
                        }
                    }
                    wanderTicks = 0;
                } else {
                    wanderTicks += BEHAVIOR_INTERVAL_TICKS;
                    if (wanderTicks >= WANDER_INTERVAL_TICKS) {
                        wanderTicks = 0;
                        wanderNearSpawn(entity, spawnLoc);
                    }
                }
            }
        }.runTaskTimer(plugin, 1L, BEHAVIOR_INTERVAL_TICKS);
    }

    private Player findNearestSurvivalPlayer(LivingEntity entity) {
        Player nearest = null;
        double closestDist = AGGRO_RANGE;

        for (Entity nearby : entity.getNearbyEntities(AGGRO_RANGE, AGGRO_RANGE, AGGRO_RANGE)) {
            if (!(nearby instanceof Player)) continue;
            Player player = (Player) nearby;
            if (!player.isValid() || player.isDead()) continue;
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;

            double dist = entity.getLocation().distance(player.getLocation());
            if (dist < closestDist) {
                closestDist = dist;
                nearest = player;
            }
        }
        return nearest;
    }

    private void wanderNearSpawn(LivingEntity entity, Location spawnLoc) {
        if (!(entity instanceof Mob)) return;

        double angle = Math.random() * 2 * Math.PI;
        double radius = Math.random() * WANDER_RADIUS;
        Location dest = spawnLoc.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
        dest.setY(entity.getWorld().getHighestBlockYAt(dest) + 1);

        ((Mob) entity).getPathfinder().moveTo(dest, 0.8);
    }

    private void performSlam(LivingEntity entity, CustomMobStats stats) {
        entity.setMetadata("attack_cooldown", new FixedMetadataValue(plugin, true));
        entityManager.setAnimState(entity, AnimState.ATTACK);

        if (entity instanceof Mob) {
            ((Mob) entity).getPathfinder().stopPathfinding();
        }

        entityManager.playAnimation(entity, "animation.cinder_colossus.slam");
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 1.5f, 0.6f);
        showSlamBoundary(entity.getLocation(), Particle.SMOKE);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!entity.isValid() || entity.isDead() || entityManager.getAnimState(entity) != AnimState.ATTACK) return;

            Location slamLoc = entity.getLocation();

            entity.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, slamLoc, 1, 0.3, 0.1, 0.3, 0);
            showSlamBoundary(slamLoc, Particle.FLAME);
            entity.getWorld().spawnParticle(Particle.LAVA, slamLoc.clone().add(0, 0.5, 0),
                    30, SLAM_RADIUS * 0.4, 0.2, SLAM_RADIUS * 0.4, 0);
            entity.getWorld().playSound(slamLoc, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 0.5f);

            damageSlamTargets(entity, slamLoc, stats.getPhysicalDamage());
        }, SLAM_IMPACT_TICKS);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (entity.isValid() && !entity.isDead() && entityManager.getAnimState(entity) == AnimState.ATTACK) {
                entityManager.setAnimState(entity, AnimState.IDLE);
            }
        }, SLAM_DURATION_TICKS);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!entity.isValid() || entity.isDead()) return;
            entity.setMetadata("attack_cooldown", new FixedMetadataValue(plugin, false));
        }, SLAM_COOLDOWN_TICKS);
    }

    private void showSlamBoundary(Location center, Particle particle) {
        for (int point = 0; point < 40; point++) {
            double angle = point * (2 * Math.PI / 40);
            center.getWorld().spawnParticle(particle,
                    center.getX() + Math.cos(angle) * SLAM_RADIUS,
                    center.getY() + 0.15,
                    center.getZ() + Math.sin(angle) * SLAM_RADIUS, 1, 0, 0, 0, 0);
        }
    }

    private void damageSlamTargets(LivingEntity caster, Location center, double baseDamage) {
        // Use current positions at impact. The nearby query is a box, so check
        // actual distance to exclude targets outside the radius at its corners.
        for (LivingEntity target : center.getNearbyLivingEntities(SLAM_RADIUS + 0.1)) {
            if (target.equals(caster) || target instanceof ArmorStand || !target.isValid() || target.isDead()) continue;
            if (target instanceof Player player
                    && (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR)) continue;

            Location targetLocation = target.getLocation();
            double distanceSquared = center.distanceSquared(targetLocation);
            if (distanceSquared > SLAM_RADIUS_SQUARED) continue;

            double falloff = 1.0 - 0.5 * Math.sqrt(distanceSquared) / SLAM_RADIUS;
            com.server.events.DeathMessageManager.tagAttack(target, "Cinder Colossus", "Cinder Slam");
            double healthBefore = target.getHealth() + target.getAbsorptionAmount();
            target.damage(baseDamage * falloff, caster);
            if (target.isDead() || target.getHealth() + target.getAbsorptionAmount() >= healthBefore) continue;

            Vector knockback = targetLocation.subtract(center).toVector().setY(0);
            if (knockback.lengthSquared() > 0) {
                knockback.normalize().multiply(0.6);
            }
            target.setVelocity(knockback.setY(0.8));
        }
    }

    @Override
    public void cleanup(LivingEntity entity) {
        super.cleanup(entity);
        entity.removeMetadata("attack_cooldown", plugin);
        entity.removeMetadata("spawn_location", plugin);
    }

    @Override
    public EntityType getEntityType() {
        return EntityType.IRON_GOLEM;
    }

    @Override
    public String getModelId() {
        return MODEL_ID;
    }

    @Override
    public String getCustomName() {
        return CUSTOM_NAME;
    }

    @Override
    public String getMetadataKey() {
        return METADATA_KEY;
    }

    @Override
    public CustomMobStats createStats() {
        CustomMobStats stats = new CustomMobStats();
        stats.setHealth(200);
        stats.setMaxHealth(200);
        stats.setPhysicalDamage(25);
        stats.setArmor(40);
        stats.setLevel(8);
        stats.setMobType(MobType.ELITE);
        stats.setName("Cinder Colossus");
        stats.setHasCustomAbilities(true);
        stats.setAttackSpeed(0.8);
        stats.setExpReward(40);
        stats.setMinGoldDrop(20);
        stats.setMaxGoldDrop(35);
        return stats;
    }
}
