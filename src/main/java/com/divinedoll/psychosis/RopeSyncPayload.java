package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> otros clientes: quien tiene los cables lanzados y a donde. */
public record RopeSyncPayload(int entityId, boolean active, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<RopeSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "rope_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RopeSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RopeSyncPayload::entityId,
            ByteBufCodecs.BOOL, RopeSyncPayload::active,
            ByteBufCodecs.DOUBLE, RopeSyncPayload::x,
            ByteBufCodecs.DOUBLE, RopeSyncPayload::y,
            ByteBufCodecs.DOUBLE, RopeSyncPayload::z,
            RopeSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
