package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> clientes: este jugador empieza (o cancela) la animacion de insertarse el chip. */
public record ChipAnimSyncPayload(int entityId, boolean start) implements CustomPacketPayload {
    public static final Type<ChipAnimSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "chip_anim"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChipAnimSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChipAnimSyncPayload::entityId,
            ByteBufCodecs.BOOL, ChipAnimSyncPayload::start,
            ChipAnimSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
