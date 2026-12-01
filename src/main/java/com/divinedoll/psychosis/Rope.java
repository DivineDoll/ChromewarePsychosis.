package com.divinedoll.psychosis;

import com.chromeware.monowire.MonowireImplant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Lado servidor de los cables: valida el punto, evita el dano de caida y avisa a los demas jugadores. */
public final class Rope {
    public static final double RANGE = 40.0;
    public static final int MAX_TICKS = 20 * 6;

    private record Hook(Vec3 target, long since) {}
    private static final Map<UUID, Hook> HOOKS = new HashMap<>();

    /** Hace falta el Monowire de Chromeware instalado y desplegado. */
    public static boolean allowed(net.minecraft.world.entity.player.Player p) {
        return PsyConfig.ROPES.get() && MonowireImplant.installed(p) && MonowireImplant.deployed(p);
    }

    static void receive(RopePayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            if (!p.active() || !allowed(sp)) { stop(sp); return; }
            Vec3 target = new Vec3(p.x(), p.y(), p.z());
            Vec3 eye = sp.getEyePosition();
            if (eye.distanceTo(target) > RANGE + 3.0) { stop(sp); return; }
            // el punto tiene que estar pegado a un bloque: se comprueba con un rayo desde el jugador
            var hit = sp.level().clip(new ClipContext(eye, target.add(target.subtract(eye).normalize().scale(0.3)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(target) > 1.5) { stop(sp); return; }
            HOOKS.put(sp.getUUID(), new Hook(target, sp.level().getGameTime()));
            tell(sp, true, target);
        });
    }

    static void tick(ServerPlayer sp) {
        Hook h = HOOKS.get(sp.getUUID());
        if (h == null) return;
        if (sp.level().getGameTime() - h.since() > MAX_TICKS || !allowed(sp)) { stop(sp); return; }
        sp.resetFallDistance();
        if (sp.tickCount % 20 == 0) tell(sp, true, h.target());
    }

    private static void stop(ServerPlayer sp) {
        if (HOOKS.remove(sp.getUUID()) != null) tell(sp, false, Vec3.ZERO);
        sp.resetFallDistance();
    }

    private static void tell(ServerPlayer sp, boolean active, Vec3 t) {
        PacketDistributor.sendToPlayersTrackingEntity(sp, new RopeSyncPayload(sp.getId(), active, t.x, t.y, t.z));
    }

    static void forget(UUID id) { HOOKS.remove(id); }

    private Rope() {}
}
