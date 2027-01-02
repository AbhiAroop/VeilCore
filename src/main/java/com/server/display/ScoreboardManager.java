package com.server.display;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Boss;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import com.server.Main;
import com.server.display.sidebar.ActivityTracker;
import com.server.display.sidebar.SidebarBoards;
import com.server.display.sidebar.SidebarBoards.Board;
import com.server.display.sidebar.SidebarBoards.Stat;
import com.server.display.sidebar.SidebarGlint;
import com.server.display.sidebar.SidebarTheme;
import com.server.entities.CustomMobStats;
import com.server.entities.MobType;
import com.server.islands.data.IslandMember.IslandRole;
import com.server.islands.data.PlayerIsland;
import com.server.islands.managers.IslandManager;
import com.server.nametags.NametagManager;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.profiles.skills.core.Skill;
import com.server.profiles.skills.core.SkillRegistry;
import com.server.profiles.skills.core.SkillType;
import com.server.profiles.skills.core.SubskillType;
import com.server.profiles.skills.data.PlayerSkillData;
import com.server.profiles.skills.data.SkillLevel;
import com.server.profiles.skills.skills.fishing.minigame.FishingSession;
import com.server.profiles.skills.skills.fishing.minigame.FishingSessionManager;
import com.server.profiles.stats.PlayerStats;
import com.server.util.BedrockPlayerUtil;
import com.server.utils.CurrencyFormatter;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Picks the sidebar that fits what a player is doing and keeps it up to date.
 *
 * <p>Each player keeps one scoreboard for the whole session and only rows that changed are sent. Players without the
 * resource pack, and everybody on Bedrock, get the plain text board.
 */
public class ScoreboardManager {
    private static final int TICK = 2;
    private static final int REFRESH_EVERY = 10;   // ticks between data updates
    private static final int GLINT_EVERY = 120;    // ticks between two light sweeps

    private static final class View {
        final Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        final Objective objective = board.registerNewObjective("sidebar", Criteria.DUMMY, Component.empty());
        final Component[] shown = new Component[SidebarBoards.ROWS];
        Component title = Component.empty();
        SidebarTheme theme;      // null while the text board is up
        Component firstRow;

        View() {
            objective.numberFormat(NumberFormat.blank());
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        }

        void title(Component next) {
            if (next.equals(title)) return;
            title = next;
            objective.displayName(next);
        }

        void row(int index, Component next) {
            if (next.equals(shown[index])) return;
            Score score = objective.getScore("row" + index);
            if (shown[index] == null) score.setScore(SidebarBoards.ROWS - index);
            score.customName(next);
            shown[index] = next;
        }

        void clearFrom(int index) {
            for (int i = index; i < shown.length; i++) {
                if (shown[i] != null) board.resetScores("row" + i);
                shown[i] = null;
            }
        }
    }

    private final Main plugin;
    private final IslandManager islandManager;
    private final ActivityTracker activity = new ActivityTracker();
    private final Map<UUID, View> views = new HashMap<>();
    private BukkitTask task;
    private int ticks;

