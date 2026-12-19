package com.github.kd_gaming1.packcore.gui.component;

import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.configpack.ConfigPackEntry;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.util.ScreenResolution;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class ConfigSwitchOverlay extends AbstractComponent {

    private static final int MAX_PANEL_WIDTH = 340;
    private static final int PADDING = 14;

    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 10;

    private static final int RESOLUTION_TOLERANCE = 100;

    private boolean visible = false;

    private ConfigPackEntry currentPack;
    private ConfigPackEntry newPack;
    private List<String> selectedFiles = List.of();
    private ScreenResolution.ScreenSize screenSize;

    private final ButtonWidget cancelButton;
    private final ButtonWidget applyButton;
    private IWidget activeMouseWidget;

    private Runnable onClose;

    private int panelWidth;
    private int panelHeight;
    private int panelX;
    private int panelY;

    public ConfigSwitchOverlay(int width, int height) {
        super(0, 0, width, height);

        cancelButton = new CustomButtonWidget(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.overlay.switch.button.cancel"),
                GuiHelper.BLANK_BUTTON_SPRITES, button -> setVisible(false));

        applyButton = new CustomButtonWidget(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.overlay.switch.button.confirm"),
                GuiHelper.BLANK_BUTTON_SPRITES, button -> applyConfig());

        addWidgets(List.of(cancelButton, applyButton));
        setVisible(false);
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public void show(ConfigPackEntry current, ConfigPackEntry next) {
        show(current, next, List.of());
    }

    public void show(ConfigPackEntry current, ConfigPackEntry next, List<String> selectedFiles) {
        this.currentPack = current;
        this.newPack = next;
        this.selectedFiles = selectedFiles != null ? List.copyOf(selectedFiles) : List.of();
        setVisible(true);
        layoutPanel();
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
        this.activeMouseWidget = null;

        cancelButton.visible = applyButton.visible = visible;
        cancelButton.active = applyButton.active = visible;

        if (!visible && onClose != null) {
            onClose.run();
        }
    }

    public boolean handleMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!visible) return false;
        activeMouseWidget = null;
        for (IWidget widget : getAllWidgets()) {
            if (widget.isMouseOver(event.x(), event.y()) && widget.mouseClicked(event, doubleClick)) {
                activeMouseWidget = widget;
                return true;
            }
        }
        return true;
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
        return visible;
    }

    private boolean isSelective() {
        return !selectedFiles.isEmpty();
    }

    private Component buildSummaryComponent() {
        if (isSelective()) {
            return Component.translatable("gui.packcore.overlay.switch.summary.selective", selectedFiles.size());
        }
        return Component.translatable("gui.packcore.overlay.switch.summary.full");
    }

    private void layoutPanel() {
        if (screenSize == null) screenSize = ScreenResolution.detectFromRunningGame();

        Font font = Minecraft.getInstance().font;
        int lh = font.lineHeight;
        int lineStep = lh + 2;

        panelWidth = Math.min(MAX_PANEL_WIDTH, Math.max(240, getWidth() - 24));
        int innerW = panelWidth - PADDING * 2;
        int boxTextW = Math.max(40, innerW - 16);

        boolean hasMismatch = hasResolutionMismatch();
        List<FormattedCharSequence> summaryLines = font.split(buildSummaryComponent(), innerW);
        List<FormattedCharSequence> restartLines = font.split(
                Component.translatable("gui.packcore.overlay.switch.restart_note"), boxTextW);

        int h = PADDING;
        h += lh + 10;                                    // title
        h += lh * 3 + 14;                                // current -> new pack comparison
        h += summaryLines.size() * lineStep + 8;         // what is happening
        if (hasMismatch) {
            h += (lh * 2 + 12) + 8;                      // resolution mismatch box
        }
        h += (restartLines.size() * lineStep + 10) + 10; // restart warning box
        h += BUTTON_HEIGHT + PADDING;                    // buttons + bottom padding

        panelHeight = h;
        panelX = getTotalX() + (getWidth() - panelWidth) / 2;
        panelY = getTotalY() + (getHeight() - panelHeight) / 2;

        int btnW = Math.min(BUTTON_WIDTH, Math.max(80, (innerW - BUTTON_GAP) / 2));
        cancelButton.setWidth(btnW);
        applyButton.setWidth(btnW);

        int buttonsRelX = (panelX - getTotalX()) + (panelWidth - (btnW * 2 + BUTTON_GAP)) / 2;
        int buttonsRelY = (panelY - getTotalY()) + panelHeight - PADDING - BUTTON_HEIGHT;

        cancelButton.setX(buttonsRelX);
        cancelButton.setY(buttonsRelY);
        applyButton.setX(buttonsRelX + btnW + BUTTON_GAP);
        applyButton.setY(buttonsRelY);
        updateParentPosition(getParentX(), getParentY(), getWidth(), getHeight());
    }

    private void applyConfig() {
        if (newPack == null) return;

        PackCoreConfig.pendingConfigPack = newPack.zipPath().getFileName().toString();
        PackCoreConfig.pendingConfigPackFiles = isSelective() ? String.join("|", selectedFiles) : "";
        MidnightConfig.write(MOD_ID);
        Minecraft.getInstance().stop();
    }

    private boolean hasResolutionMismatch() {
        if (newPack == null || !newPack.config().has("targetWidth") || !newPack.config().has("targetHeight")) {
            return false;
        }

        if (screenSize == null) screenSize = ScreenResolution.detectFromRunningGame();

        var config = newPack.config();
        int targetWidth = config.get("targetWidth").getAsInt();
        int targetHeight = config.get("targetHeight").getAsInt();

        return Math.abs(targetWidth - screenSize.width()) > RESOLUTION_TOLERANCE
                || Math.abs(targetHeight - screenSize.height()) > RESOLUTION_TOLERANCE;
    }

    //? if >=26.1 {
    @Override
    public void extractRenderStateBase(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        //?} else {
    /*@Override
    public void renderBase(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
     *///?}
        if (visible) {
            super.extractRenderStateBase(graphics, mouseX, mouseY, partialTick, parentWidth, parentHeight);
        }
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        //?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
     *///?}
        if (!visible || newPack == null) return;

        Font font = Minecraft.getInstance().font;
        int lh = font.lineHeight;
        int lineStep = lh + 2;
        int innerW = panelWidth - PADDING * 2;
        int boxTextW = Math.max(40, innerW - 16);

        graphics.fill(getTotalX(), getTotalY(), getTotalX() + getWidth(), getTotalY() + getHeight(), GuiColors.OVERLAY_DIM);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, GuiColors.OVERLAY_BACKGROUND);
        GuiHelper.drawBorder(graphics, panelX, panelY, panelWidth, panelHeight, GuiColors.OVERLAY_BORDER);

        int currentY = panelY + PADDING;

        Component title = Component.translatable(isSelective()
                ? "gui.packcore.overlay.switch.title.selective"
                : "gui.packcore.overlay.switch.title");
        graphics.centeredText(font, title.getString(), panelX + panelWidth / 2, currentY, GuiColors.TEXT_PRIMARY);
        currentY += lh + 10;

        int columnWidth = (innerW - 20) / 2;
        drawPackInfo(graphics, font, currentPack, panelX + PADDING, currentY, columnWidth,
                Component.translatable("gui.packcore.overlay.switch.current").getString());
        graphics.centeredText(font, "→", panelX + panelWidth / 2, currentY + lh, GuiColors.ACCENT);
        drawPackInfo(graphics, font, newPack, panelX + panelWidth - PADDING - columnWidth, currentY, columnWidth,
                Component.translatable("gui.packcore.overlay.switch.new").getString());
        currentY += lh * 3 + 14;

        List<FormattedCharSequence> summaryLines = font.split(buildSummaryComponent(), innerW);
        for (FormattedCharSequence line : summaryLines) {
            int lineX = panelX + (panelWidth - font.width(line)) / 2;
            //? if >=26.1 {
            graphics.text(font, line, lineX, currentY, GuiColors.NAME_DEFAULT, false);
            //?} else {
            /*graphics.drawString(font, line, lineX, currentY, GuiColors.NAME_DEFAULT, false);
             *///?}
            currentY += lineStep;
        }
        currentY += 8;

        if (hasResolutionMismatch()) {
            var config = newPack.config();
            String packResolution = config.get("targetWidth").getAsInt() + "×" + config.get("targetHeight").getAsInt();
            String screenResolution = screenSize.width() + "×" + screenSize.height();
            int mismatchH = lh * 2 + 12;

            graphics.fill(panelX + PADDING, currentY, panelX + panelWidth - PADDING, currentY + mismatchH, GuiColors.WARNING_BACKGROUND);
            //? if >=26.1 {
            graphics.text(font,
                    Component.translatable("gui.packcore.overlay.switch.mismatch.title").getString(),
                    panelX + PADDING + 8, currentY + 5, GuiColors.WARNING, false);
            graphics.text(font,
                    Component.translatable("gui.packcore.overlay.switch.mismatch.detail", packResolution, screenResolution).getString(),
                    panelX + PADDING + 8, currentY + 5 + lh + 2, GuiColors.WARNING, false);
            //?} else {
            /*graphics.drawString(font,
                    Component.translatable("gui.packcore.overlay.switch.mismatch.title").getString(),
                    panelX + PADDING + 8, currentY + 5, GuiColors.WARNING, false);
            graphics.drawString(font,
                    Component.translatable("gui.packcore.overlay.switch.mismatch.detail", packResolution, screenResolution).getString(),
                    panelX + PADDING + 8, currentY + 5 + lh + 2, GuiColors.WARNING, false);
            *///?}
            currentY += mismatchH + 8;
        }

        List<FormattedCharSequence> restartLines = font.split(
                Component.translatable("gui.packcore.overlay.switch.restart_note"), boxTextW);
        int restartBoxH = restartLines.size() * lineStep + 10;
        graphics.fill(panelX + PADDING, currentY, panelX + panelWidth - PADDING, currentY + restartBoxH, GuiColors.WARNING_BACKGROUND);
        int ry = currentY + 5;
        for (FormattedCharSequence line : restartLines) {
            //? if >=26.1 {
            graphics.text(font, line, panelX + PADDING + 8, ry, GuiColors.WARNING, false);
            //?} else {
            /*graphics.drawString(font, line, panelX + PADDING + 8, ry, GuiColors.WARNING, false);
             *///?}
            ry += lineStep;
        }
    }

    private void drawPackInfo(GuiGraphicsExtractor graphics, Font font, ConfigPackEntry pack, int x, int y, int width, String label) {
        int lineHeight = font.lineHeight;

        //? if >=26.1 {
        graphics.text(font, label, x, y, GuiColors.TEXT_HINT, false);
        //?} else {
        /*graphics.drawString(font, label, x, y, GuiColors.TEXT_HINT, false);
         *///?}

        if (pack == null) {
            //? if >=26.1 {
            graphics.text(font, Component.translatable("gui.packcore.overlay.switch.none").getString(),
                    x, y + lineHeight + 2, GuiColors.TEXT_SECONDARY, false);
            //?} else {
            /*graphics.drawString(font, Component.translatable("gui.packcore.overlay.switch.none").getString(),
                    x, y + lineHeight + 2, GuiColors.TEXT_SECONDARY, false);
             *///?}
            return;
        }

        var config = pack.config();
        String name = config.has("name") ? config.get("name").getAsString() : pack.zipPath().getFileName().toString();
        String author = config.has("author") ? config.get("author").getAsString() : "Unknown";
        String version = config.has("version") ? config.get("version").getAsString() : "?";

        //? if >=26.1 {
        graphics.text(font, font.plainSubstrByWidth(name, width), x, y + lineHeight + 2, GuiColors.TEXT_PRIMARY, false);
        graphics.text(font, font.plainSubstrByWidth(author + " v" + version, width), x, y + lineHeight * 2 + 3, GuiColors.TEXT_SECONDARY, false);
        //?} else {
        /*graphics.drawString(font, font.plainSubstrByWidth(name, width), x, y + lineHeight + 2, GuiColors.TEXT_PRIMARY, false);
        graphics.drawString(font, font.plainSubstrByWidth(author + " v" + version, width), x, y + lineHeight * 2 + 3, GuiColors.TEXT_SECONDARY, false);
         *///?}
    }
}
