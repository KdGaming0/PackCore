package com.github.kd_gaming1.packcore.mixin.compat.skyhanni;

import at.hannibal2.skyhanni.utils.render.SkyHanniRenderPipeline;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backports SkyHanni PR #6742: SkyHanni's first 26.3 releases never register their render pipelines
 * with Iris, which then skips every line and box SkyHanni draws while a shader pack is active.
 *
 * <p>Applied only to verified affected SkyHanni releases, with Iris installed, by
 * {@code PackCoreCompatMixinPlugin}.
 */
@Mixin(targets = "at.hannibal2.skyhanni.SkyHanniMod", remap = false)
public class SkyHanniModMixin {

    @Unique
    private static final Logger PACKCORE$LOGGER = LoggerFactory.getLogger("PackCore/SkyHanniCompat");

    @Inject(method = "init", at = @At("TAIL"))
    private void packcore$registerIrisPipelines(CallbackInfo ci) {
        try {
            IrisApi iris = IrisApi.getInstance();
            for (SkyHanniRenderPipeline pipeline : SkyHanniRenderPipeline.values()) {
                packcore$registerIrisPipeline(iris, pipeline);
            }
        } catch (RuntimeException | LinkageError e) {
            PACKCORE$LOGGER.warn("Could not register SkyHanni's render pipelines with Iris", e);
        }
    }

    // Iris throws when a pipeline has no matching program or is already registered; the rest must still register.
    @Unique
    private static void packcore$registerIrisPipeline(IrisApi iris, SkyHanniRenderPipeline pipeline) {
        try {
            iris.assignPipeline(pipeline.invoke(), IrisProgram.valueOf(pipeline.getIrisProgram().name()));
        } catch (RuntimeException e) {
            PACKCORE$LOGGER.warn("Could not register SkyHanni pipeline {} with Iris", pipeline.name(), e);
        }
    }
}
