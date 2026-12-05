package com.divinedoll.psychosis.client;

import com.divinedoll.psychosis.PsychosisAddon;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ClientInit {
    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent e) ->
                e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(PsychosisAddon.MODID, "psychosis"), ClientPsy::renderLayer));
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(ClientRope.KEY));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ClientPsy.tick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            while (ClientRope.KEY.consumeClick()) ClientRope.toggle();
            ClientRope.clientTick();
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> { ClientRope.render(e); ScratchMarks.render(e); CapriFloat.render(e); });
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(PsyAnimation::register));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> PsyAnimation.tick());
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre e) -> ClientRope.tick(e));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                net.neoforged.neoforge.client.event.RenderHandEvent.class, FirstPersonAnims::onHand);
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> ClientPsy.cameraAngles(e));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> ClientPsy.fov(e));
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> ClientPsy.renderGhost(e));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { ClientPsy.reset(); ClientClimb.reset(); ClientRope.reset(); ClientChip.reset(); CapriFloat.reset(); });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre e) -> ClientClimb.tick(e));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> ClientClimb.turnBody(e));
    }
    private ClientInit() {}
}
