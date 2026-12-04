package com.divinedoll.psychosis;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Chip de Capri: se usa con clic derecho (sin clinica). Dura 2 s: agarrarlo, insertarlo en el socket y quedar instalado. */
public class ChipItem extends Item {
    public static final int TICKS = 40;

    public ChipItem(Properties props) { super(props); }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return TICKS; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getData(PsychosisAddon.CHIP_INSTALLED)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.chromeware_psychosis.chip_already"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer sp)
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new ChipAnimSyncPayload(sp.getId(), true));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) {
            sp.setData(PsychosisAddon.CHIP_INSTALLED, true);
            if (!sp.getAbilities().instabuild) stack.shrink(1);
            Chip.sync(sp, true);
        }
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof ServerPlayer sp)
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new ChipAnimSyncPayload(sp.getId(), false));
    }
}
