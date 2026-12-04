package com.divinedoll.psychosis;

import com.divinedoll.psychosis.client.ClientClimb;
import com.divinedoll.psychosis.client.ClientPsy;
import com.divinedoll.psychosis.client.ClientRope;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Puente: solo toca clases de cliente cuando el paquete llega al cliente. */
public final class ClientBridge {
    public static void petIllusion(PetIllusionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientPsy.startIllusion(payload));
    }
    public static void psycho(PsychoPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientPsy.setPsycho(payload.active()));
    }
    public static void climbSync(ClimbSyncPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ClimbState.set(p.entityId(), p.mode(), p.wallYaw());
            ClientClimb.remoteMark(p.entityId(), p.mode(), p.wallYaw());
        });
    }
    public static void chipAnim(ChipAnimSyncPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> com.divinedoll.psychosis.client.ClientChip.anim(p.entityId(), p.start()));
    }
    public static void chipState(ChipStateSyncPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> com.divinedoll.psychosis.client.ClientChip.state(p.entityId(), p.installed(), p.fresh()));
    }
    public static void ropeSync(RopeSyncPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientRope.remote(p));
    }
    private ClientBridge() {}
}
