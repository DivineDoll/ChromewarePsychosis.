package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: el jugador esta (o ya no) en pleno episodio de cibersicosis. */
public record PsychoPayload(boolean active) implements CustomPacketPayload {
    public static final Type<PsychoPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "psycho_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PsychoPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PsychoPayload::active,
            PsychoPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
