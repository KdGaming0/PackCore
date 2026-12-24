package com.github.kd_gaming1.packcore.telemetry;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Notes which PackCore action failed, by fixed name, for the next setup report.
 *
 * <p>Kept free of Minecraft classes because it is also called before the game has launched.
 */
public final class TelemetryFailures {

    static final TelemetryInstallStore STORE = new TelemetryInstallStore(
            FabricLoader.getInstance().getGameDir().resolve("packcore").resolve("telemetry_install.json"));

    private TelemetryFailures() {}

    public static void record(String name) {
        if (PackCoreConfig.telemetryEnabled) {
            STORE.recordFailure(name);
        }
    }
}
