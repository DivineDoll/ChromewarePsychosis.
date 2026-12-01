package com.divinedoll.psychosis.mixin;

import com.divinedoll.psychosis.Calm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.chromeware.humanity.Cyberpsycho", remap = false)
public abstract class CyberpsychoMixin {
    @Shadow(remap = false) static boolean active(Player player) { throw new AssertionError(); }
    @Shadow(remap = false) static void end(Player player) { throw new AssertionError(); }

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerPlayer;D)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private static void psychosis$tick(ServerPlayer player, double loss, CallbackInfoReturnable<Boolean> cir) {
        // Cortar el episodio cuando empieza la recuperacion.
        if (Calm.PENDING_END.remove(player.getUUID())) {
            end(player);
            return;
        }
        // Con una mascota cerca el cibersicopata se calma: sigue "bloqueado" pero sin descontrol.
        if (loss >= 100.0 && Calm.isCalm(player)) {
            if (active(player)) end(player);
            cir.setReturnValue(true);
        }
    }
}
