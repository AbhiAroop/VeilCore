package com.server.islands.terrain;

import static com.server.islands.terrain.Tile.*;
import static java.lang.Math.*;

import com.server.islands.data.IslandType;
import com.server.islands.data.PlayerIsland;

/** A short, dense slice of the overworld, used only while preparing a shared template. */
final class IslandTerrain {
    static final int MIN_Y = 80;
    static final int MAX_Y = 127;
    static final int EDGE = PlayerIsland.MAX_SIZE / 2;
    static final int GROUND = 100;
    final int radius;
    private final int width;
    private final byte[] blocks;
    private final byte[] leafDistances;

    private IslandTerrain(int radius) {
        this.radius = radius;
        width = radius * 2;
        blocks = new byte[width * width * (MAX_Y - MIN_Y + 1)];
        leafDistances = new byte[blocks.length];
    }

    static IslandTerrain design(IslandType type) {
        // Leave a single retaining wall outside the maximum ocean border.
        IslandTerrain terrain = new IslandTerrain(switch (type) {
            case SKY -> 16;
            case OCEAN -> EDGE + 1;
            case FOREST -> EDGE;
        });
        switch (type) {
            case SKY -> new SkyIsland(terrain).build();
            case OCEAN -> new OceanIsland(terrain).build();
            case FOREST -> new ForestIsland(terrain).build();
        }
        terrain.set(3, GROUND + 1, 0, CHEST);
        terrain.connectLeaves();
        return terrain;
    }

    private boolean inside(int x, int z) {
        return x >= -radius && z >= -radius && x < radius && z < radius;
    }

    private int index(int x, int y, int z) {
        return ((y - MIN_Y) * width + z + radius) * width + x + radius;
    }

    Tile get(int x, int y, int z) {
        if (!inside(x, z) || y < MIN_Y || y > MAX_Y) return AIR;
        return PALETTE[Byte.toUnsignedInt(blocks[index(x, y, z)])];
    }

    void set(int x, int y, int z, Tile tile) {
        if (inside(x, z)) blocks[index(x, y, z)] = (byte) tile.ordinal();
    }

    // Tree leaves decay after harvesting. Standalone shrubs and trailing foliage keep
    // their persistent state. Propagation is bounded by vanilla's six-block support range.
    private void connectLeaves() {
        for (int y = MIN_Y; y <= MAX_Y; y++) {
            for (int z = -radius; z < radius; z++) {
                for (int x = -radius; x < radius; x++) {
                    if (get(x, y, z).log) spread(x, y, z, 1);
                }
            }
        }
    }

    private void spread(int x, int y, int z, int distance) {
        support(x - 1, y, z, distance);
        support(x + 1, y, z, distance);
        support(x, y - 1, z, distance);
        support(x, y + 1, z, distance);
        support(x, y, z - 1, distance);
        support(x, y, z + 1, distance);
    }

    private void support(int x, int y, int z, int distance) {
        if (!get(x, y, z).leaves) return;
        int i = index(x, y, z);
        if (leafDistances[i] != 0 && leafDistances[i] <= distance) return;
        leafDistances[i] = (byte) distance;
        if (distance < 6) spread(x, y, z, distance + 1);
    }

    int leafDistance(int x, int y, int z) {
        return leafDistances[index(x, y, z)];
    }

    void fill(int x, int z, int fromY, int toY, Tile tile) {
        for (int y = fromY; y <= toY; y++) set(x, y, z, tile);
    }

    int top(int x, int z) {
        int y = MAX_Y;
        while (y >= MIN_Y && get(x, y, z) == AIR) y--;
        return y;
    }

    // Coordinate-based variation keeps terrain stable across build order and worker counts.
    static double hash(int x, int z, int seed) {
        long v = x * 0x9E3779B97F4A7C15L + z * 0xD1B54A32D192ED03L + seed;
        v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
        v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
        return ((v ^ v >>> 31) >>> 11) * 0x1.0p-53;
    }

    static double noise(int x, int z, int scale, int seed) {
        int a = floorDiv(x, scale), b = floorDiv(z, scale);
        double u = (x - a * scale) / (double) scale;
        double v = (z - b * scale) / (double) scale;
        u *= u * (3 - 2 * u);
        v *= v * (3 - 2 * v);
        return (1 - v) * ((1 - u) * hash(a, b, seed) + u * hash(a + 1, b, seed))
                + v * ((1 - u) * hash(a, b + 1, seed) + u * hash(a + 1, b + 1, seed));
    }

    /** Irregular overlapping ellipsoids give broadleaf trees, shrubs and boulders soft edges. */
    void cluster(int x, int y, int z, int r, int h, Tile tile) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -h; dy <= h; dy++) {
                    double d = (dx * dx + dz * dz) / (double) (r * r) + dy * dy / (double) (h * h);
                    if (d > .86 + .42 * hash(x + dx, z + dz, y + dy)) continue;
                    if (get(x + dx, y + dy, z + dz) == AIR) set(x + dx, y + dy, z + dz, tile);
                }
            }
        }
    }

    void broadleaf(int x, int y, int z, int height, Tile log, Tile leaves) {
        int crown = y + height;
        fill(x, z, y + 1, crown, log);
        boolean large = height >= 7;
        for (int i = 0; i < (large ? 4 : 2); i++) {
            int dx = (i == 0 ? 1 : i == 1 ? -1 : 0);
            int dz = (i == 2 ? 1 : i == 3 ? -1 : 0);
            int branch = crown - 2 + (i & 1);
            set(x + dx, branch, z + dz, log);
            set(x + dx, branch + 1, z + dz, log);
            set(x + dx * 2, branch + 1, z + dz * 2, log);
            cluster(x + dx * 2, branch + 1, z + dz * 2, 2, large ? 2 : 1, leaves);
        }
        cluster(x, crown + 1, z, large ? 3 : 2, 2, leaves);
    }

    void lamp(int x, int y, int z) {
        set(x, y, z, STRIPPED_SPRUCE_LOG);
        set(x, y + 1, z, SPRUCE_FENCE);
        set(x, y + 2, z, LANTERN);
    }
}
