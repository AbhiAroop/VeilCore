package com.server.display.sidebar;

import java.text.Normalizer;
import java.util.Locale;

import com.server.display.sidebar.SidebarGlyphs.Icon;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Builds one sidebar line out of font glyphs placed at exact pixel positions.
 *
 * <p>The client draws its own dark box behind the sidebar, as wide as the widest line plus four pixels. Every line here
 * ends with spacing that brings its total width to {@value #LINE_ADVANCE}, so that box is empty and only our panel shows.
 * It also pins the start of each line to the right edge of the screen, whatever the line contains.
 */
final class SidebarRow {
    static final Key FONT = Key.key("veilcore", "sidebar");
    static final int LINE_ADVANCE = -4;
    static final int WIDTH = SidebarGlyphs.CONTENT_WIDTH;

    /** One pixel is left free between the panel and the edge of the screen. */
    private static final int CANVAS_X = -SidebarGlyphs.CANVAS_WIDTH - 2;

    private final TextComponent.Builder line = Component.text().font(FONT);
    private final StringBuilder run = new StringBuilder();
    private TextColor color = NamedTextColor.WHITE;
    private int cursor;

    /** The panel itself. It goes in the objective title, which the client draws before the lines. */
    static Component panel(SidebarTheme theme) {
        return new SidebarRow().canvas(0).glyph(theme.panel.glyph, SidebarGlyphs.Panel.ADVANCE, NamedTextColor.WHITE).build();
    }

    /** One frame of the light sweep across the title. It takes no width, so it can go in front of any line. */
    static Component glint(SidebarTheme theme, int frame) {
        SidebarRow row = new SidebarRow().canvas(theme.panel.glintX)
                .glyph((char) (theme.panel.glint + frame), theme.panel.glintAdvance, NamedTextColor.WHITE);
        row.move(-row.cursor);
        row.flush();
        return row.line.build();
    }

    static Component empty() {
        return new SidebarRow().build();
    }

    SidebarRow icon(Icon icon) {
        return at(0).glyph(icon.glyph, SidebarGlyphs.ICON_ADVANCE, NamedTextColor.WHITE);
    }

    /** Text from the left edge, for rows without an icon. */
    SidebarRow start(String text, TextColor color) {
        return at(0).text(text, color);
    }

    /** Text after the icon. */
    SidebarRow label(String text, TextColor color) {
        return at(12).text(text, color);
    }

    /** Text that ends at the right edge. */
    SidebarRow right(String text, TextColor color) {
        return at(WIDTH - width(text)).text(text, color);
    }

    SidebarRow centre(String text, TextColor color) {
        return at((WIDTH - width(text)) / 2).text(text, color);
    }

    SidebarRow longBar(double progress, TextColor color) {
        int step = step(progress, SidebarGlyphs.BAR_LONG_STEPS);
        return at(0).glyph((char) (SidebarGlyphs.BAR_LONG + step), SidebarGlyphs.BAR_LONG_ADVANCE, color);
    }

    SidebarRow shortBar(double progress, TextColor color) {
        int step = step(progress, SidebarGlyphs.BAR_SHORT_STEPS);
        return at(11).glyph((char) (SidebarGlyphs.BAR_SHORT + step), SidebarGlyphs.BAR_SHORT_ADVANCE, color);
    }

    /** Small level dots, right aligned. */
    SidebarRow pips(int filled, int total, TextColor color) {
        at(WIDTH + 1 - total * SidebarGlyphs.PIP_ADVANCE);
        for (int i = 0; i < total; i++) {
            glyph(i < filled ? SidebarGlyphs.PIP_ON : SidebarGlyphs.PIP_OFF, SidebarGlyphs.PIP_ADVANCE, i < filled ? color : NamedTextColor.WHITE);
        }
        return this;
    }

    /** Heading with a line that fades out behind it. */
    SidebarRow heading(String text, TextColor color) {
        at(0).glyph(SidebarGlyphs.ORNAMENT, SidebarGlyphs.ORNAMENT_ADVANCE, color).move(2).text(text, color).move(3);
        int free = WIDTH - (cursor - CANVAS_X - SidebarGlyphs.CONTENT_X);
        for (int i = SidebarGlyphs.RULE_WIDTHS.length - 1; i >= 0; i--) {
            int length = SidebarGlyphs.RULE_WIDTHS[i];
            if (length <= free) return glyph((char) (SidebarGlyphs.RULE + i), length + 1, color);
        }
        return this;
    }

    SidebarRow text(String text, TextColor color) {
        use(color);
        for (char c : text.toCharArray()) {
            int advance = SidebarGlyphs.advance(c);
            if (advance < 0) continue;
            run.append(c);
            cursor += advance;
        }
        return this;
    }

    Component build() {
        move(LINE_ADVANCE - cursor);
        flush();
        return line.build();
    }

    static int width(String text) {
        int width = 0;
        for (char c : text.toCharArray()) width += Math.max(0, SidebarGlyphs.advance(c));
        return Math.max(0, width - 1);
    }

    /** Turns player-written text into something the font can show, shortened to the given width. */
    static String fit(String text, int maxWidth) {
        String plain = Normalizer.normalize(text.replaceAll("(?i)§[0-9a-fk-orx]", ""), Normalizer.Form.NFD);
        StringBuilder known = new StringBuilder();
        for (char c : plain.toCharArray()) if (SidebarGlyphs.advance(c) > 0) known.append(c);
        String result = known.toString().strip();
        if (width(result) <= maxWidth) return result;
        while (!result.isEmpty() && width(result + "\u2026") > maxWidth) result = result.substring(0, result.length() - 1).stripTrailing();
        return result + "\u2026";
    }

    /** 12,480 below a million, then 1.2M and 3.4B. Rounds down, so a balance never looks bigger than it is. */
    static String number(double value) {
        long whole = (long) Math.floor(value);
        if (whole >= 1_000_000_000) return String.format(Locale.ROOT, "%.1fB", Math.floor(whole / 1e8) / 10);
        if (whole >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", Math.floor(whole / 1e5) / 10);
        return String.format(Locale.ROOT, "%,d", whole);
    }

    /** Same, but already short from one thousand, for places where two numbers share a row. */
    static String compact(double value) {
        long whole = (long) Math.floor(value);
        if (whole < 1_000 || whole >= 1_000_000) return number(whole);
        return String.format(Locale.ROOT, "%.1fK", Math.floor(whole / 1e2) / 10);
    }

    private static int step(double progress, int steps) {
        if (!(progress > 0)) return 0;
        // Only a finished bar looks full, and a started one never looks empty.
        return progress >= 1 ? steps : Math.clamp((int) (progress * steps), 1, steps - 1);
    }

    private SidebarRow canvas(int x) {
        return move(CANVAS_X + x - cursor);
    }

    private SidebarRow at(int x) {
        return canvas(SidebarGlyphs.CONTENT_X + x);
    }

    private SidebarRow glyph(char glyph, int advance, TextColor color) {
        use(color);
        run.append(glyph);
        cursor += advance;
        return this;
    }

    private SidebarRow move(int pixels) {
        String set = pixels < 0 ? SidebarGlyphs.BACK : SidebarGlyphs.FORWARD;
        int left = Math.abs(pixels);
        for (int i = set.length() - 1; i >= 0; i--) {
            for (int size = 1 << i; left >= size; left -= size) run.append(set.charAt(i));
        }
        cursor += pixels;
        return this;
    }

    private void use(TextColor next) {
        if (next.equals(color)) return;
        flush();
        color = next;
    }

    private void flush() {
        if (run.isEmpty()) return;
        line.append(Component.text(run.toString(), color));
        run.setLength(0);
    }
}
