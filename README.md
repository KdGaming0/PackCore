<div align="center">

# PackCore

[![Download on Modrinth](https://raw.githubusercontent.com/intergrav/devins-badges/c7fd18efdadd1c3f12ae56b49afd834640d2d797/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/packcore)
[![Requires Fabric API](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/requires/fabric-api_vector.svg)](https://modrinth.com/mod/fabric-api)
![Build Status](https://github.com/KdGaming0/PackCore/actions/workflows/build.yml/badge.svg)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/packcore?color=00AF5C&label=downloads&logo=modrinth)](https://modrinth.com/mod/packcore)

**PackCore is the setup + configuration companion mod for SkyBlock-focused modpacks.**  
It helps you get the right settings quickly, keeps your configs organized, and makes switching presets easy.

</div>

---

**Current target:** Minecraft 26.3 with Fabric and Java 25.

## What PackCore Does

- **First-launch setup wizard** with visual previews and live resource pack texture comparisons
- **Easy style choices** for menu, tab design, storage UI, item backgrounds, item tooltips, and more
- **Performance profile picker** (Max FPS, Balanced, Quality, and Shaders)
- **Optional integrations** that appear automatically when compatible mods are installed
- **Resource pack selection** with priority ordering directly in the wizard
- **Config management & safe backups** for switching presets, exporting, importing, and restoring configs

---

## New in Version 6

- **Redesigned Config Management screen** (`Presets`, `Backups`, `Export`, `Import`) in a centered window with async export, duplicate-name warnings, and clearer apply/restore confirmations
- **Redesigned Welcome Wizard** with aligned step progress, side-by-side Performance profile previews, interactive Resource Pack texture previews, **Iconographic** tooltip toggle, and **ScaleMe 4.0** Sword Block support
- **Faster, safer config backups** with optimized compression, automatic pre-restore safety backups, and fixed scheduled auto-backups
- **Built-in Network Protocol Disconnect protection** (configurable under **Performance & Network** in PackCore's settings)
- **Custom Main Menu improvements** including auto-accepting server resource packs on **Join Hypixel** and a **Replay Viewer** button when Replay Mod is installed
- **Opt-out Telemetry & Privacy controls** in the Welcome Wizard and PackCore settings, with transparency disclosures for installed third-party mods
- **Performance & size optimizations** reducing startup overhead, runtime allocations, and jar size by ~35%

---

## Screenshots

<details>
<summary>Spoiler</summary>

![Welcome Wizard](https://cdn.modrinth.com/data/cached_images/9d5e0aea01e6a172db4fae0f1e5b84298df26e52_0.webp)

![Main Menu 2](https://cdn.modrinth.com/data/cached_images/ce96d20952d72c9c1b96536371c36b6cd93d64bf.jpeg)

![Config Management Screen](https://cdn.modrinth.com/data/cached_images/dcc548c5174059c8936e296eb7a85a8a2ce7b89a.png)
![Export Screen](https://cdn.modrinth.com/data/cached_images/131e07c3a30898e626237697868d4819cc1df0a7.png)
![Backups Screen](https://cdn.modrinth.com/data/cached_images/ea80ee5f9faa6c20a14d8e87abe9f45818e60b0d.png)
![Import Screen](https://cdn.modrinth.com/data/cached_images/40ca70bdd1837feee1f475485779a0d5c448161c.png)

</details>
---

## Telemetry & Privacy

PackCore includes **opt-out** telemetry (enabled by default, sent to `https://telemetry.kdhub.dev`) that can be turned off in the Welcome Wizard or in PackCore's settings under **Telemetry & Privacy**. Nothing is sent until you finish the Welcome Wizard.

- **Usage & Setup Telemetry** (opt-out): sends your Minecraft, modpack, and PackCore versions, your Welcome Wizard choices (including selected resource packs), and added/removed mod, resource pack, and shader pack changes compared against the base modpack.
- **Active User Count** (separate opt-out): sends a salted one-way SHA-256 hash of your Minecraft account UUID on game startup and exit to count unique/active players accurately across reinstalls. Only sent when Usage & Setup Telemetry is also enabled.

PackCore never reads or sends your Minecraft username, login/session token, raw UUID, custom server addresses, or IP address.

---

## Quick Commands (Optional)

For advanced users:

- `/packcore wizard` — reopen the setup wizard
- `/packcore modpack_config` — open PackCore config manager
- `/packcore update check` — check for updates manually

---

## Made for SkyBlock Enhanced Packs

### SkyBlock Enhanced – Modern Edition (1.21+)
Play Hypixel SkyBlock on modern Minecraft with better performance and modern UI options.  
→ https://modrinth.com/project/e0oMrxjp

### SkyBlock Enhanced [Hypixel] (1.8.9)
Original edition focused on classic 1.8.9 gameplay and compatibility.  
→ https://modrinth.com/project/9JTbeXjU

---

## Support

If you want to support development:

→ [☕ Support on Ko-fi](https://ko-fi.com/kdgaming1)

---

## Server Hosting Partner

Need a server? I partner with Bisect Hosting.

Use code **SBE** for **25% off** your first purchase.  
→ [🎮 Get 25% Off with Bisect Hosting](https://www.bisecthosting.com/SBE?r=SkyblockEnhancedModrinthPage)

---

## Credits

- **Network Protocol Disconnect protection** — inspired by [Network-Protocol-Disconnect](https://github.com/Mobilelize/Network-Protocol-Disconnect) by **Mobilelize** (MIT License).
