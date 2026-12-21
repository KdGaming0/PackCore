package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.sprite.SpriteComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class ConfigScreenHeader extends AbstractComponent {

    private static final int LOGO_SIZE = 20;
    private static final int LOGO_PADDING_X = 10;
    private static final int TAB_START_GAP = 10;
    private static final int TAB_PADDING_X = 10;
    private static final int TAB_GAP = 2;
    private static final int INDICATOR_HEIGHT = 2;

    private static final int CLOSE_BUTTON_SIZE = 16;
    private static final int CLOSE_BUTTON_MARGIN = 9;

    private static final WidgetSprites CLOSE_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/x"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/x"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/xhover")
    );

    private ConfigTab activeTab;
    private final int[] tabStarts;
    private final int[] tabWidths;
    private final int tabsRightEdge;

    public ConfigScreenHeader(int x, int y, int width, int height,
                              ConfigTab activeTab, Consumer<ConfigTab> onTabClick, Runnable onClose) {
        super(x, y, width, height);
        this.activeTab = activeTab;

        int logoY = (height - LOGO_SIZE) / 2;
        addComponent(new SpriteComponent(
                LOGO_PADDING_X, logoY,
                LOGO_SIZE, LOGO_SIZE,
                Identifier.fromNamespaceAndPath(MOD_ID, "assets/sbe_logo")
        ));

        var font = Minecraft.getInstance().font;
        ConfigTab[] tabs = ConfigTab.ordered();
        this.tabStarts = new int[tabs.length];
        this.tabWidths = new int[tabs.length];

        int cursorX = LOGO_PADDING_X + LOGO_SIZE + TAB_START_GAP;
        for (int i = 0; i < tabs.length; i++) {
            ConfigTab tab = tabs[i];
            int tabW = font.width(tab.label().getString()) + TAB_PADDING_X * 2;
            tabStarts[i] = cursorX;
            tabWidths[i] = tabW;

            ButtonWidget btn = new ButtonWidget(cursorX, 0, tabW, height, tab.label(), b -> onTabClick.accept(tab)) {
                //? if >=26.1 {
                @Override
                public void extractContents(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
                //?} else {
                /*@Override
                protected void extractContents(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
                *///?}
            };
            addWidget(btn);
            cursorX += tabW + TAB_GAP;
        }
        this.tabsRightEdge = cursorX;

        int closeBtnX = width - CLOSE_BUTTON_SIZE - CLOSE_BUTTON_MARGIN;
        int closeBtnY = (height - CLOSE_BUTTON_SIZE) / 2;
        addWidget(new CustomButtonWidget(
                closeBtnX, closeBtnY,
                CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.empty(),
                CLOSE_SPRITES,
                b -> onClose.run()
        ));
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

        // Top bar fill + subtle top bevel & bottom hairline divider
        graphics.fill(x, y, x + w, y + h, GuiColors.WINDOW_HEADER);
        graphics.fill(x, y, x + w, y + 1, GuiColors.WINDOW_BEVEL_TOP);
        graphics.fill(x, y + h - 1, x + w, y + h, GuiColors.NAV_SEPARATOR);

        var font = Minecraft.getInstance().font;
        ConfigTab[] tabs = ConfigTab.ordered();

        for (int i = 0; i < tabs.length; i++) {
            ConfigTab tab = tabs[i];
            int tabLeft = x + tabStarts[i];
            int tabW = tabWidths[i];
            int tabRight = tabLeft + tabW;
            boolean active = tab == activeTab;
            boolean hovered = !active && mouseX >= tabLeft && mouseX < tabRight && mouseY >= y && mouseY < y + h;

            if (active) {
                graphics.fill(tabLeft, y, tabRight, y + h - 1, GuiColors.NAV_ACTIVE_BG);
                graphics.fill(tabLeft, y + h - INDICATOR_HEIGHT, tabRight, y + h, GuiColors.ACCENT);
            } else if (hovered) {
                graphics.fill(tabLeft, y, tabRight, y + h - 1, GuiColors.NAV_HOVER_BG);
            }

            String label = tab.label().getString();
            int labelX = tabLeft + (tabW - font.width(label)) / 2;
            int labelY = y + (h - font.lineHeight) / 2;
            //? if >=26.1 {
            graphics.text(font, label, labelX, labelY, active ? GuiColors.TEXT_PRIMARY : GuiColors.TEXT_SECONDARY, false);
            //?} else {
            /*graphics.drawString(font, label, labelX, labelY, active ? GuiColors.TEXT_PRIMARY : GuiColors.TEXT_SECONDARY, false);
             *///?}
        }

        // Right-aligned compact status pill (only rendered when enough room remains)
        int closeAreaLeft = x + w - CLOSE_BUTTON_SIZE - CLOSE_BUTTON_MARGIN * 2;
        int availPillW = closeAreaLeft - (x + tabsRightEdge + 12);
        if (availPillW >= 64) {
            String packName = resolvePackName();
            String modpackVer = "v" + ModpackMetadata.getInstance().getModpackVersion();
            String suffix = " · " + modpackVer;
            int pillPadX = 6;
            int maxInnerW = availPillW - pillPadX * 2;
            int suffixW = font.width(suffix);
            String trimmedPack = font.plainSubstrByWidth(packName, Math.max(20, maxInnerW - suffixW));
            int pillW = font.width(trimmedPack) + suffixW + pillPadX * 2;
            int pillH = font.lineHeight + 6;
            int pillX = closeAreaLeft - pillW;
            int pillY = y + (h - pillH) / 2;

            GuiHelper.fillChamfered(graphics, pillX, pillY, pillW, pillH, GuiColors.SURFACE_SUBTLE);
            int textY = pillY + 3;
            //? if >=26.1 {
            graphics.text(font, trimmedPack, pillX + pillPadX, textY, GuiColors.ACCENT, false);
            graphics.text(font, suffix, pillX + pillPadX + font.width(trimmedPack), textY, GuiColors.TEXT_SECONDARY, false);
            //?} else {
            /*graphics.drawString(font, trimmedPack, pillX + pillPadX, textY, GuiColors.ACCENT, false);
            graphics.drawString(font, suffix, pillX + pillPadX + font.width(trimmedPack), textY, GuiColors.TEXT_SECONDARY, false);
             *///?}
        }
    }

    private static String resolvePackName() {
        String file = PackCoreConfig.lastAppliedPackFile;
        if (file == null || file.isBlank()) return "None";
        String base = file.endsWith(".zip") ? file.substring(0, file.length() - 4) : file;
        return base.replace('_', ' ');
    }
}
