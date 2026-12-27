package com.server.islands.managers;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import com.server.islands.data.IslandInvite;
import com.server.islands.data.IslandMember;
import com.server.islands.data.IslandMember.IslandRole;
import com.server.islands.data.IslandStatistics;
import com.server.islands.data.IslandType;
import com.server.islands.data.PlayerIsland;
import com.server.profiles.ProfileManager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Looks up island data independently from opening and closing island worlds. */
public class IslandManager {
    private static final int MAX_CREATIONS = 64;
    private static final int MAX_TRAVEL_REQUESTS = 128;
    private static final int MAX_PENDING_UNLOADS = 8;
    private static final long IDLE_NANOS = TimeUnit.MINUTES.toNanos(5);

    private final JavaPlugin plugin;
    private final IslandWorldManager worldManager;
    private final IslandDataManager dataManager;
    private final IslandCache cache = new IslandCache();
    private final IslandUpgradeManager upgradeManager;
    private final BukkitTask idleTask;

    // The server thread owns travel reservations and idle timers.
    private final Set<UUID> creating = new HashSet<>();
    private final Set<UUID> deleting = new HashSet<>();
    private final Set<UUID> travelling = new HashSet<>();
    private final Map<UUID, Integer> arrivals = new HashMap<>();
    private final Map<UUID, Integer> entering = new HashMap<>();
    private final Map<UUID, Long> emptySince = new HashMap<>();
    private final Set<UUID> unloading = new HashSet<>();

