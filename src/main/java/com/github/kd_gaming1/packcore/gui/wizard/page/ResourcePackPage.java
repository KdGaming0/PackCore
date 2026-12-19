package com.github.kd_gaming1.packcore.gui.wizard.page;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.component.text.TextComponent;
import com.daqem.uilib.gui.component.text.multiline.MultiLineTextComponent;
import com.daqem.uilib.gui.widget.CustomButtonWidget;
import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.gui.component.MultiSelectList;
import com.github.kd_gaming1.packcore.gui.component.ReorderableSelectList;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import com.github.kd_gaming1.packcore.gui.wizard.BaseWizardPage;
import com.github.kd_gaming1.packcore.gui.wizard.WizardNavigator;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.integration.ResourcePackManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

/**
 * Resource Pack chooser with an interactive texture showcase panel.
 * Extracts sample item/icon textures directly from each pack (or an optional custom preview PNG).
 */
public class ResourcePackPage extends BaseWizardPage {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/ResourcePackPage");

    private static final Component PAGE_TITLE = Component.translatable("gui.packcore.wizard.page.resource_pack.title");
    private static final Identifier UNKNOWN_PACK_ICON = Identifier.withDefaultNamespace("textures/misc/unknown_pack.png");
    private static final Path CUSTOM_PREVIEW_DIR = PackCore.PACKCORE_DIR.resolve("pack_previews");

    private static final int PADDING = 16;
    private static final int COLUMN_GAP = 14;
    private static final int MAX_SAMPLE_TEXTURES = 12;

    /**
     * Canonical SkyBlock showcase slots checked in this exact order for every pack so switching
     * between packs compares the same iconic items in the same grid positions whenever possible.
     */
    private record CanonicalSlot(String label, List<String> aliases) {}

    private static final List<CanonicalSlot> CANONICAL_SLOTS = List.of(
            new CanonicalSlot("Hyperion", List.of("hyperion")),
            new CanonicalSlot("Terminator", List.of("terminator")),
            new CanonicalSlot("AOTV", List.of("aspect_of_the_void", "aotv")),
            new CanonicalSlot("AOTE", List.of("aspect_of_the_end", "aote")),
            new CanonicalSlot("Juju Shortbow", List.of("juju_shortbow", "juju")),
            new CanonicalSlot("Dark Claymore", List.of("dark_claymore", "claymore")),
            new CanonicalSlot("Giant's Sword", List.of("giants_sword", "giant_sword")),
            new CanonicalSlot("Spirit Sceptre", List.of("spirit_sceptre", "sceptre")),
            new CanonicalSlot("Divan's Drill", List.of("divans_drill", "divan_drill", "divan_alloy", "divan_pendant")),
            new CanonicalSlot("Necron", List.of("necron_blade", "necron_helmet", "necron_chestplate", "necron")),
            new CanonicalSlot("Wither Cloak", List.of("wither_cloak_sword", "wither_cloak")),
            new CanonicalSlot("Power Orb", List.of("plasmaflux_power_orb", "overflux_power_orb", "radiant_power_orb", "power_orb", "plasmaflux", "overflux")),
            new CanonicalSlot("Livid Dagger", List.of("livid_dagger")),
            new CanonicalSlot("Shadow Fury", List.of("shadow_fury")),
            new CanonicalSlot("Treecapitator", List.of("treecapitator")),
            new CanonicalSlot("Midas", List.of("midas_sword", "midas_staff", "midas_jewel"))
    );

    /** Fallback priority keywords for packs that don't include the canonical SkyBlock weapons. */
    private static final List<String> FALLBACK_KEYWORDS = List.of(
            "sword", "bow", "pickaxe", "axe", "wand", "staff", "blade", "drill",
            "helmet", "chestplate", "leggings", "boots", "talisman", "artifact",
            "gemstone", "pet", "orb", "potion", "rune", "icon"
    );

    private boolean seededEnabledPacks;
    private final Map<String, Identifier> iconCache = new HashMap<>();
    private final Map<String, List<SampleTexture>> sampleCache = new HashMap<>();
    private final Map<String, CustomPreview> customPreviewCache = new HashMap<>();

