package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

/** Animaciones de brazos del addon (chip y cuerda con la G), visibles tambien en primera persona. */
public final class PsyAnimation extends PlayerAnimationController {
    private static final ResourceLocation ID = rl("psy");
    private static final ResourceLocation CHIP = rl("chip_insert");
    private static final ResourceLocation ROPE_R = rl("rope_right");
    private static final ResourceLocation ROPE_L = rl("rope_left");
    private static final FirstPersonConfiguration CONFIG = new FirstPersonConfiguration()
            .setShowRightArm(true).setShowLeftArm(true).setShowRightItem(true).setShowLeftItem(true);

    /** 0 = nada, 1 = chip, 2 = cuerda derecha, 3 = cuerda izquierda */
    private int mode;
    private long chipUntil;

    private PsyAnimation(AbstractClientPlayer player) {
        super(player, (controller, data, setter) -> PlayState.CONTINUE);
        setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        setFirstPersonConfiguration(CONFIG);
    }

    private static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, path); }

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ID, 1300, PsyAnimation::new);
    }

    private static PsyAnimation controller(AbstractClientPlayer p) {
        return PlayerAnimationAccess.getPlayerAnimationLayer(p, ID) instanceof PsyAnimation c ? c : null;
    }

    static void playChip(AbstractClientPlayer p) {
        PsyAnimation c = controller(p);
        if (c == null) return;
        c.mode = 1;
        c.chipUntil = System.currentTimeMillis() + 2100;
        c.triggerAnimation(CHIP);
    }

    static void stopChip(AbstractClientPlayer p) {
        PsyAnimation c = controller(p);
        if (c != null && c.mode == 1) { c.mode = 0; c.stop(); }
    }

    /** Cada tick: la pose de la cuerda dura mientras haya un Monowire enganchado. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = System.currentTimeMillis();
        for (AbstractClientPlayer p : mc.level.players()) {
            PsyAnimation c = controller(p);
            if (c == null) continue;
            if (c.mode == 1) { if (now > c.chipUntil) c.mode = 0; continue; }
            boolean hooked = ClientRope.get(p.getId()) != null;
            if (hooked) {
                int want = ClientRope.arm(p) == HumanoidArm.RIGHT ? 2 : 3;
                if (c.mode != want) { c.mode = want; c.triggerAnimation(want == 2 ? ROPE_R : ROPE_L); }
            } else if (c.mode >= 2) {
                c.mode = 0;
                c.stop();
            }
        }
    }
}
