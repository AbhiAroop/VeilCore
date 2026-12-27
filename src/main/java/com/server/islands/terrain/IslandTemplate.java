package com.server.islands.terrain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.persistence.PersistentDataContainer;

import com.infernalsuite.asp.api.AdvancedSlimePaperAPI;
import com.infernalsuite.asp.api.loaders.SlimeLoader;
import com.infernalsuite.asp.api.utils.NibbleArray;
import com.infernalsuite.asp.api.world.SlimeChunk;
import com.infernalsuite.asp.api.world.SlimeChunkSection;
import com.infernalsuite.asp.api.world.SlimeWorld;
import com.infernalsuite.asp.api.world.properties.SlimeProperties;
import com.infernalsuite.asp.api.world.properties.SlimePropertyMap;
import com.server.islands.data.IslandType;

import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;

/** Read-only input for ASP's serializer. No Bukkit world or live chunks are touched. */
public final class IslandTemplate implements SlimeWorld {
    private final SlimeWorld metadata;
    private final List<SlimeChunk> chunks = new ArrayList<>();
    private final int width;

    public static byte[] encode(AdvancedSlimePaperAPI api, IslandType type) {
        var properties = new SlimePropertyMap();
        String biome = "minecraft:" + type.getBiome().toLowerCase(Locale.ROOT);
        properties.setValue(SlimeProperties.DEFAULT_BIOME, biome);
        properties.setValue(SlimeProperties.SPAWN_X, 0);
        properties.setValue(SlimeProperties.SPAWN_Y, IslandTerrain.GROUND + 1);
        properties.setValue(SlimeProperties.SPAWN_Z, 0);
        if (type == IslandType.OCEAN) properties.setValue(SlimeProperties.SEA_LEVEL, 99);
        var empty = api.createEmptyWorld("template_" + type.name().toLowerCase(Locale.ROOT), true, properties, null);
        var template = new IslandTemplate(empty, IslandTerrain.design(type), biome);
        return api.getSerializer().serializeWorld(template);
    }

    private IslandTemplate(SlimeWorld metadata, IslandTerrain terrain, String biome) {
        this.metadata = metadata;
        int min = getPropertyMap().getValue(SlimeProperties.CHUNK_SECTION_MIN);
        int max = getPropertyMap().getValue(SlimeProperties.CHUNK_SECTION_MAX);
        int half = (terrain.radius + 15) / 16;
        width = half * 2;
        var biomeTag = CompoundBinaryTag.builder().put("palette",
                ListBinaryTag.builder().add(StringBinaryTag.stringBinaryTag(biome)).build()).build();
        var air = new Section(singleState(Tile.AIR), biomeTag);
        for (int cz = -half; cz < half; cz++) {
            for (int cx = -half; cx < half; cx++) {
                var sections = new SlimeChunkSection[max - min + 1];
                Arrays.fill(sections, air);
                var containers = new ArrayList<CompoundBinaryTag>();
                for (int sy = IslandTerrain.MIN_Y >> 4; sy <= IslandTerrain.MAX_Y >> 4; sy++) {
                    var states = blockStates(terrain, cx, sy, cz, containers);
                    sections[sy - min] = new Section(states, biomeTag);
                }
                chunks.add(new Chunk(cx, cz, sections, containers));
            }
        }
    }

    private static CompoundBinaryTag state(Tile tile, int distance) {
        var block = CompoundBinaryTag.builder().putString("id", tile.id);
        if (distance > 0) {
            block.put("properties", CompoundBinaryTag.builder().putString("distance", Integer.toString(distance))
                    .putString("persistent", "false").build());
        } else if (!tile.properties.isEmpty()) {
            var properties = CompoundBinaryTag.builder();
            for (String pair : tile.properties.split(",")) {
                int equals = pair.indexOf('=');
                properties.putString(pair.substring(0, equals), pair.substring(equals + 1));
            }
            block.put("properties", properties.build());
        }
        return block.build();
    }

    private static CompoundBinaryTag singleState(Tile tile) {
        return CompoundBinaryTag.builder().put("palette", ListBinaryTag.builder().add(state(tile, 0)).build()).build();
    }

