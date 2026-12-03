package com.divinedoll.psychosis.mixin;

import com.chromeware.cyberware.Implant;
import com.divinedoll.psychosis.PsyItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El chip se registra en el sistema nervioso (como un implante mas, sin apartado nuevo).
 * Toma la categoria y la capacidad de un implante nervioso existente, pero no activa sus efectos.
 */
@Mixin(value = Implant.class, remap = false)
public abstract class ImplantMixin {
    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void psy$of(ItemStack stack, CallbackInfoReturnable<Implant> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(Implant.ATOMIC_SENSORS);
    }

    /** Sin esto, el chip contaria como Atomic Sensors y activaria sus efectos. */
    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void psy$matches(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(false);
    }
}
