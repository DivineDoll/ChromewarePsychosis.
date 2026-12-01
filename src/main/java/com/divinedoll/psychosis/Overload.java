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

    static void tick(ServerPlayer p) {
        // Sin cooldown: Chromeware no deja activarlo mientras cooldown() > 0, asi que lo ponemos a cero.
        if (PsyConfig.SANDE_NO_COOLDOWN.get() && !Sandevistan.isActive(p) && Sandevistan.state(p).cooldown() > 0) {
            Sandevistan.state(p, SandevistanState.READY);
        }
        if (!PsyConfig.SANDE_OVERLOAD.get()) return;
        boolean active = Sandevistan.isActive(p);
        boolean was = WAS_ACTIVE.getOrDefault(p.getUUID(), false);
        WAS_ACTIVE.put(p.getUUID(), active);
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

    static void forget(UUID id) { WAS_ACTIVE.remove(id); USES.remove(id); LIMIT.remove(id); }
    private Overload() {}
}
