package com.divinedoll.psychosis;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ServerEvents {
    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        Calm.tick(sp);
        Seal.tick(sp);
        Overload.tick(sp);
        Psycho.tick(sp);
        Climb.tick(sp);
        Rope.tick(sp);
    }

    /** Matas a tu propia mascota -> ilusion en tu pantalla. */
    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (!PsyConfig.PET_KILL_ILLUSION.get()) return;
        if (e.getEntity().level().isClientSide()) return;
        if (!(e.getEntity() instanceof OwnableEntity pet)) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (!killer.getUUID().equals(pet.getOwnerUUID())) return;
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType());
        PacketDistributor.sendToPlayer(killer, new PetIllusionPayload(id, PsyConfig.ILLUSION_SECONDS.get() * 20));
    }

    @SubscribeEvent
    public static void chipLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) Chip.sync(sp, false);
    }

    @SubscribeEvent
    public static void chipRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) Chip.sync(sp, false);
    }

    @SubscribeEvent
    public static void chipDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) Chip.sync(sp, false);
    }

    @SubscribeEvent
    public static void chipTracking(net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer target) Chip.syncTo(viewer, target);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        Calm.forget(e.getEntity().getUUID());
        Overload.forget(e.getEntity().getUUID());
        Psycho.forget(e.getEntity().getUUID());
        Climb.forget(e.getEntity().getUUID());
        Rope.forget(e.getEntity().getUUID());
    }
}
