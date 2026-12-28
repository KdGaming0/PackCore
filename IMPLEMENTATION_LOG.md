# Implementation Log

Newest entries first. Keep under 500 lines; compact older entries when near the limit.

## SkyHanni Iris backport removed (v6.0.4, 2026-12-28)
SkyHanni 9.11.0 ships PR #6742 and registers its own render pipelines with Iris, so `SkyHanniModMixin`, its gating in `PackCoreCompatMixinPlugin` and the `modCompileOnly` SkyHanni dependency are gone. The tab design and telemetry code uses reflection and is unchanged.

- **Pack requirement**: ship SkyHanni 9.11.0 or later with this version. On 9.7.0 to 9.10.0, lines and boxes disappear again with a shader pack on.
- **Verified**: build (56/56 JUnit tests), the registration and its wiring found in the real 9.11.0 jar and missing in 9.10.0, and in-game test passed.

---

## Crash with Optimized Block Entities and EntityCulling (v6.0.4, 2026-12-28)
Players crashed with "Accessing LegacyRandomSource from multiple threads". Since OBE 2.0.0, its EntityCulling hook calls `shouldSkipRendering` on EntityCulling's thread, which for spawners runs `BaseSpawner.getOrCreateNextSpawnData` with the level's random source and changes the spawner. `SpecialBlockEntityRenderingManagerMixin` (`mixin/compat/obe`) wraps that call: off the render thread it only reads the existing data.

- **No data yet**: returns an empty `SpawnData`, which keeps the spawner from being culled, so the render thread creates the real data.
- **Gating**: requires EntityCulling and OBE `2.0.0-beta.5` or later, with no upper limit, because the wrapper changes nothing once OBE has its own fix. `require = 0`, so it is skipped if OBE rewrites this code; check then that the bug is gone. OBE 1.3.3 has the same method but its hook never calls it.
- **Removal**: delete the `obe` package, its two entries in `packcore.compat.mixins.json`, and everything named `obe` in `PackCoreCompatMixinPlugin`.
- **Evidence**: the crash report only dumped the render thread, so the cause comes from `CullThread` errors one second earlier plus the bytecode of both mods.
- **Verified**: build (56/56 JUnit tests), handler run against all three real jars on and off the render thread, and in-game test passed. The open-ended gate was added after that test and checked against simulated later releases, including rewritten or removed code.

---

## ImmediatelyFast font atlas resizing off for updating players (v6.0.3, 2026-12-25)
Config pack updates use `SKIP_EXISTING`, so existing players never got the `font_atlas_resizing: false` now in the Default Configs. The one-shot migration `immediatelyfast-font-atlas-resizing-off` (`FontAtlasResizingMigration`) sets it for them, active from the next launch.

- **File edit after startup, on purpose**: an exception to the pre-launch rule. ImmediatelyFast 1.17.2 has no save method and calls `loadConfig` (its only read and write) once, in `earlyInit`, so nothing can overwrite the edit. Recheck this if it ever gains a config screen.
- **Safe edit**: replaces only the value's text, compares the re-parsed JSON with the expected result, then moves a temp file into place atomically. Anything unexpected throws and leaves the file alone.
- **Release dependency**: new installs are baselined without running, so the shipped config zips must contain `immediatelyfast.json`. The 6.0.0 zips checked did not.
- **Left out**: forcing Mod Menu's update checker off (removes update notices, gain unmeasured) and new RAM/ZGC warning limits (need in-game profiling).
- **Verified**: build (56/56 JUnit tests) and in-game test passed.

---

## Command ambiguity scan skipped on join (v6.0.3, 2026-12-25)
Fabric API runs Brigadier's `findAmbiguities` over all client commands on the render thread at every join, only to log developer warnings. `ClientCommandInternalsMixin` (`mixin/compat/fabricapi`) wraps the call in `finalizeInit` and skips it when `skipCommandAmbiguityScan` is on (default). The scan still runs in a development environment.

- **Fabric updates**: `require = 0`, so if the call moves (it sits inside a lambda in command-api 4.0.5) the scan silently runs again. Recheck the target when updating Fabric API.
- **Verified**: build (51/51 JUnit tests), exported class shows the hook in place, and in-game test passed.

---

## Wizard previews out of the GUI atlas (v6.0.3, 2026-12-25)
Moved the 16 wizard previews from `textures/gui/sprites/wizard/` to `textures/gui/wizard/`. They are drawn by file path with `graphics.blit`, but everything under `sprites/` is also stitched into the shared GUI atlas on every launch and reload. Also deleted 6 unreferenced sprites (`menu/frame`, `info_box`, `notif_box`, `divider`, `guide_icon`, `title/title`). PackCore's atlas share drops from about 27 to 1 Mpx (103 to 4 MiB RGBA, calculated from image sizes).

- **Rule**: only images drawn as sprites belong in `sprites/`. `WizardPreviewTexturesTest` fails if a preview is missing or ends up back there.
- **Left out, to keep OneConfig unaffected**: moving `MidnightConfig.init` out of pre-launch (OneConfig injects at its tail) and deferring OneConfig's `ModMenuCompat` warmup.
- **Verified**: build (51/51 JUnit tests) and in-game test passed.

