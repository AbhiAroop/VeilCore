package com.server.resourcepack;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.bukkit.plugin.Plugin;

import com.server.Main;

public class ResourcePackMerger {

    private final Main plugin;

    public ResourcePackMerger(Main plugin) {
        this.plugin = plugin;
    }

    public void mergeAndRepack() {
        File cropAssets = new File(plugin.getDataFolder(), "crop-assets");
        if (!cropAssets.exists() || !cropAssets.isDirectory()) {
            return;
        }

        Plugin veilCoreModels = plugin.getServer().getPluginManager().getPlugin("VeilCoreModels");
        if (veilCoreModels == null) return;

        File generatedPack = new File(veilCoreModels.getDataFolder(), "generated-pack");
        if (!generatedPack.exists()) {
            plugin.getLogger().warning("[ResourcePackMerger] VeilCoreModels generated-pack not found!");
            return;
        }

        try {
            copyRecursive(cropAssets.toPath(), generatedPack.toPath());

            File zipFile = new File(veilCoreModels.getDataFolder(), "veilcore-pack.zip");
            byte[] hash = zipAndHash(generatedPack, zipFile);

            updatePackHash(veilCoreModels, hash);

            plugin.getLogger().info("[ResourcePackMerger] Merged crop assets into resource pack.");
        } catch (Exception e) {
            plugin.getLogger().severe("[ResourcePackMerger] Failed to merge: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void copyRecursive(Path source, Path target) throws IOException {
        Files.walk(source).forEach(sourcePath -> {
            try {
                Path destPath = target.resolve(source.relativize(sourcePath));
                if (Files.isDirectory(sourcePath)) {
                    Files.createDirectories(destPath);
                } else {
                    Files.createDirectories(destPath.getParent());
                    Files.copy(sourcePath, destPath, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private byte[] zipAndHash(File sourceDir, File zipFile) throws Exception {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
            Path sourcePath = sourceDir.toPath();
            Files.walk(sourcePath)
                 .filter(p -> !Files.isDirectory(p))
                 .forEach(path -> {
                     try {
                         String entryName = sourcePath.relativize(path).toString().replace('\\', '/');
                         zos.putNextEntry(new ZipEntry(entryName));
                         Files.copy(path, zos);
                         zos.closeEntry();
                     } catch (IOException e) {
                         throw new UncheckedIOException(e);
                     }
                 });
        }

        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try (InputStream is = new FileInputStream(zipFile)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
        }
        return digest.digest();
    }

    private void updatePackHash(Plugin veilCoreModels, byte[] newHash) {
        try {
            Object packGenerator = veilCoreModels.getClass()
                    .getMethod("getPackGenerator")
                    .invoke(veilCoreModels);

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
