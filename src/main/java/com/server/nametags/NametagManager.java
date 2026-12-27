package com.server.nametags;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import com.server.Main;
import com.server.profiles.ProfileManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** Player nametags on the private scoreboards VeilCore gives each viewer. */
public final class NametagManager {
    private static final NametagManager INSTANCE = new NametagManager();
    private static final Component RANK = LegacyComponentSerializer.legacySection().deserialize("§7[§fMember§7] ");
    private final Map<UUID, BukkitTask> updates = new HashMap<>();
    private final Map<UUID, Tag> tags = new HashMap<>();
    private record Tag(String team, String entry, Component suffix) {}

    private NametagManager() {}

    public static NametagManager getInstance() {
        return INSTANCE;
    }

    public void initializePlayer(Player player) {
        UUID id = player.getUniqueId();
        if (updates.containsKey(id)) return;
        player.playerListName(RANK.append(Component.text(player.getName(), net.kyori.adventure.text.format.NamedTextColor.WHITE)));
        updates.put(id, Bukkit.getScheduler().runTaskTimer(Main.getInstance(), () -> {
            if (player.isOnline()) updateNametag(player);
            else removePlayer(player);
        }, 10L, 10L));
        updateNametag(player);
        applyTo(player.getScoreboard());
    }

    public void removePlayer(Player player) {
        BukkitTask task = updates.remove(player.getUniqueId());
        if (task != null) task.cancel();
        Tag tag = tags.remove(player.getUniqueId());
        if (tag == null) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Team team = viewer.getScoreboard().getTeam(tag.team());
            if (team != null && team.hasEntry(tag.entry())) team.unregister();
        }
    }

    /** Sidebar refreshes replace the scoreboard. Restore all tags before showing it. */
    public void applyTo(Scoreboard board) {
        for (Tag tag : tags.values()) apply(board, tag);
    }

    private void apply(Scoreboard board, Tag tag) {
        if (board == Bukkit.getScoreboardManager().getMainScoreboard()) return;
        Team team = board.getTeam(tag.team());
        if (team == null) {
            if (board.getEntryTeam(tag.entry()) != null) return;
            team = board.registerNewTeam(tag.team());
            team.prefix(RANK);
            team.addEntry(tag.entry());
        }
        if (team.hasEntry(tag.entry()) && !tag.suffix().equals(team.suffix())) team.suffix(tag.suffix());
    }

    public void updateNametag(Player player) {
        UUID id = player.getUniqueId();
        if (!updates.containsKey(id)) return;
        var profile = ProfileManager.getInstance().getActivePlayerProfile(id);
        int level = profile == null ? 1 : profile.getProfileLevel();
        double health = profile == null ? player.getHealth() : Math.min(player.getHealth(), profile.getStats().getHealth());
        String suffix = " §7(§e" + level + "§7) §c" + String.format("%.1f", health) + "♥";
        Tag tag = new Tag("nt_" + id.toString().substring(0, 10), player.getName(),
                LegacyComponentSerializer.legacySection().deserialize(suffix));
        if (tag.equals(tags.put(id, tag))) return;
        for (Player viewer : Bukkit.getOnlinePlayers()) apply(viewer.getScoreboard(), tag);
    }

    public void updateAllNametags() {
        for (Player player : Bukkit.getOnlinePlayers()) updateNametag(player);
    }
}
