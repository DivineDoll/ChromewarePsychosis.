package com.divinedoll.psychosis.mixin;

import com.divinedoll.psychosis.ClimbState;
import com.divinedoll.psychosis.client.ClientChip;
import com.divinedoll.psychosis.client.ClientRope;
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
        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = entity == mc.player && mc.screen == null && mc.options.getCameraType().isFirstPerson();

        float chip = ClientChip.progress(entity.getId());
        if (chip >= 0f && !firstPerson) {
            psy$chipPose(m, chip);
            psy$copy(m);
            return;
        }

        ClientRope.Hook rope = ClientRope.get(entity.getId());
        if (rope != null && !firstPerson) {
            psy$ropePose(m, entity, rope);
            psy$copy(m);
            return;
        }

        ClimbState.Hang hang = ClimbState.get(entity.getId());
        if (hang == null) return;

        // el ciclo de brazadas avanza solo cuando el jugador se mueve
        float step = Mth.sin((float) ((entity.getX() + entity.getY() + entity.getZ()) * 3.5));
        float age = hang.age();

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
            // al agarrarse: las cuchillas se echan hacia atras y se clavan en la pared; luego, la brazada
            psy$stab(m.rightArm, age, 0f, step, 0.15f);
            psy$stab(m.leftArm, age, 1.5f, -step, -0.15f);
            float legs = Mth.clamp(age / 6f, 0f, 1f);
            psy$rot(m.rightLeg, -0.45f * legs - step * 0.35f * legs, 0f, 0.12f * legs);
            psy$rot(m.leftLeg, -0.45f * legs + step * 0.35f * legs, 0f, -0.12f * legs);
        } else {
            // colgado de una cuchilla: un brazo estirado a la pared, el otro libre y las piernas recogidas
            boolean left = hang.mode() == ClimbState.LEFT_HAND;
            float s = left ? 1f : -1f;
            float k = Mth.clamp(age / 6f, 0f, 1f);
            float strike = k * k;
            ModelPart holding = left ? m.leftArm : m.rightArm;
            ModelPart free = left ? m.rightArm : m.leftArm;
            ModelPart wallLeg = left ? m.leftLeg : m.rightLeg;
            ModelPart outLeg = left ? m.rightLeg : m.leftLeg;
            psy$rot(holding, psy$lerp(0.9f, -0.2f, strike), 0f, psy$lerp(-0.9f, -2.2f, strike) * s);
            psy$rot(free, 0.25f * k, 0f, 0.95f * s * k);
            psy$rot(wallLeg, -1.35f * k, 0f, -0.55f * s * k);
            psy$rot(outLeg, -0.35f * k, 0f, 0.3f * s * k);
        }
        psy$copy(m);
    }

    /** Brazo que se echa atras y se clava: 0..0.45 hacia atras, 0.45..1 estocada, despues la brazada de escalada. */
    private static void psy$stab(ModelPart arm, float age, float delay, float stride, float zEnd) {
        float k = Mth.clamp((age - delay) / 6f, 0f, 1f);
        float x, z;
        if (k < 0.45f) {
            float t = k / 0.45f;
            t = t * (2f - t);
            x = psy$lerp(0f, 0.9f, t);
            z = psy$lerp(0f, 0.9f * Math.signum(zEnd), t);
        } else {
            float t = (k - 0.45f) / 0.55f;
            t = t * t;
            x = psy$lerp(0.9f, -2.6f, t);
            z = psy$lerp(0.9f * Math.signum(zEnd), zEnd, t);
        }
        if (k >= 1f) x += stride * 0.45f;
        psy$rot(arm, x, 0f, z);
    }

    /** Lanzar los cables: los brazos se echan atras y apuntan al punto; luego se quedan tensos. */
    private static void psy$ropePose(PlayerModel<?> m, LivingEntity e, ClientRope.Hook hook) {
        double dx = hook.target.x - e.getX(), dz = hook.target.z - e.getZ();
        double dy = hook.target.y - e.getEyeY();
        float up = (float) Math.atan2(dy, Math.max(0.5, Math.sqrt(dx * dx + dz * dz)));
        float aim = -1.5708f - up;
        float k = Mth.clamp(hook.age() / ClientRope.FLIGHT, 0f, 1f);
        float x = k < 0.5f ? psy$lerp(0f, 0.8f, k / 0.5f) : psy$lerp(0.8f, aim, (k - 0.5f) / 0.5f);
        boolean rightArm = ClientRope.arm(e) == net.minecraft.world.entity.HumanoidArm.RIGHT;
        // la mano del Monowire apunta al punto; la otra se echa atras para equilibrarse
        psy$rot(rightArm ? m.rightArm : m.leftArm, x, 0f, rightArm ? 0.1f : -0.1f);
        float brace = Mth.clamp(hook.age() / 4f, 0f, 1f);
        psy$rot(rightArm ? m.leftArm : m.rightArm, 0.6f * brace, 0f, (rightArm ? -0.7f : 0.7f) * brace);
        m.head.xRot += -0.15f * brace;
        if (k >= 1f) {
            // pegado a la pared o colgando: las piernas se recogen un poco
            psy$rot(m.rightLeg, -0.3f, 0f, 0.08f);
            psy$rot(m.leftLeg, -0.15f, 0f, -0.08f);
        }
    }

    /** Insertar el chip: la mano baja a agarrarlo, sube a la sien (socket), lo mete, lo sostiene y suelta. */
    private static void psy$chipPose(PlayerModel<?> m, float k) {
        float x, y, z;
        if (k < 0.2f) {                       // agarrar
            float t = k / 0.2f;
            x = psy$lerp(0f, -0.5f, t); y = 0f; z = psy$lerp(0f, 0.25f, t);
        } else if (k < 0.45f) {               // llevarlo al socket
            float t = (k - 0.2f) / 0.25f;
            x = psy$lerp(-0.5f, -2.5f, t); y = psy$lerp(0f, -0.6f, t); z = psy$lerp(0.25f, 0.5f, t);
        } else if (k < 0.55f) {               // meterlo
            float t = (k - 0.45f) / 0.1f;
            x = -2.5f - 0.15f * t; y = -0.6f; z = 0.5f - 0.1f * t;
        } else if (k < 0.8f) {                // sostener
            x = -2.65f; y = -0.6f; z = 0.4f;
        } else {                              // soltar
            float t = (k - 0.8f) / 0.2f;
            x = psy$lerp(-2.65f, 0f, t); y = psy$lerp(-0.6f, 0f, t); z = psy$lerp(0.4f, 0f, t);
        }
        psy$rot(m.rightArm, x, y, z);
        float tilt = k > 0.2f && k < 0.85f ? 0.2f : 0f;
        m.head.zRot = tilt;
        m.hat.zRot = tilt;
        float steady = k > 0.1f && k < 0.9f ? 0.35f : 0f;   // la otra mano acompana
        psy$rot(m.leftArm, -steady, 0f, -0.15f * steady / 0.35f);
    }

    private static void psy$copy(PlayerModel<?> m) {
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    private static float psy$lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static void psy$rot(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
