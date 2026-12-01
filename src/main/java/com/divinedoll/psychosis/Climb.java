package com.divinedoll.psychosis;

import com.chromeware.mantis.MantisImplant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Lado servidor de la escalada: evita el dano de caida y avisa a los demas jugadores. */
public final class Climb {
    private static final Map<UUID, ClimbPayload> CLIMBING = new HashMap<>();

    /** Hacen falta las dos cuchillas desplegadas. */
    public static boolean bladesOut(Player p) {
        return MantisImplant.deployed(p, HumanoidArm.LEFT) && MantisImplant.deployed(p, HumanoidArm.RIGHT);
    }

    static void receive(ClimbPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            if (payload.mode() != ClimbState.NONE && PsyConfig.MANTIS_CLIMB.get() && bladesOut(sp)) {
                CLIMBING.put(sp.getUUID(), payload);
                tell(sp, payload.mode(), payload.wallYaw());
            } else if (CLIMBING.remove(sp.getUUID()) != null) {
                tell(sp, ClimbState.NONE, 0f);
            }
            sp.resetFallDistance();
        });
    }

    static void tick(ServerPlayer sp) {
        ClimbPayload hang = CLIMBING.get(sp.getUUID());
        if (hang == null) return;
        if (!bladesOut(sp) || sp.onGround()) {
            CLIMBING.remove(sp.getUUID());
            tell(sp, ClimbState.NONE, 0f);
            return;
        }
        sp.resetFallDistance();
        // se repite cada segundo para quien llega despues
        if (sp.tickCount % 20 == 0) tell(sp, hang.mode(), hang.wallYaw());
    }

    private static void tell(ServerPlayer sp, int mode, float wallYaw) {
        PacketDistributor.sendToPlayersTrackingEntity(sp, new ClimbSyncPayload(sp.getId(), mode, wallYaw));
    }

    static void forget(UUID id) { CLIMBING.remove(id); }

    private Climb() {}
}
