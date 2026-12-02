package com.divinedoll.psychosis;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items del addon. */
public final class PsyItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PsychosisAddon.MODID);

    /** Chip del mismo tipo que el Sandevistan: se instala en su misma ranura (sistema operativo). Sin habilidades por ahora. */
    public static final DeferredItem<Item> CHIP = ITEMS.register("psychosis_chip",
            () -> new Item(new Item.Properties().stacksTo(1)));

    private PsyItems() {}
}
