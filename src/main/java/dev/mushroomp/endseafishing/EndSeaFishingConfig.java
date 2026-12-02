package dev.mushroomp.endseafishing;

import net.neoforged.neoforge.common.ModConfigSpec;

public class EndSeaFishingConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue ENTITY_END_SEA_SHADOW_SCALE = BUILDER
            .comment("Bigger value means bigger entity shadows in the End Sea.")
            .comment("If this number <= 0.1, entities will not have shadows in the End Sea.")
            .comment("If this number == 256.0, the shadow will cover the whole End Sea.")
            .comment("Note that the perfect range of this number would be 1.0 ~ 5.0. Visual quality can not be assured out of this range.")
            .defineInRange("entityEndSeaShadowScale", 1.5, 0, 256);

    static final ModConfigSpec SPEC = BUILDER.build();
}
