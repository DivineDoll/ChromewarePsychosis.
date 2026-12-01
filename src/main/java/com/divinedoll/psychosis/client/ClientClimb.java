package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.Climb;
import com.divinedoll.psychosis.ClimbPayload;
import com.divinedoll.psychosis.ClimbState;
import com.divinedoll.psychosis.PsyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Escalada con Mantis Blades.
 * Agarrarse: cuchillas fuera + en el aire + avanzar contra una pared.
 * Adelante/atras: subir/bajar. Izquierda/derecha: moverse de lado.
 * Saltar: impulso (con izquierda o derecha, hacia ese lado).
 * Mirar hacia un lado: colgarse de una sola cuchilla; saltar te lanza hacia donde miras.
 * Agacharse, o atacar + usar a la vez: soltarse.
 */
public final class ClientClimb {
    private static Direction wall;
    private static int cooldown;
    private static int stepTicks;
    private static boolean jumpWasDown;
    private static boolean leftNext;
    private static int mode;
    private static int age;
    private static int stabDelay;
    private static int stabsLeft;
    private static int hints;

    static void tick(PlayerTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!(e.getEntity() instanceof LocalPlayer p) || p != mc.player) return;
        if (cooldown > 0) cooldown--;
        boolean jumpDown = p.input.jumping;
        boolean jumpPressed = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;

        boolean allowed = PsyConfig.MANTIS_CLIMB.get() && Climb.ready(p) && !p.isSpectator()
                && !p.getAbilities().flying && !p.isPassenger() && !p.isInWater() && !p.isFallFlying();

        if (wall == null) {
            Direction facing = p.getDirection();
            // acercarse a una pared alta avanzando basta: saca las cuchillas, las echa hacia atras y las clava
            if (allowed && cooldown == 0 && !p.input.shiftKeyDown && p.input.forwardImpulse > 0
                    && (!p.onGround() || p.horizontalCollision)
                    && touches(p, facing, 0.9) && touches(p, facing, 0.5)) {
                wall = facing;
                age = 0;
                stabsLeft = 2;
                stabDelay = 3;
                if (hints++ < 3) p.displayClientMessage(Component.translatable("message.chromeware_psychosis.climb_hint"), true);
                setMode(p, ClimbState.BOTH);
            } else return;
        }

        boolean bothClicks = mc.options.keyAttack.isDown() && mc.options.keyUse.isDown();
        if (!allowed || p.input.shiftKeyDown || bothClicks || (p.onGround() && p.input.forwardImpulse <= 0)) {
            release(10);
            return;
        }

        age++;
        if (stabsLeft > 0 && --stabDelay <= 0) {
            stab(p);
            stabsLeft--;
            stabDelay = 2;
        }

        Vec3 forward = new Vec3(wall.getStepX(), 0, wall.getStepZ());
        // mientras las cuchillas se echan hacia atras y se clavan, el jugador se queda quieto
        if (age <= 4) {
            p.setDeltaMovement(forward.scale(0.05));
            p.resetFallDistance();
            return;
        }
        Vec3 left = new Vec3(forward.z, 0, -forward.x);
        float side = Math.signum(p.input.leftImpulse);
        float up = Math.signum(p.input.forwardImpulse);


        // mirar hacia un lado = colgarse de una sola cuchilla
        float turned = Mth.wrapDegrees(p.getYRot() - wall.toYRot());
        boolean aside = Math.abs(turned) > (mode == ClimbState.BOTH ? 60f : 45f);
        // si mira a la derecha, la pared le queda a la izquierda: sostiene la cuchilla izquierda
        int wanted = !aside ? ClimbState.BOTH : turned > 0 ? ClimbState.LEFT_HAND : ClimbState.RIGHT_HAND;
        if (wanted != mode) {
            setMode(p, wanted);
            stabsLeft = 1;
            stabDelay = 3;
        }

        if (aside) {
            if (!touches(p, wall, 0.9) && !touches(p, wall, 0.1)) {
                release(5);
            } else if (jumpPressed) {
                // impulso hacia donde estas mirando
                Vec3 look = Vec3.directionFromRotation(0f, p.getYRot());
                p.setDeltaMovement(look.scale(0.6).add(0, 0.5, 0));
                release(8);
            } else {
                p.setDeltaMovement(forward.scale(0.05));
                p.resetFallDistance();
            }
            return;
        }

        if (jumpPressed) {
            // salto desde la pared: hacia arriba, o de lado si se pulsa izquierda/derecha
            Vec3 v = side == 0 ? forward.scale(0.05).add(0, 0.62, 0)
                               : left.scale(side * 0.55).add(forward.scale(0.05)).add(0, 0.45, 0);
            p.setDeltaMovement(v);
            release(8);
            return;
        }

