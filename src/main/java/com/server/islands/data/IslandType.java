package com.server.islands.data;

/**
 * Enum representing the different types of islands available.
 */
public enum IslandType {
    
    SKY("Sky Island", 10000, "PLAINS", "A cherry grove and a bridge above the clouds"),
    OCEAN("Ocean Island", 15000, "WARM_OCEAN", "A palm cove with a fishing pier and coral reefs"),
    FOREST("Forest Island", 12000, "FOREST", "A wildflower clearing beside a woodland stream");
    
    private final String displayName;
    private final int cost;
    private final String biome;
    private final String description;
    
    IslandType(String displayName, int cost, String biome, String description) {
        this.displayName = displayName;
        this.cost = cost;
        this.biome = biome;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public int getCost() {
        return cost;
    }
    
    public String getBiome() {
        return biome;
    }

    public String getDescription() {
        return description;
    }
    
    /**
     * Get island type from string name.
     */
    public static IslandType fromString(String name) {
        for (IslandType type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
