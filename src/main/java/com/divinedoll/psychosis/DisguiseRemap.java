package com.divinedoll.psychosis;

import com.chromeware.humanity.Cyberpsycho.Disguise;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Mascotas y cosas inofensivas -> zombies y compania. Aldeanos -> pillagers. */
public final class DisguiseRemap {
    private static final EntityType<?>[] MONSTERS = {
            EntityType.ZOMBIE, EntityType.HUSK, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER, EntityType.DROWNED
    };

    public static Disguise apply(Entity e, Disguise base) {
        EntityType<?> look;
        Item weapon = base.weapon();
        SoundEvent sound = base.sound();
        if (e instanceof AbstractVillager) {
            look = EntityType.PILLAGER;
            weapon = Items.CROSSBOW;
            sound = SoundEvents.CROSSBOW_SHOOT;
        } else if (harmless(e)) {
            look = MONSTERS[Math.floorMod(e.getUUID().hashCode(), MONSTERS.length)];
            weapon = Items.AIR;
        } else {
            return base;
        }
        return new Disguise(look, weapon, base.projectile(), sound, base.damage(), base.speed(),
                base.inaccuracy(), base.range(), base.windup(), base.cooldown(), base.shots(), base.gap());
    }

    private static boolean harmless(Entity e) {
        return (e instanceof OwnableEntity o && o.getOwnerUUID() != null)
                || e instanceof Animal || e instanceof AmbientCreature || e instanceof WaterAnimal
                || e instanceof AgeableMob;
    }
    private DisguiseRemap() {}
}