    private List<ResourcePackEntry> currentPacks = List.of();
    private int previewIndex = 0;
    private EmptyComponent previewColumn;
    private int previewColWidth;
    private int previewColHeight;

    public ResourcePackPage(WizardState state, WizardNavigator navigator, int width, int height) {
        super(state, navigator, width, height);
    }

    @Override public Component getTitle() { return PAGE_TITLE; }
    @Override public boolean validate() { return true; }
    @Override public void onExit() { }

    @Override
    public void onEnter() {
        this.clearComponents();

        int availableWidth  = getWidth()  - (PADDING * 2);
        int availableHeight = getHeight() - (PADDING * 2);

        currentPacks = discoverUserPacks();
        if (currentPacks.isEmpty()) {
            addComponent(new MultiLineTextComponent(
                    PADDING, PADDING, availableWidth,
                    Component.translatable("gui.packcore.wizard.resource_pack.none_found"),
                    GuiColors.TEXT_HINT
            ));
            return;
        }

        seedEnabledPacks(currentPacks);
        if (previewIndex >= currentPacks.size()) {
            previewIndex = 0;
        }

        int leftWidth = Math.max(200, (int) (availableWidth * 0.48));
        previewColWidth = availableWidth - leftWidth - COLUMN_GAP;
        previewColHeight = availableHeight;

        EmptyComponent leftColumn = new EmptyComponent(PADDING, PADDING, leftWidth, availableHeight);
        previewColumn = new EmptyComponent(PADDING + leftWidth + COLUMN_GAP, PADDING, previewColWidth, previewColHeight);

        setupSelectionColumn(leftColumn, leftWidth, availableHeight, currentPacks);
        rebuildPreviewPanel();

        this.addComponent(leftColumn);
        this.addComponent(previewColumn);
    }

    private void setupSelectionColumn(EmptyComponent column, int width, int height, List<ResourcePackEntry> packs) {
        ReorderableSelectList<ResourcePackEntry> list = new ReorderableSelectList<>(
                0, 0, width, height,
                packs,
                MultiSelectList.RowDescriptor.of(
                        ResourcePackEntry::id,
                        ResourcePackEntry::name,
                        ResourcePackEntry::description
                ),
                state.getResourcePackOrder(),
                selected   -> { state.addResourcePack(selected.id()); focusPack(selected.id()); },
                deselected -> { state.removeResourcePack(deselected.id()); focusPack(deselected.id()); },
                up         -> { state.moveResourcePackUp(up.id()); focusPack(up.id()); },
                down       -> { state.moveResourcePackDown(down.id()); focusPack(down.id()); },
                Component.translatable("gui.packcore.wizard.resource_pack.selected_header"),
                Component.translatable("gui.packcore.wizard.resource_pack.available_header"),
                Component.translatable("gui.packcore.wizard.resource_pack.priority_hint")
        );
        column.addComponent(list);
    }

    private void focusPack(String packId) {
        for (int i = 0; i < currentPacks.size(); i++) {
            if (currentPacks.get(i).id().equals(packId)) {
                previewIndex = i;
                break;
            }
        }
        rebuildPreviewPanel();
    }

    private void stepPreview(int delta) {
        if (currentPacks.isEmpty()) return;
        previewIndex = Math.floorMod(previewIndex + delta, currentPacks.size());
        rebuildPreviewPanel();
    }

