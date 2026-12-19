package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

public class TabNavBar extends AbstractComponent {

    private static final int INDICATOR_HEIGHT = 2;

    private ConfigTab activeTab;

    public TabNavBar(int x, int y, int width, int height, ConfigTab activeTab, Consumer<ConfigTab> onTabClick) {
        super(x, y, width, height);
        this.activeTab = activeTab;
        buildTabWidgets(width, height, onTabClick);
    }

    private void buildTabWidgets(int width, int height, Consumer<ConfigTab> onTabClick) {
        ConfigTab[] tabs = ConfigTab.ordered();

        for (ConfigTab tab : tabs) {
            int tabLeft = (tab.index() * width) / tabs.length;
            int tabRight = ((tab.index() + 1) * width) / tabs.length;
            ButtonWidget btn = new ButtonWidget(tabLeft, 0, tabRight - tabLeft, height, tab.label(), b -> onTabClick.accept(tab)) {
                //? if >=26.1 {
                @Override
                public void extractContents(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
                //?} else {
                /*@Override
                protected void extractContents(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
                *///?}
            };
            this.addWidget(btn);
        }
    }

    public void setActiveTab(ConfigTab tab) {
        this.activeTab = tab;
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        //?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
    *///?}
        int x = getTotalX();
        int y = getTotalY();
        int w = getWidth();
        int h = getHeight();

        var font = Minecraft.getInstance().font;
        ConfigTab[] tabs = ConfigTab.ordered();

        graphics.fill(x, y, x + w, y + h, GuiColors.NAV_BACKGROUND);
        graphics.fill(x, y, x + w, y + 1, GuiColors.NAV_SEPARATOR);

        for (ConfigTab tab : tabs) {
            int tabLeft = x + (tab.index() * w) / tabs.length;
            int tabRight = x + ((tab.index() + 1) * w) / tabs.length;
            int tabWidth = tabRight - tabLeft;
            boolean active = tab == activeTab;
            boolean hovered = mouseX >= tabLeft && mouseX < tabRight && mouseY >= y && mouseY < y + h;

            if (active) {
                graphics.fill(tabLeft, y + 1, tabRight, y + h, GuiColors.NAV_ACTIVE_BG);
                graphics.fill(tabLeft, y + h - INDICATOR_HEIGHT, tabRight, y + h, GuiColors.ACCENT);
            } else if (hovered) {
                graphics.fill(tabLeft, y + 1, tabRight, y + h, GuiColors.NAV_HOVER_BG);
            }

            String label = tab.label().getString();
            int labelX = tabLeft + (tabWidth - font.width(label)) / 2;
            int labelY = y + (h - font.lineHeight) / 2;
            //? if >=26.1 {
            graphics.text(font, label, labelX, labelY, active ? GuiColors.TEXT_PRIMARY : GuiColors.NAME_DEFAULT, false);
            //?} else {
            /*graphics.drawString(font, label, labelX, labelY, active ? GuiColors.TEXT_PRIMARY : GuiColors.NAME_DEFAULT, false);
             *///?}
        }
    }
}