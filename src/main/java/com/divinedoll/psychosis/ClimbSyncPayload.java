package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> otros clientes: para que vean la pose de quien esta colgado. */
public record ClimbSyncPayload(int entityId, int mode, float wallYaw) implements CustomPacketPayload {
    public static final Type<ClimbSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "climb_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClimbSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, ClimbSyncPayload::mode,
            ByteBufCodecs.FLOAT, ClimbSyncPayload::wallYaw,
            ClimbSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