    private void rebuildPreviewPanel() {
        if (previewColumn == null || currentPacks.isEmpty()) return;
        previewColumn.clearComponents();

        ResourcePackEntry entry = currentPacks.get(previewIndex);
        CustomPreview customPreview = loadCustomPreview(entry.pack());
        List<SampleTexture> samples = customPreview != null ? List.of() : loadSampleTextures(entry.pack());

        var font = Minecraft.getInstance().font;
        int headerH = 20;

        // Top bar: "Texture Preview" + < 1 / 4 > switcher
        previewColumn.addComponent(new TextComponent(
                0, (headerH - font.lineHeight) / 2,
                Component.translatable("gui.packcore.wizard.resource_pack.showcase_heading").withStyle(ChatFormatting.BOLD),
                GuiColors.NAME_DEFAULT
        ));

        if (currentPacks.size() > 1) {
            int navBtnW = 26;
            String counter = (previewIndex + 1) + " / " + currentPacks.size();
            int counterW = font.width(counter);
            int nextX = previewColWidth - navBtnW;
            int counterX = nextX - counterW - 6;
            int prevX = counterX - navBtnW - 6;

            previewColumn.addWidget(new CustomButtonWidget(
                    prevX, 0, navBtnW, headerH,
                    Component.literal("◀"),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> stepPreview(-1)
            ));
            previewColumn.addComponent(new TextComponent(
                    counterX, (headerH - font.lineHeight) / 2,
                    Component.literal(counter),
                    GuiColors.TEXT_SECONDARY
            ));
            previewColumn.addWidget(new CustomButtonWidget(
                    nextX, 0, navBtnW, headerH,
                    Component.literal("▶"),
                    GuiHelper.BLANK_BUTTON_SPRITES,
                    btn -> stepPreview(1)
            ));
        }

        int cardY = headerH + 6;
        int cardH = Math.max(80, previewColHeight - cardY);
        previewColumn.addComponent(new PackPreviewCard(
                0, cardY, previewColWidth, cardH,
                entry, customPreview, samples
        ));
        previewColumn.updateParentPosition(getTotalX(), getTotalY(), getWidth(), getHeight());
    }

    private void seedEnabledPacks(List<ResourcePackEntry> packs) {
        if (seededEnabledPacks) return;
        seededEnabledPacks = true;

        Set<String> rowIds = packs.stream().map(ResourcePackEntry::id).collect(Collectors.toSet());
        List<String> enabled = new ArrayList<>(Minecraft.getInstance().options.resourcePacks);
        for (int i = enabled.size() - 1; i >= 0; i--) {
            String enabledId = enabled.get(i);
            if (rowIds.contains(enabledId)) {
                state.addResourcePack(enabledId);
            }
        }
    }

    private List<ResourcePackEntry> discoverUserPacks() {
        return Minecraft.getInstance()
                .getResourcePackRepository()
                .getAvailablePacks()
                .stream()
                .filter(ResourcePackManager::isUserSelectable)
                .sorted(Comparator.comparing(pack -> pack.getTitle().getString()))
                .map(pack -> ResourcePackEntry.fromPack(pack, loadPackIcon(pack)))
                .toList();
    }

