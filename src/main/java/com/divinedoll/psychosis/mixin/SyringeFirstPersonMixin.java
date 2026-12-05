package com.divinedoll.psychosis.mixin;

import com.divinedoll.psychosis.client.FirstPersonAnims;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Anula el dibujo en primera persona de la jeringa de Chromeware: lo sustituye FirstPersonAnims. */
@Mixin(targets = "com.chromeware.client.humanity.SyringeFirstPerson", remap = false)
public abstract class SyringeFirstPersonMixin {
    @Inject(method = "render(Lnet/neoforged/neoforge/client/event/RenderHandEvent;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void psy$render(RenderHandEvent e, CallbackInfo ci) {
        if (FirstPersonAnims.syringeActive()) ci.cancel();
    }
}