---

## SkyHanni lines and boxes with Iris shaders (v6.0.3, 2026-12-25)
*Removed in v6.0.4, see above.*

Backported SkyHanni PR #6742. SkyHanni's 26.3 builds shipped with their Iris registration disabled, and Iris skips draws from pipelines it has no shader mapping for, so navigation lines, the Livid line and boxes vanished with a shader pack on. `SkyHanniModMixin` registers every `SkyHanniRenderPipeline` at the end of `SkyHanniMod.init()`, the same point as upstream, using the Iris program SkyHanni already stores for it.

- **Errors**: handled per pipeline, because Iris throws when one has no match or is already registered; the rest still register.
- **Gating**: requires Iris and SkyHanni `9.7.0`, `9.8.0`, `9.9.0` or `9.10.0`. The PR was merged after 9.10.0, so check that the next release includes it before leaving it out of `AFFECTED_SKYHANNI_VERSIONS`; remove the mixin and the dependency once the pack ships a fixed release.
- **Dependency**: SkyHanni is `modCompileOnly`, pinned by Modrinth version ID.
- **Verified**: build (49/49 JUnit tests), handler run against all four real jars (every pipeline registered), and in-game test passed.

---

## Skyblocker boxes with Iris shaders on Vulkan (v6.0.2, 2026-12-24)
Backported Skyblocker PR #2871. Shader packs replace the vertex shaders that Skyblocker's instanced boxes need, so `PrimitiveCollectorImplMixin` makes the four `isVulkan` reads in `dispatchSubmits` false while a pack is active, and Skyblocker's non-instanced renderers draw instead. If the Iris check fails, it warns once and also falls back.

- **Gating**: requires Iris and exactly Skyblocker `6.12.0-beta.3+26.3`. For each new Skyblocker release, check whether it includes the PR: if not, verify it and add it to `AFFECTED_SKYBLOCKER_VERSIONS`; once merged and shipped, remove the mixin.
- **Verified**: build (49/49 JUnit tests), mixin applied to the real beta.3 class, and in-game test passed.

---

## Telemetry v2 & review fixes (v6.0.2, 2026-12-24)
Replaced the v1 events with three v2 reports: `presence` (hashed account ID only), `session` (random install ID, every 15 min) and `profile` (setup read from live settings, sent on change, on a failed action, or after 90 days). Account and install IDs never share a report. Details: `docs/telemetry.md`.

- **Independent toggles**: `telemetryEnabled` gates `profile`, `activeUserCountEnabled` gates `presence`/`session`. `PackCoreConfig.separateTelemetryToggles()` runs once at pre-launch and turns the count off for anyone who had opted out through the old main switch.
- **Failures surface**: Skyblocker edits and migrations no longer swallow exceptions, so the wizard shows them and `TelemetryFailures` records them. Throwing inside `SkyblockerConfigManager.update` also skips its save, so a partial edit is not written.
- **SkyHanni**: `GlowingDroppedItemsMigration` uses the 3-argument `saveConfig` (9.4+) with the old one as fallback. Players whose earlier attempt failed are not retried, because a new migration ID could override their own later choice.
- **Unknown is not off**: `LiveSettings.Reading` separates not installed from unreadable; unreadable settings are left out. Preset files that are gone report `removed`, not `own`.
- **Logging**: refused reports log the HTTP status at `WARN`; sends cancelled on exit log at `DEBUG`.

Build (49/49 JUnit tests) and in-game checks passed.

---

## Replay Mod main menu support (v6.0, 2026-12-19)
Added optional Replay Mod (`replaymod` `26.3-2.6.28`, `modCompileOnly`) support to `SBETitleScreen` (`Modern` and `Modern Minimal` menu styles). Created isolated `ReplayModIntegration` (checks `FabricLoader.isModLoaded("replaymod")`, delegates `new GuiReplayViewer(ReplayModReplay.instance).display()` through a nested `Bridge` class with `Throwable` guard so Replay Mod classes never load when absent). Inserted a full-width **Replay Viewer** button (`gui.packcore.button.replay_viewer`) directly below **Mod Menu** in the center stack with dynamic row layout and changelog-overlay visibility toggling; bumped `mod.version` to `6.0.0-alpha.24`. Build (17/17 JUnit tests), bytecode isolation check, and in-game test with Replay Mod passed.

---

## Network Protocol Disconnect protection (v6.0, 2026-12-19)
Added `ClientCommonPacketListenerMixin` (`HEAD` inject on `ClientCommonPacketListenerImpl#onPacketError`) to suppress client disconnects on packet-handling errors with zero overhead on normal packets, automatically backing off if the standalone `netprodis` mod is loaded. Added `NETWORK` config category (`preventNetworkProtocolDisconnect`, `logSuppressedPacketErrors`) in `PackCoreConfig` + `en_us.json`, credited Mobilelize's Network-Protocol-Disconnect (MIT) in Javadoc and `README.md`, and bumped `mod.version` to `6.0.0-alpha.20`. Kept error logging direct (no throttle) per user preference. Build (17/17 JUnit tests) and in-game checks passed.

