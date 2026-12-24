package com.github.kd_gaming1.packcore.integration;

import com.github.kd_gaming1.packcore.PackCore;
import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.telemetry.LiveSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Reads back the settings the Welcome Wizard can change, from where they are actually in use.
 *
 * <p>Read-only: the counterpart of the {@code *Manager} classes that apply them. A mod that is
 * missing or has changed its config gives an unknown value, never an error. Call on the client thread.
 */
public final class CurrentSettings {

    private static final String SKYBLOCKER = "de.hysky.skyblocker.config.SkyblockerConfigManager";

    private CurrentSettings() {}

    public static Map<String, String> read() {
        return new LiveSettings()
                .put("main_menu_design", PackCoreConfig.menuStyle.name().toLowerCase(Locale.ROOT))
                .put("performance_profile", PerformanceProfileService.currentProfileId())
                .put("tab_design", LiveSettings.tabDesign(skyHanniCompactTab(), skyblockerTab()))
                .put("item_background", LiveSettings.itemBackground(
                        flag("skyblocker", () -> field(skyblocker("general", "itemInfoDisplay"), "itemRarityBackgrounds")),
                        itemBackgroundStyle()))
                .put("iconographic", LiveSettings.onOff(flag("iconographic", () ->
                        Class.forName("me.owdding.iconographic.config.Config").getMethod("isEnabled").invoke(null))))
                .put("storage_design", LiveSettings.storageDesign(flag("enhanced_storage", () ->
                        staticField("com.github.kdgaming0.enhancedstorage.config.EnhancedStorageConfig", "enableOverlay"))))
                .put("dungeon_routes", LiveSettings.dungeonRoutes(
                        reading("skyblocker", () -> field(skyblocker("dungeons", "secretWaypoints"), "enableSecretWaypoints")),
                        reading("stella", CurrentSettings::stellaSecrets)))
                .put("sword_block", LiveSettings.onOff(flag("scaleme", () ->
                        staticField("com.github.kdgaming0.scaleme.config.ScaleMeConfig", "swordBlocking"))))
                .asMap();
    }

    /** Enabled packs from the {@code resourcepacks} folder, highest priority first. Server packs are left out. */
    public static List<String> enabledResourcePacks() {
        List<String> names = new ArrayList<>();
        for (Pack pack : Minecraft.getInstance().getResourcePackRepository().getSelectedPacks()) {
            if (!ResourcePackManager.isUserSelectable(pack)) continue;
            String id = pack.getId();
            names.add(id.startsWith("file/") ? id.substring("file/".length()) : id);
        }
        Collections.reverse(names);
        return names;
    }

    private static LiveSettings.Reading skyblockerTab() {
        return reading("skyblocker", () -> {
            Object tab = skyblocker("uiAndVisuals", "tabHud");
            return (Boolean) field(tab, "tabHudEnabled") && !(Boolean) field(tab, "showVanillaTabByDefault");
        });
    }

    private static LiveSettings.Reading skyHanniCompactTab() {
        return reading("skyhanni", () -> {
            Object mod = staticField("at.hannibal2.skyhanni.SkyHanniMod", "INSTANCE");
            Object enabled = field(field(field(field(mod, "feature"), "gui"), "compactTabList"), "enabled");
            Method get = method(enabled.getClass(), "get");
            return get.invoke(enabled);
        });
    }

    /** On if either feature is on. {@link StellaConfigurator#get} gives {@code null} for a failed read. */
    private static @Nullable Boolean stellaSecrets() {
        Object routes = StellaConfigurator.get("secretRoutes");
        Object waypoints = StellaConfigurator.get("secretWaypoints");
        if (Boolean.TRUE.equals(routes) || Boolean.TRUE.equals(waypoints)) return true;
        return routes instanceof Boolean && waypoints instanceof Boolean ? false : null;
    }

    private static @Nullable String itemBackgroundStyle() {
        Object style = value("skyblocker", () -> field(skyblocker("general", "itemInfoDisplay"), "itemBackgroundStyle"));
        return style instanceof Enum<?> constant ? constant.name() : null;
    }

    private static Object skyblocker(String section, String group) throws ReflectiveOperationException {
        Object config = Class.forName(SKYBLOCKER).getMethod("get").invoke(null);
        return field(field(config, section), group);
    }

    private static LiveSettings.Reading reading(String modId, Callable<@Nullable Object> reader) {
        if (!FabricLoader.getInstance().isModLoaded(modId)) return LiveSettings.Reading.NOT_INSTALLED;
        Boolean enabled = flag(modId, reader);
        if (enabled == null) return LiveSettings.Reading.UNREADABLE;
        return enabled ? LiveSettings.Reading.ON : LiveSettings.Reading.OFF;
    }

    private static @Nullable Boolean flag(String modId, Callable<@Nullable Object> reader) {
        return value(modId, reader) instanceof Boolean b ? b : null;
    }

    private static @Nullable Object value(String modId, Callable<@Nullable Object> reader) {
        if (!FabricLoader.getInstance().isModLoaded(modId)) return null;
        try {
            return reader.call();
        } catch (Exception | LinkageError e) {
            PackCore.LOGGER.debug("Could not read a setting from {}", modId, e);
            return null;
        }
    }

    private static Object staticField(String className, String name) throws ReflectiveOperationException {
        return find(Class.forName(className), name).get(null);
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        return find(owner.getClass(), name).get(owner);
    }

    private static Field find(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // Look in the superclass.
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Method method(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }
}
