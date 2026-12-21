package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.configpack.ConfigPackEntry;
import com.github.kd_gaming1.packcore.configpack.ConfigPackScanner;
import com.github.kd_gaming1.packcore.gui.component.*;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Config pack selection page.
 */
public class ConfigPackPage extends BaseWizardPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ConfigPackPage");

    private static final Component TITLE = Component.translatable("gui.packcore.wizard.page.config_packs.title");

    private static final int PADDING = 16;
    private static final int COLUMN_GAP = 14;
    private static final int LABEL_GAP = 5;
    private static final int CARD_GAP = 8;
    private static final int SCROLL_BAR_ROOM = 8;
    private static final int DIVIDER_GAP = 10;
    private static final int HINT_GAP = 6;

    private static final int COLOR_LABEL_PRIMARY = GuiColors.NAME_DEFAULT;
    private static final int COLOR_HINT = GuiColors.TEXT_HINT;
    private static final int COLOR_DIVIDER = GuiColors.PANEL_DIVIDER;

    private static final String FALLBACK_MARKDOWN = "**What are Resolution Presets?**\n\n"
            + "SkyBlock mods place HUD elements (maps, trackers, timers, and overlays) at fixed screen coordinates. "
            + "Without matching presets, HUDs can overlap or look too large/small on different monitors.\n\n"
            + "**How auto-selection works**\n\n"
            + "On first launch, PackCore detects your monitor resolution and automatically applies the closest preset "
            + "(**1080p, 1440p, or 4K**) along with a matching GUI scale before Minecraft loads.\n\n"
            + "**When to switch**\n\n"
            + "If you play in a smaller window, switched monitors, or want a different layout, click any preset on the right. "
            + "PackCore will create a safety backup first, close the game, and apply the new preset on your next launch.";
    private static final Path MARKDOWN_PATH = PackCore.PACKCORE_DIR.resolve("markdown").resolve("config_packs.md");

    private ConfigPackEntry activePack;
    private ConfigSwitchOverlay overlay;

    private ScrollContainerWidget leftScroll;
    private ScrollContainerWidget rightScroll;

    public ConfigPackPage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    @Override public Component getTitle() { return TITLE; }
    @Override public boolean validate() { return true; }
    @Override public void onExit() { }

    @Override
    public boolean isOverlayVisible() {
        return overlay != null && overlay.isVisible();
    }

    @Override
    public void handleEsc() {
        if (overlay != null && overlay.isVisible()) {
            overlay.setVisible(false);
            if (leftScroll != null) leftScroll.active = true;
            if (rightScroll != null) rightScroll.active = true;
        }
    }

    @Override
    public boolean handleOverlayMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return overlay != null && overlay.handleMouseClicked(event, doubleClick);
    }

    @Override
    public boolean handleOverlayMouseReleased(MouseButtonEvent event) {
        return overlay != null && overlay.handleMouseReleased(event);
    }

    @Override
    public boolean handleOverlayMouseDragged(MouseButtonEvent event, double dx, double dy) {
        return overlay != null && overlay.handleMouseDragged(event, dx, dy);
    }

    @Override
    public boolean handleOverlayMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return overlay != null && overlay.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onEnter() {
        this.clearComponents();

        int innerWidth = getWidth() - (PADDING * 2);
        int innerHeight = getHeight() - (PADDING * 2);
        int columnWidth = (innerWidth - COLUMN_GAP) / 2;

        List<ConfigPackEntry> packs = scanAvailablePacks();
        this.activePack = findActivePack(packs);

        EmptyComponent leftColumn = new EmptyComponent(PADDING, PADDING, columnWidth, innerHeight);
        EmptyComponent rightColumn = new EmptyComponent(PADDING + columnWidth + COLUMN_GAP, PADDING, columnWidth, innerHeight);

        buildLeftColumn(leftColumn, columnWidth, innerHeight);
        buildRightColumn(rightColumn, columnWidth, innerHeight, packs);

        this.addComponent(leftColumn);
        this.addComponent(rightColumn);

        overlay = new ConfigSwitchOverlay(getWidth(), getHeight());
        overlay.setOnClose(() -> {
            if (leftScroll != null) leftScroll.active = true;
            if (rightScroll != null) rightScroll.active = true;
        });
        this.addComponent(overlay);
    }

    private void buildLeftColumn(EmptyComponent column, int columnWidth, int columnHeight) {
        MarkdownComponent markdownComp = new MarkdownComponent(
                0, 0, columnWidth - SCROLL_BAR_ROOM - (PADDING / 2), GuiHelper.loadMarkdown(MARKDOWN_PATH, FALLBACK_MARKDOWN, LOGGER)
        );
        leftScroll = new ScrollContainerWidget(columnWidth, columnHeight);
        leftScroll.addComponent(markdownComp);

        EmptyComponent scrollWrapper = new EmptyComponent(0, 0, columnWidth, columnHeight);
        scrollWrapper.addWidget(leftScroll);
        column.addComponent(scrollWrapper);
    }

    private void buildRightColumn(EmptyComponent column, int columnWidth, int columnHeight, List<ConfigPackEntry> packs) {
        var font = Minecraft.getInstance().font;
        int lineHeight = font.lineHeight;
        int currentY = 0;

        boolean preserved = "preserved".equals(PackCoreConfig.lastAppliedOverwriteMode);
        ConfigStatusCard statusCard = new ConfigStatusCard(0, currentY, columnWidth, activePack, preserved);
        column.addComponent(statusCard);
        currentY += statusCard.getHeight() + DIVIDER_GAP;

        final int dividerY = currentY;
        column.addComponent(new EmptyComponent(0, dividerY, columnWidth, 1) {
             //? if >=26.1 {
             @Override
             public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
                 graphics.fill(getTotalX(), getTotalY(), getTotalX() + getWidth(), getTotalY() + 1, COLOR_DIVIDER);
             }
             //?} else {
             /*@Override
            public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
                graphics.fill(getTotalX(), getTotalY(), getTotalX() + getWidth(), getTotalY() + 1, COLOR_DIVIDER);
            }
            *///?}
        });
        currentY += 1 + DIVIDER_GAP;

        column.addComponent(new TextComponent(0, currentY,
                Component.translatable("gui.packcore.wizard.card.configs.heading"), COLOR_LABEL_PRIMARY));
        currentY += lineHeight + LABEL_GAP;

        column.addComponent(new TextComponent(0, currentY,
                Component.translatable("gui.packcore.wizard.card.configs.hint"), COLOR_HINT));
        currentY += lineHeight + HINT_GAP;

        int scrollHeight = columnHeight - currentY;
        if (scrollHeight <= 0) return;

        if (packs.isEmpty()) {
            column.addComponent(new TextComponent(0, currentY,
                    Component.literal("No configs found in the configs folder."), COLOR_HINT));
            return;
        }

        rightScroll = new ScrollContainerWidget(columnWidth, scrollHeight);
        EmptyComponent listContainer = new EmptyComponent(0, 0, columnWidth - SCROLL_BAR_ROOM, 0);

        int cardY = 0;
        for (ConfigPackEntry pack : packs) {
            boolean isActivePack = isSamePack(activePack, pack);

            ConfigPackCard card = new ConfigPackCard(
                    0, cardY,
                    columnWidth - SCROLL_BAR_ROOM,
                    pack, isActivePack,
                    "✓ Active",
                    clickedPack -> {
                        if (isSamePack(activePack, clickedPack)) return;
                        overlay.show(activePack, clickedPack);
                        if (leftScroll != null) leftScroll.active = false;
                        if (rightScroll != null) rightScroll.active = false;
                    }
            );

            listContainer.addComponent(card);
            cardY += card.getHeight() + CARD_GAP;
        }

        listContainer.setHeight(cardY);
        rightScroll.addComponent(listContainer);

        EmptyComponent scrollWrapper = new EmptyComponent(0, currentY, columnWidth, scrollHeight);
        scrollWrapper.addWidget(rightScroll);
        column.addComponent(scrollWrapper);
    }

    /** Returns true if both packs are non-null and refer to the same zip file. */
    private static boolean isSamePack(ConfigPackEntry a, ConfigPackEntry b) {
        return a != null && b != null
                && a.zipPath().getFileName().toString().equals(b.zipPath().getFileName().toString());
    }

    private static ConfigPackEntry findActivePack(List<ConfigPackEntry> packs) {
        String appliedFile = PackCoreConfig.lastAppliedPackFile;
        if (appliedFile == null || appliedFile.isBlank()) return null;

        return packs.stream()
                .filter(pack -> pack.zipPath().getFileName().toString().equals(appliedFile))
                .findFirst()
                .orElse(null);
    }

    private static List<ConfigPackEntry> scanAvailablePacks() {
        try {
            return new ConfigPackScanner().scanFolder(PackCore.PACKCORE_DIR.resolve("configs"));
        } catch (IOException e) {
            LOGGER.error("Failed to scan config packs: {}", e.getMessage());
            return List.of();
        }
    }
}
