package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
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
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ImportPage extends BaseConfigPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ImportPage");

    private static final Path IMPORTS_DIR = PackCore.PACKCORE_DIR.resolve("imports");

    private static final int PADDING = 12;
    private static final int BUTTON_HEIGHT = 18;
    private static final int OPEN_BTN_WIDTH = 124;
    private static final int REFRESH_BTN_WIDTH = 66;
    private static final int ACTION_BTN_WIDTH = 112;
    private static final int BUTTON_GAP = 8;
    private static final int LABEL_GAP = 6;

    private ConfigPackEntry selectedImport;
    private EmptyComponent leftPanel;
    private EmptyComponent rightPanel;
    private ConfigSwitchOverlay switchOverlay;
    private int leftWidth;
    private int rightWidth;
    private double listScrollAmount = 0;

    private List<ConfigPackEntry> cachedImports = null;

    public ImportPage(int width, int height) {
        super(width, height);
    }

    @Override
    public void onEnter() {
        this.clear();
        cachedImports = null;

        ensureImportsDirExists();

        leftWidth = (int) (getWidth() * 0.44f);
        rightWidth = getWidth() - leftWidth - 1;

        List<ConfigPackEntry> imports = getImports();
        if (imports.isEmpty()) {
            selectedImport = null;
        } else if (selectedImport == null || imports.stream().noneMatch(e -> e.zipPath().equals(selectedImport.zipPath()))) {
            selectedImport = imports.getFirst();
        }

        leftPanel = new EmptyComponent(0, 0, leftWidth, getHeight());
        rightPanel = new EmptyComponent(leftWidth + 1, 0, rightWidth, getHeight());

        buildImportListPanel();
        buildDetailsPanel();

        this.addComponent(leftPanel);
        this.addComponent(createPanelDivider(leftWidth, getHeight()));
        this.addComponent(rightPanel);

        switchOverlay = new ConfigSwitchOverlay(getWidth(), getHeight());
        this.addComponent(switchOverlay);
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

    private void buildImportListPanel() {
        leftPanel.clear();

        var font = Minecraft.getInstance().font;
        int innerWidth = leftWidth - PADDING * 2;
        int currentY = PADDING;

        leftPanel.addComponent(new TextComponent(PADDING, currentY,
                Component.translatable("gui.packcore.import.list.heading"), GuiColors.TEXT_PRIMARY));
        currentY += font.lineHeight + LABEL_GAP;

        List<ConfigPackEntry> imports = getImports();

        int buttonAreaHeight = BUTTON_HEIGHT + PADDING * 2;
        int listHeight = Math.max(40, getHeight() - currentY - buttonAreaHeight);

        ScrollContainerWidget scroll = new ScrollContainerWidget(innerWidth, listHeight);
        EmptyComponent container = new EmptyComponent(0, 0, Math.max(40, innerWidth - 8), 0);

        int y = 0;
        if (imports.isEmpty()) {
            container.addComponent(new TextComponent(0, 4,
                    Component.translatable("gui.packcore.import.list.empty"), GuiColors.NAME_DEFAULT));
            container.addComponent(new MultiLineTextComponent(0, 4 + font.lineHeight + 4, Math.max(40, container.getWidth()),
                    Component.translatable("gui.packcore.import.list.empty.hint"), GuiColors.TEXT_HINT));
            y = font.lineHeight * 3 + 12;
        } else {
            String activeBadge = Component.translatable("gui.packcore.config.badge.active").getString();
            String appliedFile = PackCoreConfig.lastAppliedPackFile;
            int cardW = Math.max(40, innerWidth - 10);
            for (ConfigPackEntry entry : imports) {
                boolean isSelected = selectedImport != null && selectedImport.zipPath().equals(entry.zipPath());
                boolean isApplied = appliedFile != null && !appliedFile.isBlank()
                        && appliedFile.equals(entry.zipPath().getFileName().toString());
                ConfigPackCard card = new ConfigPackCard(
                        0, y, cardW, entry,
                        isSelected, isApplied, isApplied ? activeBadge : null,
                        clicked -> {
                            listScrollAmount = scroll.scrollAmount();
                            selectedImport = clicked;
                            buildImportListPanel();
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

        EmptyComponent scrollWrapper = new EmptyComponent(PADDING, currentY, innerWidth, listHeight);
        scrollWrapper.addWidget(scroll);
        leftPanel.addComponent(scrollWrapper);

        int refreshW = Math.min(REFRESH_BTN_WIDTH, Math.max(52, innerWidth / 3));
        int openW = Math.min(OPEN_BTN_WIDTH, Math.max(76, innerWidth - refreshW - BUTTON_GAP));
        int totalBtnW = openW + BUTTON_GAP + refreshW;
        int startX = PADDING + (innerWidth - totalBtnW) / 2;
        int btnY = getHeight() - PADDING - BUTTON_HEIGHT;

        leftPanel.addWidget(new CustomButtonWidget(startX, btnY, openW, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.import.button.open_folder"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> openImportsFolder()));

        leftPanel.addWidget(new CustomButtonWidget(startX + openW + BUTTON_GAP, btnY, refreshW, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.import.button.refresh"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> refreshImports()));
    }

    private void buildDetailsPanel() {
        rightPanel.clear();

        var font = Minecraft.getInstance().font;
        int lh = font.lineHeight;
        int innerWidth = rightWidth - PADDING * 2;
        int currentY = PADDING;

        if (selectedImport == null) {
            rightPanel.addComponent(new TextComponent(PADDING, currentY,
                    Component.translatable("gui.packcore.import.files.heading"), GuiColors.TEXT_PRIMARY));
            rightPanel.addComponent(new MultiLineTextComponent(PADDING, currentY + lh + LABEL_GAP, Math.max(40, innerWidth),
                    Component.translatable("gui.packcore.import.files.hint"), GuiColors.TEXT_HINT));
            return;
        }

        JsonObject cfg = selectedImport.config();
        String name = cfg.has("name") ? cfg.get("name").getAsString() : selectedImport.zipPath().getFileName().toString();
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
            treeRoot = FileTreeBuilder.fromZip(selectedImport.zipPath());
        } catch (IOException e) {
            LOGGER.error("Failed to read import zip: {}", e.getMessage());
            rightPanel.addComponent(new TextComponent(PADDING, currentY,
                    Component.literal("Error reading import."), GuiColors.ERROR));
            return;
        }

        FileTreeComponent fileTree = new FileTreeComponent(PADDING + 4, currentY + 4, innerWidth - 8, Math.max(20, treeHeight - 8), treeRoot);

        rightPanel.addComponent(new AbstractComponent(PADDING, treeHeaderY, innerWidth, lh) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth();
                String heading = Component.translatable("gui.packcore.import.files.heading").getString();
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

        int btnW = Math.min(ACTION_BTN_WIDTH, Math.max(76, (innerWidth - BUTTON_GAP) / 2));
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

    private void refreshImports() {
        cachedImports = null;
        listScrollAmount = 0;
        List<ConfigPackEntry> refreshed = getImports();
        if (refreshed.isEmpty()) {
            selectedImport = null;
        } else if (selectedImport == null || refreshed.stream().noneMatch(e -> e.zipPath().equals(selectedImport.zipPath()))) {
            selectedImport = refreshed.getFirst();
        }
        buildImportListPanel();
        buildDetailsPanel();
        leftPanel.updateParentPosition(leftPanel.getParentX(), leftPanel.getParentY(), getWidth(), getHeight());
        rightPanel.updateParentPosition(rightPanel.getParentX(), rightPanel.getParentY(), getWidth(), getHeight());
    }

    private void openApplyConfirmation(List<String> selectedPaths) {
        if (selectedImport == null || switchOverlay == null) return;
        switchOverlay.show(null, selectedImport, selectedPaths);
    }

    private void openImportsFolder() {
        try {
            Files.createDirectories(IMPORTS_DIR);
            Blaze3D.openPath(IMPORTS_DIR);
        } catch (IOException e) {
            LOGGER.error("Failed to open imports folder: {}", e.getMessage());
        }
    }

    private void ensureImportsDirExists() {
        try { Files.createDirectories(IMPORTS_DIR); }
        catch (IOException ignored) {}
    }

    private List<ConfigPackEntry> getImports() {
        if (cachedImports == null) {
            try { cachedImports = new ConfigPackScanner().scanFolder(IMPORTS_DIR); }
            catch (IOException e) {
                LOGGER.error("Failed to scan imports: {}", e.getMessage());
                cachedImports = List.of();
            }
        }
        return cachedImports;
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
