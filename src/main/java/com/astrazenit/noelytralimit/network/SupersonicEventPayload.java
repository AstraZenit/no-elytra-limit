package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Evento S2C de sonic boom / flyby supersónico.
 * Incluye posición de emisión, velocidad de la fuente, retardo y pitch Doppler ya calculados por el servidor.
 */
public record SupersonicEventPayload(
        byte eventType,
        double x, double y, double z,
        double vx, double vy, double vz,
        float delaySeconds,
        float pitch,
        float volume
) implements CustomPacketPayload {
    public static final byte TYPE_SONIC_BOOM = 0;
    public static final byte TYPE_FLYBY = 1;

    public static final CustomPacketPayload.Type<SupersonicEventPayload> ID =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "supersonic_event"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SupersonicEventPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeByte(value.eventType);
                buf.writeDouble(value.x);
                buf.writeDouble(value.y);
                buf.writeDouble(value.z);
                buf.writeDouble(value.vx);
                buf.writeDouble(value.vy);
                buf.writeDouble(value.vz);
                buf.writeFloat(value.delaySeconds);
                buf.writeFloat(value.pitch);
                buf.writeFloat(value.volume);
            },
            buf -> new SupersonicEventPayload(
                    buf.readByte(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat()
            )
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
