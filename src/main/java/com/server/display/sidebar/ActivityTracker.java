package com.server.display.sidebar;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;
import com.server.profiles.skills.core.Skill;
import com.server.profiles.skills.core.SkillRegistry;
import com.server.profiles.skills.core.SkillType;
import com.server.profiles.skills.data.PlayerSkillData;
import com.server.profiles.skills.events.SkillExpGainEvent;

/** Remembers what each player was doing a moment ago, so the sidebar can follow along. */
public final class ActivityTracker implements Listener {
    /** How long a board stays up after the last hit or the last XP. */
    private static final long FIGHT_LINGER = 10_000;
    private static final long KILL_LINGER = 3_000;
    private static final long SKILL_LINGER = 15_000;
    /** A run keeps counting through breaks shorter than this. */
    private static final long RUN_BREAK = 5 * 60_000;

    public static final class Fight {
        public final LivingEntity target;
        public final long started;
        private long lastHit;
        private double dealt;

        private Fight(LivingEntity target, long now) {
            this.target = target;
            started = now;
            lastHit = now;
        }

        public double dealt() {
            return dealt;
        }

        public long duration() {
            return lastHit - started;
        }
    }

    public static final class Run {
        public final SkillType type;
        private final PlayerProfile profile;
        private final double startXp;
        private final long started;
        private long lastGain;

        private Run(SkillType type, PlayerProfile profile, long now) {
            this.type = type;
            this.profile = profile;
            startXp = totalXp(profile, type);
            started = now;
            lastGain = now;
        }

        public double gained() {
            return Math.max(0, totalXp(profile, type) - startXp);
        }

        public long duration() {
            return lastGain - started;
        }
    }

    private final Map<UUID, Fight> fights = new HashMap<>();
    private final Map<UUID, Run> runs = new HashMap<>();

    /** The fight to show, or null when the player has not been in one lately. */
    public Fight fight(Player player) {
        Fight fight = fights.get(player.getUniqueId());
        if (fight == null) return null;
        boolean over = fight.target.isDead() || !fight.target.isValid();
        boolean gone = !over && !fight.target.getWorld().equals(player.getWorld());
        if (gone || System.currentTimeMillis() - fight.lastHit > (over ? KILL_LINGER : FIGHT_LINGER)) {
            fights.remove(player.getUniqueId());
            return null;
        }
        return fight;
    }

    /** The skill run to show, or null when the player has not trained anything lately. */
    public Run run(Player player, PlayerProfile profile) {
        Run run = runs.get(player.getUniqueId());
        if (run == null || run.profile != profile || System.currentTimeMillis() - run.lastGain > SKILL_LINGER) return null;
        return run;
    }

    /** Fires before the XP is added, so a new run starts from the total without this gain. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSkillXp(SkillExpGainEvent event) {
        PlayerProfile profile = ProfileManager.getInstance().getActivePlayerProfile(event.getPlayer().getUniqueId());
        SkillType type = typeOf(event.getSkill());
        if (profile == null || type == null || type == SkillType.COMBAT) return;
        long now = System.currentTimeMillis();
        Run run = runs.get(event.getPlayer().getUniqueId());
        if (run == null || run.type != type || run.profile != profile || now - run.lastGain > RUN_BREAK) {
            runs.put(event.getPlayer().getUniqueId(), new Run(type, profile, now));
        } else {
            run.lastGain = now;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity victim) || victim instanceof ArmorStand) return;
        LivingEntity attacker = attacker(event.getDamager());
        if (attacker == null || attacker == victim) return;
        if (attacker instanceof Player player) {
            // Overkill does not count, or the last hit would inflate the total.
            engage(player, victim).dealt += Math.min(event.getFinalDamage(), victim.getHealth());
        }
        // Being hit opens the board too, but never pulls it away from the mob the player is already fighting.
        if (victim instanceof Player player) {
            Fight current = fight(player);
            if (current == null || current.target.equals(attacker)) engage(player, attacker);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        fights.remove(event.getPlayer().getUniqueId());
        runs.remove(event.getPlayer().getUniqueId());
    }

    private Fight engage(Player player, LivingEntity target) {
        long now = System.currentTimeMillis();
        Fight fight = fight(player);
        if (fight == null || !fight.target.getUniqueId().equals(target.getUniqueId())) {
            fight = new Fight(target, now);
            fights.put(player.getUniqueId(), fight);
        }
        fight.lastHit = now;
        return fight;
    }

    private static LivingEntity attacker(Entity damager) {
        if (damager instanceof Projectile projectile) return projectile.getShooter() instanceof LivingEntity shooter ? shooter : null;
        return damager instanceof LivingEntity living ? living : null;
    }

    private static SkillType typeOf(Skill skill) {
        Skill main = skill.isMainSkill() ? skill : skill.getParentSkill();
        if (main == null) return null;
        for (SkillType type : SkillType.values()) if (type.name().toLowerCase(Locale.ROOT).equals(main.getId())) return type;
        return null;
    }

    private static double totalXp(PlayerProfile profile, SkillType type) {
        PlayerSkillData data = profile.getSkillData();
        double total = data.getSkillLevel(type).getTotalXp();
        Skill main = SkillRegistry.getInstance().getSkill(type);
        if (main != null) for (Skill part : main.getSubskills()) total += data.getSkillLevel(part).getTotalXp();
        return total;
    }
}
