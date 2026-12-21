package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.configpack.BackupEntry;
import com.github.kd_gaming1.packcore.configpack.BackupManager;
import com.github.kd_gaming1.packcore.gui.component.RestoreConfirmOverlay;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.util.ToastHelper;
import com.mojang.blaze3d.Blaze3D;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class BackupsPage extends BaseConfigPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/BackupsPage");

    private static final Executor IO_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private static final Path BACKUPS_DIR = PackCore.PACKCORE_DIR.resolve("backups");

    private static final int PADDING = 12;
    private static final int BUTTON_HEIGHT = 18;
    private static final int CREATE_BTN_WIDTH = 132;
    private static final int OPEN_BTN_WIDTH = 140;
    private static final int FOOTER_BTN_GAP = 8;
    private static final int CARD_GAP = 6;
    private static final int CARD_PADDING = 8;
    private static final int RESTORE_BTN_WIDTH = 64;
    private static final int DELETE_BTN_WIDTH = 68;
    private static final int BTN_GAP = 6;
    private static final int ACTION_AREA_WIDTH = RESTORE_BTN_WIDTH + BTN_GAP + DELETE_BTN_WIDTH;

    private RestoreConfirmOverlay restoreOverlay;
    private ScrollContainerWidget backupListScroll;
    private CustomButtonWidget createBackupButton;
    private CustomButtonWidget openFolderButton;

    private boolean pageActive = false;
    private boolean backupInProgress = false;
    private Path pendingDeletePath = null;
    private CustomButtonWidget armedDeleteButton = null;
    private CustomButtonWidget armedConfirmButton = null;

    public BackupsPage(int width, int height) {
        super(width, height);
    }

    @Override
    public void onEnter() {
        pageActive = true;
        pendingDeletePath = null;
        armedDeleteButton = null;
        armedConfirmButton = null;
        clear();

        var font = Minecraft.getInstance().font;

        addComponent(new TextComponent(PADDING, PADDING,
                Component.translatable("gui.packcore.backups.heading"), GuiColors.TEXT_PRIMARY));
        addComponent(new TextComponent(PADDING, PADDING + font.lineHeight + 3,
                Component.translatable("gui.packcore.backups.subtitle"), GuiColors.TEXT_HINT));

        int totalFooterW = CREATE_BTN_WIDTH + FOOTER_BTN_GAP + OPEN_BTN_WIDTH;
        int footerStartX = (getWidth() - totalFooterW) / 2;
        int footerBtnY = getHeight() - BUTTON_HEIGHT - PADDING;

        Component createLabel = Component.translatable(
                backupInProgress ? "gui.packcore.backups.button.creating" : "gui.packcore.backups.button.create");
        createBackupButton = new CustomButtonWidget(footerStartX, footerBtnY, CREATE_BTN_WIDTH, BUTTON_HEIGHT,
                createLabel,
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> createBackupAsync());
        createBackupButton.active = !backupInProgress;
        addWidget(createBackupButton);

        openFolderButton = new CustomButtonWidget(footerStartX + CREATE_BTN_WIDTH + FOOTER_BTN_GAP, footerBtnY,
                OPEN_BTN_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.backups.button.open_folder"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> openBackupsFolder());
        addWidget(openFolderButton);

        restoreOverlay = new RestoreConfirmOverlay(getWidth(), getHeight());
        restoreOverlay.setOnClose(() -> {
            if (backupListScroll != null) backupListScroll.active = true;
            if (createBackupButton != null) createBackupButton.visible = true;
            if (openFolderButton != null) openFolderButton.visible = true;
        });

        buildBackupList(PADDING + font.lineHeight * 2 + 11);
        addComponent(restoreOverlay);
    }

    @Override
    public void onExit() {
        pageActive = false;
        pendingDeletePath = null;
        armedDeleteButton = null;
        armedConfirmButton = null;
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
        int cardHeight = font.lineHeight * 2 + 14;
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
                        if (openFolderButton != null) openFolderButton.visible = false;
                        restoreOverlay.show(backup);
                    }));

            CustomButtonWidget confirmDeleteBtn = new CustomButtonWidget(
                    deleteBtnX,
                    btnY,
                    DELETE_BTN_WIDTH, BUTTON_HEIGHT,
                    Component.translatable("gui.packcore.backups.button.delete_confirm")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> confirmDelete(backup, (CustomButtonWidget) btn));
            confirmDeleteBtn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.backups.tooltip.delete_confirm")));
            confirmDeleteBtn.visible = false;
            confirmDeleteBtn.active = false;

            CustomButtonWidget deleteBtn = new CustomButtonWidget(
                    deleteBtnX,
                    btnY,
                    DELETE_BTN_WIDTH, BUTTON_HEIGHT,
                    Component.translatable("gui.packcore.backups.button.delete"),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> armDelete(backup, (CustomButtonWidget) btn, confirmDeleteBtn));
            deleteBtn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.backups.tooltip.delete")));
            container.addWidget(deleteBtn);
            container.addWidget(confirmDeleteBtn);

            containerHeight = cardY + cardHeight;
        }

        container.setHeight(containerHeight);
        backupListScroll.addComponent(container);

        EmptyComponent scrollWrapper = new EmptyComponent(PADDING, startY, listWidth, listHeight);
        scrollWrapper.addWidget(backupListScroll);
        addComponent(scrollWrapper);
    }

    private void armDelete(BackupEntry backup, CustomButtonWidget deleteBtn, CustomButtonWidget confirmBtn) {
        resetArmedDelete();
        pendingDeletePath = backup.zipPath();
        armedDeleteButton = deleteBtn;
        armedConfirmButton = confirmBtn;
        deleteBtn.visible = false;
        deleteBtn.active = false;
        confirmBtn.visible = true;
        confirmBtn.active = true;
    }

    private void confirmDelete(BackupEntry backup, CustomButtonWidget confirmBtn) {
        if (!backup.zipPath().equals(pendingDeletePath)) return;
        pendingDeletePath = null;
        armedDeleteButton = null;
        armedConfirmButton = null;
        confirmBtn.active = false;
        deleteBackupAsync(backup);
    }

    private void resetArmedDelete() {
        if (armedDeleteButton != null) {
            armedDeleteButton.visible = true;
            armedDeleteButton.active = true;
            armedDeleteButton = null;
        }
        if (armedConfirmButton != null) {
            armedConfirmButton.visible = false;
            armedConfirmButton.active = false;
            armedConfirmButton = null;
        }
        pendingDeletePath = null;
    }

    private void openBackupsFolder() {
        try {
            Files.createDirectories(BACKUPS_DIR);
            Blaze3D.openPath(BACKUPS_DIR);
        } catch (IOException e) {
            LOGGER.error("Failed to open backups folder: {}", e.getMessage());
        }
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

            boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
            GuiHelper.drawCard(
                    graphics, x, y, w, h,
                    hovered ? GuiColors.ROW_HOVER : GuiColors.SURFACE_CARD,
                    hovered ? GuiColors.BORDER_HOVERED : GuiColors.BORDER_IDLE
            );

            // Soft inset accent pill on the left indicating backup type
            if (h > 12) {
                graphics.fill(x + 4, y + 6, x + 6, y + h - 6, accentColor(backup.type()));
            }

            var font = Minecraft.getInstance().font;
            int lh = font.lineHeight;
            int textBlockH = lh * 2 + 2;
            int line1Y = y + (h - textBlockH) / 2;
            int line2Y = line1Y + lh + 2;

            // Split "Label  ·  date" into two clean stacked lines
            String display = backup.displayName();
            int sepIdx = display.indexOf("  ·  ");
            String label = sepIdx >= 0 ? display.substring(0, sepIdx) : display;
            String date = sepIdx >= 0 ? display.substring(sepIdx + 5) : "";
            String subLine = date.isEmpty()
                    ? backup.zipPath().getFileName().toString()
                    : date + "  ·  " + backup.zipPath().getFileName().toString();

            int textX = x + 3 + CARD_PADDING;
            int maxTextW = Math.max(40, w - (textX - x) - ACTION_AREA_WIDTH - CARD_PADDING - 10);

            //? if >=26.1 {
            graphics.text(font, font.plainSubstrByWidth(label, maxTextW), textX, line1Y, GuiColors.TEXT_PRIMARY, false);
            graphics.text(font, font.plainSubstrByWidth(subLine, maxTextW), textX, line2Y, GuiColors.TEXT_SECONDARY, false);
            //?} else {
            /*graphics.drawString(font, font.plainSubstrByWidth(label, maxTextW), textX, line1Y, GuiColors.TEXT_PRIMARY, false);
            graphics.drawString(font, font.plainSubstrByWidth(subLine, maxTextW), textX, line2Y, GuiColors.TEXT_SECONDARY, false);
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