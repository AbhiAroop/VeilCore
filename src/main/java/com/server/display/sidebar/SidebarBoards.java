package com.server.display.sidebar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.server.display.sidebar.SidebarGlyphs.Icon;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * What each board shows. Rows can be moved, removed or added freely: the panels have no fixed slots, there are just
 * {@value #ROWS} rows to fill.
 */
public final class SidebarBoards {
    public static final int ROWS = 15;
    static final String STORE = "store.mmo.com";

    private static final TextColor WHITE = NamedTextColor.WHITE;
    private static final TextColor GOLD = TextColor.color(0xFFD35C);
    private static final TextColor PINK = TextColor.color(0xFF9DEE);
    private static final TextColor CYAN = TextColor.color(0x8DF2F5);
    private static final TextColor GREEN = TextColor.color(0x9BEF7A);
    private static final TextColor RED = TextColor.color(0xFF7B74);
    private static final TextColor HEALTH = TextColor.color(0xFF5A60);
    private static final TextColor MANA = TextColor.color(0x5AB0FF);

    private SidebarBoards() {}

    public record Board(SidebarTheme theme, List<Component> rows) {
        public Component title() {
            return SidebarRow.panel(theme);
        }
    }

    /** The numbers every board can use. */
    public record Vitals(double health, double maxHealth, int mana, int maxMana) {}

    public record Hub(String profile, int level, double xp, double xpNeeded, Vitals vitals, int units, int premium,
                      int essence, int bits, int online, long playtimeMillis) {}

    public record Island(SidebarTheme theme, String name, int level, String role, long value, int tokens, int here,
                         int limit, int size, int redstone, int growthLevel, boolean visitorsOpen, Vitals vitals, int units) {}

    /** One extra line on a skill board. */
    public record Stat(Icon icon, String name, String value) {
        public static Stat of(String icon, String name, String value) {
            return new Stat(Icon.valueOf(icon), name, value);
        }
    }

    public record Skill(SidebarTheme theme, int level, double xp, double xpNeeded, String firstHeading, List<Stat> first,
                        String secondHeading, List<Stat> second, double gained, long runMillis) {}

    public record Fight(boolean boss, String target, int level, String rank, double health, double maxHealth, Vitals vitals,
                        int attack, int magic, double critChance, double critDamage, int armor, double dealt, long fightMillis) {}

    public static Board hub(Hub v) {
        SidebarTheme t = SidebarTheme.HUB;
        List<Component> rows = new ArrayList<>();
        rows.add(titled(Icon.LEVEL, v.profile, "Lv " + v.level, GOLD));
        progress(rows, t, v.xp, v.xpNeeded);
        vitals(rows, v.vitals);
        rows.add(heading(t, "Wallet"));
        rows.add(row(t, Icon.UNITS, "Units", SidebarRow.number(v.units), GOLD));
        rows.add(row(t, Icon.PREMIUM, "Premium", SidebarRow.number(v.premium), PINK));
        rows.add(row(t, Icon.ESSENCE, "Essence", SidebarRow.number(v.essence), CYAN));
        rows.add(row(t, Icon.BITS, "Bits", SidebarRow.number(v.bits), GREEN));
        rows.add(heading(t, "Server"));
        rows.add(row(t, Icon.ONLINE, "Online", SidebarRow.number(v.online), WHITE));
        rows.add(row(t, Icon.CLOCK, "Playtime", duration(v.playtimeMillis), WHITE));
        return finish(t, rows);
    }

    public static Board island(Island v) {
        SidebarTheme t = v.theme;
        List<Component> rows = new ArrayList<>();
        rows.add(titled(Icon.BIOME, v.name, "Lv " + v.level, t.accent));
        rows.add(row(t, Icon.CROWN, "Role", v.role, WHITE));
        rows.add(row(t, Icon.VALUE, "Value", SidebarRow.number(v.value), GOLD));
        rows.add(row(t, Icon.TOKENS, "Tokens", SidebarRow.number(v.tokens), PINK));
        rows.add(heading(t, "Island"));
        rows.add(row(t, Icon.MEMBERS, "Here now", v.here + "/" + v.limit, WHITE));
        rows.add(row(t, Icon.SIZE, "Border", v.size + "\u00d7" + v.size, WHITE));
        rows.add(row(t, Icon.REDSTONE, "Redstone", SidebarRow.number(v.redstone), WHITE));
        rows.add(new SidebarRow().icon(Icon.GROWTH).label("Crop growth", t.label).pips(v.growthLevel, 4, GREEN).build());
        rows.add(row(t, Icon.VISITORS, "Visitors", v.visitorsOpen ? "Open" : "Closed", v.visitorsOpen ? GREEN : RED));
        rows.add(heading(t, "You"));
        rows.add(bar(Icon.HEALTH, v.vitals.health, v.vitals.maxHealth, HEALTH));
        rows.add(row(t, Icon.UNITS, "Units", SidebarRow.number(v.units), GOLD));
        return finish(t, rows);
    }

    public static Board skill(Skill v) {
        SidebarTheme t = v.theme;
        List<Component> rows = new ArrayList<>();
        rows.add(row(t, Icon.LEVEL, "Level", String.valueOf(v.level), GOLD));
        progress(rows, t, v.xp, v.xpNeeded);
        section(rows, t, v.firstHeading, v.first);
        section(rows, t, v.secondHeading, v.second);
        rows.add(heading(t, "This run"));
        rows.add(row(t, Icon.GAIN, "XP gained", "+" + SidebarRow.number(v.gained), GREEN));
        // An hourly rate means little in the first moments.
        String rate = v.runMillis < 30_000 ? "-" : SidebarRow.compact(v.gained * 3_600_000 / v.runMillis);
        rows.add(row(t, Icon.CLOCK, "XP per hour", rate, WHITE));
        return finish(t, rows);
    }

    public static Board fight(Fight v) {
        SidebarTheme t = v.boss ? SidebarTheme.BOSS : SidebarTheme.COMBAT;
        List<Component> rows = new ArrayList<>();
        double share = v.maxHealth <= 0 ? 0 : v.health / v.maxHealth;
        rows.add(new SidebarRow().icon(Icon.SKULL).label(SidebarRow.fit(v.target, SidebarRow.WIDTH - 12), WHITE).build());
        rows.add(new SidebarRow().longBar(share, HEALTH).build());
        String rank = v.level > 0 ? "Lv" + v.level + " " + v.rank : v.rank;
        rows.add(new SidebarRow().start(rank, t.accent)
                .right(ratio(v.health, v.maxHealth, SidebarRow.WIDTH - SidebarRow.width(rank) - 4), WHITE).build());
        rows.add(heading(t, "You"));
        vitals(rows, v.vitals);
        rows.add(row(t, Icon.SWORD, "Attack", SidebarRow.number(v.attack), WHITE));
        rows.add(row(t, Icon.MAGIC, "Magic", SidebarRow.number(v.magic), WHITE));
        rows.add(row(t, Icon.CRIT, "Crit", percent(v.critChance * 100) + " \u00d7" + decimal(v.critDamage), WHITE));
        rows.add(row(t, Icon.DEFENSE, "Armor", SidebarRow.number(v.armor), WHITE));
        rows.add(heading(t, "This fight"));
        rows.add(row(t, Icon.DAMAGE, "Damage", SidebarRow.number(v.dealt), GOLD));
        rows.add(row(t, Icon.SPEED, "Per second", SidebarRow.number(v.dealt * 1000 / Math.max(1000, v.fightMillis)), WHITE));
        return finish(t, rows);
    }

    /** 12%, 7.5% */
    public static String percent(double value) {
        return decimal(value) + "%";
    }

    public static String whole(double value) {
        return SidebarRow.number(value);
    }

    /** At most one decimal, and none when it would be zero. */
    public static String decimal(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    static String duration(long millis) {
        long minutes = Math.max(0, millis) / 60_000;
        if (minutes >= 1440) return minutes / 1440 + "d " + minutes % 1440 / 60 + "h";
        if (minutes >= 60) return minutes / 60 + "h " + minutes % 60 + "m";
        return minutes + "m";
    }

    private static void progress(List<Component> rows, SidebarTheme t, double xp, double needed) {
        boolean max = needed <= 0;
        double share = max ? 1 : Math.min(1, xp / needed);
        rows.add(new SidebarRow().longBar(share, t.bar).build());
        rows.add(new SidebarRow().icon(Icon.XP).label(max ? "Max level" : ratio(xp, needed, 60) + " xp", t.label)
                .right((int) (share * 100) + "%", WHITE).build());
    }

    private static void vitals(List<Component> rows, Vitals v) {
        rows.add(bar(Icon.HEALTH, v.health, v.maxHealth, HEALTH));
        rows.add(bar(Icon.MANA, v.mana, v.maxMana, MANA));
    }

    private static void section(List<Component> rows, SidebarTheme t, String heading, List<Stat> stats) {
        rows.add(heading(t, heading));
        for (Stat stat : stats) rows.add(row(t, stat.icon, stat.name, stat.value, WHITE));
    }

    private static Component titled(Icon icon, String name, String right, TextColor color) {
        String fitted = SidebarRow.fit(name, SidebarRow.WIDTH - 12 - SidebarRow.width(right) - 5);
        return new SidebarRow().icon(icon).label(fitted, WHITE).right(right, color).build();
    }

    private static Component row(SidebarTheme t, Icon icon, String name, String value, TextColor color) {
        String fitted = SidebarRow.fit(value, SidebarRow.WIDTH - 12 - SidebarRow.width(name) - 5);
        return new SidebarRow().icon(icon).label(name, t.label).right(fitted, color).build();
    }

    private static Component heading(SidebarTheme t, String text) {
        return new SidebarRow().heading(text, t.accent).build();
    }

    private static Component bar(Icon icon, double value, double max, TextColor color) {
        return new SidebarRow().icon(icon).shortBar(max <= 0 ? 0 : value / max, color).right(ratio(value, max, 47), WHITE).build();
    }

    /** "84/100", shortened step by step until it fits. Rounds up, so half a point of health is not shown as 0. */
    private static String ratio(double value, double max, int maxWidth) {
        double shown = Math.ceil(value), limit = Math.ceil(max);
        String full = SidebarRow.number(shown) + "/" + SidebarRow.number(limit);
        if (SidebarRow.width(full) <= maxWidth) return full;
        String small = SidebarRow.compact(shown) + "/" + SidebarRow.compact(limit);
        return SidebarRow.width(small) <= maxWidth ? small : SidebarRow.compact(shown);
    }

    /** Pads to a full board with the store address on the last row. */
    private static Board finish(SidebarTheme t, List<Component> rows) {
        if (rows.size() > ROWS - 1) throw new IllegalStateException(t + " has " + rows.size() + " rows, " + (ROWS - 1) + " fit");
        while (rows.size() < ROWS - 1) rows.add(SidebarRow.empty());
        rows.add(new SidebarRow().centre(STORE, t.accent).build());
        return new Board(t, List.copyOf(rows));
    }
}
