package com.github.kd_gaming1.packcore.gui.wizard;

import com.github.kd_gaming1.packcore.gui.wizard.page.ConfigPackStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.DungeonRoutesStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.IconographicStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.ItemBackgroundStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.MainMenuDesignStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.PerformanceStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.ResourcePackStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.StorageDesignStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.SupportWelcomeStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.SwordBlockStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.TabDesignStep;
import com.github.kd_gaming1.packcore.gui.wizard.page.TelemetryStep;

import java.util.List;

/**
 * The single registration point for configurable wizard steps.
 *
 * <p>List order is both the page order shown to the user and the order {@link WizardStep#apply}
 * runs in. The {@code ConfirmApplyPage} is added by the screen and is not listed here.
 *
 * <p>Add a page → add its {@code XxxStep} to {@link #ALL}. Remove a page → delete that line and the
 * step's two files.
 */
public final class WizardSteps {

    private WizardSteps() {}

    private static final List<WizardStep> ALL = List.of(
            new SupportWelcomeStep(),
            new TelemetryStep(),
            new ConfigPackStep(),
            new MainMenuDesignStep(),
            new PerformanceStep(),
            new TabDesignStep(),
            new ItemBackgroundStep(),
            new IconographicStep(),
            new StorageDesignStep(),
            new DungeonRoutesStep(),
            new SwordBlockStep(),
            new ResourcePackStep()
    );

    public static List<WizardStep> all() {
        return ALL;
    }

    /** Steps whose required mods/environment are present. */
    public static List<WizardStep> available() {
        return ALL.stream().filter(WizardStep::isAvailable).toList();
    }

    /** The available step with the given id, or {@code null} if none matches. */
    public static WizardStep byId(String id) {
        return ALL.stream()
                .filter(step -> step.id().equals(id))
                .findFirst()
                .orElse(null);
    }

    /** Available steps the user has not yet applied at their current version. */
    public static List<WizardStep> pending(WizardVersionStore store) {
        return ALL.stream()
                .filter(store::isPending)
                .filter(WizardStep::isAvailable)
                .toList();
    }

    /** Convenience overload that loads the store from disk. */
    public static List<WizardStep> pending() {
        return pending(WizardVersionStore.load());
    }
}
