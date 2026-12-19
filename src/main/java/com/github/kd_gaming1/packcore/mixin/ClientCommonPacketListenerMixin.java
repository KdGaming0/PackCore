package com.github.kd_gaming1.packcore.mixin;

import com.github.kd_gaming1.packcore.config.PackCoreConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents the client from disconnecting when a packet-handling error occurs in
 * {@link ClientCommonPacketListenerImpl#onPacketError(Packet, Exception)}.
 *
 * <p>Zero overhead on normal packet handling: this hook only executes after Minecraft has already
 * caught an exception while handling a packet. Backs off automatically if the standalone
 * {@code netprodis} mod is installed.
 *
 * <p>Based on Mobilelize's Network-Protocol-Disconnect
 * (<a href="https://github.com/Mobilelize/Network-Protocol-Disconnect">GitHub</a>, MIT License).
 */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerMixin {

    @Unique
    private static final Logger PACKCORE$LOGGER = LoggerFactory.getLogger("PackCore/Network");

    @Unique
    private static final boolean PACKCORE$NETPRODIS_LOADED =
            FabricLoader.getInstance().isModLoaded("netprodis");

    @Inject(method = "onPacketError", at = @At("HEAD"), cancellable = true)
    private void packcore$preventProtocolErrorDisconnect(
            Packet<?> packet,
            Exception exception,
            CallbackInfo ci
    ) {
        if (PACKCORE$NETPRODIS_LOADED || !PackCoreConfig.preventNetworkProtocolDisconnect) {
            return;
        }

        if (PackCoreConfig.logSuppressedPacketErrors) {
            Object packetId = packet != null ? packet.type() : "unknown";
            PACKCORE$LOGGER.error(
                    "Suppressed network protocol disconnect for packet {}",
                    packetId,
                    exception
            );
        }

        ci.cancel();
    }
}
