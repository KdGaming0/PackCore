package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.util.ImageBackground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class ConfigScreen extends AbstractScreen {

    private static final int HEADER_HEIGHT = 34;
    private static final int OUTER_MARGIN = 12;
    private static final int MAX_WINDOW_WIDTH = 820;
    private static final int MAX_WINDOW_HEIGHT = 520;

    private ConfigTab activeTab = ConfigTab.CONFIGURATION;

    private ConfigurationPage configPage;
    private ExportPage exportPage;
    private BackupsPage backupsPage;
    private ImportPage importPage;

    private ConfigScreenHeader header;
    private ConfigContentPanel contentPanel;

    public ConfigScreen() {
        super(Component.translatable("gui.packcore.config.title"));
        setBackground(new ImageBackground(
                Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/welcome_bg.png"),
                1920, 1080,
                ImageBackground.BackgroundMode.STRETCH
        ));
    }

    @Override
    protected void init() {
        int windowW = Math.max(320, Math.min(width - OUTER_MARGIN * 2, MAX_WINDOW_WIDTH));
        int windowH = Math.max(220, Math.min(height - OUTER_MARGIN * 2, MAX_WINDOW_HEIGHT));
        int windowX = (width - windowW) / 2;
        int windowY = (height - windowH) / 2;

        int contentWidth = windowW;
        int contentHeight = windowH - HEADER_HEIGHT;

        boolean firstInit = configPage == null;

        if (firstInit) {
            configPage = new ConfigurationPage(contentWidth, contentHeight);
            exportPage = new ExportPage(contentWidth, contentHeight);
            backupsPage = new BackupsPage(contentWidth, contentHeight);
            importPage = new ImportPage(contentWidth, contentHeight);
            getCurrentPage().onEnter();
        } else {
            resizePages(contentWidth, contentHeight);
        }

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
                GuiHelper.drawWindowShadow(graphics, windowX, windowY, windowW, windowH);
            }
        });

        header = new ConfigScreenHeader(
                windowX, windowY, windowW, HEADER_HEIGHT,
                activeTab, this::switchTab,
                () -> Minecraft.getInstance().gui.setScreen(null)
        );
        addComponent(header);

        contentPanel = new ConfigContentPanel(windowX, windowY + HEADER_HEIGHT, contentWidth, contentHeight);
        contentPanel.setPage(getCurrentPage());
        addComponent(contentPanel);

        super.init();
    }

    private void resizePages(int width, int height) {
        for (BaseConfigPage page : allPages()) {
            page.setWidth(width);
            page.setHeight(height);
        }
        getCurrentPage().onEnter();
    }

    private void switchTab(ConfigTab tab) {
        if (tab == activeTab) return;
        getCurrentPage().onExit();
        activeTab = tab;
        header.setActiveTab(tab);
        getCurrentPage().onEnter();
        contentPanel.setPage(getCurrentPage());
    }

    private BaseConfigPage getCurrentPage() {
        return switch (activeTab) {
            case CONFIGURATION -> configPage;
            case BACKUPS -> backupsPage;
            case EXPORT -> exportPage;
            case IMPORT -> importPage;
        };
    }

    private BaseConfigPage[] allPages() {
        return new BaseConfigPage[]{ configPage, backupsPage, exportPage, importPage };
    }

    /** Returns true when the active page has a modal overlay blocking all input. */
    private boolean isModalOverlayActive() {
        BaseConfigPage current = getCurrentPage();
        return current != null && current.isOverlayVisible();
    }

    @Override
    public void removed() {
        BaseConfigPage current = getCurrentPage();
        if (current != null) {
            current.onExit();
        }
        super.removed();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        // Just block screen closure when overlay is active; don't act on it here.
        return !isModalOverlayActive();
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent keyEvent) {
        if (isModalOverlayActive()) {
            // ESC closes the overlay; all other keys are swallowed.
            if (keyEvent.isEscape()) {
                getCurrentPage().handleEsc();
            }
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
            return getCurrentPage().handleOverlayMouseClicked(event, doubleClick);
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        if (isModalOverlayActive()) {
            return getCurrentPage().handleOverlayMouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
        if (isModalOverlayActive()) {
            return getCurrentPage().handleOverlayMouseDragged(event, dx, dy);
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isModalOverlayActive()) {
            return getCurrentPage().handleOverlayMouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