---

## Startup & general performance optimizations (v6.0, 2026-12-19)
Offloaded `DiagnosticsCollector.buildFullReport()` startup logging to a virtual thread, replaced `String.format` padding with `StringBuilder`, cached `WizardVersionStore` in memory, reordered `WizardSteps.pending` (`isPending` before `isAvailable`) and `ScreenEvents.AFTER_INIT` (`menuStyle` before `Files.exists`), and skipped redundant `MidnightConfig.write` on normal launches in `PlaytimeTracker` and `PackCorePreLaunch`. Added `PackCorePreLaunch.canSkipPreLaunchScan` fast path to skip native SDL video init/quit and config zip scanning when the applied pack is up to date. Lazy-built `OverlayComponent` Markdown on first open, removed duplicate child rendering in `MarkdownComponent.extractRenderState`, cached per-frame labels/components in `PackCoreTitleScreen`, `FileTreeComponent`, and `OptionCardGrid`, short-circuited `HypixelPanoramaGuard.listResources`, and switched `ModrinthClient` to streaming `JsonReader` (build passing, verified in game).

---

## MC 26.3 SDL3 HiDPI & server-pack panorama fixes (v6.0, 2026-12-18)
Fixed `ScreenResolution.queryPrimaryMonitor()` to multiply SDL3 `SDL_DisplayMode` logical dimensions by `pixel_density()` (via testable `toFramebufferSize`, +2 JUnit tests in `ScreenResolutionTest`). Fixed `PackMixin.packcore$guardServerPackPanorama` for MC 26.3 where `Pack.open()` now returns `Stream<PackResources>` instead of `PackResources` (avoiding `ClassCastException` on server resource packs). Reverted Track 2 HUD layout prototype after SBE 6.0 testing to stay on the existing resolution-pack system.

---

## Config backup/restore fixes & performance (v6.0 Step 1.1, 2026-12-12)
Fixed auto-backups never triggering (`PlaytimeTracker`: `lastBackupEpochMs` stayed `0L`, `msSinceLastSeen < intervalMs` blocked returning players, timestamp updated before success). Hardened and sped up backup/restore I/O (`ConfigPackBuilder`/`ConfigPackExtractor`): `Deflater.BEST_SPEED`, 64 KB buffered streams + reusable buffers, atomic `.tmp` write+move, skip unreadable files safely, skip `pack.json` on extract, dir-creation cache, O(1) exact selective targets. `BackupManager` now excludes `config/packcore.json` and ~61 MB of mod caches/repos/DBs (`skyblock_enhancements/repo`, `skyblockapi`, `stella/assets`, `scamscreener_marketguard/encounters.db`, `btrbz/conversion-index.json`) case-insensitively, avoids same-second filename collisions, captures `guiScale` on the main thread, and creates a `PRE_RESTORE` safety backup before restores. Added 15 JUnit tests (`BackupSystemTest`, `PlaytimeTrackerTest`); `./gradlew build --offline` passed and user verified in game.

---

## Fix: tab list wizard step with SkyHanni 9.4 (v5.2.3)
SkyHanni 9.4.0 replaced `ConfigManager.saveConfig(ConfigFileType, String)` with
`saveConfig(ConfigFileType, String, boolean immediate)`; `false` only queues the save. The reflective
lookup failed, so `TabDesignStep` threw. `TabDesignManager` now calls the 3-arg form with `true` and
falls back to the 2-arg form for older SkyHanni. Build passed; user confirmed in game.

---

## Config migration — SkyHanni dropped-item glow (2026-09-26)
Added a one-shot `skyhanni-glowing-dropped-items-on` migration for updating users. It reflects into
SkyHanni's initialized `feature.misc`, enables `glowingDroppedItems`, and saves its FEATURES config;
missing SkyHanni is logged and skipped. Build passed and the user confirmed the value persists in game.

---

## Ping Offset Miner wizard (2026-09-14)
Added an optional page with current-setting preselection, summary and confirm-time apply/save.
Uses the 26.2 mod's Feature API through reflection for pomEnabled.enabled; other settings stay intact.
User confirmed toggle/persistence tests passed. Added explanatory mining-visuals copy afterward.
Build passed; final wording/layout awaits user review. Graph retains existing parser/schema warnings.

---

## Minecraft 26.2 migration (2026-09-14)

26.2 is the sole active/VCS/release target. Updated Fabric/integrations, moved screen/toast access
to Minecraft.gui, removed obsolete Sodium settings; Bobby recovery remains gated to 26.1.
UI Lib 21.1.2 uses Fabric release ID 9n4snDWk (semantic coordinate resolves to NeoForge).
Build, mixin/Caxton signature checks and user tests passed. Isolated menu link failures came from
placeholder modpack.json URLs. Graph refreshed with existing parser/schema coverage warnings.

---

## Config migration — Enhanced Chat compact chat off (v5.1.0)

