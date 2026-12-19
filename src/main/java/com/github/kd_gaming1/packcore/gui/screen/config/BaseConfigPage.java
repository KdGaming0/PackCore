package com.github.kd_gaming1.packcore.gui.screen.config;

import com.daqem.uilib.gui.component.EmptyComponent;
import net.minecraft.client.input.MouseButtonEvent;

public abstract class BaseConfigPage extends EmptyComponent {

    public BaseConfigPage(int width, int height) {
        super(0, 0, width, height);
    }

    /** Called when this page becomes visible. Build all child components here. */
    public abstract void onEnter();

    /** Called when navigating away. Override for cleanup if needed. */
    public void onExit() {}

    /** Returns true when this page has an active modal overlay blocking background input. */
    public boolean isOverlayVisible() { return false; }

    /** Handles ESC when this page's modal overlay is active. */
    public void handleEsc() {}

    public boolean handleOverlayMouseClicked(MouseButtonEvent event, boolean doubleClick) { return false; }

    public boolean handleOverlayMouseReleased(MouseButtonEvent event) { return false; }

    public boolean handleOverlayMouseDragged(MouseButtonEvent event, double dx, double dy) { return false; }

    public boolean handleOverlayMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) { return false; }
}