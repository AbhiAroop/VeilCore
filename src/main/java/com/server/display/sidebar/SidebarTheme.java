package com.server.display.sidebar;

import com.server.display.sidebar.SidebarGlyphs.Panel;

import net.kyori.adventure.text.format.TextColor;

/** Panel artwork plus the text colours that go with it. */
public enum SidebarTheme {
    HUB(Panel.HUB, 0xF6CF6A, 0xCDB9EE, 0xB48CFF),
    ISLAND_SKY(Panel.ISLAND_SKY, 0xFFB9DC, 0xC9D8FF, 0xFFD36B),
    ISLAND_OCEAN(Panel.ISLAND_OCEAN, 0xFFD98A, 0xB5EEE8, 0x5FE8E0),
    ISLAND_FOREST(Panel.ISLAND_FOREST, 0xD9F56A, 0xC6E3B8, 0x8FD957),
    MINING(Panel.MINING, 0xFFC45C, 0xBFC8E0, 0xFFB03A),
    EXCAVATING(Panel.EXCAVATING, 0xFFD08A, 0xE8CFAE, 0xF0A050),
    FARMING(Panel.FARMING, 0xFFE066, 0xE2DDB0, 0xA6E63C),
    FISHING(Panel.FISHING, 0x9FE4FF, 0xB9D4F5, 0x4AA8FF),
    COMBAT(Panel.COMBAT, 0xFF9A5A, 0xE6BDBA, 0xF2414C),
    BOSS(Panel.BOSS, 0xFFC45C, 0xE6BDBA, 0xD12F3C);

    final Panel panel;
    /** Section headings. */
    final TextColor accent;
    /** Names on the left of a row. */
    final TextColor label;
    /** Progress bar. */
    final TextColor bar;

    SidebarTheme(Panel panel, int accent, int label, int bar) {
        this.panel = panel;
        this.accent = TextColor.color(accent);
        this.label = TextColor.color(label);
        this.bar = TextColor.color(bar);
    }
}
