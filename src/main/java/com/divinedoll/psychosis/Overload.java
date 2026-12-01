package com.divinedoll.psychosis;

import com.chromeware.cyberware.SandevistanState;
import com.chromeware.sandevistan.Sandevistan;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Sandevistan: usarlo muchas veces seguidas (3-8, al azar) provoca una sobrecarga. */
public final class Overload {
    private static final Map<UUID, Boolean> WAS_ACTIVE = new HashMap<>();
    private static final Map<UUID, Deque<Long>> USES = new HashMap<>();
    private static final Map<UUID, Integer> LIMIT = new HashMap<>();
    /** Tick de juego hasta el que el Sandevistan esta bloqueado tras una sobrecarga. */
    private static final Map<UUID, Long> LOCKED_UNTIL = new HashMap<>();

    static void tick(ServerPlayer p) {
        // Sin cooldown: Chromeware no deja activarlo mientras cooldown() > 0, asi que lo ponemos a cero.
        long nowTick = p.level().getGameTime();
        boolean locked = nowTick < LOCKED_UNTIL.getOrDefault(p.getUUID(), 0L);
        if (!locked) LOCKED_UNTIL.remove(p.getUUID());
        if (!locked && PsyConfig.SANDE_NO_COOLDOWN.get() && !Sandevistan.isActive(p) && Sandevistan.state(p).cooldown() > 0) {
            Sandevistan.state(p, SandevistanState.READY);
        }
        if (!PsyConfig.SANDE_OVERLOAD.get()) return;
        boolean active = Sandevistan.isActive(p);
        boolean was = WAS_ACTIVE.getOrDefault(p.getUUID(), false);
        WAS_ACTIVE.put(p.getUUID(), active);
        if (locked) {
            // en espera: si lo activa igual, se apaga y se le avisa
            if (active && !was) {
                Sandevistan.deactivate(p);
                long left = (LOCKED_UNTIL.get(p.getUUID()) - nowTick) / 20 + 1;
                p.displayClientMessage(Component.translatable("message.chromeware_psychosis.overload_wait", left), true);
            }
            return;
        }
        if (!active || was) return;

        long now = p.level().getGameTime();
        long window = PsyConfig.OVERLOAD_WINDOW_MINUTES.get() * 1200L;
        Deque<Long> q = USES.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        q.addLast(now);
        while (!q.isEmpty() && now - q.peekFirst() > window) q.removeFirst();

        int limit = LIMIT.computeIfAbsent(p.getUUID(), k -> roll(p));
        if (q.size() < limit) return;

        q.clear();
        LIMIT.put(p.getUUID(), roll(p));
        Sandevistan.deactivate(p);
        int wait = PsyConfig.OVERLOAD_COOLDOWN_SECONDS.get() * 20;
        if (wait > 0) {
            LOCKED_UNTIL.put(p.getUUID(), nowTick + wait);
            // el cooldown propio de Chromeware tambien cuenta, asi la interfaz lo muestra
            Sandevistan.state(p, new SandevistanState(0, wait));
        }
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 15, 2));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 20, 1));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 8, 0));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 5, 0));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.5f, 0.6f);
        p.displayClientMessage(Component.translatable("message.chromeware_psychosis.overload"), true);
    }

    private static int roll(ServerPlayer p) {
        int lo = PsyConfig.OVERLOAD_MIN_USES.get();
        int hi = Math.max(lo, PsyConfig.OVERLOAD_MAX_USES.get());
        return lo + p.getRandom().nextInt(hi - lo + 1);
    }

    static void forget(UUID id) { WAS_ACTIVE.remove(id); USES.remove(id); LIMIT.remove(id); LOCKED_UNTIL.remove(id); }
    private Overload() {}
}
