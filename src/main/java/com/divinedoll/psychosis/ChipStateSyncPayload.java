package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> clientes: el jugador tiene (o no) el chip de Capri instalado. */
public record ChipStateSyncPayload(int entityId, boolean installed, boolean fresh) implements CustomPacketPayload {
    public static final Type<ChipStateSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "chip_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChipStateSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChipStateSyncPayload::entityId,
            ByteBufCodecs.BOOL, ChipStateSyncPayload::installed,
            ByteBufCodecs.BOOL, ChipStateSyncPayload::fresh,
            ChipStateSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
