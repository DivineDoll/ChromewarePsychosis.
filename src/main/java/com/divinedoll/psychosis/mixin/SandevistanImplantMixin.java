package com.divinedoll.psychosis.mixin;

import com.chromeware.cyberware.SandevistanImplant;
import com.divinedoll.psychosis.PsyItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La ranura del Sandevistan (sistema operativo) tambien acepta el chip. */
@Mixin(value = SandevistanImplant.class, remap = false)
public abstract class SandevistanImplantMixin {
    @Inject(method = "supported", at = @At("HEAD"), cancellable = true)
    private static void psy$supported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(true);
    }
}