    public ScoreboardManager(Main plugin, IslandManager islandManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
        // The island database finishes loading on its own thread; scoreboards belong on the main one.
        Bukkit.getScheduler().runTask(plugin, () -> plugin.getServer().getPluginManager().registerEvents(activity, plugin));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10, TICK);
    }

    private void tick() {
        ticks += TICK;
        int glint = ticks % GLINT_EVERY / TICK;
        boolean refresh = ticks % REFRESH_EVERY == 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (refresh) updatePlayerScoreboard(player);
            View view = views.get(player.getUniqueId());
            if (view != null && view.theme != null && glint <= SidebarGlint.FRAMES) showFirstRow(view, glint);
        }
    }

    public void cleanup() {
        if (task != null) task.cancel();
        task = null;
        views.clear();
    }

    public void startTracking(Player player) {
        updatePlayerScoreboard(player);
    }

    public void stopTracking(Player player) {
        views.remove(player.getUniqueId());
    }

    /**
     * Updates the scoreboard for a player.
     * Public method to allow external triggers (e.g., world change events).
     */
    public void updatePlayerScoreboard(Player player) {
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile == null || !player.isOnline()) return;

        View view = views.get(player.getUniqueId());
        if (view == null) {
            view = new View();
            views.put(player.getUniqueId(), view);
        }
        if (player.hasResourcePack() && !BedrockPlayerUtil.isBedrockPlayer(player)) {
            Board board = choose(player, profile);
            view.theme = board.theme();
            view.firstRow = board.rows().getFirst();
            view.title(board.title());
            showFirstRow(view, ticks % GLINT_EVERY / TICK);
            for (int i = 1; i < board.rows().size(); i++) view.row(i, board.rows().get(i));
        } else {
            view.theme = null;
            showText(view, player, profile);
        }
        if (player.getScoreboard() != view.board) {
            NametagManager.getInstance().applyTo(view.board);
            player.setScoreboard(view.board);
        }
    }

    private void showFirstRow(View view, int frame) {
        view.row(0, frame < SidebarGlint.FRAMES ? SidebarGlint.over(view.theme, frame, view.firstRow) : view.firstRow);
    }

    // ==================== Choosing a board ====================

    /** A fight wins over a skill, a skill over the island, and the hub board is there for everything else. */
    private Board choose(Player player, PlayerProfile profile) {
        ActivityTracker.Fight fight = activity.fight(player);
        if (fight != null) return fightBoard(player, profile, fight);
        if (FishingSessionManager.getInstance().hasActiveSession(player)) return skillBoard(player, profile, SkillType.FISHING);
        ActivityTracker.Run run = activity.run(player, profile);
        if (run != null) return skillBoard(player, profile, run.type);
        PlayerIsland island = currentIsland(player);
        return island != null ? islandBoard(player, profile, island) : hubBoard(player, profile);
    }

    private PlayerIsland currentIsland(Player player) {
        String world = player.getWorld().getName();
        return world.startsWith("island_") ? islandManager.getCache().getIslandByWorld(world) : null;
    }

    private Board hubBoard(Player player, PlayerProfile profile) {
        return SidebarBoards.hub(new SidebarBoards.Hub(profile.getName(), profile.getProfileLevel(), profile.getProfileCurrentXp(),
                profile.getXpForNextProfileLevel(), vitals(player, profile), profile.getUnits(), profile.getPremiumUnits(),
                profile.getEssence(), profile.getBits(), Bukkit.getOnlinePlayers().size(), profile.getTotalPlaytimeMillis()));
    }

    private Board islandBoard(Player player, PlayerProfile profile, PlayerIsland island) {
        SidebarTheme theme = switch (island.getIslandType()) {
            case SKY -> SidebarTheme.ISLAND_SKY;
            case OCEAN -> SidebarTheme.ISLAND_OCEAN;
            case FOREST -> SidebarTheme.ISLAND_FOREST;
        };
        IslandRole role = islandManager.getCachedMemberRole(island, player.getUniqueId());
        return SidebarBoards.island(new SidebarBoards.Island(theme, island.getIslandName(), island.getIslandLevel(),
                (role == null ? IslandRole.VISITOR : role).getDisplayName(), island.getIslandValue(), island.getIslandTokens(),
                player.getWorld().getPlayers().size(), island.getCurrentPlayerLimit(), island.getCurrentSize(),
                island.getCurrentRedstoneLimit(), island.getCropGrowthLevel(), island.isVisitorsEnabled(),
                vitals(player, profile), profile.getUnits()));
    }

    private Board skillBoard(Player player, PlayerProfile profile, SkillType type) {
        PlayerSkillData skills = profile.getSkillData();
        PlayerStats stats = profile.getStats();
        Stat tokens = Stat.of("TOKENS", "Skill tokens", String.valueOf(profile.getSkillTreeData().getTokenCount(type.getId())));
        Stat depth = Stat.of("DEPTH", "Height", "Y " + player.getLocation().getBlockY());

        SidebarTheme theme;
        String heading = "Subskills";
        List<Stat> first = new ArrayList<>(), second = new ArrayList<>();
        switch (type) {
            case MINING -> {
                theme = SidebarTheme.MINING;
                first.add(subskill("ORE", skills, SubskillType.ORE_EXTRACTION));
                first.add(subskill("GEM", skills, SubskillType.GEM_CARVING));
                second.add(Stat.of("FORTUNE", "Fortune", SidebarBoards.decimal(stats.getMiningFortune())));
                second.add(Stat.of("SPEED", "Mining speed", multiplier(stats.getMiningSpeed())));
                second.add(tokens);
                second.add(depth);
            }
            case FARMING -> {
                theme = SidebarTheme.FARMING;
                first.add(subskill("WHEAT", skills, SubskillType.HARVESTING));
                first.add(subskill("SPROUT", skills, SubskillType.CULTIVATING));
                first.add(subskill("BOTANY", skills, SubskillType.BOTANY));
                second.add(Stat.of("FORTUNE", "Fortune", SidebarBoards.decimal(stats.getFarmingFortune())));
                second.add(Stat.of("SPEED", "Farming speed", multiplier(stats.getFarmingSpeed())));
                second.add(tokens);
            }
            case FISHING -> {
                theme = SidebarTheme.FISHING;
                heading = "Tackle";
                FishingSession session = FishingSessionManager.getInstance().getSession(player);
                first.add(subskill("ROD", skills, SubskillType.ROD_FISHING));
                first.add(Stat.of("BAIT", "Bait", session == null || session.getBait() == null ? "None"
                        : session.getBait().getDisplayName().replace(" Bait", "")));
                first.add(Stat.of("LURE", "Lure", String.valueOf(stats.getLurePotency())));
                second.add(Stat.of("FORTUNE", "Fortune", SidebarBoards.decimal(stats.getFishingFortune())));
                second.add(Stat.of("TREASURE", "Treasure", SidebarBoards.percent(stats.getTreasureSense())));
                second.add(Stat.of("MONSTER", "Sea monster", SidebarBoards.percent(stats.getSeaMonsterAffinity())));
            }
            default -> {
                theme = SidebarTheme.EXCAVATING;
                heading = "Dig site";
                first.add(depth);
                first.add(Stat.of("BIOME", "Biome", title(player.getLocation().getBlock().getBiome().getKey().getKey())));
                second.add(Stat.of("LUCK", "Luck", String.valueOf(stats.getLuck())));
                second.add(Stat.of("SHOVEL", "Total XP", SidebarBoards.whole(skills.getSkillLevel(type).getTotalXp())));
                second.add(tokens);
            }
        }

        SkillLevel level = skills.getSkillLevel(type);
        Skill skill = SkillRegistry.getInstance().getSkill(type);
        double needed = skill == null || level.getLevel() >= skill.getMaxLevel() ? 0 : skill.getXpForLevel(level.getLevel() + 1);
        ActivityTracker.Run run = activity.run(player, profile);
        boolean sameRun = run != null && run.type == type;
        return SidebarBoards.skill(new SidebarBoards.Skill(theme, level.getLevel(), level.getCurrentXp(), needed, heading, first,
                "Stats", second, sameRun ? run.gained() : 0, sameRun ? run.duration() : 0));
    }

    private Board fightBoard(Player player, PlayerProfile profile, ActivityTracker.Fight fight) {
        LivingEntity target = fight.target;
        CustomMobStats mob = plugin.getCustomEntityManager().getMobStats(target);
        PlayerStats stats = profile.getStats();
        MobType rank = mob == null ? null : mob.getMobType();
        boolean boss = rank == MobType.BOSS || rank == MobType.MINIBOSS || target instanceof Boss;
        String rankName = rank == null ? target instanceof Player ? "Player" : boss ? "Boss" : "Mob" : title(rank.name());
        String name = mob != null ? mob.getName() : target instanceof Player other ? other.getName() : title(target.getType().getKey().getKey());
        double max = mob != null ? mob.getMaxHealth() : maxHealth(target);
        return SidebarBoards.fight(new SidebarBoards.Fight(boss, name, mob == null ? 0 : mob.getLevel(), rankName,
                target.isDead() ? 0 : Math.min(max, target.getHealth()), max, vitals(player, profile),
                stats.getPhysicalDamage(), stats.getMagicDamage(), stats.getCriticalChance(), stats.getCriticalDamage(),
                stats.getArmor(), fight.dealt(), fight.duration()));
    }

    private static SidebarBoards.Vitals vitals(Player player, PlayerProfile profile) {
        PlayerStats stats = profile.getStats();
        return new SidebarBoards.Vitals(player.getHealth(), maxHealth(player), stats.getMana(), stats.getTotalMana());
    }

    private static double maxHealth(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? entity.getHealth() : attribute.getValue();
    }

    private static Stat subskill(String icon, PlayerSkillData skills, SubskillType type) {
        return Stat.of(icon, type.getDisplayName(), String.valueOf(skills.getSkillLevel(type).getLevel()));
    }

    private static String multiplier(double value) {
        return String.format(Locale.ROOT, "%.2fx", value);
    }

    /** cave_spider becomes Cave Spider. */
    private static String title(String key) {
        StringBuilder name = new StringBuilder();
        for (String word : key.toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    // ==================== Plain text board ====================

    private void showText(View view, Player player, PlayerProfile profile) {
        PlayerIsland island = currentIsland(player);
        List<String> lines = new ArrayList<>();
        lines.add("§7§ostore.mmo.com");
        lines.add("");
        if (island == null) {
            lines.add("§6§l┃ §e§lCurrencies §6§l┃");
            lines.add("  §e⛃ §fUnits: §e" + CurrencyFormatter.formatUnits(profile.getUnits()));
            lines.add("  §d◆ §fPremium: §d" + CurrencyFormatter.formatPremiumUnits(profile.getPremiumUnits()));
            lines.add("  §b✦ §fEssence: §b" + CurrencyFormatter.formatEssence(profile.getEssence()));
            lines.add("  §a❖ §fBits: §a" + CurrencyFormatter.formatBits(profile.getBits()));
        } else {
            lines.add("§a§l┃ §2§lIsland §a§l┃");
            lines.add("  §f§l" + island.getIslandName());
            lines.add("  §7Type: §f" + island.getIslandType().getDisplayName());
            lines.add("  §a⬆ §fLevel: §2" + island.getIslandLevel());
            lines.add("  §e⛃ §fValue: §6" + SidebarBoards.whole(island.getIslandValue()));
            lines.add("  §d◈ §fTokens: §5" + island.getIslandTokens());
        }
        lines.add("");
        lines.add("§6§l┃ §e§lPlayer Info §6§l┃");
        lines.add("  §6★ §fLevel: §e" + profile.getProfileLevel());
        lines.add("  §c❤ §fHealth: §c" + (int) Math.ceil(player.getHealth()) + " §7/ §c" + (int) Math.ceil(maxHealth(player)));
        lines.add("  §9✧ §fMana: §9" + profile.getStats().getMana() + " §7/ §9" + profile.getStats().getTotalMana());

        view.title(legacy(island == null ? "§6§lMMO Server" : "§b§lIsland"));
        for (int i = 0; i < lines.size(); i++) view.row(i, legacy(lines.get(i)));
        view.clearFrom(lines.size());
    }

    private static Component legacy(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text);
    }
}
