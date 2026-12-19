package com.github.kd_gaming1.packcore.integration;

import com.replaymod.replay.ReplayModReplay;
import com.replaymod.replay.gui.screen.GuiReplayViewer;
import net.fabricmc.loader.api.FabricLoader;

import static com.github.kd_gaming1.packcore.PackCore.LOGGER;

/**
 * Optional integration with Replay Mod ({@code replaymod}).
 * Direct references to Replay Mod classes are isolated in {@link Bridge} so this class
 * can be loaded safely when Replay Mod is not installed.
 */
public final class ReplayModIntegration {

    public static final String MOD_ID = "replaymod";

    private ReplayModIntegration() {
    }

    public static boolean isLoaded() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }

    public static void openReplayViewer() {
        if (!isLoaded()) {
            return;
        }
        try {
            Bridge.openReplayViewer();
        } catch (Throwable t) {
            LOGGER.warn("[PackCore] Failed to open Replay Mod viewer", t);
        }
    }

    private static final class Bridge {
        private static void openReplayViewer() {
            new GuiReplayViewer(ReplayModReplay.instance).display();
        }
    }
}
