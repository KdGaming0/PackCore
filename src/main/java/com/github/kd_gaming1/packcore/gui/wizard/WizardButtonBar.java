package com.github.kd_gaming1.packcore.gui.wizard;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

/**
 * Bottom navigation bar for the Welcome Wizard.
 */
public class WizardButtonBar extends AbstractComponent {

    private static final Logger LOGGER = LogManager.getLogger();

    private static final int BTN_WIDTH = 92;
    private static final int BTN_HEIGHT = 20;
    private static final int ICON_SIZE = 20;
    private static final int PADDING_X = 12;
    private static final int BTN_GAP = 6;

    private static final WidgetSprites CONTINUE_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/continue_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/disabled_blank_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/hover_continue_gray_button")
    );

    private static final WidgetSprites PREVIOUS_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/previous_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/disabled_blank_gray_button"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/buttons/hover_previous_gray_button")
    );

    private static final WidgetSprites FLUXER_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/fluxericon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/fluxericon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/fluxericon")
    );

    private static final WidgetSprites DISCORD_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/discord_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/discord_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/discord_icon")
    );

    private static final WidgetSprites MODRINTH_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/modrinth_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/modrinth_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/modrinth_icon")
    );

    private static final WidgetSprites GITHUB_BUTTON = new WidgetSprites(
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/github_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/github_icon"),
            Identifier.fromNamespaceAndPath(MOD_ID, "menu/github_icon")
    );

    private final WizardNavigator navigator;
    private Runnable onFinish;
    private Runnable onSkipFinish;
    private boolean applySucceeded = false;

    private final ButtonWidget backButton;
    private final ButtonWidget skipButton;
    private final ButtonWidget continueButton;
    private final ButtonWidget finishButton;

    public WizardButtonBar(WizardNavigator navigator, int x, int y, int width, int height) {
        super(x, y, width, height);
        this.navigator = navigator;

        int btnY = (height - BTN_HEIGHT) / 2;
        int iconY = (height - ICON_SIZE) / 2;

        // Social icons — left side, Fluxer first if URL is configured
        int iconX = PADDING_X;
        String fluxerUrl = ModpackMetadata.getInstance().getFluxerUrl();

        if (!fluxerUrl.isBlank()) {
            ButtonWidget fluxer = new CustomButtonWidget(
                    iconX, iconY, ICON_SIZE, ICON_SIZE,
                    Component.literal(""),
                    FLUXER_BUTTON,
                    btn -> openUrlSafely(fluxerUrl)
            );
            fluxer.setTooltip(Tooltip.create(Component.translatable("gui.packcore.tooltip.fluxer")));
            this.addWidget(fluxer);
            iconX += ICON_SIZE + BTN_GAP;
        }

        ButtonWidget discord = new CustomButtonWidget(
                iconX, iconY, ICON_SIZE, ICON_SIZE,
                Component.literal(""),
                DISCORD_BUTTON,
                btn -> openUrlSafely(ModpackMetadata.getInstance().getDiscordUrl())
        );
        discord.setTooltip(Tooltip.create(Component.translatable("gui.packcore.tooltip.discord")));
        iconX += ICON_SIZE + BTN_GAP;

        ButtonWidget modrinth = new CustomButtonWidget(
                iconX, iconY, ICON_SIZE, ICON_SIZE,
                Component.literal(""),
                MODRINTH_BUTTON,
                btn -> openUrlSafely(ModpackMetadata.getInstance().getWebsiteUrl())
        );
        modrinth.setTooltip(Tooltip.create(Component.translatable("gui.packcore.tooltip.modrinth")));
        iconX += ICON_SIZE + BTN_GAP;

        ButtonWidget github = new CustomButtonWidget(
                iconX, iconY, ICON_SIZE, ICON_SIZE,
                Component.literal(""),
                GITHUB_BUTTON,
                btn -> openUrlSafely(ModpackMetadata.getInstance().getIssueTrackerUrl())
        );
        github.setTooltip(Tooltip.create(Component.translatable("gui.packcore.tooltip.github")));

        // Navigation buttons — right side
        continueButton = new CustomButtonWidget(
                width - PADDING_X - BTN_WIDTH, btnY, BTN_WIDTH, BTN_HEIGHT,
                Component.translatable("gui.packcore.wizard.button.continue"),
                CONTINUE_BUTTON,
                btn -> navigator.nextPage()
        );

        backButton = new CustomButtonWidget(
                width - PADDING_X - BTN_WIDTH * 2 - BTN_GAP, btnY, BTN_WIDTH, BTN_HEIGHT,
                Component.translatable("gui.packcore.wizard.button.back"),
                PREVIOUS_BUTTON,
                btn -> navigator.previousPage()
        );

        // Skip is only shown on the last page as a "skip applying" escape hatch.
        skipButton = new CustomButtonWidget(
                width - PADDING_X - BTN_WIDTH * 3 - BTN_GAP * 2, btnY, BTN_WIDTH, BTN_HEIGHT,
                Component.translatable("gui.packcore.wizard.button.skip"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> { if (onSkipFinish != null) onSkipFinish.run(); }
        );

        finishButton = new CustomButtonWidget(
                width - PADDING_X - BTN_WIDTH, btnY, BTN_WIDTH, BTN_HEIGHT,
                Component.translatable("gui.packcore.wizard.button.finish"),
                GuiHelper.BLANK_BUTTON_SPRITES,
                btn -> { if (onFinish != null) onFinish.run(); }
        );
        finishButton.active = false;
        finishButton.setTooltip(Tooltip.create(
                Component.translatable("gui.packcore.wizard.button.finish.locked_tooltip")));

        this.addWidget(discord);
        this.addWidget(modrinth);
        this.addWidget(github);
        this.addWidget(skipButton);
        this.addWidget(backButton);
        this.addWidget(continueButton);
        this.addWidget(finishButton);

        refresh();
    }

    /** Syncs button visibility, position, and active state with the current navigator position. */
    public void refresh() {
        boolean hasBack = navigator.hasPrevious();
        boolean isLastPage = navigator.isOnLastPage();

        backButton.visible = hasBack;
        backButton.active  = hasBack;

        continueButton.visible = !isLastPage;
        continueButton.active  = !isLastPage;

        boolean showSkip = isLastPage && !applySucceeded;
        skipButton.visible = showSkip;
        skipButton.active  = showSkip;

        finishButton.visible = isLastPage;

        continueButton.setFocused(false);
        backButton.setFocused(false);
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
        graphics.fill(x, y, x + w, y + h, GuiColors.WINDOW_HEADER);
        graphics.fill(x, y, x + w, y + 1, GuiColors.PANEL_DIVIDER);
    }

    /**
     * Enables or disables the Finish button.
     * Called by the screen once ConfirmApplyPage reports a successful applying.
     */
    public void setFinishEnabled(boolean enabled) {
        this.applySucceeded = enabled;
        finishButton.active = enabled;
        finishButton.setTooltip(enabled ? null : Tooltip.create(
                Component.translatable("gui.packcore.wizard.button.finish.locked_tooltip")));
        boolean showSkip = navigator.isOnLastPage() && !enabled;
        skipButton.visible = showSkip;
        skipButton.active = showSkip;
    }

    /** Registers a callback invoked when the user presses Finish. */
    public void setOnFinish(Runnable callback) {
        this.onFinish = callback;
    }

    /** Registers a callback invoked when the user presses Skip on the last page. */
    public void setOnSkipFinish(Runnable callback) {
        this.onSkipFinish = callback;
    }

    private static void openUrlSafely(String url) {
        if (url == null || url.isBlank()) {
            LOGGER.warn("Attempted to open an empty or null URL, skipping.");
            return;
        }
        try {
            Blaze3D.openUri(URI.create(url));
        } catch (Exception e) {
            LOGGER.warn("Couldn't open uri '{}'", url, e);
        }
    }
}