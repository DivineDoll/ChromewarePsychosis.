package com.divinedoll.psychosis.mixin;

import com.chromeware.surgery.Surgery;
import com.chromeware.surgery.SurgerySeat;
import com.divinedoll.psychosis.PsyItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La silla de cirugia trata el chip como el Sandevistan: ranura de sistema operativo y operacion en la columna. */
@Mixin(value = Surgery.class, remap = false)
public abstract class SurgeryMixin {
    @Inject(method = "operatingSystem", at = @At("HEAD"), cancellable = true)
    private static void psy$operatingSystem(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(true);
    }

    @Inject(method = "kind", at = @At("HEAD"), cancellable = true)
    private static void psy$kind(ItemStack stack, CallbackInfoReturnable<SurgerySeat.Kind> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(SurgerySeat.Kind.SPINE);
    }
}
