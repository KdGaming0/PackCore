package com.github.kd_gaming1.packcore.telemetry;

import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.gui.wizard.WizardVersionStore;
import com.github.kd_gaming1.packcore.integration.CurrentSettings;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Thin Minecraft-facing wrapper that builds and posts telemetry reports to PackCore's own server.
 *
 * <p>Uses Java's built-in {@link HttpClient} with no external dependencies. The two toggles are
 * independent: {@link PackCoreConfig#telemetryEnabled} covers the setup report, and
 * {@link PackCoreConfig#activeUserCountEnabled} covers the presence and session signals.
 */
public final class TelemetryClient {

    private static final Logger LOGGER = LoggerFactory.getLogger("PackCore/Telemetry");
    private static final URI ENDPOINT = URI.create("https://telemetry.kdhub.dev/v2/event");
    /** The server counts a session as live for 20 minutes after each signal. */
    private static final int SIGNAL_MINUTES = 15;
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(2);
    private static final String BUNDLED_CATALOG = "assets/packcore/telemetry_mods.json";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    private static final ScheduledExecutorService WORKER = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("PackCore telemetry").daemon(true).factory());
    /** Random and new for every game start. */
    private static final String SESSION_ID = UUID.randomUUID().toString();

    private static final AtomicBoolean signalsStarted = new AtomicBoolean();
    private static volatile boolean sessionOpened;
    /** Only touched by the worker thread. */
    private static @Nullable LocalDate presenceSentFor;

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

    /** Starts the play signals and sends the setup report if needed. Call on the client thread. */
    public static void onClientStarted() {
        start();
    }

    /** New players have sent nothing until now, and any player may just have changed settings. */
    public static void onWizardApplied() {
        start();
    }

    private static void start() {
        if (!mayConnect()) {
            return;
        }
        if (maySendSetup()) {
            sendProfileAsync();
        }
        // Runs even while counting is off: each signal checks the toggle, so turning it on needs no restart.
        if (signalsStarted.compareAndSet(false, true)) {
            WORKER.scheduleWithFixedDelay(TelemetryClient::signalPlaying, 0, SIGNAL_MINUTES, TimeUnit.MINUTES);
        } else {
            WORKER.execute(TelemetryClient::signalPlaying);
        }
    }

    /**
     * Tells the server the game has closed. Runs on its own thread so closing the game never waits
     * for the network; the thread is not a daemon, so the process stays until it is sent or times out.
     */
    public static void onClientStopping() {
        WORKER.shutdownNow();
        if (!sessionOpened || !mayCount()) {
            return;
        }
        Thread.ofPlatform().name("PackCore telemetry exit").daemon(false)
                .start(() -> post("session end", sessionReport(true), SHUTDOWN_TIMEOUT));
    }

    /**
     * Nothing is sent before the wizard has been finished once, or from a development client, whose
     * made-up accounts would stay in the all-time player count.
     */
    private static boolean mayConnect() {
        return WizardVersionStore.fileExists() && !FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    private static boolean maySendSetup() {
        return PackCoreConfig.telemetryEnabled && mayConnect();
    }

    private static boolean mayCount() {
        return PackCoreConfig.activeUserCountEnabled && mayConnect();
    }

    /** Runs at start and every 15 minutes. The toggles are read each time, so turning one off stops this at once. */
    private static void signalPlaying() {
        try {
            if (!mayCount()) {
                return;
            }
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            if (!today.equals(presenceSentFor)) {
                String accountId = deriveActiveUserId();
                if (accountId != null && post("presence", PlayReports.presence(accountId), TIMEOUT)) {
                    presenceSentFor = today;
                }
            }
            if (post("session", sessionReport(false), TIMEOUT)) {
                sessionOpened = true;
            }
        } catch (RuntimeException e) {
            // An escaped exception would silently cancel every later signal.
            LOGGER.warn("Telemetry signal failed", e);
        }
    }

    private static String sessionReport(boolean ended) {
        return PlayReports.session(TelemetryFailures.STORE.installId(), SESSION_ID, ended,
                orUnknown(ModpackMetadata.getInstance().getModpackVersion()), versionOf(PackCore.MOD_ID));
    }

    /** Sends the setup report if {@link TelemetryInstallStore#shouldSend} says the server needs it. */
    private static void sendProfileAsync() {
        collectProfile().thenAcceptAsync(report -> {
            TelemetryInstallStore store = TelemetryFailures.STORE;
            String hash = report.hash();
            boolean identified = PackCoreConfig.activeUserCountEnabled;
            if (!maySendSetup() || !store.shouldSend(hash, System.currentTimeMillis(), identified)) {
                return;
            }
            List<String> failures = store.pendingFailures();
            String installId = identified ? store.installId() : null;
            if (post("profile", report.toJson(installId, failures), TIMEOUT)) {
                store.markSent(hash, System.currentTimeMillis(), failures, identified);
            }
        }, WORKER).exceptionally(e -> {
            LOGGER.warn("Could not build the telemetry setup report", e);
            return null;
        });
    }

    /** The exact report that would be sent now, for the debug command. Sends and stores nothing. */
    public static CompletableFuture<String> previewProfile() {
        return collectProfile().thenApply(report -> {
            TelemetryInstallStore store = TelemetryFailures.STORE;
            String installId = null;
            if (PackCoreConfig.activeUserCountEnabled) {
                installId = store.existingInstallId();
                if (installId == null) installId = "(random, created when first sent)";
            }
            return ProfileReport.pretty(report.toJson(installId, store.pendingFailures()));
        });
    }

    /** Reads settings on the calling (client) thread, then does the file work in the background. */
    private static CompletableFuture<ProfileReport> collectProfile() {
        Map<String, String> settings = CurrentSettings.read();
        List<String> enabledPacks = CurrentSettings.enabledResourcePacks();
        Path gameDir = currentGameDir();
        String presetFile = PackCoreConfig.lastAppliedPackFile;

        return CompletableFuture.supplyAsync(() -> {
            ContentDiff diff = ContentDiff.compute(gameDir);
            ModpackMetadata pack = ModpackMetadata.getInstance();
            return new ProfileReport(
                    versionOf("minecraft"),
                    orUnknown(pack.getModpackName()),
                    orUnknown(pack.getModpackVersion()),
                    versionOf(PackCore.MOD_ID),
                    diff.baseListFound(),
                    LiveSettings.configPreset(presetFile, presetSource(presetFile)),
                    Map.of(
                            ProfileReport.DISABLED_MODS, diff.mods().disabledBaseMods(),
                            ProfileReport.ADDED_MODS, diff.mods().addedMods(),
                            ProfileReport.DISABLED_RESOURCE_PACKS, diff.resourcePacks().disabledBaseMods(),
                            ProfileReport.ADDED_RESOURCE_PACKS, diff.resourcePacks().addedMods(),
                            ProfileReport.DISABLED_SHADERS, diff.shaders().disabledBaseMods(),
                            ProfileReport.ADDED_SHADERS, diff.shaders().addedMods(),
                            ProfileReport.ENABLED_RESOURCE_PACKS, enabledPacks),
                    settings);
        }, Thread::startVirtualThread);
    }

    /** Looks in the same folders, in the same order, as the pre-launch step that applies presets. */
    private static LiveSettings.PresetSource presetSource(String file) {
        if (Files.isRegularFile(PackCore.PACKCORE_DIR.resolve("configs").resolve(file))) {
            return LiveSettings.PresetSource.SHIPPED;
        }
        boolean own = Files.isRegularFile(PackCore.PACKCORE_DIR.resolve("imports").resolve(file))
                || Files.isRegularFile(PackCore.PACKCORE_DIR.resolve("user_configs").resolve(file));
        return own ? LiveSettings.PresetSource.OWN : LiveSettings.PresetSource.GONE;
    }

    private static String versionOf(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static String orUnknown(@Nullable String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }

    private static @Nullable Path currentGameDir() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.gameDirectory != null ? mc.gameDirectory.toPath() : null;
    }

    /** Changes compared with the lists in {@code packcore/base_mods.json}. */
    private record ContentDiff(
            boolean baseListFound,
            ModDiffCalculator.ModDiff mods,
            ModDiffCalculator.ModDiff resourcePacks,
            ModDiffCalculator.ModDiff shaders
    ) {
        static ContentDiff compute(@Nullable Path gameDir) {
            ModDiffCalculator.BaseContent base = ModDiffCalculator.loadBaseContent(
                    PackCore.PACKCORE_DIR.resolve("base_mods.json"));
            return new ContentDiff(
                    !base.baseMods().isEmpty(),
                    ModDiffCalculator.compute(base.baseMods(), loadedTopLevelModIds()),
                    packDiff(base.baseResourcePacks(), gameDir, "resourcepacks"),
                    packDiff(base.baseShaders(), gameDir, "shaderpacks"));
        }

        private static ModDiffCalculator.ModDiff packDiff(List<String> base, @Nullable Path gameDir, String folder) {
            return gameDir == null ? ModDiffCalculator.ModDiff.empty()
                    : ModDiffCalculator.computePackDiff(base, ModDiffCalculator.listInstalledPacks(gameDir.resolve(folder)));
        }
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

    private static boolean post(String name, String json, Duration timeout) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(ENDPOINT)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                LOGGER.warn("Telemetry report ({}) was refused by the server: HTTP {}", name, status);
                return false;
            }
            LOGGER.debug("Telemetry sent ({}, status={})", name, status);
            return true;
        } catch (InterruptedException e) {
            // The game is closing. Keeping the flag set makes any further send on this thread stop too.
            Thread.currentThread().interrupt();
            LOGGER.debug("Telemetry report ({}) cancelled", name);
            return false;
        } catch (Exception e) {
            LOGGER.warn("Failed to send telemetry report ({}): {}", name, e.toString());
            return false;
        }
    }
}
