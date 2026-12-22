package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.telemetry.TelemetryCatalog;
import com.github.kd_gaming1.packcore.telemetry.TelemetryClient;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Set;

/**
 * Welcome Wizard page for Telemetry &amp; Privacy.
 *
 * <p>Provides two independent opt-out toggles for PackCore (usage/setup telemetry and active user
 * counting), plus transparency cards for installed third-party mods that include opt-in, opt-out,
 * or always-active telemetry.
 */
public class TelemetryPage extends BaseWizardPage {

    private static final Component TITLE = Component.translatable("gui.packcore.wizard.page.telemetry.title");

    private static final int PADDING = 16;
    private static final int CARD_GAP = 8;
    private static final int CARD_PAD = 10;
    private static final int SECTION_GAP = 14;
    private static final int TOGGLE_BTN_W = 68;
    private static final int TOGGLE_BTN_H = 20;
    private static final int SCROLL_BAR_ROOM = 8;

    private boolean telemetryEnabled;
    private boolean activeUserCountEnabled;

    public TelemetryPage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    @Override
    public Component getTitle() {
        return TITLE;
    }

    @Override
    public boolean validate() {
        return true;
    }

    @Override
    public void onExit() {
        syncState();
    }

    @Override
    public void onEnter() {
        this.clearComponents();

        telemetryEnabled = TelemetryStep.readBool(
                state, TelemetryStep.STATE_KEY_TELEMETRY, PackCoreConfig.telemetryEnabled);
        activeUserCountEnabled = TelemetryStep.readBool(
                state, TelemetryStep.STATE_KEY_ACTIVE_USER, PackCoreConfig.activeUserCountEnabled);
        syncState();

        int innerWidth = getWidth() - PADDING * 2;
        int innerHeight = getHeight() - PADDING * 2;
        int contentWidth = innerWidth - SCROLL_BAR_ROOM;
        var font = Minecraft.getInstance().font;

        EmptyComponent container = new EmptyComponent(0, 0, contentWidth, 0);
        int cursorY = 0;

        // Intro explanation
        MultiLineTextComponent intro = new MultiLineTextComponent(
                0, cursorY, contentWidth,
                Component.translatable("gui.packcore.wizard.telemetry.intro"),
                GuiColors.TEXT_SECONDARY
        );
        container.addComponent(intro);
        cursorY += intro.getHeight() + SECTION_GAP;

        // Section 1: PackCore controls
        container.addComponent(new TextComponent(
                0, cursorY,
                Component.translatable("gui.packcore.wizard.telemetry.packcore_heading").withStyle(ChatFormatting.BOLD),
                GuiColors.NAME_DEFAULT
        ));
        cursorY += font.lineHeight + 6;

        ToggleCard[] activeUserCardRef = new ToggleCard[1];
        ToggleCard usageCard = new ToggleCard(
                0, cursorY, contentWidth,
                Component.translatable("gui.packcore.wizard.telemetry.usage.title"),
                Component.translatable("gui.packcore.wizard.telemetry.usage.desc"),
                telemetryEnabled,
                true,
                newValue -> {
                    telemetryEnabled = newValue;
                    if (activeUserCardRef[0] != null) {
                        activeUserCardRef[0].setInteractive(newValue);
                    }
                    syncState();
                }
        );
        container.addComponent(usageCard);
        cursorY += usageCard.getHeight() + CARD_GAP;

        ToggleCard activeUserCard = new ToggleCard(
                0, cursorY, contentWidth,
                Component.translatable("gui.packcore.wizard.telemetry.active_user.title"),
                Component.translatable("gui.packcore.wizard.telemetry.active_user.desc"),
                activeUserCountEnabled,
                telemetryEnabled,
                newValue -> {
                    activeUserCountEnabled = newValue;
                    syncState();
                }
        );
        activeUserCardRef[0] = activeUserCard;
        container.addComponent(activeUserCard);
        cursorY += activeUserCard.getHeight() + SECTION_GAP;

        // Load catalog filtered to currently installed mods
        Set<String> installedIds = TelemetryClient.loadedModIds();
        List<TelemetryCatalog.Entry> installed = TelemetryClient.loadCatalog().filterInstalled(installedIds);

        List<TelemetryCatalog.Entry> configurableOrOptIn = installed.stream()
                .filter(e -> e.status() != TelemetryCatalog.Status.NO_OPT_OUT)
                .toList();
        List<TelemetryCatalog.Entry> alwaysActive = installed.stream()
                .filter(e -> e.status() == TelemetryCatalog.Status.NO_OPT_OUT)
                .toList();

        // Section 2: Optional / opt-in / opt-out third-party mods
        if (!configurableOrOptIn.isEmpty()) {
            container.addComponent(new TextComponent(
                    0, cursorY,
                    Component.translatable("gui.packcore.wizard.telemetry.other_optional_heading").withStyle(ChatFormatting.BOLD),
                    GuiColors.NAME_DEFAULT
            ));
            cursorY += font.lineHeight + 6;

            for (TelemetryCatalog.Entry entry : configurableOrOptIn) {
                String badgeKey = entry.status() == TelemetryCatalog.Status.OPT_IN
                        ? "gui.packcore.wizard.telemetry.badge.opt_in"
                        : "gui.packcore.wizard.telemetry.badge.opt_out";
                int badgeColor = entry.status() == TelemetryCatalog.Status.OPT_IN
                        ? GuiColors.SUCCESS
                        : GuiColors.WARNING;
                ModInfoCard card = new ModInfoCard(0, cursorY, contentWidth, entry,
                        Component.translatable(badgeKey), badgeColor);
                container.addComponent(card);
                cursorY += card.getHeight() + CARD_GAP;
            }
            cursorY += (SECTION_GAP - CARD_GAP);
        }

        // Section 3: Always-active third-party mods (no opt-out)
        if (!alwaysActive.isEmpty()) {
            container.addComponent(new TextComponent(
                    0, cursorY,
                    Component.translatable("gui.packcore.wizard.telemetry.always_active_heading").withStyle(ChatFormatting.BOLD),
                    GuiColors.NAME_DEFAULT
            ));
            cursorY += font.lineHeight + 6;

            for (TelemetryCatalog.Entry entry : alwaysActive) {
                ModInfoCard card = new ModInfoCard(0, cursorY, contentWidth, entry,
                        Component.translatable("gui.packcore.wizard.telemetry.badge.always_active"),
                        GuiColors.TEXT_HINT);
                container.addComponent(card);
                cursorY += card.getHeight() + CARD_GAP;
            }
        }

        // Footer note
        MultiLineTextComponent footnote = new MultiLineTextComponent(
                0, cursorY + 2, contentWidth,
                Component.translatable("gui.packcore.wizard.telemetry.footnote"),
                GuiColors.TEXT_NOTE
        );
        container.addComponent(footnote);
        cursorY += footnote.getHeight() + 6;

        container.setHeight(cursorY);

        if (cursorY <= innerHeight) {
            EmptyComponent wrapper = new EmptyComponent(PADDING + SCROLL_BAR_ROOM / 2, PADDING, contentWidth, cursorY);
            wrapper.addComponent(container);
            this.addComponent(wrapper);
        } else {
            this.addComponent(GuiHelper.scrollWrapped(PADDING, PADDING, innerWidth, innerHeight,
                    scroll -> scroll.addComponent(container)));
        }
    }

