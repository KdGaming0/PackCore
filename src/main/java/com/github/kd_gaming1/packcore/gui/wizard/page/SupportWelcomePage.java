package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.sprite.SpriteComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.util.ToastHelper;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.List;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class SupportWelcomePage extends BaseWizardPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/SupportWelcomePage");

    private static final Component TITLE = Component.translatable("gui.packcore.wizard.page.support_welcome.title");

    private static final String KOFI_URL = "https://ko-fi.com/kdgaming1";
    private static final String HYTALE_URL = "https://store.hytale.com/";
    private static final String BISECT_URL = "https://www.bisecthosting.com/SBE";
    private static final String PROTON_VPN_URL = "https://pr.tn/ref/ED4AR2XY";

    private static final String HYTALE_CODE = "KD1";
    private static final String BISECT_CODE = "SBE";

    private static final int PADDING = 16;
    private static final int CARD_GAP = 10;
    private static final int CARD_PAD = 10;
    private static final int SECTION_GAP = 12;
    private static final int BUTTON_HEIGHT = 20;
    private static final int LOGO_SIZE = 32;
    private static final int SCROLL_BAR_ROOM = 8;

    private record SupportCardSpec(
            String titleKey,
            String badge,
            String descKey,
            String buttonKey,
            String tooltipKey,
            Runnable action
    ) {}

    public SupportWelcomePage(WizardState state, WizardNavigator navigator, int width, int height) {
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
    }

    @Override
    public void onEnter() {
        this.clearComponents();

        int innerWidth = getWidth() - PADDING * 2;
        int innerHeight = getHeight() - PADDING * 2;
        int contentWidth = innerWidth - SCROLL_BAR_ROOM;
        var font = Minecraft.getInstance().font;

        EmptyComponent container = new EmptyComponent(0, 0, contentWidth, 0);
        int cursorY = 0;

        // 1. Hero welcome card
        HeroCard hero = new HeroCard(0, cursorY, contentWidth);
        container.addComponent(hero);
        cursorY += hero.getHeight() + SECTION_GAP;

        // 2. Section label
        container.addComponent(new TextComponent(
                0, cursorY,
                Component.translatable("gui.packcore.wizard.welcome.support_heading").withStyle(ChatFormatting.BOLD),
                GuiColors.NAME_DEFAULT
        ));
        cursorY += font.lineHeight + 6;

        // 3. 2x2 Support cards grid
        List<SupportCardSpec> specs = List.of(
                new SupportCardSpec(
                        "gui.packcore.wizard.welcome.kofi.title",
                        null,
                        "gui.packcore.wizard.welcome.kofi.desc",
                        "gui.packcore.wizard.welcome.kofi.btn",
                        "gui.packcore.wizard.button.ko_fi.tooltip",
                        () -> openUrl(KOFI_URL)
                ),
                new SupportCardSpec(
                        "gui.packcore.wizard.welcome.hytale.title",
                        "Code: " + HYTALE_CODE,
                        "gui.packcore.wizard.welcome.hytale.desc",
                        "gui.packcore.wizard.welcome.hytale.btn",
                        "gui.packcore.wizard.button.hytale.tooltip",
                        () -> {
                            openUrl(HYTALE_URL);
                            copyToClipboard(HYTALE_CODE);
                        }
                ),
                new SupportCardSpec(
                        "gui.packcore.wizard.welcome.bisect.title",
                        "25% off · " + BISECT_CODE,
                        "gui.packcore.wizard.welcome.bisect.desc",
                        "gui.packcore.wizard.welcome.bisect.btn",
                        "gui.packcore.wizard.button.bisect_hosting.tooltip",
                        () -> {
                            openUrl(BISECT_URL);
                            copyToClipboard(BISECT_CODE);
                        }
                ),
                new SupportCardSpec(
                        "gui.packcore.wizard.welcome.proton.title",
                        "2 weeks free",
                        "gui.packcore.wizard.welcome.proton.desc",
                        "gui.packcore.wizard.welcome.proton.btn",
                        "gui.packcore.wizard.button.proton_vpn.tooltip",
                        () -> openUrl(PROTON_VPN_URL)
                )
        );

        int colW = (contentWidth - CARD_GAP) / 2;
        int descW = colW - CARD_PAD * 2;
        int maxDescH = 0;
        for (SupportCardSpec spec : specs) {
            MultiLineTextComponent probe = new MultiLineTextComponent(
                    0, 0, descW, Component.translatable(spec.descKey()), GuiColors.TEXT_SECONDARY
            );
            maxDescH = Math.max(maxDescH, probe.getHeight());
        }
        int cardH = CARD_PAD + font.lineHeight + 5 + maxDescH + 8 + BUTTON_HEIGHT + CARD_PAD;

        for (int i = 0; i < specs.size(); i++) {
            int col = i % 2;
            int row = i / 2;
            int cardX = col * (colW + CARD_GAP);
            int cardY = cursorY + row * (cardH + CARD_GAP);
            container.addComponent(new SupportCard(cardX, cardY, colW, cardH, specs.get(i)));
        }
        cursorY += 2 * cardH + CARD_GAP;

        // 4. Community / Help bar
        String discordUrl = ModpackMetadata.getInstance().getDiscordUrl();
        String fluxerUrl = ModpackMetadata.getInstance().getFluxerUrl();
        boolean hasDiscord = discordUrl != null && !discordUrl.isBlank();
        boolean hasFluxer = fluxerUrl != null && !fluxerUrl.isBlank();
        if (hasDiscord || hasFluxer) {
            cursorY += CARD_GAP;
            CommunityBanner banner = new CommunityBanner(0, cursorY, contentWidth,
                    hasDiscord ? discordUrl : null,
                    hasFluxer ? fluxerUrl : null);
            container.addComponent(banner);
            cursorY += banner.getHeight();
        }

        container.setHeight(cursorY);

        if (cursorY <= innerHeight) {
            int offsetY = PADDING + Math.max(0, (innerHeight - cursorY) / 3);
            EmptyComponent centered = new EmptyComponent(PADDING + SCROLL_BAR_ROOM / 2, offsetY, contentWidth, cursorY);
            centered.addComponent(container);
            this.addComponent(centered);
        } else {
            this.addComponent(GuiHelper.scrollWrapped(PADDING, PADDING, innerWidth, innerHeight,
                    scroll -> scroll.addComponent(container)));
        }
    }

    // ── Hero Card ─────────────────────────────────────────────────────────────

    private static final class HeroCard extends AbstractComponent {

        HeroCard(int x, int y, int width) {
            super(x, y, width, 0);
            var font = Minecraft.getInstance().font;

            int textX = LOGO_SIZE + 14;
            int textW = Math.max(60, width - textX);

            TextComponent heading = new TextComponent(
                    textX, 2,
                    Component.translatable("gui.packcore.wizard.welcome.hero_title").withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            );
            MultiLineTextComponent body = new MultiLineTextComponent(
                    textX, 2 + font.lineHeight + 4,
                    textW,
                    Component.translatable("gui.packcore.wizard.welcome.hero_body"),
                    GuiColors.TEXT_SECONDARY
            );

            int contentH = Math.max(LOGO_SIZE, 2 + font.lineHeight + 4 + body.getHeight());
            int h = contentH + 10;
            setHeight(h);

            addComponent(new SpriteComponent(
                    0, (contentH - LOGO_SIZE) / 2,
                    LOGO_SIZE, LOGO_SIZE,
                    Identifier.fromNamespaceAndPath(MOD_ID, "assets/sbe_logo")
            ));
            addComponent(heading);
            addComponent(body);
        }

        //? if >=26.1 {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        //?} else {
        /*@Override
        public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        *///?}
            int x = getTotalX();
            int y = getTotalY();
            int w = getWidth();
            int h = getHeight();
            graphics.fill(x, y + h - 1, x + w, y + h, GuiColors.PANEL_DIVIDER);
        }
    }

    // ── Support Card ──────────────────────────────────────────────────────────

    private static final class SupportCard extends AbstractComponent {

        private final String badge;

        SupportCard(int x, int y, int width, int height, SupportCardSpec spec) {
            super(x, y, width, height);
            this.badge = spec.badge();
            var font = Minecraft.getInstance().font;

            addComponent(new TextComponent(
                    CARD_PAD, CARD_PAD,
                    Component.translatable(spec.titleKey()).withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            ));

            addComponent(new MultiLineTextComponent(
                    CARD_PAD, CARD_PAD + font.lineHeight + 5,
                    width - CARD_PAD * 2,
                    Component.translatable(spec.descKey()),
                    GuiColors.TEXT_SECONDARY
            ));

            int btnW = Math.min(width - CARD_PAD * 2, 160);
            ButtonWidget btn = new CustomButtonWidget(
                    CARD_PAD, height - CARD_PAD - BUTTON_HEIGHT,
                    btnW, BUTTON_HEIGHT,
                    Component.translatable(spec.buttonKey()),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    b -> spec.action().run()
            );
            btn.setTooltip(Tooltip.create(Component.translatable(spec.tooltipKey())));
            addWidget(btn);
        }

        //? if >=26.1 {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        //?} else {
        /*@Override
        public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        *///?}
            int x = getTotalX();
            int y = getTotalY();
            int w = getWidth();
            int h = getHeight();
            GuiHelper.drawCard(graphics, x, y, w, h, GuiColors.SURFACE_CARD, GuiColors.BORDER_IDLE);

            if (badge != null && !badge.isBlank()) {
                var font = Minecraft.getInstance().font;
                int badgeW = font.width(badge);
                int bx = x + w - CARD_PAD - badgeW;
                int by = y + CARD_PAD;
                //? if >=26.1 {
                graphics.text(font, badge, bx, by, GuiColors.ACCENT, true);
                //?} else {
                /*graphics.drawString(font, badge, bx, by, GuiColors.ACCENT, true);
                *///?}
            }
        }
    }

    // ── Community Banner ──────────────────────────────────────────────────────

    private static final class CommunityBanner extends AbstractComponent {

        private static final int BTN_W = 84;
        private static final int BTN_GAP = 6;

        CommunityBanner(int x, int y, int width, String discordUrl, String fluxerUrl) {
            super(x, y, width, 42);
            var font = Minecraft.getInstance().font;

            int btnCount = (discordUrl != null ? 1 : 0) + (fluxerUrl != null ? 1 : 0);
            int totalBtnW = btnCount * BTN_W + Math.max(0, btnCount - 1) * BTN_GAP;
            int textW = Math.max(60, width - CARD_PAD * 2 - totalBtnW);
            addComponent(new TextComponent(
                    0, 10,
                    Component.translatable("gui.packcore.wizard.welcome.community_title"),
                    GuiColors.TEXT_PRIMARY
            ));
            addComponent(new MultiLineTextComponent(
                    0, 10 + font.lineHeight + 3,
                    textW,
                    Component.translatable("gui.packcore.wizard.welcome.community_desc"),
                    GuiColors.TEXT_SECONDARY
            ));

            int btnY = 10 + (getHeight() - 10 - BUTTON_HEIGHT) / 2;
            int btnX = width - totalBtnW;

            if (discordUrl != null) {
                ButtonWidget discordBtn = new CustomButtonWidget(
                        btnX, btnY,
                        BTN_W, BUTTON_HEIGHT,
                        Component.translatable("gui.packcore.wizard.button.get_help"),
                        GuiHelper.BLANK_BUTTON_SPRITES,
                        b -> openUrl(discordUrl)
                );
                discordBtn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.wizard.button.get_help.tooltip")));
                addWidget(discordBtn);
                btnX += BTN_W + BTN_GAP;
            }

            if (fluxerUrl != null) {
                ButtonWidget fluxerBtn = new CustomButtonWidget(
                        btnX, btnY,
                        BTN_W, BUTTON_HEIGHT,
                        Component.translatable("gui.packcore.wizard.button.get_help_fluxer"),
                        GuiHelper.BLANK_BUTTON_SPRITES,
                        b -> openUrl(fluxerUrl)
                );
                fluxerBtn.setTooltip(Tooltip.create(Component.translatable("gui.packcore.wizard.button.get_help_fluxer.tooltip")));
                addWidget(fluxerBtn);
            }
        }

        //? if >=26.1 {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        //?} else {
        /*@Override
        public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        *///?}
            int x = getTotalX();
            int y = getTotalY();
            int w = getWidth();
            graphics.fill(x, y, x + w, y + 1, GuiColors.PANEL_DIVIDER);
        }
    }

    private static void openUrl(String url) {
        if (url == null || url.isBlank()) {
            LOGGER.warn("Attempted to open an empty or null URL, skipping.");
            return;
        }
        try {
            Blaze3D.openUri(URI.create(url));
        } catch (Exception e) {
            LOGGER.warn("Couldn't open uri '{}'", url, e);
        }
    }

    private static void copyToClipboard(String code) {
        try {
            Minecraft.getInstance().keyboardHandler.setClipboard(code);
            ToastHelper.show(
                    Component.translatable("gui.packcore.toast.code_copied.title"),
                    Component.translatable("gui.packcore.toast.code_copied.message", code)
            );
        } catch (Exception e) {
            LOGGER.warn("Failed to copy code '{}' to clipboard", code, e);
        }
    }
}
