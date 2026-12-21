package com.github.kd_gaming1.packcore.gui.wizard;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.sprite.SpriteComponent;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class WizardHeaderComponent extends AbstractComponent {

    private final WizardNavigator navigator;

    private static final Identifier SPRITE_ACTIVE = Identifier.fromNamespaceAndPath("packcore", "wizard/node_active");
    private static final Identifier SPRITE_VISITED = Identifier.fromNamespaceAndPath("packcore", "wizard/node_visited");
    private static final Identifier SPRITE_LOCKED = Identifier.fromNamespaceAndPath("packcore", "wizard/node_locked");

    private static final int COLOR_TRACK_DONE = GuiColors.ACCENT;
    private static final int COLOR_TRACK_AHEAD = 0x33FFFFFF;

    private static final int ACTIVE_NODE_SIZE = 14;
    private static final int SMALL_NODE_SIZE = 10;
    private static final int TRACK_HALF_HEIGHT = 1;
    private static final int HORIZONTAL_PADDING = 20;
    private static final int MAX_TRACK_WIDTH = 520;

    public WizardHeaderComponent(int x, int y, int width, int height, WizardNavigator navigator) {
        super(x, y, width, height);
        this.navigator = navigator;
    }

    /** Called by the navigator when the active page changes. */
    public void onPageChanged() { }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        //?} else {
     /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
    *///?}
        var font = Minecraft.getInstance().font;
        int pageCount = navigator.getPages().size();
        int activeIndex = navigator.getCurrentIndex();

        int originX = getTotalX();
        int originY = getTotalY();
        int w = getWidth();
        int h = getHeight();

        // Header strip background + subtle top bevel & bottom divider
        graphics.fill(originX, originY, originX + w, originY + h, GuiColors.WINDOW_HEADER);
        graphics.fill(originX, originY, originX + w, originY + 1, GuiColors.WINDOW_BEVEL_TOP);
        graphics.fill(originX, originY + h - 1, originX + w, originY + h, GuiColors.PANEL_DIVIDER);

        // Centered page title + right-aligned step counter
        Component title = navigator.getPages().get(activeIndex).getTitle();
        int titleY = originY + 7;
        graphics.centeredText(font, title, originX + w / 2, titleY, GuiColors.TEXT_PRIMARY);

        String stepCounter = (activeIndex + 1) + " / " + pageCount;
        int counterW = font.width(stepCounter);
        //? if >=26.1 {
        graphics.text(font, stepCounter, originX + w - counterW - 14, titleY, GuiColors.TEXT_SECONDARY, false);
        //?} else {
        /*graphics.drawString(font, stepCounter, originX + w - counterW - 14, titleY, GuiColors.TEXT_SECONDARY, false);
        *///?}

        // Progress track & nodes
        int nodeRowY = originY + h - 11;
        if (pageCount <= 1) {
            int centerX = originX + w / 2;
            int halfNode = ACTIVE_NODE_SIZE / 2;
            SpriteComponent node = new SpriteComponent(
                    centerX - originX - halfNode, nodeRowY - originY - halfNode,
                    ACTIVE_NODE_SIZE, ACTIVE_NODE_SIZE, SPRITE_ACTIVE
            );
            node.updateParentPosition(originX, originY, w, h);
            node.extractRenderState(graphics, mouseX, mouseY, partialTick, w, h);
            graphics.centeredText(font, Component.literal("1"), centerX, nodeRowY - font.lineHeight / 2, GuiColors.TEXT_PRIMARY);
            return;
        }

        int trackWidth = Math.min(w - HORIZONTAL_PADDING * 2, MAX_TRACK_WIDTH);
        int spacing = trackWidth / (pageCount - 1);
        int usedWidth = spacing * (pageCount - 1);
        int startX = originX + (w - usedWidth) / 2;

        for (int i = 0; i < pageCount; i++) {
            int nodeCenterX = startX + i * spacing;
            boolean isActive = (i == activeIndex);
            boolean isVisited = (i < activeIndex);

            int nodeSize = isActive ? ACTIVE_NODE_SIZE : SMALL_NODE_SIZE;
            int halfNode = nodeSize / 2;

            if (i > 0) {
                int prevNodeSize = (i - 1 == activeIndex) ? ACTIVE_NODE_SIZE : SMALL_NODE_SIZE;
                int prevNodeCenterX = startX + (i - 1) * spacing;
                int segmentX1 = prevNodeCenterX + prevNodeSize / 2;
                int segmentX2 = nodeCenterX - halfNode;
                int trackColor = (i <= activeIndex) ? COLOR_TRACK_DONE : COLOR_TRACK_AHEAD;
                if (segmentX2 > segmentX1) {
                    graphics.fill(segmentX1, nodeRowY - TRACK_HALF_HEIGHT, segmentX2, nodeRowY + TRACK_HALF_HEIGHT + 1, trackColor);
                }
            }

            Identifier sprite = isActive ? SPRITE_ACTIVE : isVisited ? SPRITE_VISITED : SPRITE_LOCKED;

            SpriteComponent node = new SpriteComponent(
                    nodeCenterX - originX - halfNode, nodeRowY - originY - halfNode,
                    nodeSize, nodeSize, sprite
            );
            node.updateParentPosition(originX, originY, w, h);
            node.extractRenderState(graphics, mouseX, mouseY, partialTick, w, h);

            if (isActive) {
                graphics.centeredText(
                        font,
                        Component.literal(String.valueOf(i + 1)),
                        nodeCenterX,
                        nodeRowY - font.lineHeight / 2 + 1,
                        GuiColors.TEXT_PRIMARY
                );
            }
        }
    }
}