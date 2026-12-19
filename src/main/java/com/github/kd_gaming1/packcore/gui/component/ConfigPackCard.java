package com.github.kd_gaming1.packcore.gui.component;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.text.TruncatedTextComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kd_gaming1.packcore.configpack.ConfigPackEntry;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

public class ConfigPackCard extends AbstractComponent {

    private static final int ACCENT_BAR_WIDTH = 3;
    private static final int PADDING_VERTICAL = 8;
    private static final int PADDING_HORIZONTAL = 10;
    private static final int ROW_GAP = 3;
    private static final int BADGE_PADDING = 4;

    private final ConfigPackEntry entry;
    private final boolean isSelected;
    private final boolean isApplied;
    private final boolean clickable;
    private final boolean wizardMode;
    private final String badgeText;
    private final Consumer<ConfigPackEntry> onSelect;

    public ConfigPackCard(int x, int y, int width, ConfigPackEntry entry, boolean isActive, String badgeText, Consumer<ConfigPackEntry> onSelect) {
        this(x, y, width, entry, false, isActive, !isActive, true, badgeText, onSelect);
    }

    public ConfigPackCard(int x, int y, int width, ConfigPackEntry entry, boolean isSelected, boolean isApplied, String badgeText, Consumer<ConfigPackEntry> onSelect) {
        this(x, y, width, entry, isSelected, isApplied, !isSelected, false, badgeText, onSelect);
    }

    private ConfigPackCard(int x, int y, int width, ConfigPackEntry entry, boolean isSelected, boolean isApplied,
                           boolean clickable, boolean wizardMode, String badgeText, Consumer<ConfigPackEntry> onSelect) {
        super(x, y, width, 0);
        this.entry = entry;
        this.isSelected = isSelected;
        this.isApplied = isApplied;
        this.clickable = clickable;
        this.wizardMode = wizardMode;
        this.badgeText = badgeText;
        this.onSelect = onSelect;
        this.build();
    }

    private void build() {
        JsonObject config = entry.config();
        String name = config.has("name") ? config.get("name").getAsString() : entry.zipPath().getFileName().toString();
        String meta = (config.has("author") ? config.get("author").getAsString() : "Unknown")
                + "  ·  v" + (config.has("version") ? config.get("version").getAsString() : "?.?.?");

        var font = Minecraft.getInstance().font;
        int fontHeight = font.lineHeight;
        int textX = ACCENT_BAR_WIDTH + PADDING_HORIZONTAL;
        int badgeReserve = (isApplied && badgeText != null && !badgeText.isBlank())
                ? font.width(badgeText) + BADGE_PADDING * 2 + 8
                : 0;
        int textWidth = Math.max(20, getWidth() - textX - PADDING_HORIZONTAL - badgeReserve);

        addComponent(new TruncatedTextComponent(textX, PADDING_VERTICAL, textWidth, Component.literal(name), GuiColors.TEXT_PRIMARY));

        int metaRowY = PADDING_VERTICAL + fontHeight + ROW_GAP;
        addComponent(new TruncatedTextComponent(textX, metaRowY, textWidth, Component.literal(meta), GuiColors.TEXT_SECONDARY));

        int resolutionRowY = metaRowY + fontHeight + ROW_GAP;
        addComponent(new TruncatedTextComponent(textX, resolutionRowY, textWidth, Component.literal(formatResolution(config)), GuiColors.TEXT_SECONDARY));

        setHeight(resolutionRowY + fontHeight + PADDING_VERTICAL);

        if (clickable && onSelect != null) {
            addWidget(new ButtonWidget(0, 0, getWidth(), getHeight(), Component.empty(), button -> onSelect.accept(entry)) {
                @Override
                protected void extractContents(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
            });
        }
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
    //?} else {
     /*@Override
     public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
    *///?}
        boolean isHovered = clickable
                && mouseX >= getTotalX() && mouseX <= getTotalX() + getWidth()
                && mouseY >= getTotalY() && mouseY <= getTotalY() + getHeight();

        int cardX = getTotalX();
        int cardY = getTotalY();
        int cardWidth = getWidth();
        int cardHeight = getHeight();

        int accentColor = 0;
        int borderColor;
        int backgroundColor;

        if (!wizardMode && isSelected) {
            accentColor = GuiColors.ACCENT;
            borderColor = GuiColors.BORDER_SELECTED;
            backgroundColor = 0x382196F3;
        } else if (isApplied) {
            accentColor = GuiColors.SUCCESS;
            borderColor = isHovered ? GuiColors.BORDER_SELECTED : GuiColors.SUCCESS_BORDER;
            backgroundColor = isHovered ? 0x33142B18 : 0x224CAF50;
        } else {
            borderColor = isHovered ? 0x55FFFFFF : 0x22FFFFFF;
            backgroundColor = isHovered ? GuiColors.ROW_HOVER : GuiColors.SURFACE_CARD;
        }

        graphics.fill(cardX, cardY, cardX + cardWidth, cardY + cardHeight, backgroundColor);
        drawOutline(graphics, cardX, cardY, cardWidth, cardHeight, borderColor);
        if (accentColor != 0) {
            graphics.fill(cardX, cardY, cardX + ACCENT_BAR_WIDTH, cardY + cardHeight, accentColor);
        }

        if (isApplied && badgeText != null && !badgeText.isBlank()) {
            var font = Minecraft.getInstance().font;

            int badgeWidth = font.width(badgeText) + (BADGE_PADDING * 2);
            int badgeHeight = font.lineHeight + BADGE_PADDING;
            int badgeX = cardX + cardWidth - badgeWidth - PADDING_HORIZONTAL;
            int badgeY = cardY + (cardHeight - badgeHeight) / 2;

            graphics.fill(badgeX, badgeY, badgeX + badgeWidth, badgeY + badgeHeight, GuiColors.SUCCESS_BADGE_BG);
            //? if >=26.1 {
            graphics.text(font, badgeText, badgeX + BADGE_PADDING, badgeY + (BADGE_PADDING / 2), GuiColors.SUCCESS, false);
            //?} else {
            /*graphics.drawString(font, badgeText, badgeX + BADGE_PADDING, badgeY + (BADGE_PADDING / 2), GuiColors.SUCCESS, false);
            *///?}
        }
    }

    private void drawOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        GuiHelper.drawBorder(graphics, x, y, width, height, color);
    }

    private String formatResolution(JsonObject config) {
        if (!config.has("targetWidth") || !config.has("targetHeight")) return "Unknown resolution";
        String resolution = config.get("targetWidth").getAsInt() + "×" + config.get("targetHeight").getAsInt();
        return config.has("guiScale") ? resolution + "  ·  GUI Scale: " + config.get("guiScale").getAsString() : resolution;
    }
}