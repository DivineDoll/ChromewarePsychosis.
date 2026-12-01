package com.divinedoll.psychosis.client;

import com.chromeware.monowire.MonowireImplant;
import com.divinedoll.psychosis.PsyConfig;
import com.divinedoll.psychosis.Rope;
import com.divinedoll.psychosis.RopePayload;
import com.divinedoll.psychosis.RopeSyncPayload;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cables (estilo Lucy): una tecla los lanza a donde miras; al engancharse a un bloque te jalan hacia el.
 * Tecla otra vez, Agacharse o Saltar los suelta (saltar conserva el impulso).
 */
public final class ClientRope {
    public static final KeyMapping KEY = new KeyMapping("key.chromeware_psychosis.rope",
            InputConstants.KEY_G, "key.categories.chromeware_psychosis");

    /** Ticks que tardan los cables en llegar al punto. */
    public static final float FLIGHT = 5f;

    public static final class Hook {
        public final Vec3 target;
        final long since;
        boolean hit;
        Hook(Vec3 target, long since) { this.target = target; this.since = since; }
        public float age() { return (System.currentTimeMillis() - since) / 50f; }
    }

    private static final Map<Integer, Hook> HOOKS = new HashMap<>();

    /** Brazo del Monowire del jugador (el cable sale de esa mano). */
    public static HumanoidArm arm(LivingEntity e) {
        return e instanceof Player pl ? MonowireImplant.side(pl) : HumanoidArm.RIGHT;
    }

    public static Hook get(int entityId) { return HOOKS.get(entityId); }

    public static void remote(RopeSyncPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && p.entityId() == mc.player.getId()) return;
        if (!p.active()) { HOOKS.remove(p.entityId()); return; }
        Vec3 t = new Vec3(p.x(), p.y(), p.z());
        Hook old = HOOKS.get(p.entityId());
        if (old == null || old.target.distanceToSqr(t) > 0.01) HOOKS.put(p.entityId(), new Hook(t, System.currentTimeMillis()));
    }

    static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null || p.isSpectator()) return;
        if (!PsyConfig.ROPES.get()) return;
        if (!Rope.allowed(p)) {
            p.displayClientMessage(Component.translatable("message.chromeware_psychosis.rope_need"), true);
            return;
        }
        if (HOOKS.containsKey(p.getId())) { release(p); return; }
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(Rope.RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) {
            p.displayClientMessage(Component.translatable("message.chromeware_psychosis.rope_miss"), true);
            return;
        }
        Vec3 t = hit.getLocation();
        HOOKS.put(p.getId(), new Hook(t, System.currentTimeMillis()));
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        PacketDistributor.sendToServer(new RopePayload(true, t.x, t.y, t.z));
    }

    private static void release(LocalPlayer p) {
        if (HOOKS.remove(p.getId()) != null) PacketDistributor.sendToServer(new RopePayload(false, 0, 0, 0));
    }

    /** Jala al jugador local hacia el punto una vez que los cables llegaron. */
    static void tick(PlayerTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (!(e.getEntity() instanceof LocalPlayer p) || p != mc.player) return;
        Hook h = HOOKS.get(p.getId());
        if (h == null) return;
        float age = h.age();
        if (age > Rope.MAX_TICKS || p.isSpectator() || p.isPassenger() || p.isDeadOrDying() || !Rope.allowed(p)) {
            release(p);
            return;
        }
        if (age < FLIGHT) return;
        if (p.input.shiftKeyDown) { release(p); return; }

        Vec3 to = h.target.subtract(p.getEyePosition());
        double dist = to.length();
        if (dist < 2.0) {
            // llegaste: un pequeno empujon para subirte al borde
            p.setDeltaMovement(p.getDeltaMovement().scale(0.5).add(0, 0.3, 0));
            release(p);
            return;
        }
        if (p.input.jumping && age > FLIGHT + 3) {
            // saltar suelta los cables conservando la velocidad
            p.setDeltaMovement(p.getDeltaMovement().add(0, 0.3, 0));
            release(p);
            return;
        }
        double speed = Math.min(1.2, 0.5 + (age - FLIGHT) * 0.07);
        Vec3 dir = to.scale(1.0 / dist);
        p.setDeltaMovement(p.getDeltaMovement().scale(0.4).add(dir.scale(speed * 0.8)));
        p.resetFallDistance();
    }

    /** Sonido y particulas cuando los cables se clavan (para todos los que se ven). */
    static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { HOOKS.clear(); return; }
        Iterator<Map.Entry<Integer, Hook>> it = HOOKS.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Hook h = en.getValue();
            float age = h.age();
            if (age > Rope.MAX_TICKS + 40 || mc.level.getEntity(en.getKey()) == null) { it.remove(); continue; }
            if (!h.hit && age >= FLIGHT) {
                h.hit = true;
                BlockPos bp = BlockPos.containing(h.target.x, h.target.y, h.target.z);
                BlockState st = mc.level.getBlockState(bp);
                if (st.isAir()) st = mc.level.getBlockState(bp.below());
                if (!st.isAir()) {
                    for (int i = 0; i < 8; i++) {
                        mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st), h.target.x, h.target.y, h.target.z, 0, 0, 0);
                    }
                }
                mc.level.playLocalSound(h.target.x, h.target.y, h.target.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0f, 1.4f, false);
            }
        }
    }

    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || HOOKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lines());
        PoseStack.Pose pose = e.getPoseStack().last();
        float t = (mc.level.getGameTime() + pt);

        for (var en : HOOKS.entrySet()) {
            Entity ent = mc.level.getEntity(en.getKey());
            if (!(ent instanceof LivingEntity le)) continue;
            Hook h = en.getValue();
            float age = h.age();
            float fly = Mth.clamp(age / FLIGHT, 0f, 1f);
            float slack = (1f - fly) * 0.6f + 0.04f;          // floja al lanzarse, tensa al jalar
            double yaw = Math.toRadians(Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot));
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            Vec3 base = le.getPosition(pt).add(0, le.getBbHeight() * 0.62, 0).add(fwd.scale(0.35));

            {
                int side = arm(le) == HumanoidArm.RIGHT ? 1 : -1;
                Vec3 start = base.add(right.scale(0.4 * side));
                Vec3 tip = start.add(h.target.subtract(start).scale(1.0 - Math.pow(1.0 - fly, 2)));
                float r = side < 0 ? 0.1f : 1.0f, g = side < 0 ? 0.95f : 0.15f, b = side < 0 ? 1.0f : 0.75f;
                Vec3 prev = null;
                int n = 16;
                for (int i = 0; i <= n; i++) {
                    float u = i / (float) n;
                    double sag = Math.sin(Math.PI * u) * slack;
                    double wig = Math.sin(u * 14 + t * 0.9 + side) * slack * 0.5;
                    Vec3 pt3 = start.add(tip.subtract(start).scale(u)).add(0, -sag, 0).add(right.scale(wig));
                    if (prev != null) {
                        Vec3 a = prev.subtract(cam), c = pt3.subtract(cam);
                        Vec3 d = c.subtract(a);
                        double len = Math.max(1e-4, d.length());
                        float nx = (float) (d.x / len), ny = (float) (d.y / len), nz = (float) (d.z / len);
                        vc.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, b, 1f).setNormal(pose, nx, ny, nz);
                        vc.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(r, g, b, 1f).setNormal(pose, nx, ny, nz);
                    }
                    prev = pt3;
                }
            }
        }
        buffers.endBatch(RenderType.lines());
    }

    static void reset() { HOOKS.clear(); }

    private ClientRope() {}
}
