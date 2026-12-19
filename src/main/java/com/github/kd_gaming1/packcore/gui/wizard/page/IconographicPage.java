package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.github.kd_gaming1.packcore.gui.component.OptionCardGrid;
import com.github.kd_gaming1.packcore.gui.wizard.BaseCardGridPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

/** Iconographic tooltips toggle — lets the user enable or disable Iconographic's tooltip overhaul. */
public class IconographicPage extends BaseCardGridPage<IconographicPage.IconographicOption> {

    public static final String STATE_KEY = "iconographic";

    public IconographicPage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    @Override public Component getTitle()       { return Component.translatable("gui.packcore.wizard.page.iconographic.title"); }
    @Override protected String stateKey()       { return STATE_KEY; }
    @Override protected int columns()           { return 2; }
    @Override protected Component explanation() { return Component.translatable("gui.packcore.wizard.page.iconographic.explanation"); }
    @Override protected List<IconographicOption> options() { return IconographicOption.all(); }

    @Override
    protected OptionCardGrid.CardDescriptor<IconographicOption> descriptor() {
        return OptionCardGrid.CardDescriptor.of(
                IconographicOption::id, IconographicOption::name, IconographicOption::description,
                IconographicOption::previewTexture, IconographicOption::previewTextureWidth, IconographicOption::previewTextureHeight
        );
    }

    public record IconographicOption(
            String id, Component name, Component description,
            Identifier previewTexture, int previewTextureWidth, int previewTextureHeight
    ) {
        public static List<IconographicOption> all() {
            return List.of(fromId("enabled"), fromId("disabled"));
        }

        private static IconographicOption fromId(String id) {
            return new IconographicOption(
                    id,
                    Component.translatable("gui.packcore.wizard.iconographic." + id + ".name"),
                    Component.translatable("gui.packcore.wizard.iconographic." + id + ".desc"),
                    Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/sprites/wizard/iconographic_preview/" + id + ".png"),
                    320, 180
            );
        }
    }
}
