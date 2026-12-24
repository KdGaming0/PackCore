package com.github.kd_gaming1.packcore.integration;

import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.CloudStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.github.kd_gaming1.packcore.PackCore.MOD_ID;

public class MinecraftIntegration {
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static boolean applyProfile(PerformanceProfileService.PerformanceProfile profile) {
        try {
            Options options = getOptions();
            if (options == null) return false;

            applyCommonSettings(options);

            ProfileValues values = ProfileValues.of(profile);
            options.graphicsPreset().set(values.preset());
            options.particles().set(values.particles());
            options.cloudStatus().set(values.clouds());
            options.renderDistance().set(values.renderDistance());
            options.simulationDistance().set(values.simulationDistance());
            options.entityShadows().set(values.entityShadows());
            options.ambientOcclusion().set(values.ambientOcclusion());
            options.biomeBlendRadius().set(values.biomeBlend());
            options.entityDistanceScaling().set(values.entityDistance());

            options.save();
            return true;
        } catch (Exception e) {
            LOGGER.error("Vanilla: Failed to apply profile", e);
            return false;
        }
    }

    /** Whether the current video settings are exactly the ones {@code profile} applies. */
    public static boolean matchesProfile(PerformanceProfileService.PerformanceProfile profile) {
        Options options = getOptions();
        ProfileValues values = ProfileValues.of(profile);
        // The graphics preset is left out: Minecraft turns it into CUSTOM as soon as another option changes.
        return options.particles().get() == values.particles()
                && options.cloudStatus().get() == values.clouds()
                && options.renderDistance().get() == values.renderDistance()
                && options.simulationDistance().get() == values.simulationDistance()
                && options.entityShadows().get() == values.entityShadows()
                && options.ambientOcclusion().get() == values.ambientOcclusion()
                && options.biomeBlendRadius().get() == values.biomeBlend()
                && Math.abs(options.entityDistanceScaling().get() - values.entityDistance()) < 0.001;
    }

    /** What each profile sets, shared by applying a profile and recognising it afterwards. */
    private record ProfileValues(
            GraphicsPreset preset, ParticleStatus particles, CloudStatus clouds, int renderDistance, int simulationDistance,
            boolean entityShadows, boolean ambientOcclusion, int biomeBlend, double entityDistance) {

        static ProfileValues of(PerformanceProfileService.PerformanceProfile profile) {
            return switch (profile) {
                case PERFORMANCE -> new ProfileValues(
                        GraphicsPreset.FAST, ParticleStatus.MINIMAL, CloudStatus.OFF, 8, 8, false, false, 0, 0.75);
                case BALANCED -> new ProfileValues(
                        GraphicsPreset.FANCY, ParticleStatus.ALL, CloudStatus.FANCY, 14, 12, true, true, 2, 1.0);
                case QUALITY -> new ProfileValues(
                        GraphicsPreset.FABULOUS, ParticleStatus.ALL, CloudStatus.FANCY, 20, 12, true, true, 3, 1.25);
                case SHADERS -> new ProfileValues(
                        GraphicsPreset.FANCY, ParticleStatus.DECREASED, CloudStatus.OFF, 16, 10, false, true, 2, 1.0);
            };
        }
    }

    private static void applyCommonSettings(Options options) {
        options.ambientOcclusion().set(true);
        options.biomeBlendRadius().set(2);
        options.enableVsync().set(false);
        options.framerateLimit().set(260);
        options.mipmapLevels().set(4);
        options.simulationDistance().set(12);
        options.entityDistanceScaling().set(1.0);
    }

    private static Options getOptions() {
        return Minecraft.getInstance().options;
    }
}