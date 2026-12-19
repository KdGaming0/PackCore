package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.github.kd_gaming1.packcore.gui.component.OptionSelectList;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

/**
 * Performance profile selection with a live side-by-side preview and exact settings breakdown.
 */
public class PerformancePage extends BaseWizardPage {

    private static final Component PAGE_TITLE = Component.translatable("gui.packcore.wizard.page.performance.title");

    public static final String STATE_KEY = "performanceProfile";

    private static final int PADDING = 16;
    private static final int COLUMN_GAP = 14;
    private static final int PREVIEW_TEX_W = 1920;
    private static final int PREVIEW_TEX_H = 1080;

    private EmptyComponent rightColumn;
    private int rightColWidth;
    private int rightColHeight;

    public PerformancePage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    @Override public Component getTitle() { return PAGE_TITLE; }
    @Override public boolean validate() { return true; }
    @Override public void onExit() { }

    @Override
    public void onEnter() {
        this.clearComponents();

        List<PerformanceProfile> profiles = PerformanceProfile.all();
        String currentId = state.getSelection(STATE_KEY);
        PerformanceProfile selectedProfile = findById(profiles, currentId);
        if (selectedProfile == null) {
            selectedProfile = findById(profiles, "balanced");
            if (selectedProfile == null) selectedProfile = profiles.getFirst();
            state.setSelection(STATE_KEY, selectedProfile.id());
        }

        int availableWidth = getWidth() - PADDING * 2;
        int availableHeight = getHeight() - PADDING * 2;
        int leftWidth = Math.max(180, (int) (availableWidth * 0.42));
        rightColWidth = availableWidth - leftWidth - COLUMN_GAP;
        rightColHeight = availableHeight;

        EmptyComponent leftColumn = new EmptyComponent(PADDING, PADDING, leftWidth, availableHeight);
        rightColumn = new EmptyComponent(PADDING + leftWidth + COLUMN_GAP, PADDING, rightColWidth, rightColHeight);

        buildLeftColumn(leftColumn, leftWidth, availableHeight, profiles, selectedProfile.id());
        rebuildDetailsPanel(selectedProfile);

        this.addComponent(leftColumn);
        this.addComponent(rightColumn);
    }

    private void buildLeftColumn(EmptyComponent column, int width, int height,
                                 List<PerformanceProfile> profiles, String selectedId) {
        var font = Minecraft.getInstance().font;
        column.addComponent(new TextComponent(
                0, 0,
                Component.translatable("gui.packcore.wizard.performance.list_heading").withStyle(ChatFormatting.BOLD),
                GuiColors.NAME_DEFAULT
        ));
        int listY = font.lineHeight + 8;
        int listH = Math.max(40, height - listY);

        OptionSelectList<PerformanceProfile> list = new OptionSelectList<>(
                0, listY, width, listH,
                profiles,
                OptionSelectList.RowDescriptor.of(
                        PerformanceProfile::id,
                        PerformanceProfile::name,
                        PerformanceProfile::shortDesc
                ),
                selectedId,
                selected -> {
                    state.setSelection(STATE_KEY, selected.id());
                    rebuildDetailsPanel(selected);
                }
        );
        column.addComponent(list);
    }

    private void rebuildDetailsPanel(PerformanceProfile profile) {
        if (rightColumn == null) return;
        rightColumn.clearComponents();
        rightColumn.addComponent(new ProfileDetailsCard(0, 0, rightColWidth, rightColHeight, profile));
        rightColumn.updateParentPosition(getTotalX(), getTotalY(), getWidth(), getHeight());
    }

    @Override
    public void preloadAssets() {
        Minecraft mc = Minecraft.getInstance();
        for (PerformanceProfile profile : PerformanceProfile.all()) {
            Identifier tex = profile.previewTexture();
            mc.execute(() -> mc.getTextureManager().getTexture(tex));
        }
    }

    private static PerformanceProfile findById(List<PerformanceProfile> profiles, String id) {
        if (id == null) return null;
        for (PerformanceProfile p : profiles) {
            if (p.id().equals(id)) return p;
        }
        return null;
    }

    // ── Details Card ──────────────────────────────────────────────────────────

    private static final class ProfileDetailsCard extends AbstractComponent {

        private static final int PAD = 10;
        private final PerformanceProfile profile;
        private final int previewWidth;
        private final int previewHeight;

