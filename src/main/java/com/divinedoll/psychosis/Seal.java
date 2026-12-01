package com.divinedoll.psychosis;

import com.chromeware.config.ChromewareConfig;
import com.chromeware.cyberware.CyberwareCapacity;
import com.chromeware.humanity.Humanity;
import com.chromeware.humanity.HumanityRules;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Cibersicosis irreversible:
 *  - Si Chromeware la quita (inmunosupresor militar, muerte...) se vuelve a poner.
 *  - Unica salida: quedarte solo con implantes "normales" (config). Entonces la humanidad
 *    se recupera poco a poco hasta liberarte.
 */
public final class Seal {
    static void tick(ServerPlayer p) {
        if (!PsyConfig.IRREVERSIBLE.get() || !ChromewareConfig.humanityEnabled()) return;

        boolean locked = p.getData(Humanity.LOCKED);
        boolean sealed = p.getData(PsychosisAddon.SEALED);
        boolean recovering = p.getData(PsychosisAddon.RECOVERING);

        if (locked) {
            if (!sealed) p.setData(PsychosisAddon.SEALED, true);
            if (recovering) p.setData(PsychosisAddon.RECOVERING, false);
            if (p.tickCount % 20 == 0 && onlyAverageChrome(p)) startRecovery(p);
            return;
        }
        if (!sealed) return;

        if (!recovering) {
            // Chromeware la quito por un camino no permitido: se vuelve a activar.
            p.setData(Humanity.LOCKED, true);
            if (!Calm.immunoCalm(p)) {
                p.displayClientMessage(Component.translatable("message.chromeware_psychosis.immunosuppressant_useless"), true);
            }
            return;
        }
        if (p.tickCount % 20 == 0) recoveryStep(p);
    }

    private static void startRecovery(ServerPlayer p) {
        double chrome = Humanity.chrome(p);
        double use = Math.max(0.0, PsyConfig.RECOVERY_START_LOSS.get() - chrome);
        p.setData(Humanity.USE_LOSS, use);
        Humanity.setStrain(p, 0.0);
        p.setData(Humanity.LOCKED, false);
        p.setData(PsychosisAddon.RECOVERING, true);
        Calm.PENDING_END.add(p.getUUID()); // el mixin corta el episodio activo
        p.displayClientMessage(Component.translatable("message.chromeware_psychosis.recovery_start"), false);
    }

    private static void recoveryStep(ServerPlayer p) {
        if (!onlyAverageChrome(p)) return; // con chrome de mas se pausa la recuperacion
        double use = p.getData(Humanity.USE_LOSS);
        p.setData(Humanity.USE_LOSS, Math.max(0.0, use - PsyConfig.RECOVERY_PER_MINUTE.get() / 60.0));
        double humanity = HumanityRules.humanity(Humanity.state(p).loss());
        if (humanity >= PsyConfig.RELEASE_AT_HUMANITY.get()) {
            p.setData(PsychosisAddon.SEALED, false);
            p.setData(PsychosisAddon.RECOVERING, false);
            p.displayClientMessage(Component.translatable("message.chromeware_psychosis.recovered"), false);
        }
    }

    public static boolean onlyAverageChrome(Player p) {
        Set<String> ok = new HashSet<>(PsyConfig.AVERAGE_IMPLANTS.get());
        for (ItemStack s : CyberwareCapacity.installed(p)) {
            if (s.isEmpty()) continue;
            if (!ok.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) return false;
        }
        return true;
    }
    private Seal() {}
}
