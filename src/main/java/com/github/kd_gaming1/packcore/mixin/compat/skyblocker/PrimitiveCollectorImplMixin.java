package com.github.kd_gaming1.packcore.mixin.compat.skyblocker;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.irisshaders.iris.api.v0.IrisApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Backports Skyblocker PR #2871: on Vulkan, boxes are drawn instanced by custom vertex shaders, which
 * Iris replaces while a shader pack is active, leaving a white cube at the camera. Skyblocker's own
 * non-instanced renderers are used instead while that is the case.
 *
 * <p>Applied only to verified affected Skyblocker releases, with Iris installed, by
 * {@code PackCoreCompatMixinPlugin}.
 */
@Mixin(targets = "de.hysky.skyblocker.utils.render.primitive.PrimitiveCollectorImpl", remap = false)
public class PrimitiveCollectorImplMixin {

    @Unique
    private static final Logger PACKCORE$LOGGER = LoggerFactory.getLogger("PackCore/SkyblockerCompat");

    @Unique
    private static boolean packcore$loggedShaderCheckFailure;

    // One read per box type: filled and outlined, each normal and through walls.
    @ModifyExpressionValue(
            method = "dispatchSubmits",
            at = @At(
                    value = "FIELD",
                    target = "Lde/hysky/skyblocker/utils/render/primitive/PrimitiveCollectorImpl;isVulkan:Z"
            ),
            require = 4
    )
    private boolean packcore$disableInstancingWithShaders(boolean isVulkan) {
        return isVulkan && !packcore$isShaderPackInUse();
    }

    @Unique
    private static boolean packcore$isShaderPackInUse() {
        try {
            return IrisApi.getInstance().isShaderPackInUse();
        } catch (RuntimeException | LinkageError e) {
            // Runs every frame, so only the first failure is logged.
            if (!packcore$loggedShaderCheckFailure) {
                packcore$loggedShaderCheckFailure = true;
                PACKCORE$LOGGER.warn("Could not check for an active shader pack; Skyblocker's instanced boxes are disabled", e);
            }
            return true;
        }
    }
}