        ProfileDetailsCard(int x, int y, int width, int height, PerformanceProfile profile) {
            super(x, y, width, height);
            this.profile = profile;

            int maxImgW = width - 2;
            int maxImgH = Math.max(80, height * 46 / 100);
            int imgW = maxImgW;
            int imgH = imgW * PREVIEW_TEX_H / PREVIEW_TEX_W;
            if (imgH > maxImgH) {
                imgH = maxImgH;
                imgW = imgH * PREVIEW_TEX_W / PREVIEW_TEX_H;
            }
            this.previewWidth = imgW;
            this.previewHeight = imgH;

            var font = Minecraft.getInstance().font;
            int contentY = 1 + previewHeight + PAD;
            int textW = width - PAD * 2;

            addComponent(new TextComponent(
                    PAD, contentY,
                    profile.name().copy().withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            ));
            contentY += font.lineHeight + 5;

            MultiLineTextComponent expect = new MultiLineTextComponent(
                    PAD, contentY, textW,
                    profile.expectation(),
                    GuiColors.TEXT_SECONDARY
            );
            addComponent(expect);
            contentY += expect.getHeight() + 10;

            // Key-value settings breakdown
            addComponent(new SpecGrid(PAD, contentY, textW, profile));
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

            graphics.fill(x, y, x + w, y + h, GuiColors.SURFACE_CARD);
            GuiHelper.drawBorder(graphics, x, y, w, h, GuiColors.BORDER_IDLE);

            // Preview screenshot (strict 16:9 aspect ratio, centered in frame)
            int frameW = w - 2;
            graphics.fill(x + 1, y + 1, x + 1 + frameW, y + 1 + previewHeight, 0xFF050A10);
            int imgX = x + 1 + (frameW - previewWidth) / 2;
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    profile.previewTexture(),
                    imgX, y + 1,
                    0f, 0f,
                    previewWidth, previewHeight,
                    PREVIEW_TEX_W, PREVIEW_TEX_H,
                    PREVIEW_TEX_W, PREVIEW_TEX_H
            );
            graphics.fill(x + 1, y + 1 + previewHeight, x + w - 1, y + 2 + previewHeight, GuiColors.PANEL_DIVIDER);