`CompactChatMigration` forces `compactDuplicateMessages=false` once for updating users,
matching shipped defaults. Gated on Enhanced Chat, it uses reflection and MidnightConfig.write
at CLIENT_STARTED, after the target config loads. Failures are logged and swallowed.
Registered as `enhanced-chat-compact-off`; existing migration tracking needs no new config/version.
Build and user checks passed: applied once on update, re-toggles respected, new installs
baselined, absent mod skipped. Unlike SoundControllerImport, this edits live initialized config.

---

## Keep PackCore packs above a server resource pack (v5.0.8)

**Goal:** let a user's applied pack (e.g. "Hypixel SkyBlock Legacy") override Hypixel's own server
resource pack automatically, without manually dragging it to the top of the pack menu after every join.

### Root cause (MC 26.1 source)
A downloaded server pack is created by `DownloadedPackSource` with
`PackSelectionConfig(required = true, defaultPosition = TOP, fixedPosition = true)`. In
`PackRepository.rebuildSelected`, every `required` pack not already present is force-inserted via
`Pack.Position.insert`, which for TOP inserts at the **end** of the list (= highest priority) and makes
all other packs **skip over** any fixed-TOP pack. So no local pack can be ordered above it through the
pack screen. Confirmed by `javap` on `minecraft-merged-…-26.1.2`. (Catharsis only strips the GUI lock,
so the user still had to drag manually each join.)

### Join path (why a `rebuildSelected` hook suffices)
Accepting/loading the server pack runs
`Minecraft.reloadResourcePacks() → Options.loadSelectedResourcePacks() → PackRepository.setSelected()
→ rebuildSelected()`. Hooking `rebuildSelected`'s return re-asserts the desired order on **every**
join/reload — no SkyBlock-join detection needed.

### Changes
- `PackCoreConfig` — new visible enum `keepPacksAboveServerPack: KeepAboveServerPack` (default `ALWAYS`)
  with modes `ALWAYS` / `ON_APPLY_ONLY` / `OFF`, plus hidden `packsAboveServer` (comma-joined applied
  pack ids, priority order, highest last), both under a new `RESOURCE_PACKS` category.
- `ResourcePackManager` — records the packs it applied (available `packIds`, in order) into
  `packsAboveServer` and `MidnightConfig.write`s, so the mixin has a persisted list. Also sets a
  `volatile boolean applyingFromPackCore` around `setSelected` + `reloadResourcePacks()` (both run
  `rebuildSelected` synchronously before the returned future completes, so the `finally` that clears it
  covers both) — the signal the mixin uses to detect a PackCore-initiated reorder.
- `mixin/PackRepositoryMixin` — `@Inject(method="rebuildSelected", at=RETURN, cancellable=true)`. Bails
  on `OFF`; on `ON_APPLY_ONLY` bails unless `ResourcePackManager.applyingFromPackCore` (so ordinary
  reloads and the vanilla pack menu are untouched — persistence across joins is left to another mod);
  `ALWAYS` always proceeds. Then bails if the list is empty or no `PackSource.SERVER` pack is present;
  otherwise pulls the forced packs out of the rebuilt list (server pack and everything else keep their
  order) and re-appends them at the end in persisted priority order → highest priority = above the server
  pack. Registered in `packcore.mixins.json` client list.
- `en_us.json` — `category.resource_packs`, `keepPacksAboveServerPack` label + tooltip, and the three
  `enum.KeepAboveServerPack.*` value labels.

### Modes (why)
`ALWAYS` is self-contained (re-lifts on every `reload()`/join, since MC re-pins the server pack on top
each time — verified below). `ON_APPLY_ONLY` lifts only during a PackCore apply and never fights normal
reloads or the vanilla menu; it therefore requires the user to apply *while the server pack is present*
(else there is nothing to lift above) and relies on another mod to keep the order across joins/restarts.
`OFF` = vanilla.

### Verification
- `./gradlew 26.1:build` green.
- Mixin wiring verified against the **shipped jar** (`javap -v`): the project runs on a **named/Mojmap
  runtime** — the whole jar references MC by Mojang names with zero `class_`/`method_` intermediary and
  **no refmap**, exactly like the existing `PackRepository.setSelected`/`reload` calls; so
  `method=["rebuildSelected"]` (kept named in the jar) resolves directly at runtime. `defaultRequire: 1`
  would hard-fail at launch if the target were missing.
- Reorder logic traced against decompiled ordering semantics (server pack ends up at list end = highest
  priority; forced packs appended after it).
- Human validation zone (owner: user): join Hypixel SkyBlock, accept Hypixel's pack → Legacy overrides it
  **without opening the pack menu**, survives a relog; singleplayer / no-server-pack cases untouched;
  toggling the setting off restores vanilla behaviour. Catharsis is no longer required (no conflict if kept).

---

## Resource-pack page: priority ordering UX (two-section reorderable list) (v5.0.7)

