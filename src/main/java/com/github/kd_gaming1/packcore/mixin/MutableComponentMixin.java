package com.github.kd_gaming1.packcore.mixin;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import com.github.kd_gaming1.packcore.perf.CachedStringTree;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Memoizes {@link Component#getString()} on {@link MutableComponent} for pure literal text trees.
 *
 * <p>Leaf literal components return their {@link PlainTextContents.LiteralContents#text()} directly
 * with zero allocations and zero cache state. Multi-sibling pure-literal trees use
 * {@link CachedStringTree} with structural validation so direct {@code getSiblings()} mutations or
 * nested child mutations can never return stale text. Any dynamic or non-literal component falls
 * through to vanilla {@link Component#getString()}.
 */
@Mixin(MutableComponent.class)
public abstract class MutableComponentMixin implements Component, CachedStringTree.Node {

    @Shadow
    @Final
    private ComponentContents contents;

    @Shadow
    @Final
    private List<Component> siblings;

    @Unique
    private transient @Nullable CachedStringTree packcore$cachedString;

    @Override
    public String getString() {
        if (PackCoreConfig.cacheComponentStrings) {
            String cached = CachedStringTree.getOrCompute(this);
            if (cached != null) {
                return cached;
            }
        }
        return Component.super.getString();
    }

    @Inject(
            method = "append(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/MutableComponent;",
            at = @At("HEAD")
    )
    private void packcore$invalidateCachedString(CallbackInfoReturnable<MutableComponent> cir) {
        this.packcore$cachedString = null;
    }

    @Override
    public @Nullable String packcore$literalText() {
        if (this.contents == PlainTextContents.EMPTY) {
            return "";
        }
        if (this.contents instanceof PlainTextContents.LiteralContents(String text)) {
            return text;
        }
        return null;
    }

    @Override
    public List<?> packcore$siblings() {
        return this.siblings;
    }

    @Override
    public @Nullable CachedStringTree packcore$getCachedString() {
        return this.packcore$cachedString;
    }

    @Override
    public void packcore$setCachedString(@Nullable CachedStringTree cache) {
        this.packcore$cachedString = cache;
    }
}
