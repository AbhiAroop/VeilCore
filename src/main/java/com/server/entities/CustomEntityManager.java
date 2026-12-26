package com.server.entities;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.scheduler.BukkitTask;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.entities.mobs.MobRegistry;
import com.veilcoremodels.api.VeilCoreModelsAPI;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelAttachment;

/**
 * Manages custom entities with VeilCoreModels integration
 */
public class CustomEntityManager {

    private final Main plugin;
    private final Map<UUID, ActiveModel> entityModels = new HashMap<>();
    private final Map<UUID, ModelAttachment> entityAttachments = new HashMap<>();
    private final Map<UUID, CustomMobStats> mobStats = new HashMap<>();
    private final Map<String, String> registeredModels = new HashMap<>();
    private final Map<UUID, ArmorStand> nameplateStands = new HashMap<>();
    private final Map<UUID, BukkitTask> customBehaviorTasks = new HashMap<>();
    private final MobRegistry mobRegistry;

    public CustomEntityManager(Main plugin) {
        this.plugin = plugin;
        registerModels();
        this.mobRegistry = new MobRegistry(plugin, this);
    }

    private void registerModels() {
        registeredModels.put("golem_prismarine_gm_rain", "golem_prismarine_gm_rain");
        registeredModels.put("golem_stoneblack_gm_rain", "golem_stoneblack_gm_rain");
        registeredModels.put("golem_stonesand_gm_rain", "golem_stonesand_gm_rain");
        registeredModels.put("darkwolf", "darkwolf");
    }

    private VeilCoreModelsAPI getModelsAPI() {
        return plugin.getServer().getServicesManager().load(VeilCoreModelsAPI.class);
    }

    public LivingEntity spawnCustomMobByType(String mobTypeId, Location location) {
        return mobRegistry.spawnMob(mobTypeId, location);
    }

    public LivingEntity spawnCustomMob(EntityType type, Location location, String modelId, String customName) {
        if (!registeredModels.containsKey(modelId)) {
            plugin.debugLog(DebugSystem.ENTITY,"Model ID not found: " + modelId);
            return null;
        }

        VeilCoreModelsAPI api = getModelsAPI();
        if (api == null) {
            plugin.getLogger().severe("VeilCoreModels API is not available! Make sure VeilCoreModels plugin is installed and loaded.");
            plugin.getLogger().severe("Cannot spawn custom mob with model: " + modelId);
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

            String fullModelId = registeredModels.get(modelId);

            ActiveModel activeModel = api.spawnModel(fullModelId, location);
            if (activeModel == null) {
                plugin.getLogger().severe("Blueprint not found for model: " + fullModelId);
                entity.remove();
                return null;
            }

            ModelAttachment attachment = api.attachToEntity(activeModel, livingEntity);

            entityModels.put(livingEntity.getUniqueId(), activeModel);
            if (attachment != null) {
                entityAttachments.put(livingEntity.getUniqueId(), attachment);
            }

            if (customName != null && !customName.isEmpty()) {
                livingEntity.setCustomName(customName);
                livingEntity.setCustomNameVisible(true);
            }

            if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
                plugin.debugLog(DebugSystem.ENTITY,"Spawned custom entity with model: " + modelId);
            }

            return livingEntity;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to spawn custom entity: " + e.getMessage());
            e.printStackTrace();
            entity.remove();
            return null;
        }
    }

    public void registerMobStats(UUID entityId, CustomMobStats stats) {
        mobStats.put(entityId, stats);
    }

    public void updateEntityNameplate(LivingEntity entity) {
        CustomMobStats stats = mobStats.get(entity.getUniqueId());
        if (stats == null) return;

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

        UUID entityId = entity.getUniqueId();

        if (!nameplateStands.containsKey(entityId)) {
            createNameplateStand(entity, displayName);
        } else {
            ArmorStand stand = nameplateStands.get(entityId);
            if (stand != null && stand.isValid() && !stand.isDead()) {
                stand.setCustomName(displayName);
            } else {
                createNameplateStand(entity, displayName);
            }
        }
    }


    private void createNameplateStand(LivingEntity entity, String displayName) {
        removeNameplateStand(entity.getUniqueId());

        double tempHeightOffset = 0.25;
        if (entity.hasMetadata("nameplate_height_offset")) {
            tempHeightOffset = entity.getMetadata("nameplate_height_offset").get(0).asDouble();
        }
        final double heightOffset = tempHeightOffset;

        ArmorStand stand = entity.getWorld().spawn(entity.getLocation().add(0, 0.5, 0), ArmorStand.class);

        stand.setVisible(false);
        stand.setGravity(false);
        stand.setCanPickupItems(false);
        stand.setCustomName(displayName);
        stand.setCustomNameVisible(true);
        stand.setMarker(true);

        nameplateStands.put(entity.getUniqueId(), stand);

        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            if (!entity.isValid() || entity.isDead()) {
                removeNameplateStand(entity.getUniqueId());
                task.cancel();
                return;
            }

            if (!stand.isValid() || stand.isDead()) {
                task.cancel();
                createNameplateStand(entity, entity.getCustomName());
                return;
            }

            stand.teleport(entity.getLocation().add(0, entity.getHeight() + heightOffset, 0));
        }, 1L, 1L);
    }

    private void removeNameplateStand(UUID entityId) {
        ArmorStand stand = nameplateStands.remove(entityId);
        if (stand != null && stand.isValid() && !stand.isDead()) {
            stand.remove();
        }
    }

    public void cleanup() {
        VeilCoreModelsAPI api = getModelsAPI();

        for (UUID entityId : entityModels.keySet()) {
            ActiveModel model = entityModels.get(entityId);
            if (model != null && api != null) {
                try {
                    api.removeModel(model);
                } catch (Exception e) {
                    plugin.debugLog(DebugSystem.ENTITY,"Error removing model: " + e.getMessage());
                }
            }
        }

        for (UUID entityId : new HashSet<>(nameplateStands.keySet())) {
            removeNameplateStand(entityId);
        }

        for (UUID entityId : customBehaviorTasks.keySet()) {
            BukkitTask task = customBehaviorTasks.get(entityId);
            if (task != null) {
                task.cancel();
            }
        }

        entityModels.clear();
        entityAttachments.clear();
        mobStats.clear();
        nameplateStands.clear();
        customBehaviorTasks.clear();
    }

    public void removeTracking(UUID entityId) {
        VeilCoreModelsAPI api = getModelsAPI();

        ActiveModel model = entityModels.get(entityId);
        if (model != null && api != null) {
            try {
                api.removeModel(model);
            } catch (Exception e) {
                plugin.debugLog(DebugSystem.ENTITY,"Error removing model from entity: " + e.getMessage());
            }
        }

        removeNameplateStand(entityId);

        BukkitTask task = customBehaviorTasks.remove(entityId);
        if (task != null) {
            task.cancel();
        }

        entityModels.remove(entityId);
        entityAttachments.remove(entityId);
        mobStats.remove(entityId);

        if (plugin.isDebugEnabled(DebugSystem.ENTITY)) {
            plugin.debugLog(DebugSystem.ENTITY,"Removed tracking for entity: " + entityId);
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

    public void handleDeath(LivingEntity entity) {
        if (entity == null || !isCustomMob(entity)) return;

        playAnimation(entity, "death");

        entity.setAI(false);
        entity.setInvulnerable(true);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (entity.isValid()) {
                entity.remove();
            }
            removeTracking(entity.getUniqueId());
        }, 40L);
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
