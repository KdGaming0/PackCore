package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.SummaryRow;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.gui.wizard.WizardStep;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Step: Telemetry &amp; Privacy — separate opt-outs for usage telemetry and active user counting. */
public final class TelemetryStep implements WizardStep {

    public static final String STATE_KEY_TELEMETRY = "telemetryEnabled";
    public static final String STATE_KEY_ACTIVE_USER = "activeUserCountEnabled";

    @Override
    public String id() {
        return "telemetry";
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public BaseWizardPage createPage(WizardState state, WizardNavigator navigator, int width, int height) {
        return new TelemetryPage(state, navigator, width, height);
    }

    @Override
    public List<SummaryRow> summaryRows(WizardState state) {
        boolean usageEnabled = readBool(state, STATE_KEY_TELEMETRY, PackCoreConfig.telemetryEnabled);
        boolean activeUserEnabled = readBool(state, STATE_KEY_ACTIVE_USER, PackCoreConfig.activeUserCountEnabled);
        return List.of(
                SummaryRow.of(
                        id(),
                        Component.translatable("gui.packcore.wizard.telemetry.usage.title").getString(),
                        Component.translatable(usageEnabled
                                ? "gui.packcore.wizard.telemetry.status.on"
                                : "gui.packcore.wizard.telemetry.status.off"),
                        !usageEnabled
                ),
                SummaryRow.of(
                        id(),
                        Component.translatable("gui.packcore.wizard.telemetry.active_user.title").getString(),
                        Component.translatable(activeUserEnabled
                                ? "gui.packcore.wizard.telemetry.status.on"
                                : "gui.packcore.wizard.telemetry.status.off"),
                        !activeUserEnabled
                )
        );
    }

    @Override
    public void apply(WizardState state) {
        PackCoreConfig.telemetryEnabled = readBool(state, STATE_KEY_TELEMETRY, PackCoreConfig.telemetryEnabled);
        PackCoreConfig.activeUserCountEnabled = readBool(state, STATE_KEY_ACTIVE_USER, PackCoreConfig.activeUserCountEnabled);
        MidnightConfig.write(PackCore.MOD_ID);
    }

    public static boolean readBool(WizardState state, String key, boolean fallback) {
        String raw = state.getSelection(key);
        if (raw == null) {
            return fallback;
        }
        return Boolean.parseBoolean(raw);
    }
}