    public IslandManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.worldManager = new IslandWorldManager(plugin);
        this.dataManager = new IslandDataManager(plugin);
        this.upgradeManager = new IslandUpgradeManager(plugin, this);
        this.idleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::unloadIdleIslands, 40L, 40L);
    }

    public CompletableFuture<Void> initialize() {
        return dataManager.initialize();
    }

    public CompletableFuture<Void> shutdown() {
        idleTask.cancel();
        cache.clear();
        return CompletableFuture.allOf(worldManager.shutdown(), dataManager.shutdown());
    }

    private <T> CompletableFuture<T> onMain(Supplier<T> action) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Runnable run = () -> {
            try {
                result.complete(action.get());
            } catch (RuntimeException error) {
                result.completeExceptionally(error);
            }
        };
        try {
            if (Bukkit.isPrimaryThread()) run.run();
            else Bukkit.getScheduler().runTask(plugin, run);
        } catch (RuntimeException error) {
            result.completeExceptionally(error);
        }
        return result;
    }

    public CompletableFuture<PlayerIsland> createIsland(Player player, IslandType type) {
        UUID owner = player.getUniqueId();
        return onMain(() -> {
            var profile = ProfileManager.getInstance().getActivePlayerProfile(owner);
            if (!player.isOnline() || profile == null || profile.getUnits() < type.getCost()
                    || creating.size() >= MAX_CREATIONS || !creating.add(owner)) {
                return CompletableFuture.<PlayerIsland>completedFuture(null);
            }
            return getIslandByOwner(owner).thenCompose(existing -> {
                if (existing != null) return CompletableFuture.<PlayerIsland>completedFuture(null);
                PlayerIsland island = new PlayerIsland(owner, type);
                return worldManager.prepareNewIsland(island)
                        .thenCompose(ignored -> onMain(() -> player.isOnline()
                                && ProfileManager.getInstance().getActivePlayerProfile(owner) == profile
                                && profile.removeUnits(type.getCost())))
                        .thenCompose(paid -> {
                            if (!paid) return CompletableFuture.completedFuture(false);
                            return dataManager.createIsland(island).handle((created, failure) -> {
                                if (Boolean.TRUE.equals(created)) return CompletableFuture.completedFuture(true);
                                return onMain(() -> {
                                    profile.addUnits(type.getCost());
                                    if (failure != null) logFailure("create " + island.getWorldName(), failure);
                                    return false;
                                });
                            }).thenCompose(result -> result);
                        }).handle((created, failure) -> {
                            if (Boolean.TRUE.equals(created)) return CompletableFuture.completedFuture(cache.cacheIsland(island));
                            if (failure != null) logFailure("prepare " + island.getWorldName(), failure);
                            return worldManager.deleteWorld(island.getWorldName()).handle((unused, cleanupError) -> {
                                if (cleanupError != null) logFailure("clean up " + island.getWorldName(), cleanupError);
                                return (PlayerIsland) null;
                            });
                        }).thenCompose(result -> result);
            }).handle((island, failure) -> onMain(() -> {
                creating.remove(owner);
                if (failure != null) logFailure("create an island for " + owner, failure);
                return island;
            })).thenCompose(result -> result);
        }).thenCompose(result -> result);
    }

    public CompletableFuture<Boolean> deleteIsland(UUID owner) {
        return getIslandByOwner(owner).thenCompose(island -> onMain(() -> {
            if (island == null || !island.isOwner(owner)) return CompletableFuture.completedFuture(false);
            UUID id = island.getIslandId();
            if (arrivals.containsKey(id) || unloading.contains(id) || !deleting.add(id)) {
                return CompletableFuture.completedFuture(false);
            }
            World world = Bukkit.getWorld(island.getWorldName());
            World mainWorld = Bukkit.getWorlds().getFirst();
            CompletableFuture<?>[] evictions = world == null ? new CompletableFuture<?>[0] :
                    world.getPlayers().stream().map(player -> travel(player, mainWorld.getSpawnLocation()))
                            .toArray(CompletableFuture<?>[]::new);
            return CompletableFuture.allOf(evictions)
                    .thenCompose(ignored -> worldManager.unloadWorld(island.getWorldName()))
                    .thenCompose(unloaded -> {
                        if (!unloaded) return CompletableFuture.completedFuture(false);
                        return dataManager.deleteIsland(id, owner).thenCompose(removed -> {
                            if (!removed) return CompletableFuture.completedFuture(false);
                            cache.removeIsland(id);
                            return worldManager.deleteWorld(island.getWorldName()).handle((unused, failure) -> {
                                if (failure != null) logFailure("remove files for " + island.getWorldName(), failure);
                                return true;
                            });
                        });
                    }).handle((removed, failure) -> onMain(() -> {
                        deleting.remove(id);
                        emptySince.remove(id);
                        if (failure != null) logFailure("delete " + island.getWorldName(), failure);
                        return Boolean.TRUE.equals(removed);
                    })).thenCompose(result -> result);
        }).thenCompose(result -> result)).exceptionally(error -> {
            logFailure("look up the island to delete", error);
            return false;
        });
    }

    /** Loads island settings only. World I/O starts when a player travels to the island. */
    public CompletableFuture<PlayerIsland> loadIsland(UUID islandId) {
        PlayerIsland cached = cache.getIsland(islandId);
        return cached == null ? dataManager.loadIsland(islandId).thenApply(this::cacheIfPresent)
                : CompletableFuture.completedFuture(cached);
    }

    public CompletableFuture<PlayerIsland> getIsland(UUID owner) {
        return getIslandByOwner(owner);
    }

    public CompletableFuture<PlayerIsland> getIslandByOwner(UUID owner) {
        PlayerIsland cached = cache.getIslandByOwner(owner);
        return cached == null ? dataManager.loadIslandByOwner(owner).thenApply(this::cacheIfPresent)
                : CompletableFuture.completedFuture(cached);
    }

    private PlayerIsland cacheIfPresent(PlayerIsland island) {
        return island == null ? null : cache.cacheIsland(island);
    }

    public CompletableFuture<Boolean> teleportToIsland(Player player) {
        return teleportToIsland(player, player.getUniqueId());
    }

    public CompletableFuture<Boolean> teleportToIsland(Player player, UUID islandOwner) {
        return getIslandByOwner(islandOwner).thenCompose(island -> teleportToIsland(player, island));
    }

    public CompletableFuture<Boolean> visitIsland(Player player, UUID islandOwner) {
        return getIslandByOwner(islandOwner).thenCompose(island -> teleportToIsland(player, island));
    }

    public CompletableFuture<Boolean> teleportToIsland(Player player, PlayerIsland requested) {
        if (requested == null) return CompletableFuture.completedFuture(false);
        UUID id = requested.getIslandId();
        UUID playerId = player.getUniqueId();
        return loadIsland(id).thenCompose(island -> onMain(() -> {
            if (island == null || !player.isOnline() || deleting.contains(id)
                    || travelling.size() >= MAX_TRAVEL_REQUESTS || !travelling.add(playerId)) {
                return CompletableFuture.completedFuture(false);
            }
            arrivals.merge(id, 1, Integer::sum);
            emptySince.remove(id);
            // Load roles before the world opens. Protection listeners can then answer on the tick thread.
            return dataManager.prepareRoles(id)
                    .thenCompose(ignored -> onMain(() -> {
                        IslandRole role = getCachedMemberRole(island, playerId);
                        if (!island.isVisitorsEnabled() && (role == null || !role.hasPermission(IslandRole.MEMBER))) {
                            player.sendMessage(Component.text("This island is not accepting visitors!", NamedTextColor.RED));
                            return CompletableFuture.<World>completedFuture(null);
                        }
                        return worldManager.loadWorld(island);
                    })).thenCompose(result -> result)
                    .thenCompose(world -> onMain(() -> {
                        if (world == null) return CompletableFuture.completedFuture(false);
                        cache.activate(island);
                        if (!player.isOnline()) return CompletableFuture.completedFuture(false);
                        if (player.getWorld().equals(world)) return player.teleportAsync(island.getSpawnLocation(world));
                        int pending = entering.getOrDefault(id, 0);
                        if (world.getPlayerCount() + pending >= island.getCurrentPlayerLimit()) {
                            return CompletableFuture.completedFuture(false);
                        }
                        var teleport = travel(player, island.getSpawnLocation(world));
                        entering.merge(id, 1, Integer::sum);
                        return teleport.whenComplete((success, failure) -> onMain(() -> {
                            entering.computeIfPresent(id, (key, count) -> count == 1 ? null : count - 1);
                            return null;
                        })).thenApply(success -> {
                            if (success) island.updateLastAccessed();
                            if (success && !island.isOwner(playerId)) {
                                dataManager.recordVisit(id, playerId).exceptionally(error -> {
                                    logFailure("record a visit to " + island.getWorldName(), error);
                                    return null;
                                });
                            }
                            return success;
                        });
                    })).thenCompose(result -> result)
                    .handle((success, failure) -> onMain(() -> {
                        travelling.remove(playerId);
                        arrivals.computeIfPresent(id, (key, count) -> count == 1 ? null : count - 1);
                        if (!arrivals.containsKey(id) && Bukkit.getWorld(island.getWorldName()) == null) {
                            dataManager.releaseRoles(id);
                        }
                        if (failure != null) logFailure("open " + island.getWorldName(), failure);
                        return Boolean.TRUE.equals(success);
                    })).thenCompose(result -> result);
        }).thenCompose(result -> result)).exceptionally(error -> {
            logFailure("look up " + requested.getWorldName(), error);
            return false;
        });
    }

    private CompletableFuture<Boolean> travel(Player player, Location destination) {
        World target = destination.getWorld();
        if (player.getWorld().equals(target)) return player.teleportAsync(destination);

        // AdvancedSlimePurpur can reject Bukkit cross-world teleports after a slime world
        // has been opened. Use the server's cross-dimension command with a ready chunk.
        return target.getChunkAtAsync(destination).thenCompose(chunk -> onMain(() -> {
            if (!player.isOnline() || player.isDead() || Bukkit.getWorld(target.getUID()) != target) return false;
            String command = String.format(Locale.ROOT, "execute in %s run tp %s %.8f %.8f %.8f %.5f %.5f",
                    target.key().asString(), player.getName(), destination.getX(), destination.getY(),
                    destination.getZ(), destination.getYaw(), destination.getPitch());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            return player.getWorld().equals(target);
        }));
    }

    public IslandRole getCachedMemberRole(PlayerIsland island, UUID playerId) {
        if (island.isOwner(playerId)) return IslandRole.OWNER;
        return dataManager.cachedRole(island.getIslandId(), playerId);
    }

    private void logFailure(String operation, Throwable error) {
        plugin.getLogger().log(Level.WARNING, "Could not " + operation, error);
    }

    // ==================== Statistics ====================
    
    /**
     * Gets island statistics.
     */
    public CompletableFuture<IslandStatistics> getStatistics(UUID islandId) {
        return dataManager.loadStatistics(islandId);
    }
    
    /**
     * Updates island statistics.
     */
    public CompletableFuture<Void> updateStatistics(IslandStatistics stats) {
        return dataManager.saveStatistics(stats);
    }
    
    /**
     * Updates island tokens in the database.
     */
    public CompletableFuture<Void> updateIslandTokens(UUID islandId, int newTokenAmount) {
        return dataManager.updateIslandTokens(islandId, newTokenAmount).thenRun(() -> {
            PlayerIsland island = cache.getIsland(islandId);
            if (island != null) island.setIslandTokens(newTokenAmount);
        });
    }

    // ==================== Members ====================
    
    /**
     * Gets all members of an island.
     */
    public CompletableFuture<List<IslandMember>> getMembers(UUID islandId) {
        return dataManager.loadMembers(islandId);
    }
    
    /**
     * Adds a member to an island.
     */
    public CompletableFuture<Void> addMember(UUID islandId, UUID playerUuid, IslandRole role) {
        return dataManager.saveMember(new IslandMember(islandId, playerUuid, role));
    }

    /**
     * Removes a member from an island.
     */
    public CompletableFuture<Void> removeMember(UUID islandId, UUID playerUuid) {
        return dataManager.deleteMember(islandId, playerUuid);
    }
    
    /**
     * Gets a member's role on an island.
     */
    public CompletableFuture<IslandRole> getMemberRole(UUID islandId, UUID playerUuid) {
        return loadIsland(islandId).thenCompose(island -> {
            if (island == null) return CompletableFuture.completedFuture(null);
            if (island.isOwner(playerUuid)) return CompletableFuture.completedFuture(IslandRole.OWNER);
            return dataManager.loadRole(islandId, playerUuid);
        });
    }

    public CompletableFuture<Boolean> setMemberRole(UUID islandId, UUID playerUuid, IslandRole newRole) {
        return dataManager.setMemberRole(islandId, playerUuid, newRole);
    }

    public CompletableFuture<Boolean> transferOwnership(UUID islandId, UUID newOwnerUuid) {
        return loadIsland(islandId).thenCompose(island -> {
            if (island == null) return CompletableFuture.completedFuture(false);
            UUID oldOwner = island.getOwnerUuid();
            return dataManager.transferOwnership(island, newOwnerUuid).thenApply(success -> {
                if (success) cache.updateOwner(island, oldOwner);
                return success;
            });
        });
    }

    // ==================== Invitations ====================
    
    /**
     * Sends an invitation to a player to join an island.
     */
    public CompletableFuture<Boolean> invitePlayer(UUID islandId, UUID invitedPlayer, UUID invitedBy) {
        return dataManager.hasIslandMembership(invitedPlayer).thenCompose(member -> {
            if (member) return CompletableFuture.completedFuture(false);
            return dataManager.saveInvite(new IslandInvite(islandId, invitedPlayer, invitedBy)).thenApply(ignored -> true);
        });
    }

    /**
     * Gets all pending invites for a player.
     */
    public CompletableFuture<List<IslandInvite>> getPlayerInvites(UUID playerUuid) {
        return dataManager.loadInvitesForPlayer(playerUuid);
    }
    
    /**
     * Accepts an island invitation.
     */
    public CompletableFuture<Boolean> acceptInvite(UUID islandId, UUID playerUuid) {
        return dataManager.hasIslandMembership(playerUuid).thenCompose(member -> {
            if (member) return CompletableFuture.completedFuture(false);
            return addMember(islandId, playerUuid, IslandRole.MEMBER)
                    .thenCompose(ignored -> dataManager.deleteInvite(islandId, playerUuid))
                    .thenApply(ignored -> true);
        });
    }

    /**
     * Declines an island invitation.
     */
    public CompletableFuture<Boolean> declineInvite(UUID islandId, UUID playerUuid) {
        return dataManager.deleteInvite(islandId, playerUuid).thenApply(v -> true);
    }
    
    /**
     * Checks if a player has any island membership.
     */
    public CompletableFuture<Boolean> hasIslandMembership(UUID playerUuid) {
        return dataManager.hasIslandMembership(playerUuid);
    }
    
    /**
     * Gets the island ID that a player belongs to.
     */
    public CompletableFuture<UUID> getPlayerIslandId(UUID playerUuid) {
        return dataManager.getPlayerIslandId(playerUuid);
    }
    
    private void unloadIdleIslands() {
        long now = System.nanoTime();
        for (PlayerIsland island : cache.getActiveIslands()) {
            UUID id = island.getIslandId();
            if (deleting.contains(id) || unloading.contains(id)) continue;
            World world = Bukkit.getWorld(island.getWorldName());
            if (world == null && !worldManager.hasPendingSave(island.getWorldName())) {
                if (!arrivals.containsKey(id)) unloadComplete(id);
                continue;
            }
            if (arrivals.containsKey(id) || (world != null && world.getPlayerCount() != 0)) {
                emptySince.remove(id);
                continue;
            }
            long since = emptySince.computeIfAbsent(id, ignored -> now);
            if (now - since < IDLE_NANOS || unloading.size() >= MAX_PENDING_UNLOADS) continue;
            unloading.add(id);
            worldManager.unloadWorld(island.getWorldName(), () -> !arrivals.containsKey(id) && !deleting.contains(id))
                    .whenComplete((unloaded, failure) -> onMain(() -> {
                        unloading.remove(id);
                        if (Boolean.TRUE.equals(unloaded) && !arrivals.containsKey(id)) unloadComplete(id);
                        if (failure != null) logFailure("save and unload " + island.getWorldName(), failure);
                        return null;
                    }));
        }
    }

    private void unloadComplete(UUID id) {
        emptySince.remove(id);
        PlayerIsland island = cache.getIsland(id);
        if (island != null) {
            dataManager.saveLastAccess(id, island.getLastAccessed()).exceptionally(error -> {
                logFailure("save the last visit to " + island.getWorldName(), error);
                return null;
            });
        }
        dataManager.releaseRoles(id);
        cache.deactivate(id);
    }

    // ==================== Getters ====================
    
    public JavaPlugin getPlugin() {
        return plugin;
    }
    
    public IslandWorldManager getWorldManager() {
        return worldManager;
    }
    
    public IslandDataManager getDataManager() {
        return dataManager;
    }
    
    public IslandCache getCache() {
        return cache;
    }
    
    public IslandUpgradeManager getUpgradeManager() {
        return upgradeManager;
    }
}
