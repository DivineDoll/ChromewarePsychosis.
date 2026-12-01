package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: lanzar los cables a un punto (active) o soltarlos. */
public record RopePayload(boolean active, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<RopePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "rope"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RopePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RopePayload::active,
            ByteBufCodecs.DOUBLE, RopePayload::x,
            ByteBufCodecs.DOUBLE, RopePayload::y,
            ByteBufCodecs.DOUBLE, RopePayload::z,
            RopePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
