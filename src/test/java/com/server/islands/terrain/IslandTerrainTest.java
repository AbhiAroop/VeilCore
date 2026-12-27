package com.server.islands.terrain;

import static com.server.islands.terrain.IslandTerrain.*;
import static com.server.islands.terrain.Tile.*;
import static org.junit.Assert.*;

import com.server.islands.data.IslandType;
import com.server.islands.data.PlayerIsland;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.Test;

public class IslandTerrainTest {
    @Test public void allUpgradesMatchTheirPreviewAndEndOnTheOuterEdges() {
        var island = new PlayerIsland(UUID.randomUUID(), IslandType.OCEAN);
        assertEquals(25, island.getCurrentSize());
        for (int level = 2; level <= island.getMaxSizeLevel(); level++) {
            int next = island.getNextSize();
            assertTrue(next > island.getCurrentSize());
            island.setSizeLevel(level);
            assertEquals(next, island.getCurrentSize());
        }
        assertEquals(500, island.getCurrentSize());
        assertEquals(EDGE * 2, island.getNextSize());
    }

    @Test public void allSpawnsAndChestsAreClearAndSupported() {
        for (var type : IslandType.values()) {
            var land = design(type);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    assertEquals(GRASS_BLOCK, land.get(x, GROUND, z));
                    assertEquals(AIR, land.get(x, GROUND + 1, z));
                    assertEquals(AIR, land.get(x, GROUND + 2, z));
                }
            }
            assertEquals(GRASS_BLOCK, land.get(3, GROUND, 0));
            assertEquals(CHEST, land.get(3, GROUND + 1, 0));
            assertEquals(AIR, land.get(3, GROUND + 2, 0));
        }
    }

    @Test public void bothLargeLandscapesFillTheMaximumSquareAndEveryCorner() {
        var forest = design(IslandType.FOREST);
        var ocean = design(IslandType.OCEAN);
        for (int x = -EDGE; x < EDGE; x++) {
            for (int z = -EDGE; z < EDGE; z++) {
                assertEquals(STONE, forest.get(x, 91, z));
                assertEquals(STONE, ocean.get(x, 84, z));
                assertNotEquals(AIR, forest.get(x, 98, z));
                assertNotEquals(AIR, ocean.get(x, 98, z));
                if (x == -EDGE || x == EDGE - 1 || z == -EDGE || z == EDGE - 1) {
                    assertEquals(WATER, ocean.get(x, 98, z));
                    assertNotEquals(WATER, forest.get(x, 98, z));
                }
            }
            for (int outside : new int[]{-EDGE - 1, EDGE}) {
                for (int y = 84; y <= 98; y++) {
                    assertEquals(BARRIER, ocean.get(outside, y, x));
                    assertEquals(BARRIER, ocean.get(x, y, outside));
                }
            }
        }
    }

    @Test public void sandAndGravelAreSupportedAndWaterCannotDrain() {
        for (var type : new IslandType[]{IslandType.OCEAN, IslandType.FOREST}) {
            var land = design(type);
            for (int x = -EDGE; x < EDGE; x++) {
                for (int z = -EDGE; z < EDGE; z++) {
                    for (int y = 84; y <= 110; y++) {
                        Tile t = land.get(x, y, z);
                        Tile below = land.get(x, y - 1, z);
                        if (t == SAND || t == GRAVEL) {
                            assertNotEquals(AIR, below);
                            assertNotEquals(WATER, below);
                        } else if (t == WATER) {
                            assertNotEquals(AIR, below);
                            assertNotEquals(AIR, land.get(x + 1, y, z));
                            assertNotEquals(AIR, land.get(x - 1, y, z));
                            assertNotEquals(AIR, land.get(x, y, z + 1));
                            assertNotEquals(AIR, land.get(x, y, z - 1));
                        }
                    }
                }
            }
        }
    }

    @Test public void skyRemainsFloatingWithABridgeAndContainedSpring() {
        var land = design(IslandType.SKY);
        assertEquals(AIR, land.get(-12, GROUND, -12));
        assertEquals(CHERRY_LOG, land.get(-4, GROUND + 2, -2));
        for (int z = 0; z <= 11; z++) assertNotEquals(AIR, land.get(0, GROUND, z));
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                if (land.get(x, GROUND, z) != WATER) continue;
                assertNotEquals(AIR, land.get(x, GROUND - 1, z));
                for (int step : new int[]{-1, 1}) {
                    assertNotEquals(AIR, land.get(x + step, GROUND, z));
                    assertNotEquals(AIR, land.get(x, GROUND, z + step));
                }
            }
        }
    }

    @Test public void treesCanDecayAfterHarvestAndDecorativeLeavesStayPut() {
        var sky = design(IslandType.SKY);
        assertEquals(CHERRY_LEAVES, sky.get(-4, 109, -2));
        assertEquals(1, sky.leafDistance(-4, 109, -2));
        assertEquals(FLOWERING_AZALEA_LEAVES, sky.get(10, 104, -6));
        assertEquals(0, sky.leafDistance(10, 104, -6));
    }

    @Test public void sectionPaletteMatchesEveryBlockAndContainsTheChestEntity() {
        for (var type : IslandType.values()) {
            var land = design(type);
            var containers = new ArrayList<net.kyori.adventure.nbt.CompoundBinaryTag>();
            for (int cx = -1; cx <= 0; cx++) {
                for (int cz = -1; cz <= 0; cz++) {
                    var states = IslandTemplate.blockStates(land, cx, 6, cz, containers);
                    var palette = states.getList("palette");
                    var data = states.getLongArray("data");
                    int bits = Math.max(4, Integer.SIZE - Integer.numberOfLeadingZeros(palette.size() - 1));
                    int perLong = 64 / bits;
                    for (int i = 0; i < 4096; i++) {
                        int key = (int) (data[i / perLong] >>> (bits * (i % perLong))) & ((1 << bits) - 1);
                        var tile = land.get(cx * 16 + i % 16, 96 + i / 256, cz * 16 + i / 16 % 16);
                        assertEquals(tile.id, palette.getCompound(key).getString("id"));
                    }
                }
            }
            assertEquals(1, containers.size());
            assertEquals(3, containers.getFirst().getInt("x"));
            assertEquals(101, containers.getFirst().getInt("y"));
            assertEquals(0, containers.getFirst().getInt("z"));
        }
    }
}
