package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.daqem.uilib.gui.widget.EditBoxWidget;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.daqem.uilib.util.ValidationErrors;
import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.configpack.ConfigPackBuilder;
import com.github.kd_gaming1.packcore.configpack.ConfigPackMeta;
import com.github.kd_gaming1.packcore.gui.component.FileTreeBuilder;
import com.github.kd_gaming1.packcore.gui.component.FileTreeComponent;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.util.ToastHelper;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import com.github.kd_gaming1.packcore.util.ScreenResolution;
import com.mojang.blaze3d.Blaze3D;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class ExportPage extends BaseConfigPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ExportPage");

    private static final Path EXPORTS_DIR = PackCore.PACKCORE_DIR.resolve("user_configs");

    private static final Executor IO_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private static final int PADDING = 12;
    private static final int FIELD_HEIGHT = 18;
    private static final int FIELD_GAP = 8;
    private static final int COL_GAP = 8;
    private static final int LABEL_GAP = 3;
    private static final int BUTTON_WIDTH = 140;
    private static final int OPEN_BTN_WIDTH = 150;
    private static final int BUTTON_HEIGHT = 18;

    private static final Set<String> HIDDEN_PATHS = Set.of(
            "logs", "crash-reports", "screenshots", "saves", "packcore",
            "replay_recordings", "debug", "resourcepacks", "shaderpacks",
            "cache", "data", "datapacks", "downloads", "meowdding-repo-cache",
            "moddata", "mods", "skyblock-repo-cache", "command_history.txt", "icon.png",
            "usercache.json", "realms_persistence.json", "config/firmament/profiles", "config/skyocean/data",
            "config/skyhanni/repo", "config/skyhanni/logs", "config/skyhanni/backup",
            "config/skyblocker/item-repo", "config/skyblocker/config_backups",
            "config/skyblocker/backpack-preview", "config/SBO", "config/sbo", "config/notenoughupdates"
    );

    private EditBoxWidget nameField;
    private EditBoxWidget versionField;
    private EditBoxWidget authorField;
    private EditBoxWidget descriptionField;
    private EditBoxWidget resolutionField;
    private EditBoxWidget guiScaleField;
    private FileTreeComponent fileTree;
    private CustomButtonWidget exportBtn;

    private boolean pageActive = false;
    private boolean exportInProgress = false;
    private boolean nameFieldTouched = false;
    private boolean nameAlreadyExists = false;
    private int scanGeneration = 0;

    public ExportPage(int width, int height) {
        super(width, height);
    }

    @Override
    public void onEnter() {
        pageActive = true;
        nameFieldTouched = false;
        nameAlreadyExists = false;
        scanGeneration++;
        this.clear();
        fileTree = null;

        int leftWidth = (int) (getWidth() * 0.48f);
        int rightWidth = getWidth() - leftWidth - 1;

        EmptyComponent leftPanel = new EmptyComponent(0, 0, leftWidth, getHeight());
        EmptyComponent rightPanel = new EmptyComponent(leftWidth + 1, 0, rightWidth, getHeight());

        buildLeftPanel(leftPanel, leftWidth);
        buildRightPanel(rightPanel, rightWidth, scanGeneration);

        this.addComponent(leftPanel);
        this.addComponent(createPanelDivider(leftWidth, getHeight()));
        this.addComponent(rightPanel);
    }

    @Override
    public void onExit() {
        pageActive = false;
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

    private void buildLeftPanel(EmptyComponent panel, int width) {
        var font = Minecraft.getInstance().font;
        int innerWidth = width - PADDING * 2;
        int fieldWidth = Math.max(80, innerWidth - 8);
        int halfWidth = (fieldWidth - COL_GAP) / 2;
        int fieldStride = font.lineHeight + LABEL_GAP + FIELD_HEIGHT + FIELD_GAP;

        panel.addComponent(new TextComponent(PADDING, PADDING,
                Component.translatable("gui.packcore.export.metadata.heading"), GuiColors.TEXT_PRIMARY));

        int scrollY = PADDING + font.lineHeight + 8;
        int buttonsY = getHeight() - PADDING - BUTTON_HEIGHT;
        int scrollHeight = Math.max(40, buttonsY - scrollY - 10);

        EmptyComponent container = new EmptyComponent(0, 0, fieldWidth, 0);
        int currentY = 2;

        // Row 1: Config Name (full width; no red error border until user edits it; warns if file exists)
        int nameRowY = currentY;
        container.addComponent(new AbstractComponent(0, nameRowY, fieldWidth, font.lineHeight) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth();
                String label = Component.translatable("gui.packcore.export.field.name").getString();
                //? if >=26.1 {
                graphics.text(font, label, x, y, GuiColors.TEXT_SECONDARY, false);
                //?} else {
                /*graphics.drawString(font, label, x, y, GuiColors.TEXT_SECONDARY, false);
                 *///?}
                if (nameAlreadyExists) {
                    String warn = Component.translatable("gui.packcore.export.warning.name_exists").getString();
                    int maxWarnW = Math.max(0, w - font.width(label) - 8);
                    String trimmed = font.plainSubstrByWidth(warn, maxWarnW);
                    //? if >=26.1 {
                    graphics.text(font, trimmed, x + w - font.width(trimmed), y, GuiColors.WARNING, false);
                    //?} else {
                    /*graphics.drawString(font, trimmed, x + w - font.width(trimmed), y, GuiColors.WARNING, false);
                     *///?}
                }
            }
        });
        nameField = new EditBoxWidget(font, 0, currentY + font.lineHeight + LABEL_GAP,
                fieldWidth, FIELD_HEIGHT, Component.translatable("gui.packcore.export.field.name")) {
            @Override
            public List<Component> validateInput(String input) {
                if (!input.isEmpty()) {
                    nameFieldTouched = true;
                }
                List<Component> errors = new ArrayList<>();
                if (nameFieldTouched && input.isBlank()) {
                    errors.add(ValidationErrors.minLength(1));
                }
                updateExportButton();
                return errors;
            }
        };
        nameField.setValue("");
        nameField.setHint(Component.translatable("gui.packcore.export.field.name.placeholder"));
        container.addWidget(nameField);
        currentY += fieldStride;

        // Row 2: Version | Author
        versionField = addValidatedField(container, 0, halfWidth, currentY,
                "gui.packcore.export.field.version", "1.0.0", input -> {
                    if (!input.matches("\\d+\\.\\d+(\\.\\d+)?(-.*)?"))
                        return List.of(ValidationErrors.pattern("e.g. 1.0.0"));
                    return List.of();
                });
        authorField = addPlainField(container, halfWidth + COL_GAP, fieldWidth - halfWidth - COL_GAP, currentY,
                "gui.packcore.export.field.author", ModpackMetadata.getInstance().getAuthor());
        currentY += fieldStride;

        // Row 3: Resolution | GUI Scale
        ScreenResolution.ScreenSize screenSize = ScreenResolution.detectFromRunningGame();
        resolutionField = addValidatedField(container, 0, halfWidth, currentY,
                "gui.packcore.export.field.resolution", screenSize.width() + "x" + screenSize.height(), input -> {
                    if (!input.matches("\\d+[x×]\\d+"))
                        return List.of(ValidationErrors.pattern("e.g. 1920x1080"));
                    return List.of();
                });
        int currentGuiScale = Minecraft.getInstance().options.guiScale().get();
        guiScaleField = addValidatedField(container, halfWidth + COL_GAP, fieldWidth - halfWidth - COL_GAP, currentY,
                "gui.packcore.export.field.gui_scale", String.valueOf(currentGuiScale), input -> {
                    try {
                        int value = Integer.parseInt(input.trim());
                        if (value < 0) return List.of(ValidationErrors.pattern("Must be 0 or greater"));
                    } catch (NumberFormatException e) {
                        return List.of(ValidationErrors.pattern("Must be a whole number"));
                    }
                    return List.of();
                });
        currentY += fieldStride;

        // Row 4: Description (full width)
        descriptionField = addPlainField(container, 0, fieldWidth, currentY,
                "gui.packcore.export.field.description", "");
        descriptionField.setHint(Component.translatable("gui.packcore.export.field.description.placeholder"));
        currentY += fieldStride;

        container.setHeight(currentY + 2);

        ScrollContainerWidget scroll = new ScrollContainerWidget(innerWidth, scrollHeight);
        scroll.addComponent(container);
        EmptyComponent scrollWrapper = new EmptyComponent(PADDING, scrollY, innerWidth, scrollHeight);
        scrollWrapper.addWidget(scroll);
        panel.addComponent(scrollWrapper);

        int btnW = Math.min(BUTTON_WIDTH, Math.max(96, innerWidth));
        int exportBtnX = PADDING + (innerWidth - btnW) / 2;
        Component exportLabel = Component.translatable(exportInProgress
                ? "gui.packcore.export.button.exporting"
                : "gui.packcore.export.button.export");
        exportBtn = new CustomButtonWidget(exportBtnX, buttonsY, btnW, BUTTON_HEIGHT,
                exportLabel,
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> doExportAsync());
        exportBtn.active = false;
        panel.addWidget(exportBtn);
        updateExportButton();
    }

    /** Builds the right panel immediately with a loading placeholder, then fills the tree async. */
    private void buildRightPanel(EmptyComponent panel, int width, int generation) {
        var font = Minecraft.getInstance().font;
        int innerWidth = width - PADDING * 2;
        int lh = font.lineHeight;
        int headerY = PADDING;
        int treeY = headerY + lh + 6;
        int buttonsY = getHeight() - PADDING - BUTTON_HEIGHT;
        int treeHeight = Math.max(40, buttonsY - treeY - 10);

        panel.addComponent(new AbstractComponent(PADDING, headerY, innerWidth, lh) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
                //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                int x = getTotalX(), y = getTotalY(), w = getWidth();
                String heading = Component.translatable("gui.packcore.export.files.heading").getString();
                //? if >=26.1 {
                graphics.text(font, heading, x, y, GuiColors.TEXT_PRIMARY, false);
                //?} else {
                /*graphics.drawString(font, heading, x, y, GuiColors.TEXT_PRIMARY, false);
                 *///?}
                if (fileTree != null) {
                    int selectedCount = fileTree.getSelectedPaths().size();
                    int totalCount = fileTree.getTotalFileCount();
                    String status = selectedCount > 0
                            ? Component.translatable("gui.packcore.config.files.selected_count", selectedCount, totalCount).getString()
                            : Component.translatable("gui.packcore.config.files.total_count", totalCount).getString();
                    //? if >=26.1 {
                    graphics.text(font, status, x + w - font.width(status), y,
                            selectedCount > 0 ? GuiColors.ACCENT : GuiColors.TEXT_HINT, false);
                    //?} else {
                    /*graphics.drawString(font, status, x + w - font.width(status), y,
                            selectedCount > 0 ? GuiColors.ACCENT : GuiColors.TEXT_HINT, false);
                     *///?}
                }
            }
        });

        // Subtle recessed backdrop for the tree
        panel.addComponent(new AbstractComponent(PADDING, treeY, innerWidth, treeHeight) {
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

        EmptyComponent treeSlot = new EmptyComponent(PADDING + 4, treeY + 4, Math.max(40, innerWidth - 8), Math.max(20, treeHeight - 8));
        treeSlot.addComponent(new TextComponent(4, 4, Component.literal("Loading files…"), GuiColors.TEXT_HINT));
        panel.addComponent(treeSlot);

        int openBtnW = Math.min(OPEN_BTN_WIDTH, Math.max(100, innerWidth));
        int openBtnX = PADDING + (innerWidth - openBtnW) / 2;
        panel.addWidget(new CustomButtonWidget(openBtnX, buttonsY, openBtnW, BUTTON_HEIGHT,
                Component.translatable("gui.packcore.export.button.open_folder"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> openExportsFolder()));

        final int capturedTreeWidth = treeSlot.getWidth();
        final int capturedTreeHeight = treeSlot.getHeight();

        CompletableFuture.supplyAsync(
                () -> {
                    try {
                        return FileTreeBuilder.fromDirectory(FabricLoader.getInstance().getGameDir(), HIDDEN_PATHS);
                    } catch (IOException e) {
                        LOGGER.error("Failed to build directory tree: {}", e.getMessage());
                        return null;
                    }
                },
                IO_EXECUTOR
        ).thenAccept(root -> Minecraft.getInstance().execute(() -> {
            if (!pageActive || scanGeneration != generation) return;
            if (!(Minecraft.getInstance().gui.screen() instanceof ConfigScreen)) return;

            treeSlot.clear();

            if (root == null) {
                treeSlot.addComponent(new TextComponent(4, 4,
                        Component.literal("Error reading game folder."), GuiColors.ERROR));
            } else {
                fileTree = new FileTreeComponent(0, 0, capturedTreeWidth, capturedTreeHeight, root);
                fileTree.setOnSelectionChanged(this::updateExportButton);
                treeSlot.addComponent(fileTree);
                updateExportButton();
            }

            treeSlot.updateParentPosition(
                    treeSlot.getParentX(), treeSlot.getParentY(),
                    treeSlot.getWidth(), treeSlot.getHeight());
        }));
    }

    private EditBoxWidget addValidatedField(EmptyComponent panel, int x, int fieldWidth, int y,
                                            String labelKey, String defaultValue,
                                            Function<String, List<Component>> validator) {
        var font = Minecraft.getInstance().font;
        panel.addComponent(new TextComponent(x, y, Component.translatable(labelKey), GuiColors.TEXT_SECONDARY));

        EditBoxWidget field = new EditBoxWidget(font, x, y + font.lineHeight + LABEL_GAP,
                fieldWidth, FIELD_HEIGHT, Component.translatable(labelKey)) {
            @Override
            public List<Component> validateInput(String input) {
                List<Component> errors = new ArrayList<>(validator.apply(input));
                updateExportButton();
                return errors;
            }
        };
        field.setValue(defaultValue);
        panel.addWidget(field);
        return field;
    }

    private EditBoxWidget addPlainField(EmptyComponent panel, int x, int fieldWidth, int y,
                                        String labelKey, String defaultValue) {
        var font = Minecraft.getInstance().font;
        panel.addComponent(new TextComponent(x, y, Component.translatable(labelKey), GuiColors.TEXT_SECONDARY));

        EditBoxWidget field = new EditBoxWidget(font, x, y + font.lineHeight + LABEL_GAP,
                fieldWidth, FIELD_HEIGHT, Component.translatable(labelKey));
        field.setValue(defaultValue);
        panel.addWidget(field);
        return field;
    }

    private void updateExportButton() {
        if (exportBtn == null) return;

        if (exportInProgress) {
            exportBtn.active = false;
            exportBtn.setMessage(Component.translatable("gui.packcore.export.button.exporting"));
            exportBtn.setTooltip(null);
            return;
        }

        exportBtn.setMessage(Component.translatable("gui.packcore.export.button.export"));

        boolean nameOk = nameField != null && !nameField.getValue().isBlank();
        nameAlreadyExists = nameOk && Files.exists(EXPORTS_DIR.resolve(toZipName(nameField.getValue().trim())));
        boolean versionOk = versionField != null && versionField.getValue().matches("\\d+\\.\\d+(\\.\\d+)?(-.*)?");
        boolean resOk = resolutionField != null && resolutionField.getValue().matches("\\d+[x×]\\d+");
        boolean guiScaleOk = guiScaleField != null && isValidGuiScale(guiScaleField.getValue());
        boolean filesSelected = fileTree != null && !fileTree.getSelectedPaths().isEmpty();

        exportBtn.active = nameOk && versionOk && resOk && guiScaleOk && filesSelected;

        if (exportBtn.active) {
            if (nameAlreadyExists) {
                exportBtn.setTooltip(Tooltip.create(Component.translatable(
                        "gui.packcore.export.tooltip.name_exists", toZipName(nameField.getValue().trim()))));
            } else {
                exportBtn.setTooltip(null);
            }
            return;
        }

        List<Component> reasons = new ArrayList<>();
        if (!nameOk) reasons.add(Component.translatable("gui.packcore.export.tooltip.missing_name"));
        if (!versionOk) reasons.add(Component.translatable("gui.packcore.export.tooltip.missing_version"));
        if (!resOk) reasons.add(Component.translatable("gui.packcore.export.tooltip.missing_resolution"));
        if (!guiScaleOk) reasons.add(Component.translatable("gui.packcore.export.tooltip.missing_gui_scale"));
        if (!filesSelected) reasons.add(Component.translatable("gui.packcore.export.tooltip.missing_files"));

        var tooltipText = Component.empty();
        for (int i = 0; i < reasons.size(); i++) {
            if (i > 0) tooltipText.append("\n");
            tooltipText.append(reasons.get(i));
        }

        exportBtn.setTooltip(Tooltip.create(tooltipText));
    }

    private static boolean isValidGuiScale(String input) {
        try {
            return Integer.parseInt(input.trim()) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void doExportAsync() {
        if (exportInProgress || nameField == null || nameField.getValue().isBlank()) return;

        String name = nameField.getValue().trim();
        String version = versionField != null ? versionField.getValue().trim() : "1.0.0";
        String author = authorField != null ? authorField.getValue().trim() : "";
        String description = descriptionField != null ? descriptionField.getValue().trim() : "";
        String resolution = resolutionField != null ? resolutionField.getValue().trim() : "1920x1080";

        int targetWidth = 1920;
        int targetHeight = 1080;
        try {
            String[] parts = resolution.split("[x×]");
            if (parts.length == 2) {
                targetWidth = Integer.parseInt(parts[0].trim());
                targetHeight = Integer.parseInt(parts[1].trim());
            }
        } catch (NumberFormatException ignored) {}

        int guiScale = 0;
        if (guiScaleField != null) {
            try {
                guiScale = Integer.parseInt(guiScaleField.getValue().trim());
            } catch (NumberFormatException ignored) {}
        }

        ConfigPackMeta meta = ConfigPackMeta.builder(version, targetWidth, targetHeight, guiScale)
                .name(name)
                .description(description.isEmpty() ? null : description)
                .author(author.isEmpty() ? null : author)
                .build();

        List<String> selectedPaths = fileTree != null ? List.copyOf(fileTree.getSelectedPaths()) : List.of();
        if (selectedPaths.isEmpty()) {
            LOGGER.warn("No files selected for export.");
            return;
        }

        String zipName = toZipName(name);
        Path gameDir = FabricLoader.getInstance().getGameDir();

        exportInProgress = true;
        updateExportButton();

        CompletableFuture.supplyAsync(
                () -> {
                    try {
                        ConfigPackBuilder.zipFiles(gameDir, selectedPaths, zipName, meta);
                        LOGGER.info("Exported config pack: {}", zipName);
                        return true;
                    } catch (IOException e) {
                        LOGGER.error("Export failed: {}", e.getMessage());
                        return false;
                    }
                },
                IO_EXECUTOR
        ).thenAccept(success -> Minecraft.getInstance().execute(() -> {
            exportInProgress = false;
            if (success) {
                ToastHelper.showExportCreated(zipName);
            } else {
                ToastHelper.showExportFailed();
            }
            if (pageActive && Minecraft.getInstance().gui.screen() instanceof ConfigScreen) {
                updateExportButton();
            }
        }));
    }

    private static String toZipName(String name) {
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_") + ".zip";
    }

    private void openExportsFolder() {
        try {
            Files.createDirectories(EXPORTS_DIR);
            Blaze3D.openPath(EXPORTS_DIR);
        } catch (IOException e) {
            LOGGER.error("Failed to open exports folder: {}", e.getMessage());
        }
    }
}
