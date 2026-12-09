package dev.mushroomp.endseafishing;

import dev.mushroomp.endseafishing.content.EnderFishingHookEntity;
import dev.mushroomp.endseafishing.content.EnderFishingRodItem;
import dev.mushroomp.endseafishing.content.tlm.MaidEnderFishingHookEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(EndSeaFishing.MODID)
public final class EndSeaFishing {
    public EndSeaFishing(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.CLIENT, EndSeaFishingConfig.SPEC);
    }
    public static final String MODID = "end_sea_fishing";
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredItem<EnderFishingRodItem> ENDER_FISHING_ROD = ITEMS.register("ender_fishing_rod", () -> new EnderFishingRodItem(new Item.Properties().durability(64)));
    public static final DeferredHolder<EntityType<?>, EntityType<EnderFishingHookEntity>> ENDER_FISHING_HOOK = ENTITY_TYPES.register("ender_fishing_bobber", () -> EntityType.Builder.<EnderFishingHookEntity>of(EnderFishingHookEntity::new, MobCategory.MISC)
            .noSummon()
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(5)
            .build(MODID + ":ender_fishing_bobber"));

    public static final DeferredHolder<EntityType<?>, EntityType<MaidEnderFishingHookEntity>> MAID_ENDER_FISHING_HOOK = registerMaidFishingHook();

    private static DeferredHolder<EntityType<?>, EntityType<MaidEnderFishingHookEntity>> registerMaidFishingHook() {
        if (ModList.get() == null || !ModList.get().isLoaded("touhou_little_maid")) {
            return null;
        }
        return ENTITY_TYPES.register("maid_ender_fishing_bobber", () -> EntityType.Builder.<MaidEnderFishingHookEntity>of(MaidEnderFishingHookEntity::new, MobCategory.MISC)
                .noSave()
                .noSummon()
                .sized(0.25F, 0.25F)
                .clientTrackingRange(4)
                .updateInterval(5)
                .build(MODID + ":maid_ender_fishing_bobber"));
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.end_sea_fishing"))
            .icon(() -> new ItemStack(ENDER_FISHING_ROD.get()))
            .displayItems((parameters, output) -> output.accept(ENDER_FISHING_ROD.get()))
            .build());
}
