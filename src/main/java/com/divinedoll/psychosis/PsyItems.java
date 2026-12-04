package com.divinedoll.psychosis;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items del addon. */
public final class PsyItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PsychosisAddon.MODID);

    /** Chip de Capri: se usa con clic derecho (sin clinica). Hace aparecer a Capri flotando detras de ti. */
    public static final DeferredItem<Item> CHIP = ITEMS.register("capri_chip",
            () -> new ChipItem(new Item.Properties().stacksTo(1)));

    /** Kit de clinica: coloca de un clic una clinica de cirugia armada y conectada. */
    public static final DeferredItem<ClinicKitItem> CLINIC_KIT = ITEMS.register("clinic_kit",
            () -> new ClinicKitItem(new Item.Properties().stacksTo(16)));

    private PsyItems() {}
}
