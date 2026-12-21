package com.github.kd_gaming1.packcore.gui.util;

/** Design token palette for all GUI components. Edit here to restyle globally. */
public final class GuiColors {

    private GuiColors() {}

    // Accent (soft sky-blue)
    public static final int ACCENT = 0xFF64B5F6;
    public static final int ACCENT_BORDER = 0x6664B5F6;

    // Semantic
    public static final int SUCCESS = 0xFF5CD669;
    public static final int SUCCESS_BORDER = 0x665CD669;
    public static final int SUCCESS_BACKGROUND = 0xCC112615;
    public static final int SUCCESS_BADGE_BG = 0x445CD669;
    public static final int WARNING = 0xFFFFB74D;
    public static final int WARNING_BACKGROUND = 0x33FFB74D;
    public static final int ERROR = 0xFFFF6B6B;

    // Panels & navigation (lighter, warmer translucent slate so welcome_bg breathes through)
    public static final int SCREEN_SCRIM = 0x4C0C1018;
    public static final int WINDOW_BACKGROUND = 0xC81B222C;
    public static final int WINDOW_HEADER = 0xD4141A23;
    public static final int WINDOW_BORDER = 0x30FFFFFF;
    public static final int WINDOW_BEVEL_TOP = 0x22FFFFFF;
    public static final int SURFACE_SUBTLE = 0x18FFFFFF;
    public static final int SURFACE_CARD = 0x20FFFFFF;
    public static final int SURFACE_CARD_BEVEL = 0x14FFFFFF;
    public static final int PANEL_BACKGROUND = 0xB8181F29;
    public static final int PANEL_BACKGROUND_HOVER = 0xCC222C3A;
    public static final int PANEL_BORDER = 0xFFD4A017;
    public static final int PANEL_DIVIDER = 0x22FFFFFF;
    public static final int NAV_BACKGROUND = 0xAA141A23;
    public static final int NAV_ACTIVE_BG = 0x4464B5F6;
    public static final int NAV_HOVER_BG = 0x22FFFFFF;
    public static final int NAV_SEPARATOR = 0x22FFFFFF;

    // Overlays
    public static final int OVERLAY_DIM = 0x99000000;
    public static final int OVERLAY_BACKGROUND = 0xEB181F29;
    public static final int OVERLAY_BORDER = 0x8864B5F6;

    // Rows / cards
    public static final int ROW_BACKGROUND = 0x18FFFFFF;
    public static final int ROW_HOVER = 0x28FFFFFF;
    public static final int ROW_SELECTED = 0x3064B5F6;

    // Borders
    public static final int BORDER_SELECTED = 0xFF64B5F6;
    public static final int BORDER_HOVERED = 0x55FFFFFF;
    public static final int BORDER_IDLE = 0x24FFFFFF;

    // Selection indicator bar
    public static final int INDICATOR_SELECTED = 0xFF64B5F6;

    // Text
    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int TEXT_SECONDARY = 0xFFBCC4CF;
    public static final int TEXT_HINT = 0xFF8C96A5;
    public static final int TEXT_NOTE = 0xFF7B8594;
    public static final int NAME_SELECTED = 0xFF7EC8FF;
    public static final int NAME_DEFAULT = 0xFFE2E6EC;
    public static final int DESCRIPTION = 0xFFBCC4CF;

    // Checkbox
    public static final int CHECKMARK_BOX = 0xFF64B5F6;
    public static final int CHECKMARK_TICK = 0xFFFFFFFF;
}