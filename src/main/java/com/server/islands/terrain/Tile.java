package com.server.islands.terrain;

import java.util.Locale;

/** Block palette shared by the designers and the Slime chunk encoder. */
enum Tile {
    AIR, STONE, ANDESITE, MOSSY_COBBLESTONE, TUFF, CALCITE, MOSS_BLOCK,
    DIRT, GRASS_BLOCK, PODZOL, COARSE_DIRT, GRAVEL, DIRT_PATH,
    SAND, SANDSTONE, WATER, BARRIER,
    SEAGRASS, SEA_PICKLE("pickles=3,waterlogged=true"), BRAIN_CORAL_BLOCK, HORN_CORAL_BLOCK,
    BUBBLE_CORAL_BLOCK, FIRE_CORAL_BLOCK, TUBE_CORAL_BLOCK, TUBE_CORAL_FAN("waterlogged=true"),
    OAK_LOG, BIRCH_LOG, SPRUCE_LOG, CHERRY_LOG, JUNGLE_LOG, STRIPPED_SPRUCE_LOG,
    OAK_LEAVES("persistent=true"), BIRCH_LEAVES("persistent=true"), SPRUCE_LEAVES("persistent=true"),
    CHERRY_LEAVES("persistent=true"), JUNGLE_LEAVES("persistent=true"), FLOWERING_AZALEA_LEAVES("persistent=true"),
    SHORT_GRASS, FERN, POPPY, DANDELION, AZURE_BLUET, OXEYE_DAISY, CORNFLOWER, ALLIUM,
    PINK_PETALS("flower_amount=4"), MOSS_CARPET, LILY_PAD,
    SPRUCE_PLANKS, OAK_PLANKS, SPRUCE_FENCE, LANTERN, HANGING_LIGHT("lantern", "hanging=true"),
    CHEST("facing=west"), WHITE_WOOL, YELLOW_WOOL, STONE_BRICKS, MOSSY_STONE_BRICKS,
    CHISELED_STONE_BRICKS, STONE_BRICK_SLAB, CUT_COPPER, OXIDIZED_CUT_COPPER,
    FALLEN_LOG("oak_log", "axis=x"), BRIDGE_RAIL("spruce_fence", "north=true,south=true");

    static final Tile[] PALETTE = values();
    final String id;
    final String properties;
    final boolean log;
    final boolean leaves;

    Tile() {
        this("");
    }

    Tile(String properties) {
        this(null, properties);
    }

    Tile(String block, String properties) {
        id = "minecraft:" + (block == null ? name().toLowerCase(Locale.ROOT) : block);
        this.properties = properties;
        log = id.endsWith("_log");
        leaves = id.endsWith("_leaves");
    }
}
