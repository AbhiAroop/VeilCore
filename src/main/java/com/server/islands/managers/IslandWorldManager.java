package com.server.islands.managers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import com.infernalsuite.asp.api.AdvancedSlimePaperAPI;
import com.infernalsuite.asp.api.exceptions.UnknownWorldException;
import com.infernalsuite.asp.api.loaders.SlimeLoader;
import com.infernalsuite.asp.api.world.SlimeWorld;
import com.infernalsuite.asp.api.world.properties.SlimePropertyMap;
import com.server.islands.data.IslandType;
import com.server.islands.data.PlayerIsland;
import com.server.islands.terrain.IslandTemplate;

/** Coordinates SlimeWorld disk I/O and the server-thread world lifecycle. */
public class IslandWorldManager {
    private static final int MAX_PENDING_WORLDS = 64;
    private static final int MAX_WORLD_READS = 4;

    private final JavaPlugin plugin;
    private final AdvancedSlimePaperAPI slimeAPI = AdvancedSlimePaperAPI.instance();
    private final SlimeLoader loader;
    private final ExecutorService disk = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "VeilCore island files");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<IslandType, CompletableFuture<byte[]>> templates = new EnumMap<>(IslandType.class);
    private final Map<String, CompletableFuture<World>> loading = new HashMap<>();
    private final Map<String, PendingSave> retiring = new HashMap<>();
    private final Queue<WorldTask<?>> worldTasks = new ArrayDeque<>();
    private final Queue<Runnable> waitingReads = new ArrayDeque<>();
    private int activeReads;
    private final BukkitTask worldTaskTimer;
    private boolean closed;

    private record WorldTask<T>(Supplier<T> action, CompletableFuture<T> result) {
        void run() {
            try {
                result.complete(action.get());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        }
    }

    // Each loaded instance has its own loader so a queued autosave cannot overwrite
    // the final snapshot after the island retires.
    private final class LoadedWorldLoader implements SlimeLoader {
        private volatile boolean retired;

        @Override
        public byte[] readWorld(String name) throws UnknownWorldException, IOException {
            return loader.readWorld(name);
        }

        @Override
        public boolean worldExists(String name) throws IOException {
            return loader.worldExists(name);
        }

        @Override
        public java.util.List<String> listWorlds() throws IOException {
            return loader.listWorlds();
        }

        @Override
        public synchronized void saveWorld(String name, byte[] data) throws IOException {
            if (!retired) loader.saveWorld(name, data);
        }

        @Override
        public void deleteWorld(String name) throws UnknownWorldException, IOException {
            loader.deleteWorld(name);
        }

        synchronized void saveFinal(SlimeWorld snapshot) throws IOException {
            loader.saveWorld(snapshot.getName(), slimeAPI.getSerializer().serializeWorld(snapshot));
        }
    }

    private static final class PendingSave {
        private final SlimeWorld snapshot;
        private final LoadedWorldLoader session;
        private CompletableFuture<Void> future;

        PendingSave(SlimeWorld snapshot, LoadedWorldLoader session) {
            this.snapshot = snapshot;
            this.session = session;
        }
    }

    public IslandWorldManager(JavaPlugin plugin) {
        this.plugin = plugin;
        Path folder = plugin.getDataFolder().toPath().resolve("slimeworlds");
        this.loader = new SlimeLoader() {
            private Path file(String name) {
                Path path = folder.resolve(name + ".slime").normalize();
                if (!folder.equals(path.getParent())) throw new IllegalArgumentException("Invalid island world name");
                return path;
            }

            @Override
            public byte[] readWorld(String name) throws UnknownWorldException, IOException {
                try {
                    return Files.readAllBytes(file(name));
                } catch (java.nio.file.NoSuchFileException e) {
                    throw new UnknownWorldException(name);
                }
            }

            @Override
            public boolean worldExists(String name) {
                return Files.isRegularFile(file(name));
            }

            @Override
            public java.util.List<String> listWorlds() throws IOException {
                if (!Files.exists(folder)) return java.util.List.of();
                try (var files = Files.list(folder)) {
                    return files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
                            .filter(name -> name.endsWith(".slime"))
                            .map(name -> name.substring(0, name.length() - 6)).toList();
                }
            }

            @Override
            public void saveWorld(String name, byte[] data) throws IOException {
                Files.createDirectories(folder);
                Path temporary = Files.createTempFile(folder, name + "-", ".tmp");
                try {
                    Files.write(temporary, data);
                    Files.move(temporary, file(name), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(temporary);
                }
            }

            @Override
            public void deleteWorld(String name) throws IOException {
                Files.deleteIfExists(file(name));
            }
        };
        // Queue entries are completed on the server thread. Do at most one lifecycle operation per tick.
        worldTaskTimer = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            WorldTask<?> task;
            synchronized (this) {
                task = worldTasks.poll();
            }
            if (task != null) task.run();
        }, 1L, 1L);
    }

    private synchronized <T> CompletableFuture<T> onWorldTick(Supplier<T> action) {
        if (closed || worldTasks.size() >= MAX_PENDING_WORLDS) {
            return CompletableFuture.failedFuture(new RejectedExecutionException("Island world queue is unavailable"));
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        worldTasks.add(new WorldTask<>(action, future));
        return future;
    }

    @FunctionalInterface
    private interface DiskAction<T> {
        T run() throws Exception;
    }

    private synchronized <T> CompletableFuture<T> onDisk(DiskAction<T> action) {
        if (closed) return CompletableFuture.failedFuture(new IllegalStateException("Island manager is closed"));
        return CompletableFuture.supplyAsync(() -> {
            try {
                return action.run();
            } catch (Exception error) {
                throw new CompletionException(error);
            }
        }, disk);
    }

    // The Slime format stores no world name. Encode once per type and reuse the compressed
    // bytes. No temporary Bukkit worlds, per-purchase terrain passes or stale template files.
    private synchronized CompletableFuture<byte[]> template(IslandType type) {
        var existing = templates.get(type);
        if (existing != null) return existing;
        var result = onDisk(() -> IslandTemplate.encode(slimeAPI, type));
        templates.put(type, result);
        result.whenComplete((bytes, failure) -> {
            if (failure != null) {
                synchronized (this) {
                    templates.remove(type, result);
                }
            }
        });
        return result;
    }

    /** Prepare a durable copy. The world is opened on the first visit. */
    public CompletableFuture<Void> prepareNewIsland(PlayerIsland island) {
        return template(island.getIslandType()).thenCompose(bytes -> onDisk(() -> {
            String name = island.getWorldName();
            if (loader.worldExists(name)) throw new java.nio.file.FileAlreadyExistsException(name);
            loader.saveWorld(name, bytes);
            return null;
        }));
    }

    public CompletableFuture<World> generateIslandWorld(PlayerIsland island) {
        return loadWorld(island);
    }

    public synchronized CompletableFuture<World> loadWorld(PlayerIsland island) {
        String name = island.getWorldName();
        if (closed) return CompletableFuture.failedFuture(new IllegalStateException("Island manager is closed"));
        if (Bukkit.isPrimaryThread()) {
            World world = Bukkit.getWorld(name);
            if (world != null) return CompletableFuture.completedFuture(world);
        }
        CompletableFuture<World> existing = loading.get(name);
        if (existing != null) return existing.copy();
        if (loading.size() >= MAX_PENDING_WORLDS) {
            return CompletableFuture.failedFuture(new RejectedExecutionException("Island world queue is full"));
        }

        CompletableFuture<World> result = new CompletableFuture<>();
        loading.put(name, result);
        waitingReads.add(() -> readAndRegister(island).whenComplete((world, error) -> {
            synchronized (this) {
                loading.remove(name, result);
                activeReads--;
                startWaitingReads();
            }
            if (error == null) result.complete(world);
            else result.completeExceptionally(error);
        }));
        startWaitingReads();
        return result.copy();
    }

    // Limit decoded worlds waiting for their server-thread slot, as well as disk workers.
    private void startWaitingReads() {
        while (!closed && activeReads < MAX_WORLD_READS && !waitingReads.isEmpty()) {
            activeReads++;
            waitingReads.remove().run();
        }
    }

    private CompletableFuture<World> readAndRegister(PlayerIsland island) {
        String name = island.getWorldName();
        return finishSaving(name).thenCompose(ignored -> onDisk(() -> loader.worldExists(name)
                ? readForLoad(name) : null))
                .thenCompose(saved -> {
                    if (saved != null) return CompletableFuture.completedFuture(saved);
                    // Some legacy records were written before their world was created.
                    return prepareNewIsland(island).thenCompose(ignored -> onDisk(() -> readForLoad(name)));
                }).thenCompose(world -> onWorldTick(() -> {
                    World registered = Bukkit.getWorld(name);
                    if (registered != null) return registered;
                    registered = slimeAPI.loadWorld(world, true).getBukkitWorld();
                    setWorldBorder(registered, island.getCurrentSize());
                    return registered;
                }));
    }

    private SlimeWorld readForLoad(String name) throws Exception {
        return slimeAPI.readWorld(new LoadedWorldLoader(), name, false, new SlimePropertyMap());
    }

    public CompletableFuture<Boolean> unloadWorld(String name) {
        return unloadWorld(name, () -> true);
    }

    CompletableFuture<Boolean> unloadWorld(String name, java.util.function.BooleanSupplier canUnload) {
        return onWorldTick(() -> {
            synchronized (this) {
                if (loading.containsKey(name)) return false;
            }
            if (!canUnload.getAsBoolean()) return false;
            World world = Bukkit.getWorld(name);
            if (world == null) return true;
            if (!world.getPlayers().isEmpty()) return false;
            var instance = slimeAPI.getLoadedWorld(name);
            if (instance == null || instance.getBukkitWorld() != world) return false;
            if (!(instance.getLoader() instanceof LoadedWorldLoader session)) {
                // Existing worlds from other loaders still use their normal save mechanism.
                try {
                    slimeAPI.saveWorld(instance);
                    return Bukkit.unloadWorld(world, false);
                } catch (IOException e) {
                    throw new CompletionException(e);
                }
            }

            SlimeWorld snapshot = instance.getSerializableCopy();
            session.retired = true;
            try {
                if (!Bukkit.unloadWorld(world, false)) return false;
                synchronized (this) {
                    retiring.put(name, new PendingSave(snapshot, session));
                }
                return true;
            } finally {
                if (Bukkit.getWorld(name) == world) session.retired = false;
            }
        }).thenCompose(unloaded -> unloaded ? finishSaving(name).thenApply(ignored -> true)
                : CompletableFuture.completedFuture(false));
    }

    synchronized boolean hasPendingSave(String name) {
        return retiring.containsKey(name);
    }

    private synchronized CompletableFuture<Void> finishSaving(String name) {
        PendingSave save = retiring.get(name);
        if (save == null) return CompletableFuture.completedFuture(null);
        if (save.future != null && !save.future.isCompletedExceptionally()) return save.future;
        CompletableFuture<Void> future = onDisk(() -> {
            save.session.saveFinal(save.snapshot);
            return null;
        });
        save.future = future;
        future.thenRun(() -> {
            synchronized (this) {
                retiring.remove(name, save);
            }
        });
        // Keep failed snapshots for the next unload sweep or open request.
        return future;
    }

    CompletableFuture<Void> deleteWorld(String name) {
        return onDisk(() -> {
            loader.deleteWorld(name);
            return null;
        });
    }

    CompletableFuture<Void> shutdown() {
        Queue<WorldTask<?>> pending;
        synchronized (this) {
            for (String name : java.util.List.copyOf(retiring.keySet())) finishSaving(name);
            closed = true;
            waitingReads.clear();
            loading.values().forEach(result -> result.completeExceptionally(new IllegalStateException("Island manager is closed")));
            loading.clear();
            pending = new ArrayDeque<>(worldTasks);
            worldTasks.clear();
            disk.shutdown();
        }
        worldTaskTimer.cancel();
        pending.forEach(task -> task.result().completeExceptionally(new IllegalStateException("Island manager is closed")));
        return CompletableFuture.runAsync(() -> {
            try {
                if (!disk.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Island file operations did not finish in time");
                }
                synchronized (this) {
                    if (!retiring.isEmpty()) throw new IllegalStateException("Unsaved islands: " + retiring.keySet());
                }
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new CompletionException(error);
            }
        });
    }

    public void setWorldBorder(World world, int size) {
        var border = world.getWorldBorder();
        // Odd sizes center on block (0,0). Even sizes span [-size/2, size/2).
        double center = (size % 2) * .5;
        border.setCenter(center, center);
        border.setSize(size);
        border.setWarningDistance(5);
    }

    public void updateWorldBorder(PlayerIsland island, int newSize) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            World world = Bukkit.getWorld(island.getWorldName());
            if (world != null) setWorldBorder(world, newSize);
        });
    }
}
