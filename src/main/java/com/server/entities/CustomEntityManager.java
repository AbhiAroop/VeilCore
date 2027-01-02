package com.server.entities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.entities.mobs.MobRegistry;
import com.veilcoremodels.api.VeilCoreModelsAPI;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelAttachment;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;

/**
 * Manages custom entities with VeilCoreModels integration
 */
public class CustomEntityManager implements Listener {

    public enum AnimState { IDLE, WALK, ATTACK, HURT, DEATH }
    public interface InteractiveBehavior {
        void interact(Player player);
        void hurt();
    }

    private final Main plugin;
    private final Map<UUID, ActiveModel> entityModels = new HashMap<>();
    private final Map<UUID, ModelAttachment> entityAttachments = new HashMap<>();
    private final Map<UUID, CustomMobStats> mobStats = new HashMap<>();
    private final Map<UUID, LivingEntity> hitboxCarriers = new HashMap<>();
    private final Map<UUID, List<LivingEntity>> summons = new HashMap<>();
    private final Map<UUID, Map<ItemDisplay, Color>> untintedColors = new HashMap<>();
    private final Map<UUID, BukkitTask> customBehaviorTasks = new HashMap<>();
    private final Map<UUID, InteractiveBehavior> interactions = new HashMap<>();
    private final Map<UUID, AnimState> animStates = new HashMap<>();
    private final Map<UUID, Location> lastPositions = new HashMap<>();
    private final Map<UUID, Map<AnimState, String>> animNameOverrides = new HashMap<>();
    private final MobRegistry mobRegistry;
    private static final Color HURT_TINT = Color.fromRGB(255, 0, 0);

    public CustomEntityManager(Main plugin) {
        this.plugin = plugin;
        this.mobRegistry = new MobRegistry(plugin, this);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private VeilCoreModelsAPI getModelsAPI() {
        return plugin.getServer().getServicesManager().load(VeilCoreModelsAPI.class);
    }

    public LivingEntity spawnCustomMobByType(String mobTypeId, Location location) {
        return mobRegistry.spawnMob(mobTypeId, location);
    }

    public LivingEntity spawnCustomMob(EntityType type, Location location, String modelId, String customName) {
        VeilCoreModelsAPI api = getModelsAPI();
        if (api == null) {
            plugin.getLogger().severe("VeilCoreModels API is not available! Make sure VeilCoreModels plugin is installed and loaded.");
            plugin.getLogger().severe("Cannot spawn custom mob with model: " + modelId);
            return null;
        }
        if (api.getBlueprint(modelId) == null) {
            plugin.getLogger().warning("VeilCoreModels blueprint is missing: " + modelId);
            return null;
        }

        Entity entity = location.getWorld().spawnEntity(location, type);
        if (!(entity instanceof LivingEntity)) {
            entity.remove();
            return null;
        }

        LivingEntity livingEntity = (LivingEntity) entity;

        try {
            livingEntity.setSilent(true);

            ActiveModel activeModel = api.spawnModel(modelId, location);
            if (activeModel == null) {
                plugin.getLogger().warning("Could not create model: " + modelId);
                entity.remove();
                return null;
            }

            entityModels.put(livingEntity.getUniqueId(), activeModel);
            ModelAttachment attachment = api.attachToEntity(activeModel, livingEntity);

            if (attachment != null) {
                entityAttachments.put(livingEntity.getUniqueId(), attachment);
            }
            Interaction hitbox = activeModel.getHitboxEntity();
            if (hitbox != null) hitboxCarriers.put(hitbox.getUniqueId(), livingEntity);
            livingEntity.setPersistent(false);

            // The carrier must not show a second name when the player targets it.
            livingEntity.customName(null);
            livingEntity.setCustomNameVisible(false);
            activeModel.setNametag(customName);

            if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
                plugin.debugLog(DebugSystem.ENTITY,"Spawned custom entity with model: " + modelId);
            }

            return livingEntity;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to spawn custom entity: " + e.getMessage());
            e.printStackTrace();
            removeTracking(entity.getUniqueId());
            entity.remove();
            return null;
        }
    }

    public void registerMobStats(UUID entityId, CustomMobStats stats) {
        mobStats.put(entityId, stats);
    }

