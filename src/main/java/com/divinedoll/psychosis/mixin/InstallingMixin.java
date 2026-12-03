package com.divinedoll.psychosis.mixin;

import com.chromeware.cyberware.Installing;
import com.divinedoll.psychosis.ChipAnimSyncPayload;
import com.divinedoll.psychosis.PsyItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El chip es un implante instalable; al instalarlo se avisa para la animacion de insertarlo en el socket. */
@Mixin(value = Installing.class, remap = false)
public abstract class InstallingMixin {
    @Inject(method = "supported", at = @At("HEAD"), cancellable = true)
    private static void psy$supported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(PsyItems.CHIP.get())) cir.setReturnValue(true);
    }

    @Inject(method = "installHeld", at = @At("HEAD"))
    private static void psy$anim(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp
                && (sp.getMainHandItem().is(PsyItems.CHIP.get()) || sp.getOffhandItem().is(PsyItems.CHIP.get()))) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new ChipAnimSyncPayload(sp.getId()));
        }
    }
}
