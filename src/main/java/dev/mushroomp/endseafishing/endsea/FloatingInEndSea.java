package dev.mushroomp.endseafishing.endsea;

import dev.mushroomp.endseafishing.EndSeaFishing;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber
public class FloatingInEndSea {
    public static final TagKey<EntityType<?>> TAG_FLOATING_IN_END_SEA = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(EndSeaFishing.MODID, "floating_in_end_sea")
    );

    @SubscribeEvent
    public static void letEntityFloat(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity.getType().is(TAG_FLOATING_IN_END_SEA) && entity.getY() <= EndSea.visualY(entity.level()) && EndSea.levelHasEndSea(entity.level())) {
            Vec3 originalDeltaMovement = entity.getDeltaMovement();
            Vec3 newDeltaMovement = new Vec3(originalDeltaMovement.x, Math.max(originalDeltaMovement.y, 0.04), originalDeltaMovement.z);

            entity.setDeltaMovement(newDeltaMovement);
        }
    }
}
