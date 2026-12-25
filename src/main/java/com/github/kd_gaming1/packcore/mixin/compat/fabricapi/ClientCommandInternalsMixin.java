package com.github.kd_gaming1.packcore.mixin.compat.fabricapi;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.brigadier.AmbiguityConsumer;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Skips the command ambiguity scan Fabric API runs on the render thread at every server join. The
 * scan compares every pair of sibling client commands and only logs warnings for mod developers, so
 * it still runs in a development environment.
 *
 * <p>{@code require = 0}: if a Fabric API update moves the call, the scan simply runs again.
 */
@Mixin(targets = "net.fabricmc.fabric.impl.command.client.ClientCommandInternals", remap = false)
public class ClientCommandInternalsMixin {

    @WrapWithCondition(
            method = "finalizeInit",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/brigadier/CommandDispatcher;findAmbiguities(Lcom/mojang/brigadier/AmbiguityConsumer;)V"
            ),
            require = 0
    )
    private static boolean packcore$skipAmbiguityScan(CommandDispatcher<?> dispatcher, AmbiguityConsumer<?> consumer) {
        return !PackCoreConfig.skipCommandAmbiguityScan || FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}
