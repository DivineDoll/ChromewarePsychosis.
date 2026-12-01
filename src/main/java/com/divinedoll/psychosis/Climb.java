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

/** Lado servidor de la escalada: saca/guarda las cuchillas, evita el dano de caida y avisa a los demas. */
public final class Climb {
    private static final Map<UUID, ClimbPayload> CLIMBING = new HashMap<>();
    /** Jugadores a los que las cuchillas las saco el addon solo: tick de juego de su ultima escalada. */
    private static final Map<UUID, Long> AUTO = new HashMap<>();

    /** Hacen falta las dos cuchillas desplegadas. */
    public static boolean bladesOut(Player p) {
        return MantisImplant.deployed(p, HumanoidArm.LEFT) && MantisImplant.deployed(p, HumanoidArm.RIGHT);
    }

    /** Tiene las dos Mantis Blades instaladas (se pueden sacar solas al acercarse a una pared). */
    public static boolean hasBoth(Player p) {
        return MantisImplant.installed(p, HumanoidArm.LEFT) && MantisImplant.installed(p, HumanoidArm.RIGHT);
    }

    /** Puede escalar ya, o puede sacar las cuchillas para hacerlo. */
    public static boolean ready(Player p) {
        return bladesOut(p) || (PsyConfig.MANTIS_AUTO.get() && hasBoth(p));
    }

    static void receive(ClimbPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            if (payload.mode() != ClimbState.NONE && PsyConfig.MANTIS_CLIMB.get() && ready(sp)) {
                if (!bladesOut(sp)) {
                    MantisImplant.deploy(sp, HumanoidArm.LEFT);
                    MantisImplant.deploy(sp, HumanoidArm.RIGHT);
                    AUTO.put(sp.getUUID(), sp.level().getGameTime());
                }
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
        long now = sp.level().getGameTime();
        if (hang == null) {
            // las cuchillas que saco el addon se guardan solas si llevas un rato sin trepar
            Long last = AUTO.get(sp.getUUID());
            if (last != null && now - last > 30) {
                AUTO.remove(sp.getUUID());
                if (bladesOut(sp)) MantisImplant.retract(sp);
            }
            return;
        }
        if (!ready(sp)) {
            CLIMBING.remove(sp.getUUID());
            tell(sp, ClimbState.NONE, 0f);
            return;
        }
        if (!bladesOut(sp)) {
            MantisImplant.deploy(sp, HumanoidArm.LEFT);
            MantisImplant.deploy(sp, HumanoidArm.RIGHT);
        }
        if (AUTO.containsKey(sp.getUUID())) AUTO.put(sp.getUUID(), now);
        sp.resetFallDistance();
        // se repite cada segundo para quien llega despues
        if (sp.tickCount % 20 == 0) tell(sp, hang.mode(), hang.wallYaw());
    }

    private static void tell(ServerPlayer sp, int mode, float wallYaw) {
        PacketDistributor.sendToPlayersTrackingEntity(sp, new ClimbSyncPayload(sp.getId(), mode, wallYaw));
        if (mode == ClimbState.NONE && AUTO.containsKey(sp.getUUID())) AUTO.put(sp.getUUID(), sp.level().getGameTime());
    }

    static void forget(UUID id) { CLIMBING.remove(id); AUTO.remove(id); }

    private Climb() {}
}
