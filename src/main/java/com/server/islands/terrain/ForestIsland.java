package com.server.islands.terrain;

import static com.server.islands.terrain.IslandTerrain.*;
import static com.server.islands.terrain.Tile.*;
import static java.lang.Math.*;

record ForestIsland(IslandTerrain land) {
    private static final int STREAM = 98;
    private static final Tile[] FLOWERS = {OXEYE_DAISY, AZURE_BLUET, CORNFLOWER, POPPY, DANDELION, ALLIUM};

    void build() {
        for (int x = -EDGE; x < EDGE; x++) {
            double river = 7 + 6 * sin(x / 17.0) + 17 * sin(x / 37.0) - 8 * sin(x / 12.0);
            double width = 1.9 + 4 * noise(x, 0, 24, 81);
            // Narrow the channel at the footbridge, close it before either world edge.
            width = min(width, 1.65 + abs(x) * .10);
            width = min(width, EDGE - abs(x) - 4);
            for (int z = -EDGE; z < EDGE; z++) {
                double bank = abs(z - river) - width;
                double trail = abs(x - 4 * sin((z - 5) * .093) + 2 * sin(z * .21));
                landscape(x, z, bank, trail);
            }
        }
        // Frame the first view down the path without putting foliage over the spawn.
        land.broadleaf(-7, 100, 1, 8, OAK_LOG, OAK_LEAVES);
        land.broadleaf(7, 100, -5, 6, BIRCH_LOG, BIRCH_LEAVES);
        land.broadleaf(-5, 100, -9, 6, OAK_LOG, OAK_LEAVES);
        land.cluster(-6, 101, 2, 1, 1, FLOWERING_AZALEA_LEAVES);
        land.cluster(6, 101, -3, 1, 1, OAK_LEAVES);
        land.cluster(6, 101, 1, 2, 1, MOSSY_COBBLESTONE);
        land.set(6, 102, 1, MOSS_BLOCK);
        for (int x = -9; x <= -6; x++) land.set(x, 101, -4, FALLEN_LOG);
        land.set(-7, 102, -4, MOSS_CARPET);
        land.lamp(4, 101, 0);
        land.cluster(8, 101, 3, 1, 1, FLOWERING_AZALEA_LEAVES);
        land.set(-4, 101, -3, OXEYE_DAISY);
        land.set(-4, 101, -2, CORNFLOWER);
        bridge();
        for (int x = -EDGE + 4; x < EDGE - 4; x += 7) {
            for (int z = -EDGE + 4; z < EDGE - 4; z += 7) {
                int tx = x + (int) (hash(x, z, 71) * 5) - 2;
                int tz = z + (int) (hash(x, z, 72) * 5) - 2;
                if (abs(tx) < 13 && abs(tz) < 13) continue;
                grove(tx, tz);
            }
        }
    }

    private void landscape(int x, int z, double bank, double trail) {
        double roughness = min(1, max(0, (hypot(x, z) - 12) / 26));
        double hills = 9 * noise(x, z, 44, 23) + 4 * noise(x, z, 15, 31) - 3;
        int y = max(STREAM + 1, GROUND + (int) round(hills * roughness));
        double n = hash(x, z, 75);
        if (bank < 0) y = STREAM - 1 - (int) min(3, -bank * .78);
        else y = min(y, STREAM + 1 + (int) (bank * .65));
        // Level both bridge approaches with the clearing.
        if (abs(x) <= 3 && z >= 3 && z <= 11 && (z <= 5 || z >= 9)) y = GROUND;
        if (abs(x) <= 3 && abs(z) <= 3) y = GROUND;
        int dirtStart = max(92, y - 3);
        land.fill(x, z, 91, dirtStart - 1, STONE);
        land.fill(x, z, dirtStart, y - 1, DIRT);
        if (y < STREAM) {
            land.set(x, y, z, n < .43 ? GRAVEL : n < .6 ? ANDESITE : SAND);
            land.fill(x, z, y + 1, STREAM, WATER);
            if (n < .05 && abs(x) > 3) land.set(x, STREAM + 1, z, LILY_PAD);
            return;
        }

        boolean path = trail < 1.15 + .85 * n && abs(z) >= 3;
        Tile soil = GRASS_BLOCK;
        if (path) soil = n < .55 ? DIRT_PATH : n < .84 ? COARSE_DIRT : GRAVEL;
        else if (bank < .65) soil = n < .5 ? GRAVEL : n < .7 ? MOSSY_COBBLESTONE : GRASS_BLOCK;
        else if (roughness > .5 && noise(x, z, 9, 46) < .26) soil = PODZOL;
        land.set(x, y, z, soil);
        if (path || (abs(x) <= 3 && abs(z) <= 2)) return;

        if (bank < .65 && soil == GRASS_BLOCK && n > .88 && abs(x) > 3 && y == STREAM + 1) {
            land.set(x, y + 1, z, FERN);
        } else if (soil == GRASS_BLOCK || soil == PODZOL) {
            if (n < .21) land.set(x, y + 1, z, n < .09 ? FERN : SHORT_GRASS);
            else if (n > .87 && soil == GRASS_BLOCK && (roughness < .2 || noise(x, z, 8, 59) > .6))
                land.set(x, y + 1, z, FLOWERS[(int) (noise(x, z, 5, 15) * FLOWERS.length)]);
        }
    }

    private void grove(int x, int z) {
        int y = land.top(x, z);
        Tile ground = land.get(x, y, z);
        if (ground != GRASS_BLOCK && ground != PODZOL) return;
        double n = hash(x, z, 90);
        if (noise(x, z, 31, 64) < .27 || n < .15) {
            if (n < .08) land.cluster(x, y + 1, z, 2, 1, n < .04 ? MOSSY_COBBLESTONE : FLOWERING_AZALEA_LEAVES);
            return;
        }
        int height = 5 + (int) (hash(x, z, 61) * 4);
        if (ground == PODZOL || noise(x, z, 45, 92) < .33) {
            int tip = y + height + 3;
            land.fill(x, z, y + 1, tip, SPRUCE_LOG);
            for (int layer = 0; layer <= 6; layer += 2)
                land.cluster(x, tip - layer, z, 1 + layer / 3, 1, SPRUCE_LEAVES);
        } else if (n < .43) {
            land.broadleaf(x, y, z, height, BIRCH_LOG, BIRCH_LEAVES);
        } else {
            land.broadleaf(x, y, z, height, OAK_LOG, OAK_LEAVES);
        }
    }

    private void bridge() {
        for (int z = 4; z <= 10; z++) {
            for (int x = -1; x <= 1; x++) {
                land.set(x, GROUND, z, z % 3 == 0 ? OAK_PLANKS : SPRUCE_PLANKS);
                land.set(x, GROUND + 1, z, AIR);
            }
            for (int x : new int[] {-2, 2}) {
                if (z == 4 || z == 10) {
                    land.fill(x, z, 96, GROUND, STRIPPED_SPRUCE_LOG);
                    land.lamp(x, GROUND + 1, z);
                } else {
                    land.set(x, GROUND, z, SPRUCE_PLANKS);
                    land.set(x, GROUND + 1, z, BRIDGE_RAIL);
                }
            }
        }
    }
}
