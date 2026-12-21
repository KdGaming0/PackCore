package com.github.kd_gaming1.packcore.gui.component;

import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.configpack.BackupEntry;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;
import com.daqem.uilib.gui.widget.CustomButtonWidget;

public class RestoreConfirmOverlay extends AbstractComponent {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/RestoreConfirmOverlay");

    private static final float PANEL_W_PCT = 0.90f;
    private static final float PANEL_H_PCT = 0.86f;
    private static final int MAX_PANEL_W   = 500;
    private static final int MAX_PANEL_H   = 250;
    private static final float TREE_W_PCT  = 0.42f;

    private static final int PADDING      = 12;
    private static final int DIVIDER_GAP  = 10;
    private static final int BUTTON_WIDTH = 124;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BUTTON_GAP   = 8;

    private boolean visible = false;
    private boolean loadError = false;
    private BackupEntry backup;
    private Runnable onClose;

    private FileTreeNode treeRoot;
    private FileTreeComponent fileTree;
    private IWidget activeMouseWidget;

    private final CustomButtonWidget cancelButton;
    private final CustomButtonWidget confirmButton;

    public RestoreConfirmOverlay(int width, int height) {
        super(0, 0, width, height);

        cancelButton = new CustomButtonWidget(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.overlay.restore.button.cancel"),
                GuiHelper.BLANK_BUTTON_SPRITES, btn -> setVisible(false));

        confirmButton = new CustomButtonWidget(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.overlay.restore.button.confirm"),
                GuiHelper.BLANK_BUTTON_SPRITES, btn -> confirmRestore());

        addWidgets(List.of(cancelButton, confirmButton));
        setVisible(false);
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }

    public void show(BackupEntry backup) {
        this.backup = backup;
        this.treeRoot = null;
        this.fileTree = null;
        this.loadError = false;

        try {
            treeRoot = FileTreeBuilder.fromZip(backup.zipPath());
            treeRoot.setSelectedRecursive(true);
        } catch (IOException e) {
            this.loadError = true;
            LOGGER.error("Failed to read backup zip for file tree: {}", e.getMessage());
        }

        setVisible(true);
        rebuildTree();
        updateConfirmButtonState();
    }

    /** Called after show() and after any resize so the tree sits in the right place. */
    private void rebuildTree() {
        clearComponents();

        int panelW    = getPanelW();
        int panelH    = getPanelH();
        int panelRelX = getPanelRelX();
        int panelRelY = getPanelRelY();
        int treeW     = getTreeW(panelW);
        int lh        = Minecraft.getInstance().font.lineHeight;
        int treeTop   = PADDING + lh + 6;
        int treeH     = Math.max(0, panelH - treeTop - PADDING);

        if (treeRoot != null) {
            fileTree = new FileTreeComponent(
                    panelRelX + PADDING,
                    panelRelY + treeTop,
                    treeW,
                    treeH,
                    treeRoot);
            fileTree.setOnSelectionChanged(this::updateConfirmButtonState);
            addComponent(fileTree);
        }

        placeButtons(panelRelX, panelRelY, panelW, panelH, treeW);
        updateParentPosition(getParentX(), getParentY(), getWidth(), getHeight());
    }

    private void placeButtons(int panelRelX, int panelRelY, int panelW, int panelH, int treeW) {
        int rightRelX   = panelRelX + PADDING + treeW + DIVIDER_GAP;
        int rightW      = panelW - PADDING - treeW - DIVIDER_GAP - PADDING;
        int btnW        = Math.min(BUTTON_WIDTH, Math.max(54, (rightW - BUTTON_GAP) / 2));
        cancelButton.setWidth(btnW);
        confirmButton.setWidth(btnW);

        int buttonsRelY = panelRelY + panelH - PADDING - BUTTON_HEIGHT;
        int buttonsRelX = rightRelX + (rightW - (btnW * 2 + BUTTON_GAP)) / 2;
        cancelButton.setX(buttonsRelX);
        cancelButton.setY(buttonsRelY);
        confirmButton.setX(buttonsRelX + btnW + BUTTON_GAP);
        confirmButton.setY(buttonsRelY);
    }

    // -- Dimension helpers (all derived from current screen size, bounded cleanly) --

    private int getPanelW() { return Math.min(MAX_PANEL_W, (int)(getWidth() * PANEL_W_PCT)); }
    private int getPanelH() { return Math.min(MAX_PANEL_H, (int)(getHeight() * PANEL_H_PCT)); }
    private int getPanelRelX() { return (getWidth()  - getPanelW()) / 2; }
    private int getPanelRelY() { return (getHeight() - getPanelH()) / 2; }
    private int getPanelX() { return getTotalX() + getPanelRelX(); }
    private int getPanelY() { return getTotalY() + getPanelRelY(); }
    private int getTreeW(int panelW) { return (int)(panelW * TREE_W_PCT); }

