package com.divinedoll.psychosis;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.chromeware.humanity.Humanity;
import com.chromeware.humanity.Suppression;
import net.minecraft.network.chat.Component;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;

/** Una mascota propia cerca calma al cibersicopata mientras este a su lado. */
public final class Calm {
    private static final Map<UUID, Boolean> CALM = new ConcurrentHashMap<>();
    /** Tick de juego hasta el que dura la calma por inmunosupresor. */
    private static final Map<UUID, Long> IMMUNO_UNTIL = new ConcurrentHashMap<>();
    /** Jugadores a los que hay que cortar el episodio en curso (lo consume el mixin). */
    public static final Set<UUID> PENDING_END = ConcurrentHashMap.newKeySet();

    static void tick(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        if (!PsyConfig.PET_CALM.get()) { CALM.remove(p.getUUID()); return; }
        double r = PsyConfig.PET_CALM_RANGE.get();
        boolean near = !p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                e -> e.isAlive() && e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())).isEmpty();
        CALM.put(p.getUUID(), near);
    }

    public static boolean isCalm(ServerPlayer p) {
        return immunoCalm(p) || CALM.getOrDefault(p.getUUID(), false);
    }

    public static boolean immunoCalm(ServerPlayer p) {
        return IMMUNO_UNTIL.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime();
    }

    /** Llamado (por el mixin de Humanity.suppress) cuando alguien usa un inmunosupresor. */
    public static void dose(ServerPlayer p, Suppression.Grade grade) {
        if (!PsyConfig.IMMUNO_CALM.get() || !p.getData(Humanity.LOCKED)) return;
        int seconds = grade == Suppression.Grade.MILITARY
                ? PsyConfig.MILITARY_CALM_SECONDS.get() : PsyConfig.STANDARD_CALM_SECONDS.get();
        IMMUNO_UNTIL.put(p.getUUID(), p.level().getGameTime() + seconds * 20L);
        p.displayClientMessage(Component.translatable("message.chromeware_psychosis.immuno_calm"), false);
    }

    static void forget(UUID id) { CALM.remove(id); IMMUNO_UNTIL.remove(id); PENDING_END.remove(id); }
    private Calm() {}
}
