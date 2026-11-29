package dev.mushroomp.endseafishing;

import dev.mushroomp.endseafishing.content.EnderFishingHookRenderer;
import dev.mushroomp.endseafishing.content.EnderFishingRodItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = EndSeaFishing.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = EndSeaFishing.MODID, value = Dist.CLIENT)
public final class EndSeaFishingClient {
    public EndSeaFishingClient() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EndSeaFishing.ENDER_FISHING_HOOK.get(), EnderFishingHookRenderer::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                EndSeaFishing.ENDER_FISHING_ROD.get(),
                ResourceLocation.withDefaultNamespace("cast"),
                (stack, level, entity, seed) -> EnderFishingRodItem.getCastProperty(stack, entity)));
    }
}
