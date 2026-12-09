package dev.mushroomp.endseafishing.content.tlm;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskFishing;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import dev.mushroomp.endseafishing.EndSeaFishing;
import dev.mushroomp.endseafishing.content.EnderFishingRodItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

public class EndSeaFishingTask extends TaskFishing {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(EndSeaFishing.MODID, "end_sea_fishing");

    private static final ItemStack ICON = EndSeaFishing.ENDER_FISHING_ROD.get().getDefaultInstance();


    @Override
    public @NotNull ResourceLocation getUid() {
        return UID;
    }

    @Override
    public @NotNull ItemStack getIcon() {
        return ICON;
    }

    @Override
    public @NotNull String getMaidActionSummary() {
        return "Use fishing rod to fish, but above the End Sea.";
    }

    @Override
    public @NotNull List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createRideBrainTasks(@NotNull EntityMaid maid) {
        return Lists.newArrayList(new Pair[]{Pair.of(5, new MaidRideFindEndSeaTask(6, 3))});
    }

    @Override
    public @NotNull List<Pair<String, Predicate<EntityMaid>>> getConditionDescription(@NotNull EntityMaid maid) {
        return Collections.singletonList(Pair.of("has_ender_fishing_rod", (Predicate)(e) -> ((EntityMaid)e).getMainHandItem().getItem() instanceof EnderFishingRodItem));
    }
}
