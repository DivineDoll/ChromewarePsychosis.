package com.divinedoll.psychosis;

import com.divinedoll.psychosis.client.ClientPsy;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Puente: solo toca clases de cliente cuando el paquete llega al cliente. */
public final class ClientBridge {
    public static void petIllusion(PetIllusionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientPsy.startIllusion(payload));
    }
    public static void psycho(PsychoPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientPsy.setPsycho(payload.active()));
    }
    private ClientBridge() {}
}
