package com.divinedoll.psychosis.mixin;

import com.chromeware.humanity.Humanity;
import com.chromeware.humanity.Suppression;
import com.divinedoll.psychosis.Calm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Detecta el uso de inmunosupresores para calmar al cibersicopata (sin curarlo). */
@Mixin(value = Humanity.class, remap = false)
public abstract class HumanityMixin {
    @Inject(method = "suppress", at = @At("HEAD"), remap = false)
    private static void psychosis$suppress(Player player, Suppression.Grade grade,
                                           CallbackInfoReturnable<Humanity.Application> cir) {
        if (player instanceof ServerPlayer sp && grade != Suppression.Grade.NONE) {
            Calm.dose(sp, grade);
        }
    }
}
