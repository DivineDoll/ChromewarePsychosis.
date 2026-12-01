package com.divinedoll.psychosis;

import java.util.HashMap;
import java.util.Map;

/** Quien esta colgado, segun lo ve este cliente (clave: id de entidad). */
public final class ClimbState {
    public static final int NONE = 0;
    public static final int BOTH = 1;
    public static final int LEFT_HAND = 2;
    public static final int RIGHT_HAND = 3;

    public record Hang(int mode, float wallYaw) {
        /** Hacia donde mira el cuerpo: a la pared, o de costado si cuelga de una sola cuchilla. */
        public float bodyYaw() {
            if (mode == LEFT_HAND) return wallYaw + 70f;
            if (mode == RIGHT_HAND) return wallYaw - 70f;
            return wallYaw;
        }
    }

    private static final Map<Integer, Hang> HANGING = new HashMap<>();

    public static void set(int entityId, int mode, float wallYaw) {
        if (mode == NONE) HANGING.remove(entityId);
        else HANGING.put(entityId, new Hang(mode, wallYaw));
    }

    public static Hang get(int entityId) { return HANGING.get(entityId); }

    public static void clear() { HANGING.clear(); }

    static void sync(ClimbSyncPayload p, net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
        ctx.enqueueWork(() -> set(p.entityId(), p.mode(), p.wallYaw()));
    }

    private ClimbState() {}
}
