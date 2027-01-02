package com.server.display.sidebar;

import net.kyori.adventure.text.Component;

/** The light that runs across a title now and then. It rides on the first row and takes up no space there. */
public final class SidebarGlint {
    public static final int FRAMES = SidebarGlyphs.Panel.GLINT_FRAMES;

    private SidebarGlint() {}

    public static Component over(SidebarTheme theme, int frame, Component firstRow) {
        return Component.textOfChildren(SidebarRow.glint(theme, frame), firstRow);
    }
}
