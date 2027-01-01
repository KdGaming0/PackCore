## v6.0.6

### Improvements
- Turned off Skyblocker's obtained date tooltip line once when you update if SkyBlock Enhancements item prices are enabled, so the obtained date isn't shown twice.

### Fixes
- Extended the fix for Skyblocker's waypoints and highlight boxes showing as a giant white cube when using shaders with Vulkan to Skyblocker 6.12.0.

## v6.0.5

### Improvements
- Item prices in tooltips now come from SkyBlock Enhancements instead of Skyblocker. When you update, this is switched over once so you don't see every price twice. If you had turned off all of Skyblocker's item prices, they stay off.

## v6.0.4

### Fixes
- Fixed a random crash near mob spawners caused by Optimized Block Entities and EntityCulling running together.

## v6.0.3

### Improvements
- Lowered graphics memory use and made startup and resource pack reloads lighter by loading the Welcome Wizard preview images only when they are shown.
- Joining a server is faster: a developer-only check of every mod command is now skipped. You can turn this off with **Skip Command Check on Join** in the settings.
- Existing players now get the modpack's newer ImmediatelyFast font setting, meant to shorten startup. It is changed once and takes effect the second time you start the game after updating.

### Fixes
- Fixed SkyHanni's lines and boxes, such as the navigation line and the correct Livid line, not showing when using shaders.

## v6.0.2

### Improvements
- **Usage & Setup Telemetry** and **Active User Count** can now be turned on or off separately. If you had turned off Usage & Setup Telemetry, both stay off after updating.
- Made the telemetry descriptions in the Welcome Wizard and settings shorter and clearer.

### Fixes
- Fixed the Welcome Wizard showing some Skyblocker settings as applied when they could not be changed.
- Fixed the one-time change that turns on SkyHanni's glowing dropped items not saving properly with newer SkyHanni versions.
- Fixed Skyblocker's waypoints and highlight boxes showing as a giant white cube when using shaders with Vulkan.

## v6.0.1

### Fixes
- Fixed telemetry data not sending correctly.

## v6.0.0

### Improvements
- Redesigned the Modpack Configuration menu (`ConfigScreen`) into a centered window with a unified top navigation bar, Left → Right preset browsing, async config export with duplicate-name warnings, and clearer apply/restore confirmation dialogs.
- Redesigned the Welcome Wizard to match the new centered window design, with nine-sliced navigation buttons, aligned step progress header, structured Welcome & Support cards, side-by-side Performance profile previews and setting breakdowns, and an interactive Resource Pack texture preview (comparing canonical SkyBlock items and player-head icons across packs).
- Added a new **Iconographic** tooltip toggle step to the Welcome Wizard and updated **Sword Block** support for ScaleMe 4.0.
- Made the **Join Hypixel** button automatically accept server resource packs instead of prompting on first join.
- Made config backups much faster and smaller by optimizing compression and skipping large mod caches and downloaded item data.
- Added an automatic safety backup before restoring a backup so you can always undo a restore.
- Reduced mod jar size by ~35% (23 MB → 15 MB) by optimizing panoramas and background textures while keeping preview images crisp.
- Improved startup speed and lowered CPU, memory, and menu rendering overhead across the mod.
- Added built-in protection against "Network Protocol Error" disconnects (configurable under **Performance & Network** in PackCore's settings; inspired by Network-Protocol-Disconnect by Mobilelize).
- Added a **Replay Viewer** button to the custom main menu when Replay Mod is installed.
- Added a **Telemetry & Privacy** step to the Welcome Wizard with separate opt-out toggles for usage & setup telemetry and active user counting, plus transparency cards for installed third-party mods.

### Changes
- Removed wizard pages and integrations for mods no longer in SkyBlock Enhanced 6.0 (ScamScreener, Ping Offset Miner, Caxton, MoreCulling, and Enhanced Chat), while keeping Bobby compatibility fixes.

### Fixes
- Fixed automatic scheduled backups not running.
- Fixed restoring a backup leaving an extra `pack.json` file in the game folder or overwriting PackCore's own settings.
- Fixed interrupted backups potentially leaving behind broken backup files.
- Fixed clicking Apply Settings in the wizard triggering an unnecessary resource pack reload when no packs changed.
- Fixed partial-failure handling on Confirm & Apply so players clearly see that successful settings were applied and can click Skip without getting stuck.
- Fixed screen resolution detection under-reporting display size on HiDPI / scaled monitors.
- Fixed a startup crash on Minecraft 26.3 when loading server resource packs.

## v5.2.3

### Fixes
- Fixed the tab list step in the setup wizard failing to apply with newer SkyHanni versions.

## v5.2.2

### Changes
- Reenabled the malformed Bobby cache fix from 26.1 in 26.2.
