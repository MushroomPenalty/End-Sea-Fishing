package dev.mushroomp.endseafishing.endsea;

import dev.mushroomp.endseafishing.EndSeaFishing;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysics;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysicsData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

public final class EndSea {
    public static final ResourceKey<LootTable> FISHING_LOOT_TABLE = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(EndSeaFishing.MODID, "fishing/vanilla/main"));
    public static final ResourceKey<LootTable> FISHING_LOOT_TABLE_WITH_KALEIDOSCOPE_END = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(EndSeaFishing.MODID, "fishing/kaleidoscope_end/main"));


    public static double END_SEA_VISUAL_Y = -41.5D;
    public static double END_SEA_ACTUAL_Y = -40.0D;

    public static boolean levelHasEndSea(Level level) {
        EndSeaPhysics physics = EndSeaPhysicsData.of(level);
        if (physics == null)
            return false;
        else return true;
    }

    public static double actualY(Level level) {
        EndSeaPhysics physics = EndSeaPhysicsData.of(level);
        return physics != null ? physics.startY() : END_SEA_ACTUAL_Y;
    }

    public static double visualY(Level level) {
        return actualY(level) + (END_SEA_VISUAL_Y - END_SEA_ACTUAL_Y);
    }
}
