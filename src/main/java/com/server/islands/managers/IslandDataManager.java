package com.server.islands.managers;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.plugin.java.JavaPlugin;

import com.server.islands.data.IslandInvite;
import com.server.islands.data.IslandMember;
import com.server.islands.data.IslandMember.IslandRole;
import com.server.islands.data.IslandStatistics;
import com.server.islands.data.IslandType;
import com.server.islands.data.PlayerIsland;

/**
 * Manages database operations for islands.
 * Uses SQLite for local storage.
 */
public class IslandDataManager {
    
    private final JavaPlugin plugin;
    // A single connection belongs to one worker. Keep queued writes in order and never use it on the tick thread.
    private final ExecutorService database = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "VeilCore island database");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<UUID, Map<UUID, IslandRole>> activeRoles = new ConcurrentHashMap<>();
    private Connection connection;
    private final File databaseFile;
    
    public IslandDataManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.databaseFile = new File(plugin.getDataFolder(), "islands.db");
    }
    
    /**
     * Initializes the database connection and creates tables.
     */
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try {
                // Create data folder if it doesn't exist
                if (!plugin.getDataFolder().exists()) {
                    plugin.getDataFolder().mkdirs();
                }
                
                // Connect to database
                Class.forName("org.sqlite.JDBC");
                connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
                
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute("PRAGMA journal_mode=WAL");
                    stmt.execute("PRAGMA busy_timeout=5000");
                }

                // Create tables
                createTables();
                
                plugin.getLogger().info("Island database initialized successfully.");
                
            } catch (ClassNotFoundException | SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }
    
    /**
     * Closes the database connection.
     */
    public CompletableFuture<Void> shutdown() {
        CompletableFuture<Void> result = CompletableFuture.runAsync(() -> {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                    plugin.getLogger().info("Island database connection closed.");
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to close database connection: " + e.getMessage());
            }
        }, database);
        database.shutdown();
        return result;
    }
    
    /**
     * Creates the necessary database tables.
     */
    private void createTables() throws SQLException {
        String createIslandsTable = "CREATE TABLE IF NOT EXISTS player_islands (" +
                "island_id TEXT PRIMARY KEY," +
                "owner_uuid TEXT NOT NULL," +
                "island_name TEXT NOT NULL," +
                "island_type TEXT NOT NULL," +
                "world_name TEXT NOT NULL," +
                "created_at BIGINT NOT NULL," +
                "last_accessed BIGINT NOT NULL," +
                "island_level INTEGER NOT NULL," +
                "island_value BIGINT NOT NULL," +
                "island_tokens INTEGER NOT NULL DEFAULT 0," +
                "size_level INTEGER NOT NULL," +
                "player_limit_level INTEGER NOT NULL," +
                "redstone_limit_level INTEGER NOT NULL," +
                "crop_growth_level INTEGER NOT NULL," +
                "weather_control INTEGER NOT NULL," +
                "current_biome TEXT NOT NULL," +
                "pvp_enabled INTEGER NOT NULL DEFAULT 0," +
                "visitors_enabled INTEGER NOT NULL DEFAULT 1," +
                "spawn_x DOUBLE NOT NULL," +
                "spawn_y DOUBLE NOT NULL," +
                "spawn_z DOUBLE NOT NULL," +
                "spawn_yaw FLOAT NOT NULL," +
                "spawn_pitch FLOAT NOT NULL" +
                ")";
        
        String createMembersTable = "CREATE TABLE IF NOT EXISTS island_members (" +
                "island_id TEXT NOT NULL," +
                "player_uuid TEXT NOT NULL," +
                "role TEXT NOT NULL," +
                "added_at BIGINT NOT NULL," +
                "last_visit BIGINT NOT NULL," +
                "PRIMARY KEY (island_id, player_uuid)" +
                ")";
        
        String createStatisticsTable = "CREATE TABLE IF NOT EXISTS island_statistics (" +
                "island_id TEXT PRIMARY KEY," +
                "total_visits INTEGER NOT NULL," +
                "unique_visitors INTEGER NOT NULL," +
                "blocks_placed BIGINT NOT NULL," +
                "blocks_broken BIGINT NOT NULL," +
                "mobs_killed BIGINT NOT NULL," +
                "players_killed BIGINT NOT NULL," +
                "total_playtime BIGINT NOT NULL" +
                ")";
        
        String createInvitesTable = "CREATE TABLE IF NOT EXISTS island_invites (" +
                "island_id TEXT NOT NULL," +
                "invited_player TEXT NOT NULL," +
                "invited_by TEXT NOT NULL," +
                "invited_at BIGINT NOT NULL," +
                "expires_at BIGINT NOT NULL," +
                "PRIMARY KEY (island_id, invited_player)" +
                ")";        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createIslandsTable);
            stmt.execute(createMembersTable);
            stmt.execute(createStatisticsTable);
            stmt.execute(createInvitesTable);
            stmt.execute("CREATE TABLE IF NOT EXISTS island_visitors (island_id TEXT NOT NULL,"
                    + " player_uuid TEXT NOT NULL, PRIMARY KEY (island_id, player_uuid))");
            
            // Add new columns if they don't exist (for existing databases)
            try {
                stmt.execute("ALTER TABLE player_islands ADD COLUMN pvp_enabled INTEGER NOT NULL DEFAULT 0");
            } catch (Exception e) {
                // Column already exists, ignore
            }
            try {
                stmt.execute("ALTER TABLE player_islands ADD COLUMN visitors_enabled INTEGER NOT NULL DEFAULT 1");
            } catch (Exception e) {
                // Column already exists, ignore
            }
            
            // Create indexes for faster queries
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_owner ON player_islands(owner_uuid)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_member_player ON island_members(player_uuid)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_invite_player ON island_invites(invited_player)");
        }
    }
    
    // ==================== Island Operations ====================
    
    private static final String ISLAND_COLUMNS = "island_id, owner_uuid, island_name, island_type, world_name, created_at, last_accessed, island_level"
            + ", island_value, island_tokens, size_level, player_limit_level, redstone_limit_level, crop_growth_level, weather_control, current_biome"
            + ", pvp_enabled, visitors_enabled, spawn_x, spawn_y, spawn_z, spawn_yaw, spawn_pitch";

    private static final String INSERT_ISLAND = "INSERT INTO player_islands (" + ISLAND_COLUMNS
            + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
    private static final String UPDATE_ISLAND = """
            UPDATE player_islands SET
                island_name=?2, island_type=?3, world_name=?4, created_at=?5, last_accessed=max(last_accessed,?6),
                island_level=?7, island_value=?8, island_tokens=?9, size_level=?10, player_limit_level=?11,
                redstone_limit_level=?12, crop_growth_level=?13, weather_control=?14, current_biome=?15,
                pvp_enabled=?16, visitors_enabled=?17, spawn_x=?18, spawn_y=?19, spawn_z=?20, spawn_yaw=?21,
                spawn_pitch=?22
            WHERE island_id=?1
            """;

    public CompletableFuture<Void> saveIsland(PlayerIsland island) {
        return CompletableFuture.runAsync(() -> {
            try {
                writeIsland(island, false);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }

    private void writeIsland(PlayerIsland island, boolean insert) throws SQLException {
        // Ordinary settings saves cannot recreate a deleted row or revert an ownership transfer.
        try (PreparedStatement stmt = connection.prepareStatement(insert ? INSERT_ISLAND : UPDATE_ISLAND)) {
            stmt.setString(1, island.getIslandId().toString());
            if (insert) stmt.setString(2, island.getOwnerUuid().toString());
            int index = insert ? 3 : 2;
            stmt.setString(index++, island.getIslandName());
            stmt.setString(index++, island.getIslandType().name());
            stmt.setString(index++, island.getWorldName());
            stmt.setLong(index++, island.getCreatedAt());
            stmt.setLong(index++, island.getLastAccessed());
            stmt.setInt(index++, island.getIslandLevel());
            stmt.setLong(index++, island.getIslandValue());
            stmt.setInt(index++, island.getIslandTokens());
            stmt.setInt(index++, island.getSizeLevel());
            stmt.setInt(index++, island.getPlayerLimitLevel());
            stmt.setInt(index++, island.getRedstoneLimitLevel());
            stmt.setInt(index++, island.getCropGrowthLevel());
            stmt.setInt(index++, island.hasWeatherControl() ? 1 : 0);
            stmt.setString(index++, island.getCurrentBiome());
            stmt.setInt(index++, island.isPvpEnabled() ? 1 : 0);
            stmt.setInt(index++, island.isVisitorsEnabled() ? 1 : 0);
            stmt.setDouble(index++, island.getSpawnX());
            stmt.setDouble(index++, island.getSpawnY());
            stmt.setDouble(index++, island.getSpawnZ());
            stmt.setFloat(index++, island.getSpawnYaw());
            stmt.setFloat(index++, island.getSpawnPitch());
            if (stmt.executeUpdate() != 1) throw new SQLException("Island is no longer available");
        }
    }

    CompletableFuture<Void> saveLastAccess(UUID id, long timestamp) {
        return CompletableFuture.runAsync(() -> {
            try (PreparedStatement stmt = connection.prepareStatement(
                    "UPDATE player_islands SET last_accessed=max(last_accessed,?) WHERE island_id=?")) {
                stmt.setLong(1, timestamp);
                stmt.setString(2, id.toString());
                stmt.executeUpdate();
            } catch (SQLException error) {
                throw new CompletionException(error);
            }
        }, database);
    }

    public CompletableFuture<Boolean> createIsland(PlayerIsland island) {
        return transaction(() -> {
            if (ownerHasIsland(island.getOwnerUuid())) return false;
            writeIsland(island, true);
            writeMember(new IslandMember(island.getIslandId(), island.getOwnerUuid(), IslandRole.OWNER));
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO island_statistics VALUES (?,0,0,0,0,0,0,0)")) {
                stmt.setString(1, island.getIslandId().toString());
                stmt.executeUpdate();
            }
            return true;
        });
    }

    private boolean ownerHasIsland(UUID owner) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT 1 FROM player_islands WHERE owner_uuid = ? LIMIT 1")) {
            stmt.setString(1, owner.toString());
            try (ResultSet rows = stmt.executeQuery()) {
                return rows.next();
            }
        }
    }

    private <T> CompletableFuture<T> transaction(SqlAction<T> action) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                connection.setAutoCommit(false);
                try {
                    T result = action.run();
                    connection.commit();
                    return result;
                } catch (SQLException | RuntimeException e) {
                    connection.rollback();
                    throw e;
                } finally {
                    connection.setAutoCommit(true);
                }
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }

    @FunctionalInterface
    private interface SqlAction<T> {
        T run() throws SQLException;
    }

    /**
     * Loads an island from the database.
     */
    public CompletableFuture<PlayerIsland> loadIsland(UUID islandId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM player_islands WHERE island_id = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, islandId.toString());
                
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return extractIslandFromResultSet(rs);
                }
                
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
            
            return null;
        }, database);
    }
    
    /**
     * Loads an island by owner UUID.
     */
    public CompletableFuture<PlayerIsland> loadIslandByOwner(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM player_islands WHERE owner_uuid = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, ownerUuid.toString());
                
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return extractIslandFromResultSet(rs);
                }
                
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
            
            return null;
        }, database);
    }
    
    /**
     * Deletes an island from the database.
     */
    public CompletableFuture<Boolean> deleteIsland(UUID islandId, UUID owner) {
        return transaction(() -> {
            try (PreparedStatement stmt = connection.prepareStatement(
                    "DELETE FROM player_islands WHERE island_id=? AND owner_uuid=?")) {
                stmt.setString(1, islandId.toString());
                stmt.setString(2, owner.toString());
                if (stmt.executeUpdate() != 1) return false;
            }
            for (String table : List.of("island_invites", "island_statistics", "island_members", "island_visitors")) {
                try (PreparedStatement stmt = connection.prepareStatement("DELETE FROM " + table + " WHERE island_id=?")) {
                    stmt.setString(1, islandId.toString());
                    stmt.executeUpdate();
                }
            }
            return true;
        }).thenApply(deleted -> {
            if (deleted) activeRoles.remove(islandId);
            return deleted;
        });
    }

    CompletableFuture<Boolean> transferOwnership(PlayerIsland island, UUID newOwner) {
        UUID islandId = island.getIslandId();
        UUID oldOwner = island.getOwnerUuid();
        return transaction(() -> {
            if (ownerHasIsland(newOwner)) return false;
            try (PreparedStatement stmt = connection.prepareStatement(
                    "UPDATE player_islands SET owner_uuid=? WHERE island_id=? AND owner_uuid=?")) {
                stmt.setString(1, newOwner.toString());
                stmt.setString(2, islandId.toString());
                stmt.setString(3, oldOwner.toString());
                if (stmt.executeUpdate() != 1) return false;
            }
            writeMember(new IslandMember(islandId, oldOwner, IslandRole.CO_OWNER));
            writeMember(new IslandMember(islandId, newOwner, IslandRole.OWNER));
            return true;
        }).thenApply(success -> {
            if (success) {
                var roles = activeRoles.get(islandId);
                if (roles != null) {
                    roles.put(oldOwner, IslandRole.CO_OWNER);
                    roles.put(newOwner, IslandRole.OWNER);
                }
                island.setOwnerUuid(newOwner);
            }
            return success;
        });
    }

    /**
     * Extracts island data from a ResultSet.
     */
    private PlayerIsland extractIslandFromResultSet(ResultSet rs) throws SQLException {
        return new PlayerIsland(
            UUID.fromString(rs.getString("island_id")),
            UUID.fromString(rs.getString("owner_uuid")),
            rs.getString("island_name"),
            IslandType.valueOf(rs.getString("island_type")),
            rs.getString("world_name"),
            rs.getLong("created_at"),
            rs.getLong("last_accessed"),
            rs.getInt("island_level"),
            rs.getLong("island_value"),
            rs.getInt("island_tokens"),
            rs.getInt("size_level"),
            rs.getInt("player_limit_level"),
            rs.getInt("redstone_limit_level"),
            rs.getInt("crop_growth_level"),
            rs.getInt("weather_control") == 1,
            rs.getString("current_biome"),
            rs.getInt("pvp_enabled") == 1,
            rs.getInt("visitors_enabled") == 1,
            rs.getDouble("spawn_x"),
            rs.getDouble("spawn_y"),
            rs.getDouble("spawn_z"),
            rs.getFloat("spawn_yaw"),
            rs.getFloat("spawn_pitch")
        );
    }
    
    // ==================== Member Operations ====================
    
    /**
     * Saves a member to the database.
     */
    public CompletableFuture<Void> saveMember(IslandMember member) {
        return CompletableFuture.runAsync(() -> {
            try {
                writeMember(member);
                var roles = activeRoles.get(member.getIslandId());
                if (roles != null) roles.put(member.getPlayerUuid(), member.getRole());
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }

    private void writeMember(IslandMember member) throws SQLException {
        String sql = "INSERT OR REPLACE INTO island_members SELECT ?,?,?,?,?"
                + " WHERE EXISTS (SELECT 1 FROM player_islands WHERE island_id=?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            String id = member.getIslandId().toString();
            stmt.setString(1, id);
            stmt.setString(2, member.getPlayerUuid().toString());
            stmt.setString(3, member.getRole().name());
            stmt.setLong(4, member.getAddedAt());
            stmt.setLong(5, member.getLastVisit());
            stmt.setString(6, id);
            if (stmt.executeUpdate() != 1) throw new SQLException("Island is no longer available");
        }
    }

    CompletableFuture<Void> prepareRoles(UUID islandId) {
        if (activeRoles.containsKey(islandId)) return CompletableFuture.completedFuture(null);
        return CompletableFuture.runAsync(() -> {
            if (activeRoles.containsKey(islandId)) return;
            try (PreparedStatement stmt = connection.prepareStatement(
                    "SELECT player_uuid, role FROM island_members WHERE island_id=?")) {
                stmt.setString(1, islandId.toString());
                Map<UUID, IslandRole> roles = new ConcurrentHashMap<>();
                try (ResultSet rows = stmt.executeQuery()) {
                    while (rows.next()) roles.put(UUID.fromString(rows.getString(1)), IslandRole.valueOf(rows.getString(2)));
                }
                activeRoles.put(islandId, roles);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }

    IslandRole cachedRole(UUID islandId, UUID playerId) {
        var roles = activeRoles.get(islandId);
        return roles == null ? null : roles.get(playerId);
    }

    void releaseRoles(UUID islandId) {
        activeRoles.remove(islandId);
    }

    CompletableFuture<IslandRole> loadRole(UUID islandId, UUID playerId) {
        var roles = activeRoles.get(islandId);
        if (roles != null) return CompletableFuture.completedFuture(roles.get(playerId));
        return CompletableFuture.supplyAsync(() -> {
            try (PreparedStatement stmt = connection.prepareStatement(
                    "SELECT role FROM island_members WHERE island_id=? AND player_uuid=?")) {
                stmt.setString(1, islandId.toString());
                stmt.setString(2, playerId.toString());
                try (ResultSet rows = stmt.executeQuery()) {
                    return rows.next() ? IslandRole.valueOf(rows.getString(1)) : null;
                }
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }

    /**
     * Loads all members of an island.
     */
    public CompletableFuture<List<IslandMember>> loadMembers(UUID islandId) {
        return CompletableFuture.supplyAsync(() -> {
            List<IslandMember> members = new ArrayList<>();
            String sql = "SELECT * FROM island_members WHERE island_id = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, islandId.toString());
                
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    members.add(new IslandMember(
                        UUID.fromString(rs.getString("island_id")),
                        UUID.fromString(rs.getString("player_uuid")),
                        IslandRole.valueOf(rs.getString("role")),
                        rs.getLong("added_at"),
                        rs.getLong("last_visit")
                    ));
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load members: " + e.getMessage());
            }
            
            return members;
        }, database);
    }
    
    /**
     * Deletes a member from an island.
     */
    public CompletableFuture<Void> deleteMember(UUID islandId, UUID playerUuid) {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM island_members WHERE island_id = ? AND player_uuid = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, islandId.toString());
                stmt.setString(2, playerUuid.toString());
                stmt.executeUpdate();
                var roles = activeRoles.get(islandId);
                if (roles != null) roles.remove(playerUuid);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, database);
    }
    

    CompletableFuture<Boolean> setMemberRole(UUID islandId, UUID playerId, IslandRole newRole) {
        return CompletableFuture.supplyAsync(() -> {
            try (PreparedStatement stmt = connection.prepareStatement(
                    "UPDATE island_members SET role=? WHERE island_id=? AND player_uuid=? AND role<>'OWNER'")) {
                stmt.setString(1, newRole.name());
                stmt.setString(2, islandId.toString());
                stmt.setString(3, playerId.toString());
                if (stmt.executeUpdate() != 1) return false;
                var roles = activeRoles.get(islandId);
                if (roles != null) roles.put(playerId, newRole);
                return true;
            } catch (SQLException error) {
                throw new CompletionException(error);
            }
        }, database);
    }

    CompletableFuture<Void> recordVisit(UUID islandId, UUID playerId) {
        return transaction(() -> {
            int unique;
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT OR IGNORE INTO island_visitors SELECT ?,? WHERE EXISTS"
                            + " (SELECT 1 FROM player_islands WHERE island_id=?)")) {
                stmt.setString(1, islandId.toString());
                stmt.setString(2, playerId.toString());
                stmt.setString(3, islandId.toString());
                unique = stmt.executeUpdate();
            }
            try (PreparedStatement stmt = connection.prepareStatement(
                    "UPDATE island_statistics SET total_visits=total_visits+1,"
                            + " unique_visitors=unique_visitors+? WHERE island_id=?")) {
                stmt.setInt(1, unique);
                stmt.setString(2, islandId.toString());
                stmt.executeUpdate();
            }
            return null;
        });
    }

    // ==================== Statistics Operations ====================
    
    /**
     * Saves statistics to the database.
     */
    public CompletableFuture<Void> saveStatistics(IslandStatistics stats) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT OR REPLACE INTO island_statistics VALUES (?,?,?,?,?,?,?,?)";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, stats.getIslandId().toString());
                stmt.setInt(2, stats.getTotalVisits());
                stmt.setInt(3, stats.getUniqueVisitors());
                stmt.setLong(4, stats.getBlocksPlaced());
                stmt.setLong(5, stats.getBlocksBroken());
                stmt.setLong(6, stats.getMobsKilled());
                stmt.setLong(7, stats.getPlayersKilled());
                stmt.setLong(8, stats.getTotalPlayTime());
                
                stmt.executeUpdate();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save statistics: " + e.getMessage());
            }
        }, database);
    }
    
    /**
     * Loads statistics from the database.
     */
    public CompletableFuture<IslandStatistics> loadStatistics(UUID islandId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM island_statistics WHERE island_id = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, islandId.toString());
                
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return new IslandStatistics(
                        UUID.fromString(rs.getString("island_id")),
                        rs.getInt("total_visits"),
                        rs.getInt("unique_visitors"),
                        rs.getLong("blocks_placed"),
                        rs.getLong("blocks_broken"),
                        rs.getLong("mobs_killed"),
                        rs.getLong("players_killed"),
                        rs.getLong("total_playtime")
                    );
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load statistics: " + e.getMessage());
            }
            
            return null;
        }, database);
    }
    

    // ==================== Invitation Operations ====================
    
    /**
     * Saves an invitation to the database.
     */
    public CompletableFuture<Void> saveInvite(IslandInvite invite) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT OR REPLACE INTO island_invites VALUES (?,?,?,?,?)";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, invite.getIslandId().toString());
                stmt.setString(2, invite.getInvitedPlayer().toString());
                stmt.setString(3, invite.getInvitedBy().toString());
                stmt.setLong(4, invite.getInvitedAt());
                stmt.setLong(5, invite.getExpiresAt());
                
                stmt.executeUpdate();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save invite: " + e.getMessage());
            }
        }, database);
    }
    
    /**
     * Loads pending invites for a player.
     */
    public CompletableFuture<List<IslandInvite>> loadInvitesForPlayer(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<IslandInvite> invites = new ArrayList<>();
            String sql = "SELECT * FROM island_invites WHERE invited_player = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, playerUuid.toString());
                
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    IslandInvite invite = new IslandInvite(
                        UUID.fromString(rs.getString("island_id")),
                        UUID.fromString(rs.getString("invited_player")),
                        UUID.fromString(rs.getString("invited_by")),
                        rs.getLong("invited_at"),
                        rs.getLong("expires_at")
                    );
                    
                    // Only return non-expired invites
                    if (!invite.isExpired()) {
                        invites.add(invite);
                    }
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load invites: " + e.getMessage());
            }
            
            return invites;
        }, database);
    }
    
    /**
     * Deletes an invitation from the database.
     */
    public CompletableFuture<Void> deleteInvite(UUID islandId, UUID playerUuid) {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM island_invites WHERE island_id = ? AND invited_player = ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, islandId.toString());
                stmt.setString(2, playerUuid.toString());
                stmt.executeUpdate();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to delete invite: " + e.getMessage());
            }
        }, database);
    }
    
    /**
     * Deletes all expired invitations.
     */
    public CompletableFuture<Void> cleanupExpiredInvites() {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM island_invites WHERE expires_at < ?";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setLong(1, System.currentTimeMillis());
                int deleted = stmt.executeUpdate();
                
                if (deleted > 0) {
                    plugin.getLogger().info("Cleaned up " + deleted + " expired island invites.");
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to cleanup expired invites: " + e.getMessage());
            }
        }, database);
    }
    
    /**
     * Checks if a player has any island membership (as owner or member).
     */
    public CompletableFuture<Boolean> hasIslandMembership(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            // Check if player owns an island
            String sqlOwner = "SELECT 1 FROM player_islands WHERE owner_uuid = ? LIMIT 1";
            try (PreparedStatement stmt = connection.prepareStatement(sqlOwner)) {
                stmt.setString(1, playerUuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    return true;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to check island ownership: " + e.getMessage());
            }
            
            // Check if player is a member of any island
            String sqlMember = "SELECT 1 FROM island_members WHERE player_uuid = ? LIMIT 1";
            try (PreparedStatement stmt = connection.prepareStatement(sqlMember)) {
                stmt.setString(1, playerUuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    return true;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to check island membership: " + e.getMessage());
            }
            
            return false;
        }, database);
    }
    
    /**
     * Gets the island ID that a player is a member of (owner or member).
     */
    public CompletableFuture<UUID> getPlayerIslandId(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            // Check if player owns an island
            String sqlOwner = "SELECT island_id FROM player_islands WHERE owner_uuid = ?";
            try (PreparedStatement stmt = connection.prepareStatement(sqlOwner)) {
                stmt.setString(1, playerUuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return UUID.fromString(rs.getString("island_id"));
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to get player island: " + e.getMessage());
            }
            
            // Check if player is a member of any island
            String sqlMember = "SELECT island_id FROM island_members WHERE player_uuid = ?";
            try (PreparedStatement stmt = connection.prepareStatement(sqlMember)) {
                stmt.setString(1, playerUuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return UUID.fromString(rs.getString("island_id"));
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to get player island membership: " + e.getMessage());
            }
            
            return null;
        }, database);
    }
    
    /**
     * Updates island tokens in the database.
     */
    public CompletableFuture<Void> updateIslandTokens(UUID islandId, int newTokenAmount) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE player_islands SET island_tokens = ? WHERE island_id = ?";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setInt(1, newTokenAmount);
                stmt.setString(2, islandId.toString());
                stmt.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to update island tokens: " + e.getMessage());
            }
        }, database);
    }
}

