package dev.mushroomp.endseafishing.content.tlm;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.MaidFishingHook;
import dev.mushroomp.endseafishing.endsea.EndSea;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MaidEnderFishingHookEntity extends MaidFishingHook {
    public MaidEnderFishingHookEntity(EntityType<? extends MaidEnderFishingHookEntity> entityType, Level level) {
        super(entityType, level, 0, 0);
    }

    public MaidEnderFishingHookEntity(EntityType<? extends MaidEnderFishingHookEntity> entityType, Level level, EntityMaid maid, int luck, int lureSpeed) {
        super(entityType, level, luck, lureSpeed);
        this.setOwner(maid);
    }

    @Override
    protected void fishingTick() {
        if (!this.isInEndSea()) {
            super.fishingTick();
            return;
        }
        if (this.currentState == FishHookState.FLYING) {
            this.currentState = FishHookState.BOBBING;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 0.2D, 0.3D));
        }
        double dip = this.getEntityData().get(DATA_BITING) ? -0.06D * Mth.sin((float) this.tickCount * 0.7F) : 0.0D;
        double targetY = EndSea.visualY(this.level()) + dip;
        Vec3 movement = this.getDeltaMovement();
        double dy = Mth.clamp((targetY - this.getY()) * 0.2D, -0.12D, 0.12D);
        this.setDeltaMovement(movement.x * 0.9D, dy, movement.z * 0.9D);
        if (!this.level().isClientSide) {
            this.catchingFish(this.blockPosition(), (ServerLevel) this.level());
        }
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.updateRotation();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.92D));
        this.reapplyPosition();
    }

    @Override
    protected void spawnNibbleParticle(@NotNull ServerLevel level) {
        if (!this.isInEndSea()) {
            super.spawnNibbleParticle(level);
            return;
        }
        this.playSound(SoundEvents.ENDER_EYE_DEATH, 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 8, 0.0D, 0.0D, 0.0D, 0.02D);
    }

    @Override
    @NotNull
    protected List<ItemStack> getLoot(@NotNull MinecraftServer server, @NotNull LootParams lootParams) {
        ResourceKey<LootTable> lootTable = this.isInEndSea() ? EndSea.FISHING_LOOT_TABLE : BuiltInLootTables.FISHING;
        if (this.isInEndSea() && ModList.get().isLoaded("kaleidoscope_end")) {
            lootTable = EndSea.FISHING_LOOT_TABLE_WITH_KALEIDOSCOPE_END;
        }
        return server.reloadableRegistries().getLootTable(lootTable).getRandomItems(lootParams);
    }

    private boolean isInEndSea() {
        return EndSea.levelHasEndSea(this.level()) && this.getY() <= EndSea.visualY(this.level()) + 0.25D;
    }
}
