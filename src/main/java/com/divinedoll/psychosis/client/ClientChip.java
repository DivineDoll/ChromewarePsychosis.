package com.divinedoll.psychosis.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/** Estado en el cliente del chip de Capri: quien lo tiene instalado y cuando se inserto. */
public final class ClientChip {
    private static final Set<Integer> INSTALLED = new HashSet<>();
    private static final Map<Integer, Long> FRESH = new HashMap<>();

    public static void anim(int entityId, boolean start) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(entityId) instanceof AbstractClientPlayer p)) return;
        if (start) PsyAnimation.playChip(p); else PsyAnimation.stopChip(p);
    }

    public static void state(int entityId, boolean installed, boolean fresh) {
        if (installed) {
            INSTALLED.add(entityId);
            if (fresh) FRESH.put(entityId, System.currentTimeMillis()); else FRESH.remove(entityId);
        } else {
            INSTALLED.remove(entityId);
            FRESH.remove(entityId);
        }
    }

    public static boolean installed(int entityId) { return INSTALLED.contains(entityId); }

    /** 0..1: Capri va apareciendo despues de insertarse el chip (1 s de espera + 1.5 s de aparicion). */
    public static float appear(int entityId) {
        Long s = FRESH.get(entityId);
        if (s == null) return 1f;
        float t = (System.currentTimeMillis() - s - 1000L) / 1500f;
        if (t >= 1f) { FRESH.remove(entityId); return 1f; }
        return Math.max(0f, t);
    }

    public static void reset() { INSTALLED.clear(); FRESH.clear(); }

    private ClientChip() {}
}
