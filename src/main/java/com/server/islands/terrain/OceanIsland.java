package com.server.islands.terrain;

import static com.server.islands.terrain.IslandTerrain.*;
import static com.server.islands.terrain.Tile.*;
import static java.lang.Math.*;

record OceanIsland(IslandTerrain land) {
    private static final int SEA = 98;
    private static final int BASE = 84;
    private static final Tile[] CORALS = {BRAIN_CORAL_BLOCK, BUBBLE_CORAL_BLOCK,
            FIRE_CORAL_BLOCK, TUBE_CORAL_BLOCK, HORN_CORAL_BLOCK};

    void build() {
        for (int x = -EDGE - 1; x <= EDGE; x++) {
            for (int z = -EDGE - 1; z <= EDGE; z++) {
                if (x == -EDGE - 1 || x == EDGE || z == -EDGE - 1 || z == EDGE) {
                    land.fill(x, z, BASE, SEA, BARRIER);
                } else {
                    seabed(x, z);
                }
            }
        }

        palm(-5, -2, -1, 0, 7);
        palm(4, -4, 1, -1, 6);
        palm(-4, 3, -1, 1, 6);
        land.cluster(-5, 101, -3, 2, 1, JUNGLE_LEAVES);
        land.cluster(-4, 101, -4, 1, 1, FLOWERING_AZALEA_LEAVES);
        land.cluster(5, 101, -3, 1, 1, JUNGLE_LEAVES);
        land.set(-3, 101, -3, POPPY);
        land.set(3, 101, -3, FERN);
        land.set(-3, 101, 2, FERN);
        land.set(-4, 101, 1, SHORT_GRASS);
        land.set(-2, 101, -3, SHORT_GRASS);
        land.set(1, 101, -4, SHORT_GRASS);
        land.set(2, 101, -3, POPPY);
        land.lamp(4, 101, 0);

        // Offshore stacks break up the horizon without covering the open fishing water.
        stack(18, 24, 5, 8);
        stack(23, 22, 3, 5);
        stack(-34, 12, 4, 6);
        stack(31, -42, 6, 9);
        stack(-19, -30, 3, 5);
        dock();
    }

    private void seabed(int x, int z) {
        double d = hypot(x + .7 + 1.2 * sin(z * .51), (z + 1) * 1.07) + noise(x, z, 4, 99) * 1.7;
        double reef = noise(x, z, 12, 31);
        int bed = 87 + (int) (6 * noise(x, z, 43, 9) + 4 * reef);
        int y = max(bed, (int) floor(107.5 - d));
        if (d < 9.4) y = 99;
        if (d < 6.7) y = 100;
        // Keep the sunny central lawn and the sand lip one step apart.
        if ((abs(x) <= 3 && abs(z) <= 3) || (x == 4 && z == 0)) y = 100;
        double speckle = hash(x, z, 41);
        Tile surface = y >= 100 && (d < 5.5 || (abs(x) <= 3 && abs(z) <= 3)) ? GRASS_BLOCK : SAND;
        if (y <= SEA - 2 && noise(x, z, 6, 37) < .25) surface = speckle < .8 ? GRAVEL : ANDESITE;

        land.fill(x, z, BASE, y - 3, STONE);
        land.fill(x, z, y - 2, y - 1, surface == GRASS_BLOCK ? DIRT : SANDSTONE);
        land.set(x, y, z, surface);
        land.fill(x, z, y + 1, SEA, WATER);
        if (y > SEA - 2) return;

        if (reef > .66 || (d > 10 && d < 18 && noise(x, z, 5, 65) > .56)) {
            if (speckle < .72) {
                int colour = (int) (noise(x, z, 3, 22) * CORALS.length);
                land.set(x, y + 1, z, CORALS[colour]);
                if (y <= SEA - 3 && speckle < .28) {
                    land.set(x, y + 2, z, speckle < .09 ? SEA_PICKLE : TUBE_CORAL_FAN);
                }
            }
        } else if (speckle < .085) {
            land.set(x, y + 1, z, SEAGRASS);
        }
    }

    private void palm(int x, int z, int dx, int dz, int height) {
        int base = land.top(x, z);
        int y = base + height;
        land.fill(x, z, base + 1, base + 2, JUNGLE_LOG);
        land.set(x + dx, base + 2, z, JUNGLE_LOG);
        land.fill(x + dx, z + dz, base + 2, y - 2, JUNGLE_LOG);
        land.set(x + 2 * dx, y - 2, z + dz, JUNGLE_LOG);
        x += 2 * dx;
        z += 2 * dz;
        land.fill(x, z, y - 2, y, JUNGLE_LOG);
        land.set(x, y + 1, z, JUNGLE_LEAVES);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                int length = a * b == 0 ? 4 : 3;
                for (int i = 1; i <= length; i++) {
                    int droop = i <= 2 ? 0 : i - 2;
                    land.set(x + a * i, y + 1 - droop, z + b * i, JUNGLE_LEAVES);
                    if (i < length || a * b == 0) land.set(x + a * i, y - droop, z + b * i, JUNGLE_LEAVES);
                    if (a * b != 0 && i >= 2)
                        land.set(x + a * i, y + 1 - droop, z + b * (i - 1), JUNGLE_LEAVES);
                }
            }
        }
    }

    private void stack(int cx, int cz, int r, int height) {
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                double d = hypot(cx - x, cz - z) / r;
                if (d > 1) continue;
                int y = SEA + (int) (height * (1 - d) + hash(x, z, 48) * 3) - 1;
                land.fill(x, z, BASE + 1, y - 1, hash(x, z, 6) < .33 ? ANDESITE : STONE);
                land.set(x, y, z, d < .55 ? MOSS_BLOCK : MOSSY_COBBLESTONE);
            }
        }
        land.cluster(cx, land.top(cx, cz) + 1, cz, 2, 1, JUNGLE_LEAVES);
    }

    private void dock() {
        for (int z = 4; z <= 11; z++) {
            int width = z < 8 ? 1 : 2;
            for (int x = -width; x <= width; x++) {
                land.set(x, 99, z, (z + x) % 4 == 0 ? SPRUCE_PLANKS : OAK_PLANKS);
                land.set(x, 100, z, AIR);
            }
        }
        // Striped sailcloth, with an open end for casting.
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {5, 8, 11}) {
                land.fill(x, z, BASE + 1, 100, STRIPPED_SPRUCE_LOG);
                if (z == 5) land.set(x, 101, z, LANTERN);
                else land.fill(x, z, 101, 102, SPRUCE_FENCE);
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = 8; z <= 11; z++)
                land.set(x, 103 + (abs(x) < 2 ? 1 : 0), z, x % 2 == 0 ? WHITE_WOOL : YELLOW_WOOL);
        }
        land.set(0, 103, 11, HANGING_LIGHT);
    }
}