**Goal:** let users see and control which selected pack wins conflicts (priority order), which was
previously invisible and arbitrary (selection was an unordered `HashSet`, and `apply` appended in
hash order). Chosen UX: a **Selected** section on top (priority order, `n.` + ▲/▼) and an
**Available** section below.

### Root cause of "arbitrary order"
Order was discarded at every layer: `WizardState.selectedResourcePacks` was a `HashSet`;
`MultiSelectList` tracked a `HashSet`; `ResourcePackManager.apply` appended in set-iteration order.
Additionally, the old `apply` *dedupe-preserved* an already-enabled pack in its existing position
(`if (excludeIds.contains(id) && !packIds.contains(id)) continue;`), so re-selecting a pack kept its
old priority — reordering could never take effect.

### Changes
- `WizardState` — `selectedResourcePacks` is now a `LinkedHashSet` (top-first priority order). Added
  `getResourcePackOrder()` and `moveResourcePackUp/Down` (swap with neighbour); `addResourcePack`
  appends (new pick = lowest priority).
- `ResourcePackManager.apply` — signature takes `Collection<String> packIds` (ordered); the
  keep-existing loop now drops **every** excluded id unconditionally, so the append order is
  authoritative for reordering. Single-arg `apply(Set)` overload unchanged → other callers unaffected.
- `ResourcePackStep.apply` — excludes **all** user-selectable packs (∪ Caxton) so order rebuilds from
  scratch; appends the selection **reversed** (top-first display → highest-priority-last, since last
  wins). Summary rows numbered in priority order. `version()` `2 → 3`.
- New `ReorderableSelectList<T>` component (`gui/component/`) — two sections in one scroll container,
  `PackRow` widgets with ▲/▼ sub-hitboxes (consumed even when disabled so they never fall through to a
  toggle) + `HeaderRow` components. Reuses `MultiSelectList.RowDescriptor` and `GuiColors`/`GuiHelper`
  styling; `MultiSelectList` (still used by `ScamScreenerPage`) untouched.
- `ResourcePackPage` — uses the new component; seeds enabled packs by reading `options.resourcePacks`
  **in reverse** (last = highest → top of the wizard order). Lang keys: `…resource_pack.selected_header`,
  `.available_header`, `.priority_hint`.

### Priority direction (validation zone)
The whole feature hinges on `options.resourcePacks` being **last = highest priority** (existing
`ResourcePackManager` comment + shipped append-at-end behaviour). Seed-in and apply-out both reverse,
so no-change round-trips (idempotent). If in-game testing shows it inverted, flip the two reversals
(`ResourcePackPage.seedEnabledPacks` loop + `ResourcePackStep.apply` `Collections.reverse`) — localized.

### Verification
- `./gradlew 26.1:build -x test` green.
- In-game pending (owner: user): set pack A as #1 → Apply → confirm A wins in vanilla RP screen;
  ▲/▼ reorder + end-disable; toggling moves rows between sections; reopening shows the same order.

---

## Resource-pack page: pre-select enabled packs + disable on uncheck (v5.0.7)

**Goal:** when the resource-pack wizard page opens, pre-highlight packs already enabled in-game so a
user reopening it to add more packs sees the current selection; and make unchecking a pack actually
disable it. Bump the page version so it reopens once on update.

### Changes
- `ResourcePackManager` — extracted the selectability rule as `isUserSelectable(Pack)` (was the page's
  private predicate) and added `availableUserSelectablePackIds()`. Single source of truth shared by the
  page and the step. Caxton packs use a `caxton:` namespaced id and are **not** `PackSource.DEFAULT`,
  so they are never user-selectable — the deselect logic and the Caxton exclude/re-add path stay
  fully separate.
- `ResourcePackPage` — `seedEnabledPacks(packs)` seeds `WizardState` with `options.resourcePacks ∩
  displayed rows` on first entry only (guarded by `seededEnabledPacks`), so `MultiSelectList` (which
  already highlights whatever ids it is given) shows them checked. Guard prevents re-adding a pack the
  user unchecks then navigates away from and back.
- `ResourcePackStep.apply` — `excludeIds = (availableUserSelectablePackIds − selected) ∪ caxtonPacks`,
  so every unchecked user-selectable pack is removed from the enabled order via the existing
  `ResourcePackManager.apply` exclude path. Non-user-selectable packs are never excluded → core
  mod/config packs preserved. `version()` `1 → 2`.

### Notes / verification
- `./gradlew 26.1:compileJava` clean.
- In-game validation pending (owner: user): enable 2 packs → reopen wizard → both pre-checked; uncheck
  one → Apply → that pack disabled, the other stays; a non-selectable core pack is never disabled; page
  reopens once after the version bump.

---

## One-shot forced config migrations — price tooltips: Skyblocker over SBE (v5.0.6)

**Goal:** on a modpack update, force existing users' price tooltips to come from Skyblocker (enable
its NPC/AvgBIN/LowestBIN/Bazaar lines) and disable Skyblock Enhancements' own `enablePriceTooltips`,
so the two mods stop stacking duplicate price lines. Must apply **once per updating user** and **not**
touch new installs (their shipped default configs already carry the intended values).