    private void syncState() {
        state.setSelection(TelemetryStep.STATE_KEY_TELEMETRY, Boolean.toString(telemetryEnabled));
        state.setSelection(TelemetryStep.STATE_KEY_ACTIVE_USER, Boolean.toString(activeUserCountEnabled));
    }

    // ── Toggle Card ───────────────────────────────────────────────────────────

    private static final class ToggleCard extends AbstractComponent {

        private boolean enabled;
        private boolean interactive;
        private final ButtonWidget toggleButton;

        ToggleCard(int x, int y, int width, Component title, Component desc,
                   boolean initialValue, boolean interactive, java.util.function.Consumer<Boolean> onToggle) {
            super(x, y, width, 0);
            this.enabled = initialValue;
            this.interactive = interactive;
            var font = Minecraft.getInstance().font;

            int textW = Math.max(80, width - CARD_PAD * 2 - TOGGLE_BTN_W - 12);
            addComponent(new TextComponent(
                    CARD_PAD, CARD_PAD,
                    title.copy().withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            ));
            MultiLineTextComponent body = new MultiLineTextComponent(
                    CARD_PAD, CARD_PAD + font.lineHeight + 4,
                    textW, desc, GuiColors.TEXT_SECONDARY
            );
            addComponent(body);

            int contentH = font.lineHeight + 4 + body.getHeight();
            int h = Math.max(contentH + CARD_PAD * 2, TOGGLE_BTN_H + CARD_PAD * 2);
            setHeight(h);

            int btnX = width - CARD_PAD - TOGGLE_BTN_W;
            int btnY = (h - TOGGLE_BTN_H) / 2;
            toggleButton = new CustomButtonWidget(
                    btnX, btnY, TOGGLE_BTN_W, TOGGLE_BTN_H,
                    labelFor(effectiveEnabled()),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> {
                        if (!this.interactive) return;
                        enabled = !enabled;
                        btn.setMessage(labelFor(effectiveEnabled()));
                        onToggle.accept(enabled);
                    }
            );
            toggleButton.active = interactive;
            addWidget(toggleButton);
        }