    // -- Visibility --

    public void setVisible(boolean visible) {
        this.visible = visible;
        this.activeMouseWidget = null;
        cancelButton.visible = confirmButton.visible = visible;
        cancelButton.active = visible;
        if (visible) {
            updateConfirmButtonState();
        } else {
            confirmButton.active = false;
            confirmButton.setTooltip(null);
            clearComponents();
            this.fileTree = null;
        }
        if (!visible && onClose != null) onClose.run();
    }

    // -- Modal mouse routing (prevents clicks/scrolls from reaching anything behind the overlay) --

    public boolean handleMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!visible) return false;
        activeMouseWidget = null;
        for (IWidget widget : getAllWidgets()) {
            if (widget.isMouseOver(event.x(), event.y()) && widget.mouseClicked(event, doubleClick)) {
                activeMouseWidget = widget;
                return true;
            }
        }
        return true; // swallow clicks on dim/panel background
    }

    public boolean handleMouseReleased(MouseButtonEvent event) {
        if (!visible) return false;
        if (activeMouseWidget != null) {
            activeMouseWidget.mouseReleased(event);
            activeMouseWidget = null;
        }
        return true;
    }

    public boolean handleMouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!visible) return false;
        if (activeMouseWidget != null) {
            activeMouseWidget.mouseDragged(event, dx, dy);
        }
        return true;
    }

    public boolean handleMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!visible) return false;
        for (IWidget widget : getAllWidgets()) {
            if (widget.isMouseOver(mouseX, mouseY) && widget.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                return true;
            }
        }
        return true;
    }

    private void updateConfirmButtonState() {
        boolean hasSelection = treeRoot != null && !treeRoot.collectSelectedPaths().isEmpty();
        confirmButton.active = visible && backup != null && hasSelection;
        if (visible && !hasSelection) {
            String tooltipKey = loadError
                    ? "gui.packcore.overlay.restore.tooltip.read_error"
                    : "gui.packcore.overlay.restore.tooltip.no_files";
            confirmButton.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
        } else {
            confirmButton.setTooltip(null);
        }
    }

    public boolean isVisible() { return visible; }

    // -- Confirm --

    private void confirmRestore() {
        if (backup == null || treeRoot == null) return;
        List<String> selected = treeRoot.collectSelectedPaths();
        if (selected.isEmpty()) return;

        List<String> all = collectAllFiles(treeRoot);
        PackCoreConfig.pendingRestoreBackup = backup.zipPath().getFileName().toString();
        PackCoreConfig.pendingRestoreBackupFiles =
                selected.size() < all.size() ? String.join("|", selected) : "";
        MidnightConfig.write(MOD_ID);
        Minecraft.getInstance().stop();
    }

    private List<String> collectAllFiles(FileTreeNode node) {
        List<String> result = new ArrayList<>();
        collectFilesRecursive(node, result);
        return result;
    }

    private void collectFilesRecursive(FileTreeNode node, List<String> result) {
        if (!node.isDirectory()) result.add(node.path());
        for (FileTreeNode child : node.children()) collectFilesRecursive(child, result);
    }

    // -- Rendering --

    //? if >=26.1 {
    @Override
    public void extractRenderStateBase(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float partialTick, int parentWidth, int parentHeight) {
        if (visible) super.extractRenderStateBase(graphics, mouseX, mouseY, partialTick, parentWidth, parentHeight);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                   float partialTick, int parentWidth, int parentHeight) {
        //?} else {
    /*@Override
    public void renderBase(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                           float partialTick, int parentWidth, int parentHeight) {
        if (visible) super.extractRenderStateBase(graphics, mouseX, mouseY, partialTick, parentWidth, parentHeight);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                       float partialTick, int parentWidth, int parentHeight) {
    *///?}
        if (!visible || backup == null) return;

        var font = Minecraft.getInstance().font;
        int lh = font.lineHeight;

        int panelX = getPanelX();
        int panelY = getPanelY();
        int panelW = getPanelW();
        int panelH = getPanelH();
        int treeW  = getTreeW(panelW);

        // Dim + floating chamfered panel
        graphics.fill(getTotalX(), getTotalY(),
                getTotalX() + getWidth(), getTotalY() + getHeight(), GuiColors.OVERLAY_DIM);
        GuiHelper.drawWindowShadow(graphics, panelX, panelY, panelW, panelH);
        GuiHelper.drawCard(graphics, panelX, panelY, panelW, panelH, GuiColors.OVERLAY_BACKGROUND, GuiColors.OVERLAY_BORDER);

        // Tree column header with selection count
        String treeHeader = Component.translatable("gui.packcore.overlay.restore.select_files").getString();
        if (fileTree != null) {
            int selectedCount = fileTree.getSelectedPaths().size();
            int totalCount = fileTree.getTotalFileCount();
            if (totalCount > 0) {
                treeHeader += " (" + selectedCount + "/" + totalCount + ")";
            }
        }
        //? if >=26.1 {
        graphics.text(font,
                //?} else {
                /*graphics.drawString(font,
                 *///?}
                font.plainSubstrByWidth(treeHeader, treeW),
                panelX + PADDING, panelY + PADDING, GuiColors.TEXT_SECONDARY, false);

        if (loadError) {
            //? if >=26.1 {
            graphics.text(font,
                    //?} else {
                    /*graphics.drawString(font,
                     *///?}
                    Component.translatable("gui.packcore.overlay.restore.read_error"),
                    panelX + PADDING, panelY + PADDING + lh + 8, GuiColors.ERROR, false);
        }

        // Tree recessed surface
        int treeTop = PADDING + lh + 6;
        int treeH = Math.max(0, panelH - treeTop - PADDING);
        GuiHelper.fillChamfered(graphics, panelX + PADDING, panelY + treeTop, treeW, treeH, GuiColors.SURFACE_SUBTLE);
        GuiHelper.drawChamferedBorder(graphics, panelX + PADDING, panelY + treeTop, treeW, treeH, GuiColors.BORDER_IDLE);

        // Divider
        int divX = panelX + PADDING + treeW + DIVIDER_GAP / 2;
        graphics.fill(divX, panelY + PADDING, divX + 1, panelY + panelH - PADDING, GuiColors.PANEL_DIVIDER);

        // Right column
        int rightX = panelX + PADDING + treeW + DIVIDER_GAP;
        int rightW = panelW - PADDING - treeW - DIVIDER_GAP - PADDING;
        int maxContentY = panelY + panelH - PADDING - BUTTON_HEIGHT - 6;
        int cy = panelY + PADDING;

        graphics.centeredText(font,
                Component.translatable("gui.packcore.overlay.restore.title").getString(),
                rightX + rightW / 2, cy, GuiColors.TEXT_PRIMARY);
        cy += lh + 5;

        graphics.centeredText(font,
                font.plainSubstrByWidth(backup.zipPath().getFileName().toString(), rightW),
                rightX + rightW / 2, cy, GuiColors.TEXT_PRIMARY);
        cy += lh + 3;

        graphics.centeredText(font,
                font.plainSubstrByWidth(backup.displayName(), rightW),
                rightX + rightW / 2, cy, GuiColors.TEXT_SECONDARY);
        cy += lh + 8;

        int warnPadX = 8;
        int warnTextW = Math.max(40, rightW - warnPadX * 2);
        List<FormattedCharSequence> warn1Lines = font.split(
                Component.translatable("gui.packcore.overlay.restore.warning1"), warnTextW);
        List<FormattedCharSequence> warn2Lines = font.split(
                Component.translatable("gui.packcore.overlay.restore.warning2"), warnTextW);
        int lineStep = lh + 2;
        int warnH = 6 + (warn1Lines.size() + warn2Lines.size()) * lineStep + 4;
        if (cy + warnH <= maxContentY) {
            GuiHelper.fillChamfered(graphics, rightX, cy, rightW, warnH, GuiColors.WARNING_BACKGROUND);

            int wy = cy + 5;
            for (FormattedCharSequence line : warn1Lines) {
                //? if >=26.1 {
                graphics.text(font, line, rightX + warnPadX, wy, GuiColors.WARNING, false);
                //?} else {
                /*graphics.drawString(font, line, rightX + warnPadX, wy, GuiColors.WARNING, false);
                 *///?}
                wy += lineStep;
            }
            for (FormattedCharSequence line : warn2Lines) {
                //? if >=26.1 {
                graphics.text(font, line, rightX + warnPadX, wy, GuiColors.WARNING, false);
                //?} else {
                /*graphics.drawString(font, line, rightX + warnPadX, wy, GuiColors.WARNING, false);
                 *///?}
                wy += lineStep;
            }
            cy += warnH + 6;
        }

        List<FormattedCharSequence> noteLines = font.split(
                Component.translatable("gui.packcore.overlay.restore.note"), Math.max(40, rightW - 4));
        for (FormattedCharSequence line : noteLines) {
            if (cy + lh > maxContentY) break;
            int lineX = rightX + (rightW - font.width(line)) / 2;
            //? if >=26.1 {
            graphics.text(font, line, lineX, cy, GuiColors.NAME_DEFAULT, false);
            //?} else {
            /*graphics.drawString(font, line, lineX, cy, GuiColors.NAME_DEFAULT, false);
             *///?}
            cy += lineStep;
        }
    }
}