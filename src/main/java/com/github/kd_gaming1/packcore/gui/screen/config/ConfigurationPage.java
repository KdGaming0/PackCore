package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.configpack.ConfigPackEntry;
import com.github.kd_gaming1.packcore.configpack.ConfigPackScanner;
import com.github.kd_gaming1.packcore.gui.component.ConfigPackCard;
import com.github.kd_gaming1.packcore.gui.component.ConfigSwitchOverlay;
import com.github.kd_gaming1.packcore.gui.component.FileTreeBuilder;
import com.github.kd_gaming1.packcore.gui.component.FileTreeComponent;
import com.github.kd_gaming1.packcore.gui.component.FileTreeNode;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class ConfigurationPage extends BaseConfigPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ConfigurationPage");

    private static final int PADDING = 12;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 112;
    private static final int BUTTON_GAP = 8;
    private static final int LABEL_GAP = 6;
    private static final int SUB_TAB_HEIGHT = 20;

    private ConfigPackEntry selectedPreset;
    private EmptyComponent leftPanel;
    private EmptyComponent rightPanel;
    private ConfigSwitchOverlay switchOverlay;
    private int leftWidth;
    private int rightWidth;
    private double listScrollAmount = 0;

    private enum PresetsSource { OFFICIAL, MY_EXPORTS }
    private PresetsSource presetsSource = PresetsSource.OFFICIAL;

    private List<ConfigPackEntry> cachedPacks = null;
    private PresetsSource cachedPacksSource = null;

    public ConfigurationPage(int width, int height) {
        super(width, height);
    }

    @Override
    public void onEnter() {
        this.clear();
        cachedPacks = null;
        cachedPacksSource = null;

        leftWidth = (int) (getWidth() * 0.44f);
        rightWidth = getWidth() - leftWidth - 1;
        int panelHeight = getHeight();

        autoSelectDefaultPreset();

        leftPanel = new EmptyComponent(0, 0, leftWidth, panelHeight);
        rightPanel = new EmptyComponent(leftWidth + 1, 0, rightWidth, panelHeight);

        buildPresetListPanel();
        buildDetailsPanel();

        this.addComponent(leftPanel);
        this.addComponent(createPanelDivider(leftWidth, panelHeight));
        this.addComponent(rightPanel);

        switchOverlay = new ConfigSwitchOverlay(getWidth(), getHeight());
        this.addComponent(switchOverlay);
    }

    private void autoSelectDefaultPreset() {
        List<ConfigPackEntry> packs = getScannedPacks();
        if (packs.isEmpty()) {
            selectedPreset = null;
            return;
        }
        if (selectedPreset != null) {
            Path existing = selectedPreset.zipPath();
            for (ConfigPackEntry pack : packs) {
                if (pack.zipPath().equals(existing)) {
                    selectedPreset = pack;
                    return;
                }
            }
        }
        String appliedFile = PackCoreConfig.lastAppliedPackFile;
        if (appliedFile != null && !appliedFile.isBlank()) {
            for (ConfigPackEntry pack : packs) {
                if (appliedFile.equals(pack.zipPath().getFileName().toString())) {
                    selectedPreset = pack;
                    return;
                }
            }
        }
        selectedPreset = packs.getFirst();
    }

    private static AbstractComponent createPanelDivider(int x, int height) {
        return new AbstractComponent(x, 0, 1, height) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                graphics.fill(getTotalX(), getTotalY(), getTotalX() + 1, getTotalY() + getHeight(), GuiColors.PANEL_DIVIDER);
            }
        };
    }

    private void buildPresetListPanel() {
        leftPanel.clear();

        var font = Minecraft.getInstance().font;
        int innerWidth = leftWidth - PADDING * 2;

        // Segmented sub-tab toggle: Official | My Exports
        leftPanel.addComponent(new AbstractComponent(PADDING, PADDING, innerWidth, SUB_TAB_HEIGHT) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int bx = getTotalX(), by = getTotalY(), bw = getWidth(), bh = getHeight();
                GuiHelper.fillChamfered(graphics, bx, by, bw, bh, GuiColors.SURFACE_SUBTLE);
                for (int i = 0; i < 2; i++) {
                    int tabLeft = bx + (i * bw) / 2;
                    int tabRight = bx + ((i + 1) * bw) / 2;
                    int tw = tabRight - tabLeft;
                    boolean active = (i == 0) == (presetsSource == PresetsSource.OFFICIAL);
                    boolean hovered = !active && mx >= tabLeft && mx < tabRight && my >= by && my < by + bh;
                    if (active) {
                        graphics.fill(tabLeft, by, tabRight, by + bh, GuiColors.NAV_ACTIVE_BG);
                        graphics.fill(tabLeft, by + bh - 2, tabRight, by + bh, GuiColors.ACCENT);
                    } else if (hovered) {
                        graphics.fill(tabLeft, by, tabRight, by + bh, GuiColors.NAV_HOVER_BG);
                    }
                    String label = i == 0
                            ? Component.translatable("gui.packcore.config.source.official").getString()
                            : Component.translatable("gui.packcore.config.source.my_exports").getString();
                    int color = active ? GuiColors.TEXT_PRIMARY : GuiColors.TEXT_SECONDARY;
                    //? if >=26.1 {
                    graphics.text(font, label, tabLeft + (tw - font.width(label)) / 2,
                            by + (bh - font.lineHeight) / 2, color, false);
                    //?} else {
                    /*graphics.drawString(font, label, tabLeft + (tw - font.width(label)) / 2,
                            by + (bh - font.lineHeight) / 2, color, false);
                     *///?}
                }
            }
        });

        for (int i = 0; i < 2; i++) {
            final PresetsSource src = (i == 0) ? PresetsSource.OFFICIAL : PresetsSource.MY_EXPORTS;
            int tabLeft = PADDING + (i * innerWidth) / 2;
            int tabRight = PADDING + ((i + 1) * innerWidth) / 2;
            leftPanel.addWidget(new ButtonWidget(tabLeft, PADDING, tabRight - tabLeft, SUB_TAB_HEIGHT,
                    Component.empty(), b -> {
                if (presetsSource != src) {
                    presetsSource = src;
                    selectedPreset = null;
                    listScrollAmount = 0;
                    cachedPacks = null;
                    cachedPacksSource = null;
                    autoSelectDefaultPreset();
                    buildPresetListPanel();
                    buildDetailsPanel();
                    leftPanel.updateParentPosition(leftPanel.getParentX(), leftPanel.getParentY(), getWidth(), getHeight());
                    rightPanel.updateParentPosition(rightPanel.getParentX(), rightPanel.getParentY(), getWidth(), getHeight());
                }
            }) {
                //? if >=26.1 {
                @Override protected void extractContents(@NonNull GuiGraphicsExtractor graphics, int mx, int my, float pt) {}
                //?} else {
                /*@Override protected void extractContents(@NonNull GuiGraphicsExtractor graphics, int mx, int my, float pt) {}
                 *///?}
            });
        }

        int listY = PADDING + SUB_TAB_HEIGHT + LABEL_GAP + 2;
        int listHeight = getHeight() - listY - PADDING;

        List<ConfigPackEntry> packs = getScannedPacks();

        ScrollContainerWidget scroll = new ScrollContainerWidget(innerWidth, listHeight);
        EmptyComponent scrollWrapper = new EmptyComponent(PADDING, listY, innerWidth, listHeight);
        EmptyComponent container = new EmptyComponent(0, 0, Math.max(40, innerWidth - 8), 0);

        int y = 0;
        if (packs.isEmpty()) {
            String emptyKey = presetsSource == PresetsSource.OFFICIAL
                    ? "gui.packcore.config.empty.official"
                    : "gui.packcore.config.empty.my_exports";
            String hintKey = presetsSource == PresetsSource.OFFICIAL
                    ? "gui.packcore.config.empty.official.hint"
                    : "gui.packcore.config.empty.my_exports.hint";
            container.addComponent(new TextComponent(0, 4, Component.translatable(emptyKey), GuiColors.NAME_DEFAULT));
            container.addComponent(new MultiLineTextComponent(0, 4 + font.lineHeight + 4, Math.max(40, container.getWidth()),
                    Component.translatable(hintKey), GuiColors.TEXT_HINT));
            y = font.lineHeight * 3 + 12;
        } else {
            String activeBadge = Component.translatable("gui.packcore.config.badge.active").getString();
            String appliedFile = PackCoreConfig.lastAppliedPackFile;
            int cardW = Math.max(40, innerWidth - 10);
            for (ConfigPackEntry pack : packs) {
                boolean isSelected = selectedPreset != null && selectedPreset.zipPath().equals(pack.zipPath());
                boolean isApplied = appliedFile != null && !appliedFile.isBlank()
                        && appliedFile.equals(pack.zipPath().getFileName().toString());
                ConfigPackCard card = new ConfigPackCard(
                        0, y, cardW, pack,
                        isSelected, isApplied, isApplied ? activeBadge : null,
                        clicked -> {
                            listScrollAmount = scroll.scrollAmount();
                            selectedPreset = clicked;
                            buildPresetListPanel();
                            buildDetailsPanel();
                            leftPanel.updateParentPosition(
                                    leftPanel.getParentX(), leftPanel.getParentY(),
                                    getWidth(), getHeight());
                            rightPanel.updateParentPosition(
                                    rightPanel.getParentX(), rightPanel.getParentY(),
                                    getWidth(), getHeight());
                        }
                );
                container.addComponent(card);
                y += card.getHeight() + 6;
            }
        }

        container.setHeight(y);
        scroll.addComponent(container);
        scroll.setScrollAmount(listScrollAmount);
        scrollWrapper.addWidget(scroll);
        leftPanel.addComponent(scrollWrapper);
    }

    private void buildDetailsPanel() {
        rightPanel.clear();
        var font = Minecraft.getInstance().font;
        int lh = font.lineHeight;
        int innerWidth = rightWidth - PADDING * 2;
        int currentY = PADDING;

        if (selectedPreset == null) {
            rightPanel.addComponent(new TextComponent(PADDING, currentY,
                    Component.translatable("gui.packcore.config.files.heading"), GuiColors.TEXT_PRIMARY));
            rightPanel.addComponent(new MultiLineTextComponent(PADDING, currentY + lh + LABEL_GAP, Math.max(40, innerWidth),
                    Component.translatable("gui.packcore.config.files.hint"), GuiColors.TEXT_HINT));
            return;
        }

        // Preset summary card at top
        JsonObject cfg = selectedPreset.config();
        String name = cfg.has("name") ? cfg.get("name").getAsString() : selectedPreset.zipPath().getFileName().toString();
        String author = cfg.has("author") ? cfg.get("author").getAsString() : "Unknown";
        String version = cfg.has("version") ? "v" + cfg.get("version").getAsString() : "";
        String resText = (cfg.has("targetWidth") && cfg.has("targetHeight"))
                ? cfg.get("targetWidth").getAsInt() + "×" + cfg.get("targetHeight").getAsInt()
                + (cfg.has("guiScale") ? " · Scale " + cfg.get("guiScale").getAsString() : "")
                : "";
        String metaLine = author + (version.isEmpty() ? "" : " · " + version) + (resText.isEmpty() ? "" : " · " + resText);
        String desc = (cfg.has("description") && !cfg.get("description").isJsonNull())
                ? cfg.get("description").getAsString().trim()
                : "";

        int summaryPad = 8;
        int summaryH = summaryPad * 2 + lh * 2 + 3 + (desc.isEmpty() ? 0 : lh + 3);
        int summaryY = currentY;
        rightPanel.addComponent(new AbstractComponent(PADDING, summaryY, innerWidth, summaryH) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth(), h = getHeight();
                GuiHelper.drawCard(graphics, x, y, w, h, GuiColors.SURFACE_CARD, GuiColors.BORDER_IDLE);
                int maxW = Math.max(20, w - summaryPad * 2);
                int ty = y + summaryPad;
                //? if >=26.1 {
                graphics.text(font, font.plainSubstrByWidth(name, maxW), x + summaryPad, ty, GuiColors.TEXT_PRIMARY, false);
                ty += lh + 3;
                graphics.text(font, font.plainSubstrByWidth(metaLine, maxW), x + summaryPad, ty, GuiColors.TEXT_SECONDARY, false);
                if (!desc.isEmpty()) {
                    ty += lh + 3;
                    graphics.text(font, font.plainSubstrByWidth(desc, maxW), x + summaryPad, ty, GuiColors.TEXT_HINT, false);
                }
                //?} else {
                /*graphics.drawString(font, font.plainSubstrByWidth(name, maxW), x + summaryPad, ty, GuiColors.TEXT_PRIMARY, false);
                ty += lh + 3;
                graphics.drawString(font, font.plainSubstrByWidth(metaLine, maxW), x + summaryPad, ty, GuiColors.TEXT_SECONDARY, false);
                if (!desc.isEmpty()) {
                    ty += lh + 3;
                    graphics.drawString(font, font.plainSubstrByWidth(desc, maxW), x + summaryPad, ty, GuiColors.TEXT_HINT, false);
                }
                *///?}
            }
        });
        currentY += summaryH + 10;

        int buttonsY = rightPanel.getHeight() - PADDING - BUTTON_HEIGHT;
        int treeHeaderY = currentY;
        currentY += lh + 5;
        int treeHeight = Math.max(40, buttonsY - currentY - 10);

        FileTreeNode treeRoot;
        try {
            treeRoot = FileTreeBuilder.fromZip(selectedPreset.zipPath());
        } catch (IOException e) {
            LOGGER.error("Failed to read zip for file tree: {}", e.getMessage());
            rightPanel.addComponent(new TextComponent(PADDING, currentY,
                    Component.literal("Error reading preset."), GuiColors.ERROR));
            return;
        }

        FileTreeComponent fileTree = new FileTreeComponent(PADDING + 4, currentY + 4, innerWidth - 8, Math.max(20, treeHeight - 8), treeRoot);

        // Header row: "Included Files" + live selection count on the right
        rightPanel.addComponent(new AbstractComponent(PADDING, treeHeaderY, innerWidth, lh) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth();
                String heading = Component.translatable("gui.packcore.config.files.heading").getString();
                int selectedCount = fileTree.getSelectedPaths().size();
                int totalCount = fileTree.getTotalFileCount();
                String status = selectedCount > 0
                        ? Component.translatable("gui.packcore.config.files.selected_count", selectedCount, totalCount).getString()
                        : Component.translatable("gui.packcore.config.files.total_count", totalCount).getString();
                //? if >=26.1 {
                graphics.text(font, heading, x, y, GuiColors.NAME_DEFAULT, false);
                graphics.text(font, status, x + w - font.width(status), y,
                        selectedCount > 0 ? GuiColors.ACCENT : GuiColors.TEXT_HINT, false);
                //?} else {
                /*graphics.drawString(font, heading, x, y, GuiColors.NAME_DEFAULT, false);
                graphics.drawString(font, status, x + w - font.width(status), y,
                        selectedCount > 0 ? GuiColors.ACCENT : GuiColors.TEXT_HINT, false);
                *///?}
            }
        });

        // Subtle recessed backdrop behind the file tree
        int treeBoxY = currentY;
        rightPanel.addComponent(new AbstractComponent(PADDING, treeBoxY, innerWidth, treeHeight) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth(), h = getHeight();
                GuiHelper.fillChamfered(graphics, x, y, w, h, GuiColors.SURFACE_SUBTLE);
                GuiHelper.drawChamferedBorder(graphics, x, y, w, h, GuiColors.BORDER_IDLE);
            }
        });
        rightPanel.addComponent(fileTree);

        int btnW = Math.min(BUTTON_WIDTH, Math.max(76, (innerWidth - BUTTON_GAP) / 2));
        int totalBtnWidth = btnW * 2 + BUTTON_GAP;
        int buttonsStartX = PADDING + (innerWidth - totalBtnWidth) / 2;

        CustomButtonWidget applySelectedBtn = new CustomButtonWidget(
                buttonsStartX, buttonsY, btnW, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.config.button.apply_selected"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> openApplyConfirmation(fileTree.getSelectedPaths()));
        applySelectedBtn.active = false;
        applySelectedBtn.setTooltip(Tooltip.create(
                Component.translatable("gui.packcore.config.tooltip.apply_selected")));

        CustomButtonWidget applyAllBtn = new CustomButtonWidget(
                buttonsStartX + btnW + BUTTON_GAP, buttonsY, btnW, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.config.button.apply_all"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> openApplyConfirmation(List.of()));
        applyAllBtn.setTooltip(Tooltip.create(
                Component.translatable("gui.packcore.config.tooltip.apply_all")));

        fileTree.setOnSelectionChanged(() ->
                applySelectedBtn.active = !fileTree.getSelectedPaths().isEmpty());

        rightPanel.addWidget(applySelectedBtn);
        rightPanel.addWidget(applyAllBtn);
    }

    private void openApplyConfirmation(List<String> selectedPaths) {
        if (selectedPreset == null || switchOverlay == null) return;
        ConfigPackEntry currentEntry = findCurrentAppliedPack();
        switchOverlay.show(currentEntry, selectedPreset, selectedPaths);
    }

    private ConfigPackEntry findCurrentAppliedPack() {
        String appliedFile = PackCoreConfig.lastAppliedPackFile;
        if (appliedFile == null || appliedFile.isBlank()) return null;
        for (ConfigPackEntry pack : getScannedPacks()) {
            if (appliedFile.equals(pack.zipPath().getFileName().toString())) {
                return pack;
            }
        }
        return null;
    }

    private List<ConfigPackEntry> getScannedPacks() {
        if (cachedPacks == null || cachedPacksSource != presetsSource) {
            cachedPacks = scanPacks();
            cachedPacksSource = presetsSource;
        }
        return cachedPacks;
    }

    private List<ConfigPackEntry> scanPacks() {
        Path dir = presetsSource == PresetsSource.OFFICIAL
                ? PackCore.PACKCORE_DIR.resolve("configs")
                : PackCore.PACKCORE_DIR.resolve("user_configs");
        try {
            return new ConfigPackScanner().scanFolder(dir);
        } catch (IOException e) {
            LOGGER.error("Failed to scan packs: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public boolean isOverlayVisible() {
        return switchOverlay != null && switchOverlay.isVisible();
    }

    @Override
    public void handleEsc() {
        if (switchOverlay != null && switchOverlay.isVisible()) {
            switchOverlay.setVisible(false);
        }
    }

    @Override
    public boolean handleOverlayMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return switchOverlay != null && switchOverlay.handleMouseClicked(event, doubleClick);
    }

    @Override
    public boolean handleOverlayMouseReleased(MouseButtonEvent event) {
        return switchOverlay != null && switchOverlay.handleMouseReleased(event);
    }

    @Override
    public boolean handleOverlayMouseDragged(MouseButtonEvent event, double dx, double dy) {
        return switchOverlay != null && switchOverlay.handleMouseDragged(event, dx, dy);
    }

    @Override
    public boolean handleOverlayMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return switchOverlay != null && switchOverlay.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
