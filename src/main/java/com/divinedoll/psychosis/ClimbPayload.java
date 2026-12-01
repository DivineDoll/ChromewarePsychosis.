package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: como esta colgado el jugador (modo de ClimbState y orientacion de la pared). */
public record ClimbPayload(int mode, float wallYaw) implements CustomPacketPayload {
    public static final Type<ClimbPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "climb_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClimbPayload::mode,
            ByteBufCodecs.FLOAT, ClimbPayload::wallYaw,
            ClimbPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