            // Performance badge top-right of text header
            var font = Minecraft.getInstance().font;
            String badge = profile.fpsBadge().getString();
            int padX = 5;
            int badgeW = font.width(badge) + padX * 2;
            int badgeH = font.lineHeight + 4;
            int bx = x + w - PAD - badgeW;
            int by = y + 1 + previewHeight + PAD - 2;
            int badgeBg = profile.recommended() ? GuiColors.SUCCESS_BADGE_BG : GuiColors.SURFACE_SUBTLE;
            int badgeFg = profile.recommended() ? GuiColors.SUCCESS : GuiColors.ACCENT;
            graphics.fill(bx, by, bx + badgeW, by + badgeH, badgeBg);
            //? if >=26.1 {
            graphics.text(font, badge, bx + padX, by + 2, badgeFg, false);
            //?} else {
            /*graphics.drawString(font, badge, bx + padX, by + 2, badgeFg, false);
            *///?}
        }
    }

    private static final class SpecGrid extends AbstractComponent {

        private final List<String[]> rows;

        SpecGrid(int x, int y, int width, PerformanceProfile profile) {
            super(x, y, width, 0);
            this.rows = List.of(
                    new String[]{"Render Distance", profile.renderDistance()},
                    new String[]{"Graphics & Clouds", profile.graphicsClouds()},
                    new String[]{"Particles & Shadows", profile.particlesShadows()},
                    new String[]{"Shaders", profile.shaders()}
            );
            int rowH = Minecraft.getInstance().font.lineHeight + 7;
            setHeight(rows.size() * rowH);
        }

        //? if >=26.1 {
        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        //?} else {
        /*@Override
        public void render(GuiGraphicsExtractor graphics, int mx, int my, float pt, int pw, int ph) {
        *///?}
            var font = Minecraft.getInstance().font;
            int x = getTotalX();
            int y = getTotalY();
            int w = getWidth();
            int rowH = font.lineHeight + 7;

            for (int i = 0; i < rows.size(); i++) {
                int ry = y + i * rowH;
                graphics.fill(x, ry, x + w, ry + 1, GuiColors.PANEL_DIVIDER);
                String label = rows.get(i)[0];
                String value = rows.get(i)[1];
                int textY = ry + 4;
                int valW = font.width(value);
                //? if >=26.1 {
                graphics.text(font, label, x, textY, GuiColors.TEXT_HINT, false);
                graphics.text(font, value, x + w - valW, textY, GuiColors.TEXT_PRIMARY, false);
                //?} else {
                /*graphics.drawString(font, label, x, textY, GuiColors.TEXT_HINT, false);
                graphics.drawString(font, value, x + w - valW, textY, GuiColors.TEXT_PRIMARY, false);
                *///?}
            }
        }
    }

    // ── Profile Model ─────────────────────────────────────────────────────────

    public record PerformanceProfile(
            String id,
            Component name,
            Component shortDesc,
            Component expectation,
            Component fpsBadge,
            boolean recommended,
            Identifier previewTexture,
            String renderDistance,
            String graphicsClouds,
            String particlesShadows,
            String shaders
    ) {

        public static List<PerformanceProfile> all() {
            List<PerformanceProfile> profiles = new ArrayList<>(List.of(
                    new PerformanceProfile(
                            "maxfps",
                            Component.translatable("gui.packcore.wizard.performance.maxfps.name"),
                            Component.translatable("gui.packcore.wizard.performance.maxfps.desc"),
                            Component.translatable("gui.packcore.wizard.performance.maxfps.expect"),
                            Component.translatable("gui.packcore.wizard.performance.maxfps.badge"),
                            false,
                            Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/performance/max_fps.png"),
                            "10 chunks",
                            "Fast · Fast clouds",
                            "Minimal · Shadows off",
                            "Off"
                    ),
                    new PerformanceProfile(
                            "balanced",
                            Component.translatable("gui.packcore.wizard.performance.balanced.name"),
                            Component.translatable("gui.packcore.wizard.performance.balanced.desc"),
                            Component.translatable("gui.packcore.wizard.performance.balanced.expect"),
                            Component.translatable("gui.packcore.wizard.performance.balanced.badge"),
                            true,
                            Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/performance/balanced.png"),
                            "16 chunks",
                            "Fancy · Fancy clouds",
                            "Decreased · Shadows off",
                            "Off"
                    ),
                    new PerformanceProfile(
                            "quality",
                            Component.translatable("gui.packcore.wizard.performance.quality.name"),
                            Component.translatable("gui.packcore.wizard.performance.quality.desc"),
                            Component.translatable("gui.packcore.wizard.performance.quality.expect"),
                            Component.translatable("gui.packcore.wizard.performance.quality.badge"),
                            false,
                            Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/performance/quality.png"),
                            "20 chunks",
                            "Fabulous · Fancy clouds",
                            "All · Shadows on (125%)",
                            "Off"
                    )
            ));
            if (FabricLoader.getInstance().isModLoaded("iris")) {
                profiles.add(new PerformanceProfile(
                        "quality_performance_shaders",
                        Component.translatable("gui.packcore.wizard.performance.quality_performance_shaders.name"),
                        Component.translatable("gui.packcore.wizard.performance.quality_performance_shaders.desc"),
                        Component.translatable("gui.packcore.wizard.performance.quality_performance_shaders.expect"),
                        Component.translatable("gui.packcore.wizard.performance.quality_performance_shaders.badge"),
                        false,
                        Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/performance/balanced_shaders.png"),
                        "16 chunks",
                        "Fancy · Fancy clouds",
                        "Decreased · Shadows off",
                        "Complementary (Performance)"
                ));
                profiles.add(new PerformanceProfile(
                        "quality_quality_shaders",
                        Component.translatable("gui.packcore.wizard.performance.quality_quality_shaders.name"),
                        Component.translatable("gui.packcore.wizard.performance.quality_quality_shaders.desc"),
                        Component.translatable("gui.packcore.wizard.performance.quality_quality_shaders.expect"),
                        Component.translatable("gui.packcore.wizard.performance.quality_quality_shaders.badge"),
                        false,
                        Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/performance/quality_shaders.png"),
                        "20 chunks",
                        "Fabulous · Fancy clouds",
                        "All · Shadows on (125%)",
                        "Complementary (Quality)"
                ));
            }
            return profiles;
        }
    }
}
