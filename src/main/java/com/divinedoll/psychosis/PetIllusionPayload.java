package com.divinedoll.psychosis;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PetIllusionPayload(ResourceLocation petType, int ticks) implements CustomPacketPayload {
    public static final Type<PetIllusionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "pet_illusion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PetIllusionPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, PetIllusionPayload::petType,
            ByteBufCodecs.VAR_INT, PetIllusionPayload::ticks,
            PetIllusionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
