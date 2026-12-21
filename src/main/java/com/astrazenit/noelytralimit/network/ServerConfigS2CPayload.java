package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Configuración autoritativa del servidor enviada a los clientes al entrar.
 */
public record ServerConfigS2CPayload(
        double maxSpeed,
        double rocketMultiplier,
        double trailDuration,
        boolean trailsEnabled,
        boolean sonicBoomEnabled,
        boolean dopplerEnabled,
        boolean speedAudioEnabled
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerConfigS2CPayload> ID =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "server_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerConfigS2CPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeDouble(value.maxSpeed);
                buf.writeDouble(value.rocketMultiplier);
                buf.writeDouble(value.trailDuration);
                buf.writeBoolean(value.trailsEnabled);
                buf.writeBoolean(value.sonicBoomEnabled);
                buf.writeBoolean(value.dopplerEnabled);
                buf.writeBoolean(value.speedAudioEnabled);
            },
            buf -> new ServerConfigS2CPayload(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
