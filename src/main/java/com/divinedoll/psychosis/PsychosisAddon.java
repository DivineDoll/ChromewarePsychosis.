package com.divinedoll.psychosis;

import com.chromeware.ChromewareTabs;
import com.divinedoll.psychosis.client.ClientInit;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(PsychosisAddon.MODID)
public class PsychosisAddon {
    public static final String MODID = "chromeware_psychosis";

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);

    /** El jugador llego a cibersicopata alguna vez y aun no se ha recuperado. */
    public static final Supplier<AttachmentType<Boolean>> SEALED = ATTACHMENTS.register("sealed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());
    /** Esta en la fase de recuperacion gradual (solo con implantes normales). */
    public static final Supplier<AttachmentType<Boolean>> RECOVERING = ATTACHMENTS.register("recovering",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** El chip de Capri esta instalado en este jugador. */
    public static final Supplier<AttachmentType<Boolean>> CHIP_INSTALLED = ATTACHMENTS.register("chip_installed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    /** Pestana propia con el chip y el kit de clinica. */
    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.chromeware_psychosis"))
            .icon(() -> PsyItems.CHIP.get().getDefaultInstance())
            .displayItems((params, out) -> {
                out.accept(PsyItems.CHIP.get());
                out.accept(PsyItems.CLINIC_KIT.get());
            }).build());

    public PsychosisAddon(IEventBus modBus, ModContainer container) {
        ATTACHMENTS.register(modBus);
        PsyItems.ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(this::tabs);
        container.registerConfig(ModConfig.Type.COMMON, PsyConfig.SPEC);
        modBus.addListener(this::payloads);
        NeoForge.EVENT_BUS.register(ServerEvents.class);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init(modBus);
        }
    }

    private void tabs(BuildCreativeModeTabContentsEvent e) {
        // el chip, tambien en la pestana de implantes de Chromeware; el kit, en Herramientas y utilidades
        if (e.getTabKey().equals(ChromewareTabs.IMPLANTS.getKey())) e.accept(PsyItems.CHIP.get());
        if (e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) e.accept(PsyItems.CLINIC_KIT.get());
    }

    private void payloads(RegisterPayloadHandlersEvent event) {
        var reg = event.registrar("1");
        reg.playToClient(PetIllusionPayload.TYPE, PetIllusionPayload.CODEC, ClientBridge::petIllusion);
        reg.playToClient(PsychoPayload.TYPE, PsychoPayload.CODEC, ClientBridge::psycho);
        reg.playToServer(ClimbPayload.TYPE, ClimbPayload.CODEC, Climb::receive);
        reg.playToClient(ClimbSyncPayload.TYPE, ClimbSyncPayload.CODEC, ClientBridge::climbSync);
        reg.playToClient(ChipAnimSyncPayload.TYPE, ChipAnimSyncPayload.CODEC, ClientBridge::chipAnim);
        reg.playToClient(ChipStateSyncPayload.TYPE, ChipStateSyncPayload.CODEC, ClientBridge::chipState);
        reg.playToServer(RopePayload.TYPE, RopePayload.CODEC, Rope::receive);
        reg.playToClient(RopeSyncPayload.TYPE, RopeSyncPayload.CODEC, ClientBridge::ropeSync);
    }
}
