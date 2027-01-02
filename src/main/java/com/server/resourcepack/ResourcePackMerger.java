package com.server.resourcepack;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import com.server.Main;
import com.veilcoremodels.VeilCoreModelsPlugin;

public class ResourcePackMerger {

    private final Main plugin;
    private byte[] lastPackHash;

    public ResourcePackMerger(Main plugin) {
        this.plugin = plugin;
    }

    public void start() {
        var models = VeilCoreModelsPlugin.getInstance();
        mergeAndRepack(models);
        // /vc reload replaces the entire directory and publishes a new hash, without a Bukkit event.
        // Check only the in-memory hash. Never rescan or rezip an unchanged pack.
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (models.isEnabled() && !Arrays.equals(lastPackHash, models.getPackGenerator().getPackHash())) {
                mergeAndRepack(models);
            }
        }, 40L, 40L);
    }

    private void mergeAndRepack(VeilCoreModelsPlugin veilCoreModels) {
        lastPackHash = veilCoreModels.getPackGenerator().getPackHash();
        File cropAssets = new File(plugin.getDataFolder(), "crop-assets");
        File generatedPack = new File(veilCoreModels.getDataFolder(), "generated-pack");
        if (!generatedPack.exists()) {
            plugin.getLogger().warning("[ResourcePackMerger] VeilCoreModels generated-pack not found!");
            return;
        }

        try {
            copySidebarAssets(generatedPack.toPath());
            copyWeaponAssets(plugin.getResource("starter-weapons.zip"), generatedPack.toPath());
            if (cropAssets.isDirectory()) copyRecursive(cropAssets.toPath(), generatedPack.toPath());

            File zipFile = new File(veilCoreModels.getDataFolder(), "veilcore-pack.zip");
            byte[] hash = zipAndHash(generatedPack, zipFile);

            updatePackHash(veilCoreModels, hash);
            lastPackHash = veilCoreModels.getPackGenerator().getPackHash();

            plugin.getLogger().info("[ResourcePackMerger] Merged starter weapons, sidebar and crop assets into resource pack.");
        } catch (Exception e) {
            plugin.getLogger().severe("[ResourcePackMerger] Failed to merge: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Item models are baked in grip space. Mob bone models each use a different local origin.
    static void copyWeaponAssets(InputStream source, Path target) throws IOException {
        if (source == null) throw new IOException("starter-weapons.zip is missing from the plugin jar");
        Path root = target.resolve("assets/starter_weapons").normalize();
        int items = 0;
        try (ZipInputStream zip = new ZipInputStream(source)) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                if (entry.isDirectory()) continue;
                Path file = target.resolve(entry.getName()).normalize();
                if (!file.startsWith(root)) throw new IOException("Unexpected weapon asset: " + entry.getName());
                Files.createDirectories(file.getParent());
                Files.copy(zip, file, StandardCopyOption.REPLACE_EXISTING);
                if (file.getParent().equals(root.resolve("items"))) items++;
            }
        }
        if (items != 7) throw new IOException("Expected 7 starter weapon definitions, got " + items);
    }

    /** The sidebar font and textures ship inside the plugin jar. index.txt lists the files. */
    private void copySidebarAssets(Path target) throws IOException {
        try (InputStream index = plugin.getResource("sidebar-pack/index.txt")) {
            if (index == null) throw new IOException("sidebar-pack/index.txt is missing from the plugin jar");
            for (String name : new String(index.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                Path destination = target.resolve(name);
                Files.createDirectories(destination.getParent());
                try (InputStream file = plugin.getResource("sidebar-pack/" + name)) {
                    if (file == null) throw new IOException("sidebar-pack/" + name + " is missing from the plugin jar");
                    Files.copy(file, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void copyRecursive(Path source, Path target) throws IOException {
        try (var paths = Files.walk(source)) {
            for (Path sourcePath : paths.toList()) {
                Path destPath = target.resolve(source.relativize(sourcePath));
                if (Files.isDirectory(sourcePath)) {
                    Files.createDirectories(destPath);
                } else {
                    Files.createDirectories(destPath.getParent());
                    Files.copy(sourcePath, destPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private byte[] zipAndHash(File sourceDir, File zipFile) throws Exception {
        // Players may already be downloading when the models plugin regenerates the pack.
        Path source = sourceDir.toPath();
        Path temp = Files.createTempFile(zipFile.toPath().getParent(), "veilcore-pack-", ".tmp");
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try {
            try (var paths = Files.walk(source);
                 var zip = new ZipOutputStream(new DigestOutputStream(Files.newOutputStream(temp), digest))) {
                for (Path file : paths.filter(Files::isRegularFile).sorted().toList()) {
                    ZipEntry entry = new ZipEntry(source.relativize(file).toString().replace('\\', '/'));
                    entry.setTime(0);
                    zip.putNextEntry(entry);
                    Files.copy(file, zip);
                    zip.closeEntry();
                }
            }
            Files.move(temp, zipFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return digest.digest();
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private void updatePackHash(VeilCoreModelsPlugin veilCoreModels, byte[] newHash) {
        try {
            var packGenerator = veilCoreModels.getPackGenerator();

            Field hashField = packGenerator.getClass().getDeclaredField("packHash");
            hashField.setAccessible(true);
            hashField.set(packGenerator, newHash);

            Field enforcerField = veilCoreModels.getClass().getDeclaredField("packEnforcer");
            enforcerField.setAccessible(true);
            Object enforcer = enforcerField.get(veilCoreModels);
            if (enforcer != null) {
                enforcer.getClass().getMethod("resendToAll").invoke(enforcer);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("[ResourcePackMerger] Could not update pack hash: " + e.getMessage());
        }
    }
}
