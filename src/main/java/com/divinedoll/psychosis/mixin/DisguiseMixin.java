package com.divinedoll.psychosis.mixin;

import com.chromeware.humanity.Cyberpsycho;
import com.divinedoll.psychosis.DisguiseRemap;
import com.divinedoll.psychosis.PsyConfig;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cambia en que se "disfraza" cada entidad durante la cibersicosis (cliente y servidor). */
@Mixin(value = Cyberpsycho.Disguise.class, remap = false)
public abstract class DisguiseMixin {
    @Inject(method = "of", at = @At("RETURN"), cancellable = true, remap = false)
    private static void psychosis$remap(Entity entity, CallbackInfoReturnable<Cyberpsycho.Disguise> cir) {
        if (!PsyConfig.REMAP_DISGUISES.get()) return;
        cir.setReturnValue(DisguiseRemap.apply(entity, cir.getReturnValue()));
    }
}
