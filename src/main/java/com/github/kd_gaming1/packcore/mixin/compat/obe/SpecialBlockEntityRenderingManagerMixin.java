package com.github.kd_gaming1.packcore.mixin.compat.obe;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fixes a crash in Optimized Block Entities (OBE) 2.0.0 betas with EntityCulling installed: OBE's culling
 * hook runs on EntityCulling's thread and creates missing spawner data there, using the level's random
 * source while the render thread may be using it too.
 *
 * <p>Applied to OBE 2.0.0-beta.5 and later by {@code PackCoreCompatMixinPlugin}. {@code require = 0},
 * because a later release may rewrite this code.
 *
 * <p><b>To remove</b> once the pack ships a fixed OBE: delete this package, its two entries in
 * {@code packcore.compat.mixins.json}, and everything named {@code obe} in the plugin.
 */
@Mixin(targets = "fr.madu59.obe.client.renderer.blockentity.SpecialBlockEntityRenderingManager", remap = false)
public class SpecialBlockEntityRenderingManagerMixin {

    @WrapOperation(
            method = "shouldSkipRendering",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/BaseSpawner;getOrCreateNextSpawnData(Lnet/minecraft/world/level/Level;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/SpawnData;"
            ),
            require = 0
    )
    private static SpawnData packcore$onlyReadSpawnDataOffThread(
            BaseSpawner spawner,
            Level level,
            RandomSource random,
            BlockPos pos,
            Operation<SpawnData> original
    ) {
        if (RenderSystem.isOnRenderThread()) {
            return original.call(spawner, level, random, pos);
        }
        SpawnData existing = ((BaseSpawnerAccessor) spawner).packcore$getNextSpawnData();
        // Empty data keeps the spawner from being culled, so the render thread gets to create the real data.
        return existing != null ? existing : new SpawnData();
    }
}
