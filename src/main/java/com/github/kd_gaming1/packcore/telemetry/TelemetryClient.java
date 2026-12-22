package com.github.kd_gaming1.packcore.telemetry;

import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.wizard.WizardState;
import com.github.kd_gaming1.packcore.gui.wizard.WizardVersionStore;
import com.github.kd_gaming1.packcore.gui.wizard.page.DungeonRoutesPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.IconographicPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.ItemBackgroundPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.MainMenuDesignPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.PerformancePage;
import com.github.kd_gaming1.packcore.gui.wizard.page.StorageDesignPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.SwordBlockPage;
import com.github.kd_gaming1.packcore.gui.wizard.page.TabDesignPage;
import com.github.kd_gaming1.packcore.metadata.ModpackMetadata;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Thin Minecraft-facing wrapper that builds and posts telemetry payloads to PackCore's own server.
 *
 * <p>Uses Java's built-in {@link HttpClient} with no external dependencies. Sends zero requests
 * when {@link PackCoreConfig#telemetryEnabled} is {@code false}.
 */
public final class TelemetryClient {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/Telemetry");
    private static final URI TELEMETRY_ENDPOINT = URI.create("https://telemetry.kdhub.dev");
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(2);
    private static final String BUNDLED_CATALOG = "assets/packcore/telemetry_mods.json";
    private static final Path STATE_FILE = PackCore.PACKCORE_DIR.resolve("telemetry_state.json");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    private TelemetryClient() {}

    /** Loads the third-party telemetry catalog, allowing {@code packcore/telemetry_mods.json} to override defaults. */
    public static TelemetryCatalog loadCatalog() {
        Path override = PackCore.PACKCORE_DIR.resolve("telemetry_mods.json");
        return TelemetryCatalog.loadWithFallback(
                override,
                () -> TelemetryClient.class.getClassLoader().getResourceAsStream(BUNDLED_CATALOG)
        );
    }

    /** Returns the set of all loaded mod IDs in the current Fabric environment. */
    public static Set<String> loadedModIds() {
        return FabricLoader.getInstance().getAllMods().stream()
                .map(c -> c.getMetadata().getId())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Returns top-level (non-nested) loaded mod IDs, excluding built-ins. */
    public static Set<String> loadedTopLevelModIds() {
        return FabricLoader.getInstance().getAllMods().stream()
                .filter(c -> c.getContainingMod().isEmpty())
                .map(ModContainer::getMetadata)
                .map(m -> m.getId())
                .filter(id -> !ModDiffCalculator.BUILT_IN_MODS.contains(id))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Sends the wizard summary payload asynchronously if telemetry is enabled and configured. */
    public static void sendWizardSummaryAsync(@Nullable WizardState state) {
        if (!PackCoreConfig.telemetryEnabled) {
            return;
        }
        String userId = PackCoreConfig.activeUserCountEnabled ? deriveActiveUserId() : null;
        Map<String, Object> choices = extractWizardChoices(state);

        Thread.startVirtualThread(() -> {
            TelemetryPayload payload = buildPayload(TelemetryPayload.EVENT_WIZARD, userId, choices, true, null);
            if (postPayload(TELEMETRY_ENDPOINT, payload, TIMEOUT)) {
                TelemetrySnapshotStore.save(STATE_FILE, TelemetrySnapshotStore.SnapshotState.fromPayload(payload));
            }
        });
    }

    /**
     * Sends a lightweight startup event (for active-user tracking) and only sends a
     * {@code content_update} event when versions or mod/resource-pack/shader diffs have changed
     * since the last successfully sent snapshot.
     */
    public static void sendSessionStartAsync() {
        if (!WizardVersionStore.fileExists() || !PackCoreConfig.telemetryEnabled) {
            return;
        }
        String userId = PackCoreConfig.activeUserCountEnabled ? deriveActiveUserId() : null;

        Thread.startVirtualThread(() -> {
            TelemetryPayload sessionStart = buildPayload(TelemetryPayload.EVENT_SESSION_START, userId, Map.of(), false, null);
            postPayload(TELEMETRY_ENDPOINT, sessionStart, TIMEOUT);

            TelemetrySnapshotStore.SnapshotState previous = TelemetrySnapshotStore.load(STATE_FILE);
            TelemetryPayload contentUpdate = buildPayload(TelemetryPayload.EVENT_CONTENT_UPDATE, userId, Map.of(), true, previous);
            String currentHash = TelemetrySnapshotStore.computeHash(contentUpdate);
            String previousHash = previous != null ? previous.snapshotHash() : null;
            if (TelemetrySnapshotStore.hasChanged(previousHash, currentHash)
                    && postPayload(TELEMETRY_ENDPOINT, contentUpdate, TIMEOUT)) {
                TelemetrySnapshotStore.save(
                        STATE_FILE,
                        new TelemetrySnapshotStore.SnapshotState(
                                currentHash,
                                contentUpdate.minecraftVersion(),
                                contentUpdate.modpackVersion(),
                                contentUpdate.packcoreVersion()
                        )
                );
            }
        });
    }

    /**
     * Sends a lightweight shutdown payload so the server can immediately mark the active user
     * offline. Uses a short synchronous timeout because the client is exiting.
     */
    public static void sendSessionEnd() {
        if (!WizardVersionStore.fileExists() || !PackCoreConfig.telemetryEnabled || !PackCoreConfig.activeUserCountEnabled) {
            return;
        }
        String userId = deriveActiveUserId();
        if (userId == null) {
            return;
        }
        postPayload(TELEMETRY_ENDPOINT, buildPayload(TelemetryPayload.EVENT_SESSION_END, userId, Map.of(), false, null), SHUTDOWN_TIMEOUT);
    }

    private static @Nullable String deriveActiveUserId() {
        try {
            Minecraft mc = Minecraft.getInstance();
            UUID uuid = mc != null && mc.getUser() != null ? mc.getUser().getProfileId() : null;
            return uuid != null ? ActiveUserId.derive(uuid, ActiveUserId.DEFAULT_SALT) : null;
        } catch (Exception e) {
            LOGGER.debug("Could not derive active user ID", e);
            return null;
        }
    }

    private static TelemetryPayload buildPayload(
            String event,
            @Nullable String userId,
            Map<String, Object> choices,
            boolean includeModDiff,
            TelemetrySnapshotStore.@Nullable SnapshotState previous
    ) {
        List<String> disabledBaseMods = List.of();
        List<String> addedMods = List.of();
        List<String> disabledBaseResourcePacks = List.of();
        List<String> addedResourcePacks = List.of();
        List<String> disabledBaseShaders = List.of();
        List<String> addedShaders = List.of();
        if (includeModDiff) {
            ModDiffCalculator.BaseContent base = ModDiffCalculator.loadBaseContent(
                    PackCore.PACKCORE_DIR.resolve("base_mods.json"));
            ModDiffCalculator.ModDiff modDiff = ModDiffCalculator.compute(base.baseMods(), loadedTopLevelModIds());
            disabledBaseMods = modDiff.disabledBaseMods();
            addedMods = modDiff.addedMods();

            Minecraft mc = Minecraft.getInstance();
            Path gameDir = mc != null && mc.gameDirectory != null ? mc.gameDirectory.toPath() : null;
            if (gameDir != null) {
                ModDiffCalculator.ModDiff rpDiff = ModDiffCalculator.computePackDiff(
                        base.baseResourcePacks(),
                        ModDiffCalculator.listInstalledPacks(gameDir.resolve("resourcepacks"))
                );
                disabledBaseResourcePacks = rpDiff.disabledBaseMods();
                addedResourcePacks = rpDiff.addedMods();

                ModDiffCalculator.ModDiff shaderDiff = ModDiffCalculator.computePackDiff(
                        base.baseShaders(),
                        ModDiffCalculator.listInstalledPacks(gameDir.resolve("shaderpacks"))
                );
                disabledBaseShaders = shaderDiff.disabledBaseMods();
                addedShaders = shaderDiff.addedMods();
            }
        }

        String mcVersion = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        String packCoreVersion = FabricLoader.getInstance().getModContainer(PackCore.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        String modpackVersion = ModpackMetadata.getInstance().getModpackVersion();

        return new TelemetryPayload(
                event,
                mcVersion,
                modpackVersion == null ? "unknown" : modpackVersion,
                packCoreVersion,
                userId,
                choices,
                disabledBaseMods,
                addedMods,
                disabledBaseResourcePacks,
                addedResourcePacks,
                disabledBaseShaders,
                addedShaders,
                System.currentTimeMillis(),
                previous != null ? previous.minecraftVersion() : null,
                previous != null ? previous.modpackVersion() : null,
                previous != null ? previous.packcoreVersion() : null
        );
    }

    private static boolean postPayload(URI endpointUri, TelemetryPayload payload, Duration timeout) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(endpointUri)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toJson()))
                    .build();

            HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            int status = response.statusCode();
            LOGGER.debug("Telemetry sent (event={}, status={})", payload.event(), status);
            return status >= 200 && status < 300;
        } catch (Exception e) {
            LOGGER.warn("Failed to send telemetry payload (event={}): {}", payload.event(), e.getMessage());
            return false;
        }
    }

    private static Map<String, Object> extractWizardChoices(@Nullable WizardState state) {
        if (state == null) {
            return Map.of();
        }
        Map<String, Object> choices = new LinkedHashMap<>();
        putIfPresent(choices, "main_menu_design", state.getSelection(MainMenuDesignPage.STATE_KEY));
        putIfPresent(choices, "performance_profile", state.getSelection(PerformancePage.STATE_KEY));
        putIfPresent(choices, "tab_design", state.getSelection(TabDesignPage.STATE_KEY));
        putIfPresent(choices, "item_background", state.getSelection(ItemBackgroundPage.STATE_KEY));
        putIfPresent(choices, "iconographic", state.getSelection(IconographicPage.STATE_KEY));
        putIfPresent(choices, "storage_design", state.getSelection(StorageDesignPage.STATE_KEY));
        putIfPresent(choices, "dungeon_routes", state.getSelection(DungeonRoutesPage.STATE_KEY));
        putIfPresent(choices, "sword_block", state.getSelection(SwordBlockPage.STATE_KEY));

        List<String> packs = state.getResourcePackOrder();
        if (!packs.isEmpty()) {
            choices.put("resource_packs", packs);
        }
        return choices;
    }

    private static void putIfPresent(Map<String, Object> target, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            target.put(key, value);
        }
    }
}