        if (!touches(p, wall, 0.9)) {
            // arriba del todo: un empujon para subirse al borde
            if (!touches(p, wall, 0.1)) release(5);
            else if (up > 0) {
                p.setDeltaMovement(forward.scale(0.2).add(0, 0.42, 0));
                release(8);
            } else p.setDeltaMovement(left.scale(side * 0.12).add(0, up * 0.14, 0));
            return;
        }

        p.setDeltaMovement(left.scale(side * 0.12).add(forward.scale(0.05)).add(0, up * 0.14, 0));
        p.resetFallDistance();

        if ((up != 0 || side != 0) && ++stepTicks >= 8) {
            stepTicks = 0;
            stab(p);
        }
    }

    /** Hay bloque solido delante, a esa altura del cuerpo (0 = pies, 1 = cabeza). */
    private static boolean touches(LocalPlayer p, Direction dir, double height) {
        AABB b = p.getBoundingBox();
        double y = b.minY + b.getYsize() * height;
        AABB probe = new AABB(b.minX, y - 0.1, b.minZ, b.maxX, y + 0.1, b.maxZ)
                .move(dir.getStepX() * 0.2, 0, dir.getStepZ() * 0.2);
        return !p.level().noCollision(p, probe);
    }

    /** Clavada de cuchilla: brazo alterno, sonido y trozos del bloque. */
    private static void stab(LocalPlayer p) {
        leftNext = !leftNext;
        p.swing(leftNext ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        BlockPos pos = BlockPos.containing(p.getX() + wall.getStepX() * 0.6, p.getEyeY(), p.getZ() + wall.getStepZ() * 0.6);
        BlockState state = p.level().getBlockState(pos);
        if (state.isAir()) return;
        ScratchMarks.add(p.level(), pos, wall.getOpposite(), p.getY() + 0.9 + p.getRandom().nextDouble() * 0.9, leftNext);
        double x = p.getX() + wall.getStepX() * 0.35;
        double z = p.getZ() + wall.getStepZ() * 0.35;
        for (int i = 0; i < 6; i++) {
            p.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, p.getEyeY(), z, 0, 0, 0);
        }
        p.level().playLocalSound(x, p.getEyeY(), z, state.getSoundType().getHitSound(), SoundSource.PLAYERS, 0.8f, 0.8f, false);
    }

    private static void release(int wait) {
        wall = null;
        cooldown = wait;
        stepTicks = 0;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            mode = ClimbState.NONE;
            ClimbState.set(p.getId(), ClimbState.NONE, 0f);
            PacketDistributor.sendToServer(new ClimbPayload(ClimbState.NONE, 0f));
        }
    }

    private static void setMode(LocalPlayer p, int newMode) {
        mode = newMode;
        ClimbState.set(p.getId(), newMode, wall.toYRot());
        PacketDistributor.sendToServer(new ClimbPayload(newMode, wall.toYRot()));
    }

    /** El cuerpo del que esta colgado se orienta respecto a la pared (propio y ajenos). */
    static void turnBody(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!p.level().isClientSide()) return;
        ClimbState.Hang hang = ClimbState.get(p.getId());
        if (hang == null) return;
        float yaw = Mth.rotLerp(0.4f, p.yBodyRot, hang.bodyYaw());
        p.yBodyRot = yaw;
    }

    /** Marcas de los demas jugadores colgados (llegan cada segundo con la sincronizacion). */
    public static void remoteMark(int entityId, int newMode, float wallYaw) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || newMode == ClimbState.NONE) return;
        net.minecraft.world.entity.Entity ent = mc.level.getEntity(entityId);
        if (ent == null || ent == mc.player) return;
        Direction w = Direction.fromYRot(wallYaw);
        BlockPos pos = BlockPos.containing(ent.getX() + w.getStepX() * 0.6, ent.getY() + 1.2, ent.getZ() + w.getStepZ() * 0.6);
        ScratchMarks.add(mc.level, pos, w.getOpposite(), ent.getY() + 0.9 + mc.level.random.nextDouble() * 0.9,
                mc.level.random.nextBoolean());
    }

    static void reset() {
        ScratchMarks.clear();
        wall = null;
        cooldown = 0;
        stepTicks = 0;
        mode = ClimbState.NONE;
        age = 0;
        stabsLeft = 0;
        ClimbState.clear();
    }

    private ClientClimb() {}
}
