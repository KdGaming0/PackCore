package com.github.kd_gaming1.packcore.gui.wizard;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Main content area of the Welcome Wizard. Swaps pages on navigation. */
public class WizardContentPanel extends AbstractComponent {

    /** Height reserved at the bottom of the content panel for the per-page reopen hint. */
    public static final int HINT_BAR_HEIGHT = 18;

    private final WizardNavigator navigator;
    private int lastRenderedPageIndex = -1;

    public WizardContentPanel(int x, int y, int width, int height, WizardNavigator navigator) {
        super(x, y, width, height);
        this.navigator = navigator;
        swapToCurrentPage();
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        //?} else {
     /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
    *///?}
        int currentIndex = navigator.getCurrentIndex();
        if (currentIndex != lastRenderedPageIndex) {
            lastRenderedPageIndex = currentIndex;
            swapToCurrentPage();
            updateParentPosition(getParentX(), getParentY(), parentWidth, parentHeight);
        }

        int x = getTotalX();
        int y = getTotalY();
        int w = getWidth();
        int h = getHeight();

        graphics.fill(x, y, x + w, y + h, GuiColors.WINDOW_BACKGROUND);

        Component hint = navigator.getCurrentPage().getReopenHint();
        if (hint != null && !hint.getString().isBlank()) {
            var font = Minecraft.getInstance().font;
            String text = font.plainSubstrByWidth(hint.getString(), Math.max(40, w - 24));
            int hintY = y + h - HINT_BAR_HEIGHT + (HINT_BAR_HEIGHT - font.lineHeight) / 2;
            graphics.centeredText(font, text, x + w / 2, hintY, GuiColors.TEXT_HINT);
        }
    }

    private void swapToCurrentPage() {
        clearComponents();
        addComponent(navigator.getCurrentPage());
    }
}