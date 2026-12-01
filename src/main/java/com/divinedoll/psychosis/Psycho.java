package com.divinedoll.psychosis;

import com.chromeware.humanity.Humanity;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Avisa al cliente cuando el jugador esta en cibersicosis total (y no calmado) para mostrar los ojos. */
public final class Psycho {
    private static final Map<UUID, Boolean> SENT = new ConcurrentHashMap<>();

    static void tick(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        boolean active = PsyConfig.PSYCHO_EYES.get() && p.getData(Humanity.LOCKED) && !Calm.isCalm(p);
        if (SENT.getOrDefault(p.getUUID(), false) == active) return;
        SENT.put(p.getUUID(), active);
        PacketDistributor.sendToPlayer(p, new PsychoPayload(active));
    }

    static void forget(UUID id) { SENT.remove(id); }
    private Psycho() {}
}
