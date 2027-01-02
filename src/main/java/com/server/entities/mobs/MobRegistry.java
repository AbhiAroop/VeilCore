package com.server.entities.mobs;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.entities.CustomEntityManager;
import com.server.entities.mobs.cinder.CinderColossus;
import com.server.entities.mobs.colossus.DuneetchedColossus;
import com.server.entities.mobs.colossus.RunemarkColossus;
import com.server.entities.mobs.colossus.VerdigranColossus;
import com.server.entities.mobs.duskhollow.DuskhollowFang;
import com.server.entities.mobs.modeled.ModeledMobRoster;

/**
 * Registry for custom mobs
 */
public class MobRegistry {
    
    private final Main plugin;
    private final CustomEntityManager entityManager;
    private final Map<String, CustomMob> mobTypes = new HashMap<>();
    
    /**
     * Create a new mob registry
     * 
     * @param plugin The plugin instance
     * @param entityManager The entity manager
     */
    public MobRegistry(Main plugin, CustomEntityManager entityManager) {
        this.plugin = plugin;
        this.entityManager = entityManager;
        registerMobs();
    }
    
    /**
     * Register all custom mobs
     */
    private void registerMobs() {
        // Add Colossus variants
        mobTypes.put("runemarkcolossus", new RunemarkColossus(plugin, entityManager));
        mobTypes.put("verdigrancolossus", new VerdigranColossus(plugin, entityManager));
        mobTypes.put("duneetchedcolossus", new DuneetchedColossus(plugin, entityManager));
        mobTypes.put("duskhollowfang", new DuskhollowFang(plugin, entityManager));
        CinderColossus cinderColossus = new CinderColossus(plugin, entityManager);
        mobTypes.put("cindercolossus", cinderColossus);
        plugin.getServer().getPluginManager().registerEvents(cinderColossus, plugin);
        ModeledMobRoster.register(plugin, entityManager, mobTypes::put);
        CaeloraMob.register(plugin, entityManager, mobTypes::put);
        // mobTypes.put("ghost", new Ghost(plugin, entityManager));
        // mobTypes.put("lich", new Lich(plugin, entityManager));
        
        plugin.debugLog(DebugSystem.ENTITY,"Registered " + mobTypes.size() + " custom mob types");
    }
    
    /**
     * Spawn a custom mob by type ID
     * 
     * @param mobTypeId The mob type ID
     * @param location The location to spawn at
     * @return The spawned entity or null if not found
     */
    public LivingEntity spawnMob(String mobTypeId, Location location) {
        CustomMob mobType = getMobType(mobTypeId);
        if (mobType == null) {
            plugin.debugLog(DebugSystem.ENTITY,"Unknown mob type: " + mobTypeId);
            return null;
        }
        
        return mobType.spawn(location);
    }
    
    /**
     * Get a custom mob by type ID
     * 
     * @param mobTypeId The mob type ID
     * @return The custom mob or null if not found
     */
    public CustomMob getMobType(String mobTypeId) {
        String id = mobTypeId.toLowerCase(Locale.ROOT);
        CustomMob mob = mobTypes.get(id);
        if (mob != null) return mob;
        String compactId = id.replace("_", "");
        boolean caelora = compactId.startsWith("caelora");
        String shortId = caelora ? compactId.substring("caelora".length()) : compactId;
        if (shortId.equals("thewaiting")) return mobTypes.get("waiting");
        if (shortId.equals("thecoatrack")) return mobTypes.get("coat_rack");
        if (shortId.equals("bailiffoforison")) return mobTypes.get("bailiff");
        if (shortId.equals("beachcrab")) return mobTypes.get("wreckgrin");
        return mobTypes.entrySet().stream()
                .filter(entry -> !caelora || entry.getValue() instanceof CaeloraMob)
                .filter(entry -> entry.getKey().replace("_", "").equals(shortId))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }
    
    /**
     * Get all registered mob types
     * 
     * @return The mob types
     */
    public Map<String, CustomMob> getMobTypes() {
        return new HashMap<>(mobTypes);
    }
    
    /**
     * Check if an entity is a specific mob type
     * 
     * @param entity The entity to check
     * @param metadataKey The metadata key to check for
     * @return True if the entity is of the specified type
     */
    public boolean isSpecificMobType(LivingEntity entity, String metadataKey) {
        return entity != null && entity.hasMetadata(metadataKey);
    }
}
