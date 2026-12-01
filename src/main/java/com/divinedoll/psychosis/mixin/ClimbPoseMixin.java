package com.divinedoll.psychosis.mixin;

import com.divinedoll.psychosis.ClimbState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pose de colgado, aplicada justo antes de dibujar (despues de las animaciones de Chromeware). */
@Mixin(value = LivingEntityRenderer.class, priority = 1500)
public abstract class ClimbPoseMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow protected M model;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"),
            require = 0)
    private void psy$climbPose(T entity, float entityYaw, float partialTicks, PoseStack pose,
                               MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!(entity instanceof Player) || !((Object) this.model instanceof PlayerModel<?> m)) return;
        ClimbState.Hang hang = ClimbState.get(entity.getId());
        if (hang == null) return;

        // el ciclo de brazadas avanza solo cuando el jugador se mueve
        float step = Mth.sin((float) ((entity.getX() + entity.getY() + entity.getZ()) * 3.5));
        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = entity == mc.player && mc.screen == null && mc.options.getCameraType().isFirstPerson();

        if (firstPerson) {
            // Chromeware ya coloca los brazos frente a la camara: solo se les suma el movimiento
            if (hang.mode() == ClimbState.BOTH) {
                m.rightArm.y += step * 2.0f;
                m.leftArm.y -= step * 2.0f;
            } else {
                ModelPart free = hang.mode() == ClimbState.LEFT_HAND ? m.rightArm : m.leftArm;
                free.y += 7.0f;
            }
        } else if (hang.mode() == ClimbState.BOTH) {
            psy$rot(m.rightArm, -2.6f + step * 0.45f, 0f, 0.15f);
            psy$rot(m.leftArm, -2.6f - step * 0.45f, 0f, -0.15f);
            psy$rot(m.rightLeg, -0.45f - step * 0.35f, 0f, 0.12f);
            psy$rot(m.leftLeg, -0.45f + step * 0.35f, 0f, -0.12f);
        } else {
            // colgado de una cuchilla: un brazo estirado a la pared, el otro libre y las piernas recogidas
            boolean left = hang.mode() == ClimbState.LEFT_HAND;
            float s = left ? 1f : -1f;
            ModelPart holding = left ? m.leftArm : m.rightArm;
            ModelPart free = left ? m.rightArm : m.leftArm;
            ModelPart wallLeg = left ? m.leftLeg : m.rightLeg;
            ModelPart outLeg = left ? m.rightLeg : m.leftLeg;
            psy$rot(holding, -0.2f, 0f, -2.2f * s);
            psy$rot(free, 0.25f, 0f, 0.95f * s);
            psy$rot(wallLeg, -1.35f, 0f, -0.55f * s);
            psy$rot(outLeg, -0.35f, 0f, 0.3f * s);
        }

        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    private static void psy$rot(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