    /** Minecraft section palettes use YZX order, at least four bits, and never split entries across longs. */
    static CompoundBinaryTag blockStates(IslandTerrain terrain, int cx, int sy, int cz,
                                         List<CompoundBinaryTag> containers) {
        var palette = ListBinaryTag.builder();
        int[] indices = new int[Tile.PALETTE.length * 7];
        Arrays.fill(indices, -1);
        int count = 0;
        int[] cells = new int[4096];
        for (int i = 0; i < cells.length; i++) {
            int x = (cx << 4) + (i & 15);
            int y = (sy << 4) + (i >> 8);
            int z = (cz << 4) + ((i >> 4) & 15);
            Tile tile = terrain.get(x, y, z);
            if (tile == Tile.CHEST) {
                containers.add(CompoundBinaryTag.builder().putString("id", tile.id)
                        .putInt("x", x).putInt("y", y).putInt("z", z).build());
            }
            int distance = tile.leaves ? terrain.leafDistance(x, y, z) : 0;
            int key = tile.ordinal() * 7 + distance;
            if (indices[key] < 0) {
                indices[key] = count++;
                palette.add(state(tile, distance));
            }
            cells[i] = indices[key];
        }

        var result = CompoundBinaryTag.builder().put("palette", palette.build());
        if (count > 1) {
            int bits = Math.max(4, Integer.SIZE - Integer.numberOfLeadingZeros(count - 1));
            int perLong = Long.SIZE / bits;
            long[] data = new long[(cells.length + perLong - 1) / perLong];
            for (int i = 0; i < cells.length; i++)
                data[i / perLong] |= (long) cells[i] << (i % perLong * bits);
            result.putLongArray("data", data);
        }
        return result.build();
    }

    // Supply empty height maps and no saved light so the server calculates both on chunk load.
    private record Section(CompoundBinaryTag getBlockStatesTag, CompoundBinaryTag getBiomeTag)
            implements SlimeChunkSection {
        @Override public NibbleArray getBlockLight() { return null; }
        @Override public NibbleArray getSkyLight() { return null; }
    }

    private record Chunk(int getX, int getZ, SlimeChunkSection[] getSections,
                         List<CompoundBinaryTag> getTileEntities) implements SlimeChunk {
        @Override public List<CompoundBinaryTag> getEntities() { return List.of(); }
        @Override public Map<String, BinaryTag> getExtraData() { return Map.of(); }
        @Override public CompoundBinaryTag getHeightMaps() { return CompoundBinaryTag.empty(); }
        @Override public CompoundBinaryTag getUpgradeData() { return CompoundBinaryTag.empty(); }
        @Override public ListBinaryTag getBlockTicks() { return ListBinaryTag.empty(); }
        @Override public ListBinaryTag getFluidTicks() { return ListBinaryTag.empty(); }
        @Override public CompoundBinaryTag getPoiChunkSections() { return CompoundBinaryTag.empty(); }
    }

    @Override public Collection<SlimeChunk> getChunkStorage() { return chunks; }
    @Override public SlimeChunk getChunk(int x, int z) {
        int half = width / 2;
        if (x < -half || z < -half || x >= half || z >= half) return null;
        return chunks.get((z + half) * width + x + half);
    }
    @Override public String getName() { return metadata.getName(); }
    @Override public int getDataVersion() { return metadata.getDataVersion(); }
    @Override public SlimeLoader getLoader() { return metadata.getLoader(); }
    @Override public ConcurrentMap<String, BinaryTag> getExtraData() { return metadata.getExtraData(); }
    @Override public Collection<CompoundBinaryTag> getWorldMaps() { return metadata.getWorldMaps(); }
    @Override public SlimePropertyMap getPropertyMap() { return metadata.getPropertyMap(); }
    @Override public PersistentDataContainer getPersistentDataContainer() { return metadata.getPersistentDataContainer(); }
    @Override public boolean isReadOnly() { return true; }
    @Override public SlimeWorld clone(String name) { throw new UnsupportedOperationException("Serializer input only"); }
    @Override public SlimeWorld clone(String name, SlimeLoader loader) { throw new UnsupportedOperationException("Serializer input only"); }
}
