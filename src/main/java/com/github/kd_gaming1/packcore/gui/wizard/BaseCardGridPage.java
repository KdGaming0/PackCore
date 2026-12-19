package com.github.kd_gaming1.packcore.gui.wizard;

import com.daqem.uilib.gui.component.text.TextAlign;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.github.kd_gaming1.packcore.gui.component.OptionCardGrid;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Base class for wizard pages that show an explanation and an OptionCardGrid below it.
 */
public abstract class BaseCardGridPage<T> extends BaseWizardPage {

    private static final int OUTER_PADDING = 16;
    private static final int CARD_GAP = 10;
    private static final int EXPLANATION_GAP = 12;
    private static final int MAX_EXPLANATION_WIDTH = 560;

    protected BaseCardGridPage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    protected abstract String stateKey();
    protected abstract int columns();
    protected abstract Component explanation();
    protected abstract List<T> options();
    protected abstract OptionCardGrid.CardDescriptor<T> descriptor();

    @Override public boolean validate() { return true; }
    @Override public void onExit() {}

    @Override
    public void onEnter() {
        this.clearComponents();

        int availableWidth = getWidth() - OUTER_PADDING * 2;
        int explanationWidth = Math.min(availableWidth, MAX_EXPLANATION_WIDTH);

        MultiLineTextComponent explanationText = new MultiLineTextComponent(
                getWidth() / 2, OUTER_PADDING, explanationWidth, explanation(), GuiColors.TEXT_SECONDARY
        );
        explanationText.setTextAlign(TextAlign.CENTER);
        this.addComponent(explanationText);

        int gridTop    = OUTER_PADDING + explanationText.getHeight() + EXPLANATION_GAP;
        int gridHeight = getHeight() - gridTop - OUTER_PADDING;

        OptionCardGrid.CardDescriptor<T> desc = descriptor();

        OptionCardGrid<T> grid = new OptionCardGrid<>(
                OUTER_PADDING, gridTop,
                availableWidth, gridHeight,
                columns(), CARD_GAP,
                options(), desc,
                state.getSelection(stateKey()),
                selected -> state.setSelection(stateKey(), selected != null ? desc.id(selected) : null)
        );
        this.addComponent(grid);
    }

    @Override
    public void preloadAssets() {
        Minecraft mc = Minecraft.getInstance();
        for (T option : options()) {
            Identifier tex = descriptor().previewTexture(option);
            mc.execute(() -> mc.getTextureManager().getTexture(tex));
        }
    }
}
