package com.github.kd_gaming1.packcore.mixin.compat.obe;

import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.SpawnData;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads a spawner's data without creating it. Only used by {@link SpecialBlockEntityRenderingManagerMixin}. */
@Mixin(BaseSpawner.class)
public interface BaseSpawnerAccessor {

    @Accessor("nextSpawnData")
    @Nullable SpawnData packcore$getNextSpawnData();
}
