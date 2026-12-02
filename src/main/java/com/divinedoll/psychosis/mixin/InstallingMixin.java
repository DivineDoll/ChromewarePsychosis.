package com.divinedoll.psychosis.mixin;

import com.chromeware.cyberware.Installing;
import com.chromeware.cyberware.SandevistanImplant;
import com.divinedoll.psychosis.PsyItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hace que el kit de clinica acepte el chip y lo mande a la ranura del Sandevistan. */
@Mixin(value = Installing.class, remap = false)
public abstract class InstallingMixin {
    @Inject(method = "supported", at = @At("HEAD"), cancellable = true)
    private static void psy$supported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(true);
    }

    @Inject(method = "installHeld", at = @At("HEAD"), cancellable = true)
    private static void psy$installHeld(Player player, CallbackInfo ci) {
        ItemStack main = player.getMainHandItem();
        boolean chip = main.is(PsyItems.CHIP.get())
                || (!Installing.supported(main) && player.getOffhandItem().is(PsyItems.CHIP.get()));
        if (chip) {
            SandevistanImplant.installHeld(player);
            ci.cancel();
        }
    }
}
