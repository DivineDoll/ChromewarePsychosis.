package com.divinedoll.psychosis;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items del addon. */
public final class PsyItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PsychosisAddon.MODID);

    /** Chip de Capri: del mismo tipo que el Sandevistan (se instala en su misma ranura). Sin habilidades por ahora. */
    public static final DeferredItem<Item> CHIP = ITEMS.register("capri_chip",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Kit de clinica: coloca de un clic una clinica de cirugia armada y conectada. */
    public static final DeferredItem<ClinicKitItem> CLINIC_KIT = ITEMS.register("clinic_kit",
            () -> new ClinicKitItem(new Item.Properties().stacksTo(16)));

    private PsyItems() {}
}
