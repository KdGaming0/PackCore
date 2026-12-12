package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kd_gaming1.packcore.configpack.BackupEntry;
import com.github.kd_gaming1.packcore.configpack.BackupManager;
import com.github.kd_gaming1.packcore.gui.component.RestoreConfirmOverlay;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.util.ToastHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class BackupsPage extends BaseConfigPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/BackupsPage");

    private static final Executor IO_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private static final int PADDING = 10;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 120;
    private static final int CARD_GAP = 6;
    private static final int CARD_PADDING = 8;
    private static final int RESTORE_BTN_WIDTH = 66;
    private static final int DELETE_BTN_WIDTH = 58;
    private static final int BTN_GAP = 6;
    private static final int ACTION_AREA_WIDTH = RESTORE_BTN_WIDTH + BTN_GAP + DELETE_BTN_WIDTH;

    private RestoreConfirmOverlay restoreOverlay;
    private ScrollContainerWidget backupListScroll;
    private CustomButtonWidget createBackupButton;

    private boolean pageActive = false;
    private boolean backupInProgress = false;
    private Path pendingDeletePath = null;
    private CustomButtonWidget armedDeleteButton = null;

    public BackupsPage(int width, int height) {
        super(width, height);
    }

    @Override
    public void onEnter() {
        pageActive = true;
        pendingDeletePath = null;
        armedDeleteButton = null;
        clear();

        var font = Minecraft.getInstance().font;

        addComponent(new TextComponent(PADDING, PADDING,
                Component.translatable("gui.packcore.backups.heading"), GuiColors.NAME_DEFAULT));

        int createBtnX = (getWidth() - BUTTON_WIDTH) / 2;
        int createBtnY = getHeight() - BUTTON_HEIGHT - PADDING;
        Component createLabel = Component.translatable(
                backupInProgress ? "gui.packcore.backups.button.creating" : "gui.packcore.backups.button.create");
        createBackupButton = new CustomButtonWidget(createBtnX, createBtnY, BUTTON_WIDTH, BUTTON_HEIGHT,
                createLabel,
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> createBackupAsync());
        createBackupButton.active = !backupInProgress;
        addWidget(createBackupButton);

        restoreOverlay = new RestoreConfirmOverlay(getWidth(), getHeight());
        restoreOverlay.setOnClose(() -> {
            if (backupListScroll != null) backupListScroll.active = true;
            if (createBackupButton != null) createBackupButton.visible = true;
        });

        buildBackupList(PADDING + font.lineHeight + PADDING);
        addComponent(restoreOverlay);
    }

    @Override
    public void onExit() {
        pageActive = false;
        pendingDeletePath = null;
        armedDeleteButton = null;
    }

    private void buildBackupList(int startY) {
        List<BackupEntry> backups;
        try {
            backups = BackupManager.listBackups();
        } catch (IOException e) {
            LOGGER.error("Failed to list backups: {}", e.getMessage());
            addComponent(new TextComponent(PADDING, startY,
                    Component.literal("Error reading backups."), GuiColors.ERROR));
            return;
        }

        int listHeight = getHeight() - startY - BUTTON_HEIGHT - PADDING * 2;
        int listWidth = getWidth() - PADDING * 2;

        backupListScroll = new ScrollContainerWidget(listWidth, listHeight, CARD_GAP);
        EmptyComponent container = new EmptyComponent(0, 0, listWidth - 8, 0);

        var font = Minecraft.getInstance().font;
        int cardHeight = CARD_PADDING * 2 + font.lineHeight;
        int containerHeight = 0;

        if (backups.isEmpty()) {
            container.addComponent(new TextComponent(0, 0,
                    Component.translatable("gui.packcore.backups.empty"), GuiColors.TEXT_HINT));
            containerHeight = font.lineHeight;
        }

        for (int i = 0; i < backups.size(); i++) {
            BackupEntry backup = backups.get(i);
            int cardY = i * (cardHeight + CARD_GAP);
            int btnY = cardY + (cardHeight - BUTTON_HEIGHT) / 2;
            int deleteBtnX = listWidth - 8 - DELETE_BTN_WIDTH - CARD_PADDING;
            int restoreBtnX = deleteBtnX - BTN_GAP - RESTORE_BTN_WIDTH;

            container.addComponent(new BackupCard(0, cardY, listWidth - 8, cardHeight, backup));
            container.addWidget(new CustomButtonWidget(
                    restoreBtnX,
                    btnY,
                    RESTORE_BTN_WIDTH, BUTTON_HEIGHT,
                    Component.translatable("gui.packcore.backups.button.restore"),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> {
                        resetArmedDelete();
                        if (backupListScroll != null) backupListScroll.active = false;
                        if (createBackupButton != null) createBackupButton.visible = false;
                        restoreOverlay.show(backup);
                    }));

            CustomButtonWidget deleteBtn = new CustomButtonWidget(
                    deleteBtnX,
                    btnY,
                    DELETE_BTN_WIDTH, BUTTON_HEIGHT,
                    Component.translatable("gui.packcore.backups.button.delete"),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> handleDeleteClick(backup, (CustomButtonWidget) btn));
            deleteBtn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.backups.tooltip.delete")));
            container.addWidget(deleteBtn);

            containerHeight = cardY + cardHeight;
        }

        container.setHeight(containerHeight);
        backupListScroll.addComponent(container);

        EmptyComponent scrollWrapper = new EmptyComponent(PADDING, startY, listWidth, listHeight);
        scrollWrapper.addWidget(backupListScroll);
        addComponent(scrollWrapper);
    }

    private void handleDeleteClick(BackupEntry backup, CustomButtonWidget btn) {
        if (backup.zipPath().equals(pendingDeletePath)) {
            pendingDeletePath = null;
            armedDeleteButton = null;
            btn.active = false;
            deleteBackupAsync(backup);
            return;
        }

        resetArmedDelete();
        pendingDeletePath = backup.zipPath();
        armedDeleteButton = btn;
        btn.setMessage(Component.translatable("gui.packcore.backups.button.delete_confirm"));
        btn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.backups.tooltip.delete_confirm")));
    }

    private void resetArmedDelete() {
        if (armedDeleteButton != null) {
            armedDeleteButton.setMessage(Component.translatable("gui.packcore.backups.button.delete"));
            armedDeleteButton.setTooltip(Tooltip.create(Component.translatable("gui.packcore.backups.tooltip.delete")));
            armedDeleteButton = null;
        }
        pendingDeletePath = null;
    }

    /** Disables the button immediately, runs the backup on a background thread, then refreshes if still attached. */
    private void createBackupAsync() {
        if (backupInProgress) return;
        backupInProgress = true;
        createBackupButton.active = false;
        createBackupButton.setMessage(Component.translatable("gui.packcore.backups.button.creating"));
        int guiScale = Minecraft.getInstance().options.guiScale().get();

        CompletableFuture.supplyAsync(
                () -> {
                    try {
                        BackupManager.createBackup(FabricLoader.getInstance().getGameDir(), guiScale);
                        return true;
                    } catch (Exception e) {
                        LOGGER.error("Failed to create backup: {}", e.getMessage());
                        return false;
                    }
                },
                IO_EXECUTOR
        ).thenAccept(success -> Minecraft.getInstance().execute(() -> {
            backupInProgress = false;
            if (success) {
                ToastHelper.showManualBackupCreated();
            } else {
                ToastHelper.showBackupFailed();
            }
            refreshIfAttached();
        }));
    }

    private void deleteBackupAsync(BackupEntry backup) {
        CompletableFuture.supplyAsync(
                () -> {
                    try {
                        return BackupManager.deleteBackup(backup.zipPath());
                    } catch (Exception e) {
                        LOGGER.error("Failed to delete backup {}: {}", backup.zipPath().getFileName(), e.getMessage());
                        return false;
                    }
                },
                IO_EXECUTOR
        ).thenAccept(deleted -> Minecraft.getInstance().execute(() -> {
            if (deleted) {
                ToastHelper.showBackupDeleted();
            } else {
                ToastHelper.showBackupDeleteFailed();
            }
            refreshIfAttached();
        }));
    }

    private void refreshIfAttached() {
        if (!pageActive) return;
        if (!(Minecraft.getInstance().gui.screen() instanceof ConfigScreen)) return;
        onEnter();
        updateParentPosition(getParentX(), getParentY(), getWidth(), getHeight());
    }

    public void handleEsc() {
        if (restoreOverlay != null && restoreOverlay.isVisible()) {
            restoreOverlay.setVisible(false);
        }
    }

    public boolean isOverlayVisible() {
        return restoreOverlay != null && restoreOverlay.isVisible();
    }

    public boolean handleOverlayMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return restoreOverlay != null && restoreOverlay.handleMouseClicked(event, doubleClick);
    }

    public boolean handleOverlayMouseReleased(MouseButtonEvent event) {
        return restoreOverlay != null && restoreOverlay.handleMouseReleased(event);
    }

    public boolean handleOverlayMouseDragged(MouseButtonEvent event, double dx, double dy) {
        return restoreOverlay != null && restoreOverlay.handleMouseDragged(event, dx, dy);
    }

    public boolean handleOverlayMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return restoreOverlay != null && restoreOverlay.handleMouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static class BackupCard extends AbstractComponent {

        private final BackupEntry backup;

        BackupCard(int x, int y, int width, int height, BackupEntry backup) {
            super(x, y, width, height);
            this.backup = backup;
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

            graphics.fill(x, y, x + w, y + h, GuiColors.ROW_BACKGROUND);
            GuiHelper.drawBorder(graphics, x, y, w, h, GuiColors.BORDER_IDLE);

            // Colored accent bar on the left edge indicating backup type
            graphics.fill(x, y, x + 3, y + h, accentColor(backup.type()));

            var font = Minecraft.getInstance().font;
            int textY = y + (h - font.lineHeight) / 2;

            // Split "Label  ·  date" into two parts for independent styling
            String display = backup.displayName();
            int sepIdx = display.indexOf("  ·  ");
            String label = sepIdx >= 0 ? display.substring(0, sepIdx) : display;
            String date  = sepIdx >= 0 ? display.substring(sepIdx + 5) : "";

            int textX = x + 3 + CARD_PADDING; // offset past accent bar
            int dateX = x + w - ACTION_AREA_WIDTH - CARD_PADDING - font.width(date) - 8;
            int maxLabelW = Math.max(0, dateX - textX - 8);
            String trimmedLabel = font.plainSubstrByWidth(label, maxLabelW);

            //? if >=26.1 {
            graphics.text(font, trimmedLabel, textX, textY, GuiColors.NAME_DEFAULT, false);
            if (!date.isEmpty()) {
                graphics.text(font, date, dateX, textY, GuiColors.TEXT_SECONDARY, false);
            }
            //?} else {
            /*graphics.drawString(font, trimmedLabel, textX, textY, GuiColors.NAME_DEFAULT, false);
            if (!date.isEmpty()) {
                graphics.drawString(font, date, dateX, textY, GuiColors.TEXT_SECONDARY, false);
            }
            *///?}
        }

        private static int accentColor(BackupEntry.BackupType type) {
            return switch (type) {
                case MODPACK_UPDATE -> 0xFF5B8DD9; // blue
                case CONFIG_SWITCH  -> 0xFF8B5BD9; // purple
                case PRE_RESTORE    -> 0xFFD99B5B; // amber
                case AUTO           -> 0xFF5BD97A; // green
                case MANUAL         -> 0xFF888888; // grey
            };
        }
    }
}