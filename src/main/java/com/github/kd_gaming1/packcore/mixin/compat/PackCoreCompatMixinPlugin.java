package com.github.kd_gaming1.packcore.mixin.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Mixin config plugin for {@code packcore.compat.mixins.json}.
 *
 * <p>Gates each compat mixin on the presence of its required mods:
 * <ul>
 *   <li>Mixins under the {@code .skyblocker.*} subpackage require {@code iris}
 *       and an affected Skyblocker release ({@code 6.12.0-beta.3+26.3}).</li>
 *   <li>Mixins under the {@code .skyhanni.*} subpackage require {@code iris}
 *       and an affected SkyHanni release ({@code 9.7.0} to {@code 9.10.0}).</li>
 *   <li>Mixins under the {@code .bobby.*} subpackage require an affected
 *       Bobby release ({@code 5.2.13+mc26.1}, {@code 5.2.15+mc26.2}, or
 *       {@code 5.2.16+mc26.3}).</li>
 * </ul>
 *
 * <p>Any other mixin in the config is applied unconditionally: only
 * {@code .fabricapi.*}, since Fabric API is always present.
 */
public class PackCoreCompatMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOGGER =
            LoggerFactory.getLogger("PackCore/CompatMixinPlugin");

    private static final String BASE_PACKAGE =
            "com.github.kd_gaming1.packcore.mixin.compat.";
    private static final String BOBBY_PREFIX = BASE_PACKAGE + "bobby.";
    private static final Set<String> AFFECTED_BOBBY_VERSIONS = Set.of(
            "5.2.13+mc26.1",
            "5.2.15+mc26.2",
            "5.2.16+mc26.3"
    );
    private static final String SKYBLOCKER_PREFIX = BASE_PACKAGE + "skyblocker.";
    private static final Set<String> AFFECTED_SKYBLOCKER_VERSIONS = Set.of(
            "6.12.0-beta.3+26.3"
    );
    private static final String SKYHANNI_PREFIX = BASE_PACKAGE + "skyhanni.";
    private static final Set<String> AFFECTED_SKYHANNI_VERSIONS = Set.of(
            "9.7.0",
            "9.8.0",
            "9.9.0",
            "9.10.0"
    );

    private boolean bobbyCompatRequired;
    private boolean skyblockerCompatRequired;
    private boolean skyhanniCompatRequired;

    @Override
    public void onLoad(String mixinPackage) {
        FabricLoader loader = FabricLoader.getInstance();
        bobbyCompatRequired = isAffected(loader, "bobby", AFFECTED_BOBBY_VERSIONS);
        boolean irisLoaded = loader.isModLoaded("iris");
        skyblockerCompatRequired = irisLoaded
                && isAffected(loader, "skyblocker", AFFECTED_SKYBLOCKER_VERSIONS);
        skyhanniCompatRequired = irisLoaded
                && isAffected(loader, "skyhanni", AFFECTED_SKYHANNI_VERSIONS);

        LOGGER.info("Compat mixin gating: bobbyFixes={}, skyblockerFixes={}, skyhanniFixes={}",
                bobbyCompatRequired, skyblockerCompatRequired, skyhanniCompatRequired);
    }

    private static boolean isAffected(FabricLoader loader, String modId, Set<String> affectedVersions) {
        return loader.getModContainer(modId)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .filter(affectedVersions::contains)
                .isPresent();
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith(BOBBY_PREFIX)) {
            return bobbyCompatRequired;
        }
        if (mixinClassName.startsWith(SKYBLOCKER_PREFIX)) {
            return skyblockerCompatRequired;
        }
        if (mixinClassName.startsWith(SKYHANNI_PREFIX)) {
            return skyhanniCompatRequired;
        }
        return true;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return List.of(); }
    @Override
    public void preApply(
            String unusedTargetClassName,
            ClassNode unusedTargetClass,
            String unusedMixinClassName,
            IMixinInfo unusedMixinInfo
    ) {}

    @Override
    public void postApply(
            String unusedTargetClassName,
            ClassNode unusedTargetClass,
            String unusedMixinClassName,
            IMixinInfo unusedMixinInfo
    ) {}
}
