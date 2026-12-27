package com.server.islands.managers;

import com.server.islands.data.PlayerIsland;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.Collection;

/** Bounded metadata cache. Visiting an island pins its metadata until the world closes. */
public class IslandCache {
    private static final int MAX_COLD_ISLANDS = 1024;
    private final Map<UUID, PlayerIsland> active = new HashMap<>();
    private final LinkedHashMap<UUID, PlayerIsland> cold = new LinkedHashMap<>(16, .75f, true);
    private final Map<UUID, UUID> ownerToIsland = new HashMap<>();
    private final Map<String, UUID> worldToIsland = new HashMap<>();

    public synchronized PlayerIsland cacheIsland(PlayerIsland island) {
        PlayerIsland previous = getIsland(island.getIslandId());
        if (previous != null) return previous;
        cold.put(island.getIslandId(), island);
        ownerToIsland.put(island.getOwnerUuid(), island.getIslandId());
        evictColdIslands();
        return island;
    }

    synchronized PlayerIsland activate(PlayerIsland island) {
        island = cacheIsland(island);
        cold.remove(island.getIslandId());
        active.put(island.getIslandId(), island);
        worldToIsland.put(island.getWorldName(), island.getIslandId());
        return island;
    }

    synchronized void deactivate(UUID id) {
        PlayerIsland island = active.remove(id);
        if (island == null) return;
        worldToIsland.remove(island.getWorldName(), id);
        cold.put(id, island);
        evictColdIslands();
    }

    synchronized void updateOwner(PlayerIsland island, UUID previousOwner) {
        ownerToIsland.remove(previousOwner, island.getIslandId());
        if (getIsland(island.getIslandId()) != null) {
            ownerToIsland.put(island.getOwnerUuid(), island.getIslandId());
        }
    }

    private void evictColdIslands() {
        while (cold.size() > MAX_COLD_ISLANDS) {
            var entry = cold.pollFirstEntry();
            ownerToIsland.remove(entry.getValue().getOwnerUuid(), entry.getKey());
        }
    }

    public synchronized void removeIsland(UUID islandId) {
        PlayerIsland island = active.remove(islandId);
        if (island == null) island = cold.remove(islandId);
        if (island == null) return;
        ownerToIsland.remove(island.getOwnerUuid(), islandId);
        worldToIsland.remove(island.getWorldName(), islandId);
    }

    public synchronized PlayerIsland getIsland(UUID islandId) {
        PlayerIsland island = active.get(islandId);
        return island == null ? cold.get(islandId) : island;
    }

    public synchronized PlayerIsland getIslandByOwner(UUID ownerId) {
        UUID id = ownerToIsland.get(ownerId);
        PlayerIsland island = id == null ? null : getIsland(id);
        return island != null && island.isOwner(ownerId) ? island : null;
    }

    public synchronized PlayerIsland getIslandByWorld(String name) {
        UUID id = worldToIsland.get(name);
        return id == null ? null : active.get(id);
    }

    synchronized Collection<PlayerIsland> getActiveIslands() {
        return List.copyOf(active.values());
    }

    public synchronized void clear() {
        active.clear();
        cold.clear();
        ownerToIsland.clear();
        worldToIsland.clear();
    }
}
