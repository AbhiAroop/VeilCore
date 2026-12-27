package com.server.events;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.FixedMetadataValue;

import com.server.Main;
import com.server.entities.CustomMobStats;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public final class DeathMessageManager {

    private static final String META_MOB_NAME = "veilcore_kill_mob";
    private static final String META_ABILITY = "veilcore_kill_ability";
    private static final String META_TIME = "veilcore_kill_time";
    private static final long STALE_MS = 12_000;

    private static final String[] MOB_KILL_VERBS = {
        "was slain by", "was killed by", "fell to", "was defeated by", "met their end at the hands of"
    };

    private DeathMessageManager() {}

    public static void tagAttack(Player victim, String mobName, String abilityName) {
        Main plugin = Main.getInstance();
        victim.setMetadata(META_MOB_NAME, new FixedMetadataValue(plugin, mobName));
        victim.setMetadata(META_ABILITY, new FixedMetadataValue(plugin, abilityName));
        victim.setMetadata(META_TIME, new FixedMetadataValue(plugin, System.currentTimeMillis()));
    }

    public static void tagAttack(LivingEntity victim, String mobName, String abilityName) {
        if (victim instanceof Player player) tagAttack(player, mobName, abilityName);
    }

    public static String prettifyAbility(String animation) {
        if (animation == null || animation.isEmpty()) return "Attack";
        String name = animation;
        if (name.startsWith("animation.")) {
            int last = name.lastIndexOf('.');
            if (last > 0) name = name.substring(last + 1);
        }
        if (name.startsWith("attack_")) name = name.substring(7);
        else if (name.equals("attack")) return "Attack";
        name = name.replace('_', ' ');
        StringBuilder sb = new StringBuilder(name.length());
        boolean capitalize = true;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == ' ') {
                sb.append(' ');
                capitalize = true;
            } else if (capitalize) {
                sb.append(Character.toUpperCase(c));
                capitalize = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static void applyDeathMessage(PlayerDeathEvent event) {
        Player player = event.getEntity();
        event.deathMessage(buildDeathMessage(player));
    }

    private static Component buildDeathMessage(Player player) {
        String mobName = readMeta(player, META_MOB_NAME);
        String ability = readMeta(player, META_ABILITY);
        long tagTime = readTimeMeta(player);
        boolean recentMobHit = mobName != null && (System.currentTimeMillis() - tagTime) < STALE_MS;

        clearMeta(player);

        EntityDamageEvent lastDamage = player.getLastDamageCause();
        EntityDamageEvent.DamageCause cause = lastDamage != null ? lastDamage.getCause() : null;

        if (recentMobHit && isMobCause(cause)) {
            return mobKillMessage(player.getName(), mobName, ability);
        }

        if (recentMobHit && cause == EntityDamageEvent.DamageCause.FALL) {
            return Component.text("☠ ", NamedTextColor.DARK_RED)
                    .append(Component.text(player.getName(), NamedTextColor.RED))
                    .append(Component.text(" was knocked off a cliff by ", NamedTextColor.GRAY))
                    .append(Component.text(mobName, NamedTextColor.GOLD));
        }

        if (cause != null) {
            return environmentDeathMessage(player.getName(), cause, lastDamage);
        }

        return Component.text("☠ ", NamedTextColor.DARK_RED)
                .append(Component.text(player.getName(), NamedTextColor.RED))
                .append(Component.text(" died", NamedTextColor.GRAY));
    }

    private static Component mobKillMessage(String playerName, String mobName, String ability) {
        String verb = MOB_KILL_VERBS[(int) (Math.random() * MOB_KILL_VERBS.length)];
        Component msg = Component.text("☠ ", NamedTextColor.DARK_RED)
                .append(Component.text(playerName, NamedTextColor.RED))
                .append(Component.text(" " + verb + " ", NamedTextColor.GRAY))
                .append(Component.text(mobName, NamedTextColor.GOLD, TextDecoration.BOLD));
        if (ability != null && !ability.isEmpty() && !ability.equals("Attack")) {
            msg = msg.append(Component.text("'s ", NamedTextColor.GRAY))
                     .append(Component.text(ability, NamedTextColor.YELLOW));
        }
        return msg;
    }

    private static Component environmentDeathMessage(String playerName, EntityDamageEvent.DamageCause cause,
                                                      EntityDamageEvent lastDamage) {
        String suffix = switch (cause) {
            case FALL -> "fell to their death";
            case FIRE, FIRE_TICK -> "burned to a crisp";
            case LAVA -> "tried to swim in lava";
            case DROWNING -> "drowned";
            case VOID -> "fell into the void";
            case LIGHTNING -> "was struck by lightning";
            case STARVATION -> "starved to death";
            case SUFFOCATION -> "suffocated in a wall";
            case FLY_INTO_WALL -> "experienced kinetic energy";
            case FREEZE -> "froze to death";
            case CRAMMING -> "was squished too much";
            case WITHER -> "withered away";
            case POISON -> "was poisoned";
            case MAGIC -> "was killed by magic";
            case PROJECTILE -> buildProjectileMessage(lastDamage);
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK -> buildEntityAttackMessage(lastDamage);
            case ENTITY_EXPLOSION, BLOCK_EXPLOSION -> "was blown up";
            case CONTACT -> "was pricked to death";
            case HOT_FLOOR -> "discovered the floor was lava";
            case CAMPFIRE -> "didn't want to be toasted";
            default -> "died";
        };
        return Component.text("☠ ", NamedTextColor.DARK_RED)
                .append(Component.text(playerName, NamedTextColor.RED))
                .append(Component.text(" " + suffix, NamedTextColor.GRAY));
    }

    private static String buildProjectileMessage(EntityDamageEvent lastDamage) {
        if (lastDamage instanceof org.bukkit.event.entity.EntityDamageByEntityEvent byEntity) {
            Entity damager = byEntity.getDamager();
            if (damager instanceof org.bukkit.entity.Projectile projectile
                    && projectile.getShooter() instanceof LivingEntity shooter) {
                String shooterName = shooter instanceof Player p ? p.getName() : shooter.getName();
                if (shooterName != null) return "was shot by " + shooterName;
            }
        }
        return "was shot";
    }

    private static String buildEntityAttackMessage(EntityDamageEvent lastDamage) {
        if (lastDamage instanceof org.bukkit.event.entity.EntityDamageByEntityEvent byEntity) {
            Entity damager = byEntity.getDamager();
            if (damager instanceof Player killer) {
                return "was slain by " + killer.getName();
            }
            if (damager instanceof LivingEntity living) {
                Main plugin = Main.getInstance();
                if (plugin.getCustomEntityManager().isCustomMob(living)) {
                    CustomMobStats stats = plugin.getCustomEntityManager().getMobStats(living);
                    if (stats != null) return "was slain by " + stats.getName();
                }
                String name = living.getName();
                if (name != null) return "was slain by " + name;
            }
        }
        return "was slain";
    }

    private static boolean isMobCause(EntityDamageEvent.DamageCause cause) {
        return cause == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || cause == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK
                || cause == EntityDamageEvent.DamageCause.CUSTOM
                || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION;
    }

    private static String readMeta(Player player, String key) {
        if (!player.hasMetadata(key)) return null;
        return player.getMetadata(key).get(0).asString();
    }

    private static long readTimeMeta(Player player) {
        if (!player.hasMetadata(META_TIME)) return 0;
        return player.getMetadata(META_TIME).get(0).asLong();
    }

    private static void clearMeta(Player player) {
        Main plugin = Main.getInstance();
        player.removeMetadata(META_MOB_NAME, plugin);
        player.removeMetadata(META_ABILITY, plugin);
        player.removeMetadata(META_TIME, plugin);
    }
}
