package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.SummaryRow;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.gui.wizard.WizardStep;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Step: Iconographic — toggles Iconographic's SkyBlock tooltip overhaul via reflection. */
public final class IconographicStep implements WizardStep {

    @Override public String id() { return "iconographic"; }
    @Override public int version() { return 1; }

    @Override
    public boolean isAvailable() {
        return FabricLoader.getInstance().isModLoaded("iconographic");
    }

    @Override
    public BaseWizardPage createPage(WizardState state, WizardNavigator navigator, int width, int height) {
        return new IconographicPage(state, navigator, width, height);
    }

    @Override
    public List<SummaryRow> summaryRows(WizardState state) {
        return List.of(SummaryRow.single(id(), "Iconographic Tooltips",
                "gui.packcore.wizard.iconographic.", state.getSelection(IconographicPage.STATE_KEY)));
    }

    @Override
    public void apply(WizardState state) {
        String selectedId = state.getSelection(IconographicPage.STATE_KEY);
        if (selectedId == null) return;
        boolean enable = selectedId.equals("enabled");
        try {
            Class<?> configClass = Class.forName("me.owdding.iconographic.config.Config");
            Method setEnabled = configClass.getMethod("setEnabled", boolean.class);
            setEnabled.invoke(null, enable);

            Field instanceField = configClass.getField("INSTANCE");
            Object instance = instanceField.get(null);
            Method saveMethod = configClass.getMethod("save");
            saveMethod.invoke(instance);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to apply Iconographic setting", e);
        }
    }
}
