package com.github.kd_gaming1.packcore.gui.util;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public final class GuiHelper {

    private GuiHelper() {}

    public static void drawBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;
        graphics.fill(x, y, x + width, y + 1, color);
        if (height > 1) {
            graphics.fill(x, y + height - 1, x + width, y + height, color);
        }
        if (height > 2) {
            graphics.fill(x, y + 1, x + 1, y + height - 1, color);
            if (width > 1) {
                graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
            }
        }
    }

    /** Fills a rectangle with 1px pixel-rounded (chamfered) corners. */
    public static void fillChamfered(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        if (width <= 2 || height <= 2) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        graphics.fill(x + 1, y, x + width - 1, y + 1, color);
        graphics.fill(x, y + 1, x + width, y + height - 1, color);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
    }

    /** Draws a 1px border with 1px chamfered corners and no corner alpha double-blending. */
    public static void drawChamferedBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        if (width <= 2 || height <= 2) {
            drawBorder(graphics, x, y, width, height, color);
            return;
        }
        graphics.fill(x + 1, y, x + width - 1, y + 1, color);
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** Draws a soft chamfered card with a subtle top inner bevel highlight and clean border. */
    public static void drawCard(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        fillChamfered(graphics, x, y, width, height, fillColor);
        if (width > 4 && height > 3) {
            graphics.fill(x + 2, y + 1, x + width - 2, y + 2, GuiColors.SURFACE_CARD_BEVEL);
        }
        drawChamferedBorder(graphics, x, y, width, height, borderColor);
    }

    /** Draws a soft 3-layer drop shadow and subtle frame around a floating window. */
    public static void drawWindowShadow(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        fillChamfered(graphics, x - 3, y - 1, width + 6, height + 6, 0x18000000);
        fillChamfered(graphics, x - 2, y, width + 4, height + 4, 0x26000000);
        fillChamfered(graphics, x - 1, y + 1, width + 2, height + 2, 0x38000000);
        drawBorder(graphics, x - 1, y - 1, width + 2, height + 2, GuiColors.WINDOW_BORDER);
    }

    public static final WidgetSprites BLANK_BUTTON_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/blank_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/disabled_blank_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/hover_blank_gray_button")
    );

    public static final WidgetSprites RED_BUTTON_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/blank_red_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/disabled_red_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/hover_red_button")
    );

    public static EmptyComponent scrollWrapped(int x, int y, int width, int height, Consumer<ScrollContainerWidget> configure) {
        ScrollContainerWidget scroll = new ScrollContainerWidget(width, height);
        configure.accept(scroll);
        EmptyComponent wrapper = new EmptyComponent(x, y, width, height);
        wrapper.addWidget(scroll);
        return wrapper;
    }

    public static String loadMarkdown(Path path, String fallback, Logger logger) {
        if (!Files.exists(path)) {
            logger.warn("Markdown file not found: {}", path);
            return fallback;
        }
        try {
            return Files.readString(path);
        } catch (IOException e) {
            logger.error("Failed to read markdown file {}: {}", path.getFileName(), e.getMessage());
            return fallback;
        }
    }
}