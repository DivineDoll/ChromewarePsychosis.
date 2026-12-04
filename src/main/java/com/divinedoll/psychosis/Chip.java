package com.divinedoll.psychosis;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Estado del chip de Capri (instalado o no) y su sincronizacion con los clientes. */
public final class Chip {
    public static boolean installed(ServerPlayer p) { return p.getData(PsychosisAddon.CHIP_INSTALLED); }

    /** Avisa a los que te ven (y a ti) de si el chip esta instalado. `fresh` = acaba de insertarse (con aparicion). */
    public static void sync(ServerPlayer p, boolean fresh) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new ChipStateSyncPayload(p.getId(), installed(p), fresh));
    }

    /** Solo a un jugador concreto (al entrar en tu rango de vision). */
    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        if (installed(target)) PacketDistributor.sendToPlayer(viewer, new ChipStateSyncPayload(target.getId(), true, false));
    }

    private Chip() {}
}
