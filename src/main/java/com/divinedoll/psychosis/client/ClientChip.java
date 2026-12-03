package com.divinedoll.psychosis.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Animacion de insertarse el chip en el socket (por jugador, dura 2 segundos). */
public final class ClientChip {
    public static final float TICKS = 40f;
    private static final Map<Integer, Long> START = new HashMap<>();

    public static void start(int entityId) { START.put(entityId, System.currentTimeMillis()); }

    /** Progreso 0..1, o -1 si no esta insertandose el chip. */
    public static float progress(int entityId) {
        Long s = START.get(entityId);
        if (s == null) return -1f;
        float age = (System.currentTimeMillis() - s) / 50f;
        if (age >= TICKS) { START.remove(entityId); return -1f; }
        return age / TICKS;
    }

    public static void reset() { START.clear(); }

    private ClientChip() {}
}