    private Identifier loadPackIcon(Pack pack) {
        String id = pack.getId();
        if (iconCache.containsKey(id)) return iconCache.get(id);

        Identifier result = UNKNOWN_PACK_ICON;
        try (var stream = pack.open()) {
            List<PackResources> resourcesList = stream.toList();
            for (PackResources resources : resourcesList) {
                try (resources) {
                    if (result != UNKNOWN_PACK_ICON) continue;
                    IoSupplier<InputStream> supplier = resources.getRootResource("pack.png");
                    if (supplier != null) {
                        try (InputStream is = supplier.get()) {
                            NativeImage image = NativeImage.read(is);
                            Identifier texId = Identifier.fromNamespaceAndPath(
                                    MOD_ID, "dynamic/pack_icon_" + Integer.toHexString(id.hashCode()));
                            Minecraft.getInstance().getTextureManager().register(
                                    texId, new DynamicTexture(() -> texId.toString(), image));
                            result = texId;
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Could not load pack.png for '{}': {}", id, e.getMessage());
        }
        iconCache.put(id, result);
        return result;
    }

    private CustomPreview loadCustomPreview(Pack pack) {
        String id = pack.getId();
        if (customPreviewCache.containsKey(id)) return customPreviewCache.get(id);

        CustomPreview result = null;
        if (Files.isDirectory(CUSTOM_PREVIEW_DIR)) {
            String rawName = id.startsWith("file/") ? id.substring(5) : id;
            String baseName = rawName.endsWith(".zip") ? rawName.substring(0, rawName.length() - 4) : rawName;
            Path candidate = CUSTOM_PREVIEW_DIR.resolve(baseName + ".png");
            if (Files.isRegularFile(candidate)) {
                try (InputStream is = Files.newInputStream(candidate)) {
                    NativeImage img = NativeImage.read(is);
                    int w = img.getWidth();
                    int h = img.getHeight();
                    Identifier texId = Identifier.fromNamespaceAndPath(
                            MOD_ID, "dynamic/pack_custom_" + Integer.toHexString(id.hashCode()));
                    Minecraft.getInstance().getTextureManager().register(
                            texId, new DynamicTexture(() -> texId.toString(), img));
                    result = new CustomPreview(texId, w, h);
                } catch (Exception e) {
                    LOGGER.debug("Failed to load custom pack preview '{}': {}", candidate, e.getMessage());
                }
            }
        }
        customPreviewCache.put(id, result);
        return result;
    }

    /**
     * Scans the pack's client resources for square item/icon PNGs (including animated vertical strips,
     * cropping to their first square frame) and registers up to {@link #MAX_SAMPLE_TEXTURES} textures.
     */
    private List<SampleTexture> loadSampleTextures(Pack pack) {
        String id = pack.getId();
        if (sampleCache.containsKey(id)) return sampleCache.get(id);

        record Candidate(Identifier path, String baseName, IoSupplier<InputStream> supplier, int fallbackScore, boolean entitySkull) {}
        List<SampleTexture> samples = new ArrayList<>();

        try (var stream = pack.open()) {
            List<PackResources> resourcesList = stream.toList();
            try {
                Map<String, Candidate> deduped = new LinkedHashMap<>();
                for (PackResources resources : resourcesList) {
                    for (String ns : resources.getNamespaces(PackType.CLIENT_RESOURCES)) {
                        resources.listResources(PackType.CLIENT_RESOURCES, ns, "textures", (loc, supplier) -> {
                            String p = loc.getPath().toLowerCase(Locale.ROOT);
                            if (!p.endsWith(".png")) return;
                            if (p.contains("/font/") || p.contains("/colormap/") || p.contains("/misc/")
                                    || p.contains("/particle/") || p.contains("/environment/")
                                    || p.contains("/models/") || p.contains("/painting/")
                                    || p.contains("/map/") || p.contains("/mob_effect/")) return;
                            boolean isEntity = p.contains("/entity/");
                            int score = isEntity ? scoreEntitySkullPath(p) : scoreTexturePath(p);
                            deduped.putIfAbsent(loc.toString(), new Candidate(loc, baseFileName(p), supplier, score, isEntity));
                        });
                    }
                }

                List<Candidate> itemCandidates = new ArrayList<>();
                List<Candidate> skullCandidates = new ArrayList<>();
                for (Candidate c : deduped.values()) {
                    if (c.entitySkull()) skullCandidates.add(c);
                    else itemCandidates.add(c);
                }

                Set<String> usedPaths = new java.util.HashSet<>();
                int[] texIdx = {0};

                // Pass 1: Match canonical SkyBlock showcase items in fixed order (normal item textures first)
                for (CanonicalSlot slot : CANONICAL_SLOTS) {
                    if (samples.size() >= MAX_SAMPLE_TEXTURES) break;
                    Candidate best = null;
                    int bestRank = Integer.MAX_VALUE;
                    for (Candidate cand : itemCandidates) {
                        if (usedPaths.contains(cand.path().toString())) continue;
                        int rank = matchAliasRank(cand.baseName(), slot.aliases());
                        if (rank < bestRank) {
                            bestRank = rank;
                            best = cand;
                        }
                    }
                    if (best != null) {
                        SampleTexture loaded = tryRegisterTile(id, texIdx, best.supplier(), slot.label(), false);
                        if (loaded != null) {
                            usedPaths.add(best.path().toString());
                            samples.add(loaded);
                        }
                    }
                }

                // Pass 2: Fill remaining slots with highest-scoring normal item/UI textures
                if (samples.size() < MAX_SAMPLE_TEXTURES) {
                    itemCandidates.sort(Comparator.comparingInt(Candidate::fallbackScore).reversed()
                            .thenComparing(c -> c.path().getPath()));
                    for (Candidate cand : itemCandidates) {
                        if (samples.size() >= MAX_SAMPLE_TEXTURES) break;
                        if (usedPaths.contains(cand.path().toString())) continue;
                        if (cand.fallbackScore() <= 0) continue;
                        SampleTexture loaded = tryRegisterTile(id, texIdx, cand.supplier(), prettyName(cand.path().getPath()), false);
                        if (loaded != null) {
                            usedPaths.add(cand.path().toString());
                            samples.add(loaded);
                        }
                    }
                }

                // Pass 3: For head/skull-based packs (like SkyBlock Legacy), extract crisp 8x8 skull front faces
                if (samples.size() < MAX_SAMPLE_TEXTURES && !skullCandidates.isEmpty()) {
                    skullCandidates.sort(Comparator.comparingInt(Candidate::fallbackScore).reversed()
                            .thenComparing(c -> c.path().getPath()));
                    for (Candidate cand : skullCandidates) {
                        if (samples.size() >= MAX_SAMPLE_TEXTURES) break;
                        if (usedPaths.contains(cand.path().toString())) continue;
                        SampleTexture loaded = tryRegisterTile(id, texIdx, cand.supplier(), prettyName(cand.path().getPath()), true);
                        if (loaded != null) {
                            usedPaths.add(cand.path().toString());
                            samples.add(loaded);
                        }
                    }
                }
            } finally {
                for (PackResources resources : resourcesList) {
                    try { resources.close(); } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Failed to sample textures from '{}': {}", id, e.getMessage());
        }

        sampleCache.put(id, samples);
        return samples;
    }

    private SampleTexture tryRegisterTile(String packId, int[] texIdx, IoSupplier<InputStream> supplier,
                                          String label, boolean extractSkullFace) {
        try (InputStream is = supplier.get()) {
            NativeImage raw = NativeImage.read(is);
            int w = raw.getWidth();
            int h = raw.getHeight();
            NativeImage tile;
            int tileSize;

            if (extractSkullFace) {
                if (w != 64 || (h != 64 && h != 32)) {
                    raw.close();
                    return null;
                }
                tile = extractPlayerHeadFront(raw);
                raw.close();
                tileSize = 8;
            } else {
                boolean squareOrStrip = w >= 16 && w <= 64 && (h == w || (h > w && h % w == 0));
                if (!squareOrStrip) {
                    raw.close();
                    return null;
                }
                if (h == w) {
                    tile = raw;
                } else {
                    tile = new NativeImage(w, w, false);
                    raw.copyRect(tile, 0, 0, 0, 0, w, w, false, false);
                    raw.close();
                }
                tileSize = w;
            }

            Identifier texId = Identifier.fromNamespaceAndPath(
                    MOD_ID, "dynamic/pack_sample_" + Integer.toHexString(packId.hashCode()) + "_" + (texIdx[0]++));
            Minecraft.getInstance().getTextureManager().register(
                    texId, new DynamicTexture(() -> texId.toString(), tile));
            return new SampleTexture(texId, tileSize, label);
        } catch (Exception ignored) {
            return null;
        }
    }

    /** Composites the 8x8 front head face (8,8) and hat overlay (40,8) from a 64x64 player-head skin. */
    private static NativeImage extractPlayerHeadFront(NativeImage skin) {
        NativeImage face = new NativeImage(8, 8, false);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int base = skin.getPixel(8 + x, 8 + y);
                int hat = skin.getPixel(40 + x, 8 + y);
                face.setPixel(x, y, blendArgb(base, hat));
            }
        }
        return face;
    }

    private static int blendArgb(int dst, int src) {
        int sa = (src >>> 24) & 0xFF;
        if (sa == 0) return dst;
        if (sa == 255) return src;
        int da = (dst >>> 24) & 0xFF;
        int inv = 255 - sa;
        int outA = sa + (da * inv) / 255;
        if (outA == 0) return 0;
        int sr = (src >>> 16) & 0xFF, sg = (src >>> 8) & 0xFF, sb = src & 0xFF;
        int dr = (dst >>> 16) & 0xFF, dg = (dst >>> 8) & 0xFF, db = dst & 0xFF;
        int r = (sr * sa + dr * inv) / 255;
        int g = (sg * sa + dg * inv) / 255;
        int b = (sb * sa + db * inv) / 255;
        return (outA << 24) | (r << 16) | (g << 8) | b;
    }

    private static int scoreEntitySkullPath(String path) {
        int score = 10;
        if (path.contains("divan") || path.contains("abiphone") || path.contains("gem")
                || path.contains("midas") || path.contains("aote") || path.contains("necron")
                || path.contains("pet") || path.contains("talisman") || path.contains("cloak")) {
            score += 30;
        }
        return score;
    }

    private static int matchAliasRank(String baseName, List<String> aliases) {
        for (int i = 0; i < aliases.size(); i++) {
            String alias = aliases.get(i);
            if (baseName.equals(alias)) return i * 3;
            // Prefer non-pulling / non-stone / non-handle variants over secondary variants
            if (baseName.contains(alias)) {
                boolean secondary = baseName.contains("pulling") || baseName.contains("_stone")
                        || baseName.contains("_handle") || baseName.contains("_fragment")
                        || baseName.contains("_dye");
                return i * 3 + (secondary ? 2 : 1);
            }
        }
        return Integer.MAX_VALUE;
    }

    private static String baseFileName(String path) {
        int slash = path.lastIndexOf('/');
        String file = slash >= 0 ? path.substring(slash + 1) : path;
        return file.endsWith(".png") ? file.substring(0, file.length() - 4) : file;
    }

    private static int scoreTexturePath(String path) {
        int score = 0;
        if (path.contains("/item/") || path.contains("/items/") || path.contains("/cit/")
                || path.contains("/weapons/") || path.contains("/swords/") || path.contains("/bows/")
                || path.contains("/tools/") || path.contains("/skyblock/") || path.contains("/icon/")) {
            score += 20;
        } else if (path.contains("/gui/sprites/")) {
            score += 10;
        } else if (path.contains("/block/")) {
            score += 4;
        } else {
            return 0;
        }

        for (int i = 0; i < FALLBACK_KEYWORDS.size(); i++) {
            if (path.contains(FALLBACK_KEYWORDS.get(i))) {
                score += 50 - i;
                break;
            }
        }
        return score;
    }

    private static String prettyName(String path) {
        int slash = path.lastIndexOf('/');
        String file = slash >= 0 ? path.substring(slash + 1) : path;
        if (file.endsWith(".png")) file = file.substring(0, file.length() - 4);
        String[] parts = file.split("[_-]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    // ── Preview Card ──────────────────────────────────────────────────────────

    private static final class PackPreviewCard extends AbstractComponent {

        private static final int PAD = 10;
        private static final int ICON_SIZE = 28;
        private static final int GRID_COLS = 4;
        private static final int TILE_GAP = 6;

        private final ResourcePackEntry entry;
        private final CustomPreview customPreview;
        private final List<SampleTexture> samples;
        private final int gridTop;

        PackPreviewCard(int x, int y, int width, int height,
                        ResourcePackEntry entry, CustomPreview customPreview, List<SampleTexture> samples) {
            super(x, y, width, height);
            this.entry = entry;
            this.customPreview = customPreview;
            this.samples = samples;

            var font = Minecraft.getInstance().font;
            int textX = PAD + ICON_SIZE + 10;
            int textW = Math.max(40, width - textX - PAD);

            String titleStr = font.plainSubstrByWidth(entry.name().getString(), textW);
            addComponent(new TextComponent(
                    textX, PAD,
                    Component.literal(titleStr).withStyle(ChatFormatting.BOLD),
                    GuiColors.TEXT_PRIMARY
            ));
            MultiLineTextComponent desc = new MultiLineTextComponent(
                    textX, PAD + font.lineHeight + 3,
                    textW, entry.description(), GuiColors.TEXT_SECONDARY
            );
            addComponent(desc);

            int headerBottom = Math.max(PAD + ICON_SIZE, PAD + font.lineHeight + 3 + desc.getHeight());
            this.gridTop = headerBottom + 10;

            if (customPreview == null && samples.isEmpty()) {
                addComponent(new MultiLineTextComponent(
                        PAD, gridTop + 8, width - PAD * 2,
                        Component.translatable("gui.packcore.wizard.resource_pack.no_preview"),
                        GuiColors.TEXT_HINT
                ));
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
            int h = getHeight();

            graphics.fill(x, y, x + w, y + h, GuiColors.SURFACE_CARD);
            GuiHelper.drawBorder(graphics, x, y, w, h, GuiColors.BORDER_IDLE);

            // Pack icon
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    entry.icon(),
                    x + PAD, y + PAD,
                    0f, 0f,
                    ICON_SIZE, ICON_SIZE,
                    ICON_SIZE, ICON_SIZE,
                    ICON_SIZE, ICON_SIZE
            );

            // Divider between pack header and texture showcase
            graphics.fill(x + PAD, y + gridTop - 5, x + w - PAD, y + gridTop - 4, GuiColors.PANEL_DIVIDER);

            int availW = w - PAD * 2;
            int availH = h - gridTop - PAD;
            if (availH < 24) return;

            if (customPreview != null) {
                int imgW = availW;
                int imgH = imgW * customPreview.height() / customPreview.width();
                if (imgH > availH) {
                    imgH = availH;
                    imgW = imgH * customPreview.width() / customPreview.height();
                }
                int imgX = x + PAD + (availW - imgW) / 2;
                int imgY = y + gridTop + (availH - imgH) / 2;
                graphics.blit(
                        RenderPipelines.GUI_TEXTURED,
                        customPreview.texture(),
                        imgX, imgY,
                        0f, 0f,
                        imgW, imgH,
                        customPreview.width(), customPreview.height(),
                        customPreview.width(), customPreview.height()
                );
                return;
            }

            if (samples.isEmpty()) return;

            var font = Minecraft.getInstance().font;
            int rows = Math.max(1, Math.min(3, (int) Math.ceil((double) samples.size() / GRID_COLS)));
            int labelReserve = font.lineHeight + 4;
            int maxTileByW = (availW - TILE_GAP * (GRID_COLS - 1)) / GRID_COLS;
            int maxTileByH = (availH - TILE_GAP * (rows - 1)) / rows - labelReserve;
            int slotW = maxTileByW;
            int iconBox = Math.max(16, Math.min(slotW - 8, Math.min(44, maxTileByH)));
            int slotH = iconBox + 8 + labelReserve;

            int rendered = Math.min(samples.size(), rows * GRID_COLS);
            for (int i = 0; i < rendered; i++) {
                SampleTexture sample = samples.get(i);
                int col = i % GRID_COLS;
                int row = i / GRID_COLS;
                int sx = x + PAD + col * (slotW + TILE_GAP);
                int sy = y + gridTop + row * (slotH + TILE_GAP);

                graphics.fill(sx, sy, sx + slotW, sy + slotH, GuiColors.SURFACE_SUBTLE);
                GuiHelper.drawBorder(graphics, sx, sy, slotW, slotH, GuiColors.BORDER_IDLE);

                int ix = sx + (slotW - iconBox) / 2;
                int iy = sy + 4;
                graphics.blit(
                        RenderPipelines.GUI_TEXTURED,
                        sample.texture(),
                        ix, iy,
                        0f, 0f,
                        iconBox, iconBox,
                        sample.size(), sample.size(),
                        sample.size(), sample.size()
                );

                String label = font.plainSubstrByWidth(sample.label(), slotW - 6);
                int lw = font.width(label);
                int lx = sx + (slotW - lw) / 2;
                int ly = sy + iconBox + 6;
                //? if >=26.1 {
                graphics.text(font, label, lx, ly, GuiColors.TEXT_SECONDARY, false);
                //?} else {
                /*graphics.drawString(font, label, lx, ly, GuiColors.TEXT_SECONDARY, false);
                *///?}
            }
        }
    }

    private record SampleTexture(Identifier texture, int size, String label) {}
    private record CustomPreview(Identifier texture, int width, int height) {}

    public record ResourcePackEntry(String id, Component name, Component description, Identifier icon, Pack pack) {

        static ResourcePackEntry fromPack(Pack pack, Identifier icon) {
            Component desc = pack.getDescription();
            if (desc.getString().isBlank()) {
                desc = Component.translatable("gui.packcore.wizard.resource_pack.no_description");
            }
            return new ResourcePackEntry(pack.getId(), pack.getTitle(), desc, icon, pack);
        }
    }
}
