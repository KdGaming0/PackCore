package com.github.kd_gaming1.packcore.gui.screen;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.ImageBackground;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardButtonBar;
import com.github.kd_gaming1.packcore.gui.wizard.WizardContentPanel;
import com.github.kd_gaming1.packcore.gui.wizard.WizardHeaderComponent;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.gui.wizard.WizardStep;
import com.github.kd_gaming1.packcore.gui.wizard.WizardSteps;
import com.github.kd_gaming1.packcore.gui.wizard.WizardVersionStore;
import com.github.kd_gaming1.packcore.gui.wizard.page.ConfirmApplyPage;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class WelcomeWizardScreen extends AbstractScreen {

    private static final int HEADER_HEIGHT = 42;
    private static final int FOOTER_HEIGHT = 32;
    private static final int OUTER_MARGIN = 12;
    private static final int MAX_WINDOW_WIDTH = 820;
    private static final int MAX_WINDOW_HEIGHT = 520;

    private int windowX;
    private int windowY;
    private int windowW;
    private int windowH;

    private WizardState wizardState;
    private WizardNavigator navigator;

    private WizardHeaderComponent headerComponent;
    private WizardButtonBar buttonBar;
    private ConfirmApplyPage confirmApplyPage;

    private final Screen lastScreen;
    private final List<WizardStep> runSteps;

    private WelcomeWizardScreen(Screen lastScreen, List<WizardStep> runSteps) {
        super(Component.translatable("gui.packcore.wizard.title", ModpackMetadata.getInstance().getModpackName()));
        this.lastScreen = lastScreen;
        this.runSteps = runSteps;
        setBackground(new ImageBackground(
                Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/welcome_bg.png"),
                1920, 1080,
                ImageBackground.BackgroundMode.STRETCH
        ));
    }

    /** The full wizard for new users: every available step + Confirm &amp; Apply. */
    public static WelcomeWizardScreen full(Screen lastScreen) {
        return new WelcomeWizardScreen(lastScreen, WizardSteps.available());
    }

    /** Preview wizard showing all registered steps regardless of mod availability (dev/testing). */
    public static WelcomeWizardScreen previewAll(Screen lastScreen) {
        return new WelcomeWizardScreen(lastScreen, WizardSteps.all());
    }

    /**
     * A focused wizard showing only the given steps (plus Confirm &amp; Apply). Used by the
     * post-update "new pages" flow and the {@code /packcore wizard <id>} command. Unknown or
     * unavailable ids are dropped.
     */
    public static WelcomeWizardScreen forSteps(Screen lastScreen, List<String> stepIds) {
        // Pull in coupled steps (declared via WizardStep#requires) so cross-step state — e.g. the
        // Caxton font folded into the resource-pack selection — is always applied as a unit.
        Set<String> wanted = new LinkedHashSet<>(stepIds);
        Deque<String> pending = new ArrayDeque<>(stepIds);
        while (!pending.isEmpty()) {
            WizardStep step = WizardSteps.byId(pending.poll());
            if (step == null) continue;
            for (String required : step.requires()) {
                if (wanted.add(required)) pending.add(required);
            }
        }

        // Keep registry order (= apply order) and drop unavailable steps.
        List<WizardStep> resolved = WizardSteps.available().stream()
                .filter(step -> wanted.contains(step.id()))
                .toList();
        return new WelcomeWizardScreen(lastScreen, resolved);
    }

    @Override
    protected void init() {
        windowW = Math.max(360, Math.min(width - OUTER_MARGIN * 2, MAX_WINDOW_WIDTH));
        windowH = Math.max(240, Math.min(height - OUTER_MARGIN * 2, MAX_WINDOW_HEIGHT));
        windowX = (width - windowW) / 2;
        windowY = (height - windowH) / 2;

        boolean firstOpen = wizardState == null;

        if (firstOpen) {
            wizardState = new WizardState();
            navigator = new WizardNavigator(wizardState);
            registerPages();
            navigator.initialize();
            navigator.getPages().forEach(BaseWizardPage::preloadAssets);
        } else {
            resizePages();
        }

        buildLayout();
        wireEvents();

        super.init();
    }

    private void registerPages() {
        int contentWidth = windowW;
        int pageHeight = Math.max(120, windowH - HEADER_HEIGHT - FOOTER_HEIGHT - WizardContentPanel.HINT_BAR_HEIGHT);

        for (WizardStep step : runSteps) {
            BaseWizardPage page = step.createPage(wizardState, navigator, contentWidth, pageHeight);
            page.setReopenHint(reopenHintFor(step.id()));
            navigator.addPage(page);
        }

        confirmApplyPage = new ConfirmApplyPage(wizardState, navigator, contentWidth, pageHeight, runSteps);
        confirmApplyPage.setReopenHint(Component.translatable("gui.packcore.wizard.reopen_hint.default"));
        navigator.addPage(confirmApplyPage);
    }

    private static Component reopenHintFor(String stepId) {
        return switch (stepId) {
            case "support_welcome" -> Component.translatable("gui.packcore.wizard.reopen_hint.default");
            case "config_packs" -> Component.translatable("gui.packcore.wizard.reopen_hint.config_packs");
            case "main_menu_design" -> Component.translatable("gui.packcore.wizard.reopen_hint.main_menu_design");
            case "performance" -> Component.translatable("gui.packcore.wizard.reopen_hint.performance");
            case "resource_packs" -> Component.translatable("gui.packcore.wizard.reopen_hint.resource_packs");
            default -> Component.translatable("gui.packcore.wizard.reopen_hint.step", stepId);
        };
    }

    /** Updates the size of each existing page after a window resize, then re-enters the current page. */
    private void resizePages() {
        int contentWidth = windowW;
        int pageHeight = Math.max(120, windowH - HEADER_HEIGHT - FOOTER_HEIGHT - WizardContentPanel.HINT_BAR_HEIGHT);

        for (BaseWizardPage page : navigator.getPages()) {
            page.setWidth(contentWidth);
            page.setHeight(pageHeight);
        }

        // Re-enter the current page so it rebuilds its child components at the new size
        navigator.getCurrentPage().onEnter();
    }

    private void buildLayout() {
        // Subtle full-screen scrim + soft drop shadow behind the centered window
        addComponent(new AbstractComponent(0, 0, width, height) {
            //? if >=26.1 {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            //?} else {
            /*@Override
            public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            *///?}
                graphics.fill(0, 0, pw, ph, GuiColors.SCREEN_SCRIM);
                com.github.kd_gaming1.packcore.gui.util.GuiHelper.drawWindowShadow(graphics, windowX, windowY, windowW, windowH);
            }
        });

        headerComponent = new WizardHeaderComponent(windowX, windowY, windowW, HEADER_HEIGHT, navigator);
        addComponent(headerComponent);

        int contentHeight = windowH - HEADER_HEIGHT - FOOTER_HEIGHT;
        WizardContentPanel contentPanel = new WizardContentPanel(
                windowX, windowY + HEADER_HEIGHT,
                windowW, contentHeight,
                navigator
        );
        addComponent(contentPanel);

        buttonBar = new WizardButtonBar(navigator, windowX, windowY + windowH - FOOTER_HEIGHT, windowW, FOOTER_HEIGHT);
        addComponent(buttonBar);
    }

    private void wireEvents() {
        // When apply succeeds, unlock the Finish button
        confirmApplyPage.setOnApplySucceeded(() -> buttonBar.setFinishEnabled(true));
        // Re-apply persisted confirm state after screen init/reload.
        buttonBar.setFinishEnabled(confirmApplyPage.isApplyCompleted());

        // Finish — settings have been applied; mark complete and close
        buttonBar.setOnFinish(() -> {
            markWizardComplete();
            boolean openedFromTitle = lastScreen instanceof TitleScreen;
            if (openedFromTitle) {
                Minecraft.getInstance().gui.setScreen(resolvePostWizardScreen());
            } else {
                Minecraft.getInstance().gui.setScreen(lastScreen);
            }
        });

        // Skip on the last page — close without applying; still marks complete
        buttonBar.setOnSkipFinish(() -> {
            markWizardComplete();
            Minecraft.getInstance().gui.setScreen(lastScreen);
        });

        navigator.setOnPageChange(event -> {
            headerComponent.onPageChanged();
            buttonBar.setFinishEnabled(confirmApplyPage.isApplyCompleted());
            buttonBar.refresh();
        });
    }

    /** Records every shown step as applied at its current version, on Finish or Skip. */
    private void markWizardComplete() {
        WizardVersionStore.load().markApplied(runSteps);
    }

    private Screen resolvePostWizardScreen() {
        return switch (PackCoreConfig.menuStyle) {
            case MODERN -> new SBETitleScreen();
            case MODERN_MINIMAL -> new SBETitleScreen(false);
            case MINIMAL -> new PackCoreTitleScreen();
        };
    }

    private boolean isModalOverlayActive() {
        return navigator != null && navigator.getCurrentPage().isOverlayVisible();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        if (isModalOverlayActive()) return false;
        // Block screen closure when there are previous pages — keyPressed handles the actual navigation.
        return !navigator.hasPrevious();
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent keyEvent) {
        if (isModalOverlayActive()) {
            if (keyEvent.isEscape()) {
                navigator.getCurrentPage().handleEsc();
            }
            return true;
        }
        if (keyEvent.isEscape() && navigator.hasPrevious()) {
            navigator.previousPage();
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent characterEvent) {
        if (isModalOverlayActive()) {
            return true;
        }
        return super.charTyped(characterEvent);
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
        if (isModalOverlayActive()) {
            return navigator.getCurrentPage().handleOverlayMouseClicked(event, doubleClick);
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        if (isModalOverlayActive()) {
            return navigator.getCurrentPage().handleOverlayMouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
        if (isModalOverlayActive()) {
            return navigator.getCurrentPage().handleOverlayMouseDragged(event, dx, dy);
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isModalOverlayActive()) {
            return navigator.getCurrentPage().handleOverlayMouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(lastScreen);
    }
}
