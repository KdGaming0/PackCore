package com.github.kd_gaming1.packcore.mixin;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.minecraft.UserApiService;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Per-tick cache for {@link Minecraft#userProperties()}.
 *
 * <p>Uses {@link WrapMethod} at priority {@code 2000} so it wraps outside default-priority mod
 * mixins (such as {@code NoChatRestrictions}) that rebuild {@link UserApiService.UserProperties}
 * on every call. The first call each client tick runs all mod hooks normally and caches the
 * immutable record; subsequent calls in the same tick reuse it with zero allocations. Clearing on
 * {@link Minecraft#tick()} ensures any runtime config change takes effect within 50 ms.
 */
@Mixin(value = Minecraft.class, priority = 2000)
public abstract class MinecraftUserPropertiesCacheMixin {

    @Unique
    private volatile UserApiService.@Nullable UserProperties packcore$cachedUserProperties;

    @WrapMethod(method = "userProperties")
    private UserApiService.UserProperties packcore$cacheUserProperties(
            Operation<UserApiService.UserProperties> original
    ) {
        if (!PackCoreConfig.cacheUserProperties) {
            return original.call();
        }

        UserApiService.UserProperties cached = this.packcore$cachedUserProperties;
        if (cached != null) {
            return cached;
        }

        UserApiService.UserProperties props = original.call();
        if (props != null) {
            this.packcore$cachedUserProperties = props;
        }
        return props;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void packcore$clearUserPropertiesCacheOnTick(CallbackInfo ci) {
        this.packcore$cachedUserProperties = null;
    }
}
