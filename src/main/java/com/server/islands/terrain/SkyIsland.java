package com.server.islands.terrain;

import static com.server.islands.terrain.IslandTerrain.*;
import static com.server.islands.terrain.Tile.*;
import static java.lang.Math.*;

record SkyIsland(IslandTerrain land) {
    void build() {
        peak(0, -1, 8, 7, 100, 13);
        peak(0, 10, 3, 3, 100, 7);
        peak(10, -6, 2, 2, 103, 6);
        peak(-10, 6, 2, 2, 97, 4);
        for (int x = -6; x <= -2; x++) {
            for (int z = -5; z <= -1; z++) {
                if (hypot(x + 4, z + 3) > 2.5 || land.get(x, GROUND, z) != GRASS_BLOCK) continue;
                land.set(x, GROUND, z, DIRT);
                land.set(x, GROUND + 1, z, GRASS_BLOCK);
                if (hash(x, z, 33) < .35) land.set(x, GROUND + 2, z, PINK_PETALS);
            }
        }
        land.broadleaf(-4, GROUND + 1, -2, 7, CHERRY_LOG, CHERRY_LEAVES);
        land.set(-3, 102, -2, CHERRY_LOG);
        land.set(-4, 102, -3, CHERRY_LOG);
        land.cluster(10, 104, -6, 1, 1, FLOWERING_AZALEA_LEAVES);
        land.cluster(-10, 98, 6, 1, 1, OAK_LEAVES);

        // A spring with a low mossy outcrop opposite the blossom tree.
        for (int x = 2; x <= 5; x++) {
            for (int z = -5; z <= -2; z++) {
                if (hypot(x - 3.4, z + 3.5) < 1.7) land.set(x, GROUND, z, WATER);
            }
        }
        land.set(3, GROUND + 1, -3, LILY_PAD);
        land.cluster(5, 101, -5, 1, 1, MOSSY_COBBLESTONE);
        land.set(5, 102, -5, MOSS_BLOCK);
        land.set(5, 103, -5, LANTERN);
        land.cluster(-5, 101, 1, 1, 1, FLOWERING_AZALEA_LEAVES);
        land.set(4, 101, 1, MOSSY_COBBLESTONE);
        land.set(4, 102, 1, LANTERN);
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 5; z++) {
                if (land.get(x, GROUND, z) != GRASS_BLOCK || land.get(x, 101, z) != AIR
                        || (abs(x) <= 2 && abs(z) <= 2) || (abs(x) <= 1 && z > 0)) continue;
                double n = hash(x, z, 5);
                if (x < -1 && n < .38) land.set(x, 101, z, PINK_PETALS);
                else if (n < .16) land.set(x, 101, z, n < .06 ? ALLIUM : AZURE_BLUET);
                else if (n > .81) land.set(x, 101, z, SHORT_GRASS);
            }
        }
        // Timber footbridge to a weathered copper-capped moon gate.
        for (int z = 4; z <= 9; z++) {
            for (int x = -1; x <= 1; x++) land.set(x, GROUND, z, z % 3 == 0 ? OAK_PLANKS : SPRUCE_PLANKS);
            for (int x : new int[] {-2, 2}) {
                land.set(x, GROUND, z, STRIPPED_SPRUCE_LOG);
                if (z == 4 || z == 9) land.lamp(x, 101, z);
                else land.set(x, 101, z, BRIDGE_RAIL);
            }
        }
        for (int x : new int[] {-2, 2}) {
            land.set(x, 101, 11, MOSSY_STONE_BRICKS);
            land.fill(x, 11, 102, 103, STONE_BRICKS);
            land.set(x, 104, 11, CHISELED_STONE_BRICKS);
            land.set(x / 2, 104, 11, MOSSY_STONE_BRICKS);
        }
        for (int x = -3; x <= 3; x++) land.set(x, 105, 11, abs(x) == 3 ? STONE_BRICK_SLAB : OXIDIZED_CUT_COPPER);
        land.set(0, 106, 11, CUT_COPPER);
        land.set(0, 104, 11, HANGING_LIGHT);
    }

    private void peak(int cx, int cz, int rx, int rz, int top, int depth) {
        for (int x = cx - rx; x <= cx + rx; x++) {
            for (int z = cz - rz; z <= cz + rz; z++) {
                double r = hypot((x - cx) / (double) rx, (z - cz) / (double) rz);
                if (r > .86 + noise(x, z, 3, 7) * .29) continue;
                int base = top - 2 - (int) (depth * (1 - r) + hash(x, z, 33) * 3);
                for (int y = base; y < top - 1; y++) {
                    double n = noise(x + y, z, 3, 11);
                    land.set(x, y, z, n < .19 ? CALCITE : n < .43 ? ANDESITE : n < .64 ? STONE : TUFF);
                }
                land.set(x, top - 1, z, DIRT);
                land.set(x, top, z, GRASS_BLOCK);
                if (r > .72 && hash(x, z, 9) < .26) {
                    land.fill(x, z, base - 1 - (int) (hash(x, z, 21) * 4), base - 1, OAK_LEAVES);
                }
            }
        }
    }
}