    public void updateEntityNameplate(LivingEntity entity) {
        CustomMobStats stats = mobStats.get(entity.getUniqueId());
        ActiveModel model = entityModels.get(entity.getUniqueId());
        if (stats == null || model == null) return;

        String prefix;
        switch (stats.getMobType()) {
            case ELITE:
                prefix = "§6❈";
                break;
            case BOSS:
                prefix = "§4☠";
                break;
            case MINIBOSS:
                prefix = "§c✵";
                break;
            default:
                prefix = "§c❈";
                break;
        }

        String displayName = String.format("§7[Lv.%d] %s §f%s §c❤ %.1f/%.1f",
                stats.getLevel(),
                prefix,
                stats.getName(),
                entity.getHealth(),
                stats.getMaxHealth());

        model.setNametag(displayName);
    }

    public void cleanup() {
        for (UUID entityId : new ArrayList<>(entityModels.keySet())) {
            ModelAttachment attachment = entityAttachments.get(entityId);
            removeTracking(entityId);
            if (attachment != null && attachment.getEntity().isValid()) attachment.getEntity().remove();
        }
    }

    public void removeTracking(UUID entityId) {
        VeilCoreModelsAPI api = getModelsAPI();

        ActiveModel model = entityModels.remove(entityId);
        if (model != null && api != null) {
            Interaction hitbox = model.getHitboxEntity();
            if (hitbox != null) hitboxCarriers.remove(hitbox.getUniqueId());
            try {
                api.removeModel(model);
            } catch (Exception e) {
                plugin.debugLog(DebugSystem.ENTITY,"Error removing model from entity: " + e.getMessage());
            }
        }

        stopBehavior(entityId);
        entityAttachments.remove(entityId);
        mobStats.remove(entityId);
        animStates.remove(entityId);
        lastPositions.remove(entityId);
        animNameOverrides.remove(entityId);
        untintedColors.remove(entityId);

        if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
            plugin.debugLog(DebugSystem.ENTITY,"Removed tracking for entity: " + entityId);
        }
    }

    public void trackBehavior(LivingEntity mob, BukkitTask task) {
        BukkitTask previous = customBehaviorTasks.put(mob.getUniqueId(), task);
        if (previous != null) previous.cancel();
    }

    public void registerInteraction(LivingEntity mob, InteractiveBehavior action) {
        interactions.put(mob.getUniqueId(), action);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobInteractAt(PlayerInteractAtEntityEvent event) {
        onMobInteract(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobInteract(PlayerInteractEntityEvent event) {
        Entity target = event.getRightClicked();
        LivingEntity carrier = hitboxCarriers.get(target.getUniqueId());
        InteractiveBehavior action = interactions.get((carrier != null ? carrier : target).getUniqueId());
        if (action == null) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) action.interact(event.getPlayer());
    }

    public void trackSummon(LivingEntity owner, LivingEntity summon) {
        UUID id = owner.getUniqueId();
        summons.computeIfAbsent(id, ignored -> new ArrayList<>()).add(summon);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            List<LivingEntity> active = summons.get(id);
            if (active != null) {
                active.remove(summon);
                if (active.isEmpty()) summons.remove(id);
            }
            if (summon.isValid()) summon.remove();
        }, 140L);
    }

    private void stopBehavior(UUID id) {
        interactions.remove(id);
        BukkitTask task = customBehaviorTasks.remove(id);
        if (task != null) task.cancel();
        List<LivingEntity> activeSummons = summons.remove(id);
        if (activeSummons != null) activeSummons.forEach(Entity::remove);
    }

    @EventHandler
    public void onCarrierRemoved(EntityRemoveFromWorldEvent event) {
        UUID id = event.getEntity().getUniqueId();
        if (entityModels.containsKey(id) && animStates.get(id) != AnimState.DEATH) removeTracking(id);
    }

    @EventHandler(ignoreCancelled = true)
    public void onModelHitboxAttack(PrePlayerAttackEntityEvent event) {
        LivingEntity mob = hitboxCarriers.get(event.getAttacked().getUniqueId());
        if (!event.willAttack() || mob == null) return;
        event.setCancelled(true);
        if (mob.isValid() && !mob.isDead() && animStates.get(mob.getUniqueId()) != AnimState.DEATH) {
            event.getPlayer().attack(mob);
        }
    }

    public boolean isCustomMob(Entity entity) {
        if (entity == null) return false;
        return entityModels.containsKey(entity.getUniqueId());
    }

    public CustomMobStats getMobStats(Entity entity) {
        if (entity == null) return null;
        return mobStats.get(entity.getUniqueId());
    }

    public void setFacingTarget(LivingEntity entity, LivingEntity target) {
        ModelAttachment attachment = entityAttachments.get(entity.getUniqueId());
        if (attachment != null) attachment.setFacingTarget(target);
    }

    public void playAnimation(LivingEntity entity, String animationName) {
        if (entity == null || !isCustomMob(entity)) return;

        ActiveModel model = entityModels.get(entity.getUniqueId());
        if (model == null) return;

        VeilCoreModelsAPI api = getModelsAPI();
        if (api == null) return;

        try {
            api.playAnimation(model, animationName, 1.0f);
        } catch (Exception e) {
            if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
                plugin.debugLog(DebugSystem.ENTITY,"Error playing animation: " + e.getMessage());
            }
        }
    }

    public void stopAnimation(LivingEntity entity, String animationName) {
        if (entity == null || !isCustomMob(entity)) return;

        ActiveModel model = entityModels.get(entity.getUniqueId());
        if (model == null) return;

        VeilCoreModelsAPI api = getModelsAPI();
        if (api == null) return;

        try {
            api.stopAnimation(model, animationName);
        } catch (Exception e) {
            if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
                plugin.debugLog(DebugSystem.ENTITY,"Error stopping animation: " + e.getMessage());
            }
        }
    }

    public AnimState getAnimState(LivingEntity entity) {
        return animStates.getOrDefault(entity.getUniqueId(), AnimState.IDLE);
    }

    public void registerAnimNames(LivingEntity entity, Map<AnimState, String> names) {
        animNameOverrides.put(entity.getUniqueId(), names);
    }

    public int animationTicks(LivingEntity entity, String name) {
        ActiveModel model = entityModels.get(entity.getUniqueId());
        if (model == null) return 0;
        var clip = model.getBlueprint().getAnimations().get(name);
        return clip == null ? 0 : Math.max(1, Math.round(clip.getLength() * 20));
    }

    private String resolveAnimName(LivingEntity entity, AnimState state) {
        Map<AnimState, String> overrides = animNameOverrides.get(entity.getUniqueId());
        if (overrides != null && overrides.containsKey(state)) {
            return overrides.get(state);
        }
        switch (state) {
            case IDLE: return "idle";
            case WALK: return "walk";
            case ATTACK: return "attack";
            case HURT: return "hurt";
            case DEATH: return "death";
            default: return "idle";
        }
    }

    public void setAnimState(LivingEntity entity, AnimState state) {
        AnimState prev = animStates.put(entity.getUniqueId(), state);
        if (prev == state) return;

        // VeilCoreModels starts idle on spawn and blends tracks additively. Retire
        // the outgoing pose so the walk cycle cannot keep turning a stationary slam.
        if (prev == null) prev = AnimState.IDLE;
        if (prev == AnimState.IDLE || prev == AnimState.WALK || prev == AnimState.HURT) {
            stopAnimation(entity, resolveAnimName(entity, prev));
        }

        switch (state) {
            case IDLE:
                playAnimation(entity, resolveAnimName(entity, AnimState.IDLE));
                break;
            case WALK:
                playAnimation(entity, resolveAnimName(entity, AnimState.WALK));
                break;
            case ATTACK:
                break;
            case HURT:
                playAnimation(entity, resolveAnimName(entity, AnimState.HURT));
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (entity.isValid() && !entity.isDead() && getAnimState(entity) == AnimState.HURT) {
                        setAnimState(entity, AnimState.IDLE);
                    }
                }, 10L);
                break;
            case DEATH:
                break;
        }
    }

    public void updateMovementAnimation(LivingEntity entity) {
        if (!isCustomMob(entity)) return;

        AnimState current = getAnimState(entity);
        if (current == AnimState.ATTACK || current == AnimState.HURT || current == AnimState.DEATH) return;

        UUID id = entity.getUniqueId();
        Location now = entity.getLocation();
        Location last = lastPositions.get(id);
        lastPositions.put(id, now.clone());

        if (last == null) return;

        double dx = now.getX() - last.getX();
        double dz = now.getZ() - last.getZ();
        double distSq = dx * dx + dz * dz;

        if (distSq > 0.001) {
            if (current != AnimState.WALK) {
                setAnimState(entity, AnimState.WALK);
            }
        } else {
            if (current != AnimState.IDLE) {
                setAnimState(entity, AnimState.IDLE);
            }
        }
    }

    public void applyHurtTint(LivingEntity entity) {
        ActiveModel model = entityModels.get(entity.getUniqueId());
        if (model == null) return;

        VeilCoreModelsAPI api = getModelsAPI();
        if (api == null) return;

        List<ItemDisplay> displays = api.getModelDisplayEntities(model);
        UUID entityId = entity.getUniqueId();
        Map<ItemDisplay, Color> originalColors = untintedColors.computeIfAbsent(entityId, ignored -> new HashMap<>());

        for (ItemDisplay display : displays) {
            if (display == null || display.isDead()) continue;
            ItemStack item = display.getItemStack();
            if (item == null || !(item.getItemMeta() instanceof LeatherArmorMeta)) continue;
            LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
            originalColors.putIfAbsent(display, meta.getColor());
            meta.setColor(HURT_TINT);
            item.setItemMeta(meta);
            display.setItemStack(item);
        }

        long tintId = System.nanoTime();
        entity.setMetadata("hurt_tint_id", new FixedMetadataValue(plugin, tintId));

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!entity.hasMetadata("hurt_tint_id")) return;
            long currentId = entity.getMetadata("hurt_tint_id").get(0).asLong();
            if (currentId != tintId) return;
            untintedColors.remove(entityId);
            entity.removeMetadata("hurt_tint_id", plugin);

            for (Map.Entry<ItemDisplay, Color> entry : originalColors.entrySet()) {
                ItemDisplay display = entry.getKey();
                if (display == null || display.isDead()) continue;
                ItemStack item = display.getItemStack();
                if (item == null || !(item.getItemMeta() instanceof LeatherArmorMeta)) continue;
                LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
                meta.setColor(entry.getValue());
                item.setItemMeta(meta);
                display.setItemStack(item);
            }
        }, 10L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCustomMobDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity)) return;
        LivingEntity entity = (LivingEntity) event.getEntity();
        if (!isCustomMob(entity)) return;

        AnimState current = getAnimState(entity);
        if (current == AnimState.DEATH) return;

        // A hit still flashes red during an attack, but must not replace its pose.
        InteractiveBehavior behavior = interactions.get(entity.getUniqueId());
        if (behavior != null) {
            behavior.hurt();
        } else if (current != AnimState.ATTACK && animationTicks(entity, resolveAnimName(entity, AnimState.HURT)) > 0) {
            setAnimState(entity, AnimState.HURT);
        }
        applyHurtTint(entity);
    }

    public void handleDeath(LivingEntity entity) {
        if (entity == null || !isCustomMob(entity)) return;

        UUID id = entity.getUniqueId();
        if (animStates.put(id, AnimState.DEATH) == AnimState.DEATH) return;
        stopBehavior(id);
        ActiveModel model = entityModels.get(id);
        ModelAttachment attachment = entityAttachments.get(id);
        if (attachment != null) attachment.freeze();
        model.setNametag("");
        Interaction hitbox = model.getHitboxEntity();
        if (hitbox != null) {
            hitboxCarriers.remove(hitbox.getUniqueId());
            hitbox.remove();
        }
        VeilCoreModelsAPI api = getModelsAPI();
        if (api != null) api.stopAnimation(model, null);
        String animation = resolveAnimName(entity, AnimState.DEATH);
        playAnimation(entity, animation);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> removeTracking(id),
                Math.max(1, animationTicks(entity, animation)));
    }

    public void playSpecialAbility(LivingEntity entity, int abilityIndex) {
        if (entity == null) return;

        Location loc = entity.getLocation();
        World world = entity.getWorld();

        if (abilityIndex == 1) {
            world.spawnParticle(Particle.EXPLOSION, loc, 5, 0.5, 0.5, 0.5, 0.1);
            world.playSound(loc, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.0f);
        } else {
            world.spawnParticle(Particle.WITCH, loc, 20, 0.5, 1.0, 0.5, 0.1);
            world.playSound(loc, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 1.0f, 1.0f);
        }
    }

    public MobRegistry getMobRegistry() {
        return mobRegistry;
    }
}