### Design
New lightweight one-shot migration framework in `migration/`, keyed by stable migration id:
- `ConfigMigration` — `record(String id, Runnable action)`.
- `ConfigMigrationRunner.run()` — run at `CLIENT_STARTED` (all mods' configs initialized):
  - **New vs updating** decided by `PackCorePreLaunch.getPreviousModpackVersion()` (the
    `lastSeenModpackVersion` captured at pre-launch before it's overwritten). Blank → first launch →
    new user. This is a pre-existing field, so there is no bootstrap ambiguity when the feature first
    ships: an updating user always has a prior non-blank value.
  - New user → record the migration id as applied **without running it** (baseline).
  - Updating user → run the action, then record the id.
  - Applied ids persisted in new hidden field `PackCoreConfig.appliedConfigMigrations`
    (comma-separated, `META` category). This set is the **sole "run once" guard** — a migration is
    marked applied even if its target mod was absent or the action threw, because the point is to
    never re-fight a player who later changes the setting back. Version magnitude is deliberately not
    compared; blank-previous handles new users and the applied-set handles once-only, so comparing
    versions would only reintroduce the "re-runs every update" problem.
- `PriceTooltipMigration` — the single registered migration `prices-skyblocker-over-sbe`, best-effort
  per mod (each half gated by `FabricLoader.isModLoaded` + try/catch):
  - Skyblocker: `SkyblockerConfigManager.update(cfg -> cfg.general.itemTooltip.<field> = true)` via
    reflection (mirrors `TabDesignManager`; `update()` persists on its own).
  - SBE: set static `SkyblockEnhancementsConfig.enablePriceTooltips = false` +
    `MidnightConfig.write("skyblock_enhancements")` (mirrors `StorageDesignManager`).

### Verification
- `./gradlew compileJava` passes.
- Reflection paths verified against the shipped jars, not the dev pins:
  - `skyblocker-6.5.3+26.1.2`: `SkyblockerConfig.general` → `GeneralConfig.itemTooltip` →
    public booleans `enableNPCPrice/enableAvgBIN/enableLowestBIN/enableBazaarPrice`; and
    `SkyblockerConfigManager.update(Consumer<SkyblockerConfig>)` is `public static`.
  - `skyblock_enhancements-1.1.7+26.1.2`: `SkyblockEnhancementsConfig extends MidnightConfig`, static
    `boolean enablePriceTooltips`.
- Human validation zone (in-game): (1) existing profile with old values + a prior
  `lastSeenModpackVersion` → the 4 Skyblocker fields become true and SBE's becomes false, once;
  (2) toggle one back, relaunch → not re-forced; (3) fresh profile (blank `lastSeenModpackVersion`) →
  configs untouched by the migration.

### Files
- `config/PackCoreConfig`: added hidden `appliedConfigMigrations`.
- `migration/ConfigMigration`, `migration/ConfigMigrationRunner`, `migration/PriceTooltipMigration`: new.
- `PackCore`: call `ConfigMigrationRunner.run()` at `CLIENT_STARTED`.
- `stonecutter.properties.toml`: `mod.version` 5.0.5 → 5.0.6. `CHANGELOG.md`: user-facing entry.

---

## Fix crash when clicking a wizard resolution — GLFW terminate at runtime (v5.0.5)

**Goal:** stop a hard native crash (SIGSEGV in `libgallium`) that happened whenever the welcome
wizard queried the screen resolution — e.g. opening/clicking a resolution in the config-switch
overlay. Regression introduced by the v5.0.4 Wayland fix.

### Root cause
The v5.0.4 fix added an unconditional `GLFW.glfwTerminate()` in a `finally` block inside
`ScreenResolution.detect()`. That is correct at the `preLaunch` entrypoint (we own GLFW there), but
`detect()` is *also* called at runtime from `ConfigSwitchOverlay` (wizard), `ExportPage`, and
`DiagnosticsCollector`. At runtime Minecraft owns GLFW with a live window and OpenGL context; the
second `glfwInit()` is a no-op, but the `finally` still ran `glfwTerminate()`, destroying the live
window/context out from under the running game. The next GL call dereferenced freed driver state →
SIGSEGV in Mesa (`libgallium`). Log signature: `detect()` logged on the Render thread immediately
before the crash.

### Changes
- `util/ScreenResolution`: split the single `detect()` into two context-specific methods sharing a
  private `queryPrimaryMonitor()`:
  - `detectAtPreLaunch()` — owns the GLFW lifecycle (`glfwInit()` + `glfwTerminate()`), preserving the
    v5.0.4 Wayland/X11 hint fix.
  - `detectFromRunningGame()` — queries only; never inits or terminates GLFW. Must run on the render
    (main) thread.
- Updated call sites: `PackCorePreLaunch` → `detectAtPreLaunch()`; `ConfigSwitchOverlay` (×2),
  `ExportPage`, `DiagnosticsCollector` → `detectFromRunningGame()`.
- `stonecutter.properties.toml`: `mod.version` 5.0.4 → 5.0.5.
- `CHANGELOG.md`: user-facing fix entry.

### Verification
- `./gradlew compileJava` passes; no remaining references to the old `detect()`.
- Human validation zone (runtime): open the welcome wizard and click a resolution in the config-switch
  overlay — no crash; resolution still detected correctly. Pre-launch Wayland fix path unchanged.

---

## Fix Wayland fractional-scale cursor offset — pre-launch GLFW init (v5.0.4)

**Goal:** stop PackCore from forcing the game onto native Wayland, which broke cursor↔framebuffer
mapping (cursor offset growing toward the bottom-right) in other mods' GUIs (SkyHanni, Odin) under
KDE fractional display scaling. Reported only with PackCore enabled, reproducible on a fresh install,
and the user themselves traced it to the KDE display-scale slider.

### Root cause
`ScreenResolution.detect()` (called from `PackCorePreLaunch.onPreLaunch()`) called `GLFW.glfwInit()`
during the `preLaunch` entrypoint — *before* Minecraft's `com.mojang.blaze3d.platform.GLX._initGlfw()`.
GLFW init hints only take effect at the *next* `glfwInit()`, and a second `glfwInit()` on an
already-initialized library is a silent no-op. MC's `GLX._initGlfw` does
`glfwInitHint(GLFW_PLATFORM, GLFW_PLATFORM_X11)` (constants `327683`/`393220`, confirmed via `javap`
on `minecraft-merged-...-26.1.2`) right before its `glfwInit()` when X11 is supported and
`SharedConstants.DEBUG_PREFER_WAYLAND` is false — deliberately forcing XWayland. PackCore's earlier
init (no platform hint) let GLFW auto-select native Wayland, so MC's hint + init were no-ops and the
game ran on native Wayland. Under fractional KDE scaling this desyncs cursor and framebuffer scale.
Also explains the generic "W" Wayland app icon and broken see-through farming.

### Changes
- `util/ScreenResolution.detect()`: wrap the post-`glfwInit()` query in a `try/finally` that always
  calls `GLFW.glfwTerminate()`, leaving GLFW uninitialized exactly as found so MC's `GLX._initGlfw`
  runs its full platform-hint path. Video-mode width/height copied into locals before terminate frees
  the native struct. Replaced the misleading "idempotent — safe" comment; expanded the class javadoc.
- `stonecutter.properties.toml`: `mod.version` 5.0.3 → 5.0.4.
- `CHANGELOG.md`: user-facing fix entry.

### Verification
- `./gradlew 26.1:build` passes.
- Human validation zone (KDE Wayland + fractional scaling): cursor aligns with highlighted buttons in
  SkyHanni/Odin, correct app icon returns, see-through farming works. Not reproducible without that setup.

---

## Re-add Dungeon Routes page — Skyblocker vs Stella (v5.0.0)

**Goal:** bring back the dungeon-routes wizard page, replacing Secret Routes Mod with Stella and marking Skyblocker as recommended.

### Changes
- `StellaConfigurator` (new) — reflection bridge to Stella's Kotlin DSL config (`ConfigKt.config`,
  `Config.valueCache`, `Config.elementMap`, `Config.save()`).
- `DungeonRoutesManager` — rewritten. Modes are now `SKYBLOCKER_WAYPOINTS` and `STELLA`.
  - Skyblocker mode enables `SecretWaypoints` and disables Stella `secretRoutes`/`secretWaypoints`.
  - Stella mode enables `secretRoutes`/`secretWaypoints` and disables Skyblocker `SecretWaypoints`.
- `DungeonRoutesPage` / `DungeonRoutesStep` — recreated.
  - Step requires both `skyblocker` and `stella` to be loaded.
  - Page now marks `skyblocker_waypoints` as recommended via the new card badge.
- `OptionCardGrid` — added optional `recommended` flag to `CardDescriptor` and a small "Recommended" badge.
- `WizardSteps.ALL` — re-added `DungeonRoutesStep` after `StorageDesignStep`.
- `PackCoreCommands` — re-added `/packcore dungeonroutes skyblocker|stella`.
- `en_us.json` — added `gui.packcore.recommended` and all dungeon-routes strings.

### Verification
- `./gradlew 26.1:build` passes.

### Notes
- Preview textures for the two options do not exist yet; the page references the standard
  `textures/gui/sprites/wizard/dungeon_routes_preview/<id>.png` paths.

---

## Config pack reapply prompt + overwrite-mode hints (v5.0.0)

**Goal:** add the pre-5.0 upgrade reapply prompt and clarify overwrite-mode hints in the config-pack status card.

### Changes
- `PackCoreConfig`:
  - Added hidden `lastAppliedOverwriteMode` field (`"full"` / `"preserved"`).
- `PackCorePreLaunch`:
  - Captured `previousModpackVersion` before overwriting `lastSeenModpackVersion`.
  - Set `lastAppliedOverwriteMode` in every extraction path (`extractIfNeeded` fresh/same-pack, `migrateFromV3`, `applyPendingConfig`).
- `gui/component/ConfigStatusCard`:
  - Replaced the v3-migration boolean with a `preserved` boolean.
  - Shows `"All preset files were applied."` or `"Existing settings were preserved during the update."` based on the mode.
  - Hoisted `setHeight(...)` out of the `if/else` branches.
- `gui/wizard/page/ConfigPackPage`:
  - Reads `lastAppliedOverwriteMode` and passes `preserved` into `ConfigStatusCard`.
- `gui/wizard/page/ConfigPackReapplyPage` (new):
  - Class-level Javadoc explaining the page's purpose.
  - Added an SLF4J `Logger` and logged a warning when `queueReapplyAndRestart` cannot proceed because `lastAppliedPackFile` is missing.
- `gui/wizard/page/ConfigPackStep`:
  - `createPage(...)` now returns `ConfigPackReapplyPage` for pre-5.0 upgrades and `ConfigPackPage` otherwise.
- `WizardState`, `PackCore`, `WelcomeWizardScreen`:
  - Removed the obsolete `migratedFromV3` flag and its wiring.
- `src/main/resources/assets/packcore/lang/en_us.json`:
  - Added reapply page title, body, buttons, footer, and full/preserved hint keys.
- `IMPLEMENTATION_LOG.md`:
  - Added this entry.

### Notes
- Translation keys for the preserved/full hints and the error hint already exist in `en_us.json`.
- `ConfigPackReapplyPage.onEnter()` now calls `this.clear()` instead of `this.clearComponents()` so window resize or page re-entry does not leak stale button widgets.
- The active Stonecutter target is now `26.1` only; `1.21.11` has been retired from the build.

### Verification
- `./gradlew build` passes for the `26.1` target.

---

## Welcome Wizard — support welcome page + config pack split (v5.0.0)
Split the first wizard page into `SupportWelcomeStep`/`SupportWelcomePage` (`packcore/markdown/welcome.md` plus support buttons; Hytale and Bisect also copy their referral code) and `ConfigPackStep`/`ConfigPackPage` (the old `WelcomePage`, now reading `config_packs.md`, behavior unchanged). Both are registered first in `WizardSteps.ALL`, and `WelcomeWizardScreen` takes every page from `WizardSteps.available()`. Build passed.

---

## Remove Dungeon Routes wizard page (v5.0.0)
Removed the page, step, manager, translation keys and `/packcore dungeonroutes` because they were no longer needed. `WizardVersionStore` ignores the old `dungeon_routes` entry on existing installs.

---

## Storage design integration — Firmament → Enhanced Storage (v5.0.0)
`StorageDesignManager` now sets `EnhancedStorageConfig.enableStorageOverlay` by reflection and saves with `MidnightConfig.write("enhanced_storage")`; the wizard step and command follow. `BackupManager`/`ExportPage` references to `config/firmament/profiles` were left as is, because the new config path was not confirmed.

---

## Wizard page availability guards (v5.0.0)
Wizard pages only appear when the mod they configure is loaded: `ItemBackgroundStep` needs `skyblocker`, `StorageDesignStep` needs `enhanced_storage`, and `TabDesignStep` needs `skyblocker || skyhanni` (`COMPACT` needs SkyHanni, `FANCY` needs Skyblocker). `PerformanceProfileService.applyAll` guards `MoreCullingConfigurator` with `isModLoaded("moreculling")`; `PerformanceStep` stays always available because it applies vanilla settings. `./gradlew 26.1:build` passed.

---

## Welcome Wizard — modular step/registry refactor (v5.0.0)
Paired each page with a `WizardStep` (`WizardSteps.ALL` controls order; `SummaryRow` centralizes confirmation; `WizardVersionStore` tracks seen versions in `packcore/wizard.json`). Supports full/partial wizard runs, dependency expansion (Caxton/ResourcePack), and `/packcore wizard [page]`.

## Fix: preLaunch crash when GLFW natives are unavailable (macOS)
`ScreenResolution.detectAtPreLaunch()` and `detectFromRunningGame()` now catch `Exception | LinkageError` (covering `UnsatisfiedLinkError` and `NoClassDefFoundError`) and fall back to 1920x1080. Verified with `./gradlew build`.

## Sound Controller → Enhanced Sound Control config import
Pre-launch `migration/SoundControllerImport` converts `config/soundcontroller.json` to
`config/enhancedsoundcontrol.tweaks.json` (volume float → integer percent, clamped 0-200; defaults
and malformed entries dropped; legacy flat shape accepted). Not a `ConfigMigration`: that runs after
Enhanced Sound Control has read its file. Run-once guard: target file absent (a pack's file wins).
Skipped while `soundcontroller` is loaded. Build green; harness converted 18/18 real entries.

## Bobby 5.2.13 / 5.2.15 config & cache corruption compatibility
Backported Bobby PR #463 recovery mixins for 5.2.13+mc26.1 and extended region-metadata recovery (including `ReportedNbtException` wrapping malformed UTF-8) to 5.2.15+mc26.2; version-gated via explicit allow-list. Verified with `./gradlew build` and isolated client launches.