        void setInteractive(boolean interactive) {
            this.interactive = interactive;
            toggleButton.active = interactive;
            toggleButton.setMessage(labelFor(effectiveEnabled()));
        }

        private boolean effectiveEnabled() {
            return interactive && enabled;
        }

        private static Component labelFor(boolean value) {
            return Component.translatable(value
                            ? "gui.packcore.wizard.telemetry.status.on"
                            : "gui.packcore.wizard.telemetry.status.off")
                    .withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            boolean active = effectiveEnabled();
            GuiHelper.drawCard(
                    graphics,
                    getTotalX(), getTotalY(), getWidth(), getHeight(),
                    active ? GuiColors.ROW_SELECTED : GuiColors.SURFACE_CARD,
                    active ? GuiColors.ACCENT_BORDER : GuiColors.BORDER_IDLE
            );
        }
    }

    // ── Read-Only Third-Party Mod Card ────────────────────────────────────────

    private static final class ModInfoCard extends AbstractComponent {

        private final Component badge;
        private final int badgeColor;

        ModInfoCard(int x, int y, int width, TelemetryCatalog.Entry entry,
                    Component badge, int badgeColor) {
            super(x, y, width, 0);
            this.badge = badge;
            this.badgeColor = badgeColor;
            var font = Minecraft.getInstance().font;

            int badgeW = font.width(badge);
            int titleMaxW = Math.max(40, width - CARD_PAD * 2 - badgeW - 10);
            String titleText = font.width(entry.name()) > titleMaxW
                    ? font.plainSubstrByWidth(entry.name(), Math.max(0, titleMaxW - font.width("..."))) + "..."
                    : entry.name();

            addComponent(new TextComponent(
                    CARD_PAD, CARD_PAD,
                    Component.literal(titleText).withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            ));

            String details = entry.summary();
            if (entry.instructions() != null && !entry.instructions().isBlank()) {
                details = details.isBlank() ? entry.instructions() : details + " " + entry.instructions();
            }

            int h = CARD_PAD + font.lineHeight;
            if (!details.isBlank()) {
                MultiLineTextComponent body = new MultiLineTextComponent(
                        CARD_PAD, h + 3,
                        width - CARD_PAD * 2,
                        Component.literal(details),
                        GuiColors.TEXT_SECONDARY
                );
                addComponent(body);
                h += 3 + body.getHeight();
            }
            setHeight(h + CARD_PAD);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
            int x = getTotalX();
            int y = getTotalY();
            int w = getWidth();
            int h = getHeight();
            GuiHelper.drawCard(graphics, x, y, w, h, GuiColors.SURFACE_CARD, GuiColors.BORDER_IDLE);

            var font = Minecraft.getInstance().font;
            int badgeW = font.width(badge);
            graphics.text(font, badge, x + w - CARD_PAD - badgeW, y + CARD_PAD, badgeColor, true);
        }
    }
}
