package dev.mushroomp.endseafishing.content.tlm;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.collect.ImmutableMap;
import dev.mushroomp.endseafishing.EndSeaFishing;
import dev.mushroomp.endseafishing.content.EnderFishingRodItem;
import dev.mushroomp.endseafishing.endsea.EndSea;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class MaidRideFindEndSeaTask extends MaidCheckRateTask {
    private static final int MAX_DELAY_TIME = 100;
    private final int verticalSearchRange;
    private final int searchRange;
    protected int verticalSearchStart;
    private BlockPos seaPos = null;

    public MaidRideFindEndSeaTask(int searchRange, int verticalSearchRange) {
        super(ImmutableMap.of());
        this.searchRange = searchRange;
        this.verticalSearchRange = verticalSearchRange;
        this.setMaxCheckRate(100);
    }

    protected boolean checkExtraStartConditions(@NotNull ServerLevel worldIn, @NotNull EntityMaid owner) {
        return super.checkExtraStartConditions(worldIn, owner) && owner.fishing == null;
    }

    protected void start(@NotNull ServerLevel worldIn, EntityMaid maid, long gameTimeIn) {
        ItemStack mainHandItem = maid.getMainHandItem();
        if (mainHandItem.getItem() instanceof EnderFishingRodItem) {
            if (this.seaPos == null) {
                this.searchForDestination(worldIn, maid, mainHandItem);
                return;
            }

            if (!this.posCheck(maid)) {
                this.seaPos = null;
                return;
            }

            if (this.suitableFishingHook(maid, worldIn, mainHandItem, this.seaPos)) {
                Vec3 centerPos = Vec3.atCenterOf(this.seaPos);
                MaidEnderFishingHookEntity fishingHook = this.getFishingHook(maid, worldIn, mainHandItem, centerPos);
                fishingHook.setPos(centerPos);
                worldIn.addFreshEntity(fishingHook);
                worldIn.playSound(null, maid.getX(), maid.getY(), maid.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, 0.4F / (worldIn.getRandom().nextFloat() * 0.4F + 0.8F));
                maid.swing(InteractionHand.MAIN_HAND);
                maid.getLookControl().setLookAt(centerPos);
            } else {
                this.seaPos = null;
            }
        }

    }

    protected final void searchForDestination(ServerLevel worldIn, EntityMaid maid, ItemStack rod) {
        BlockPos centrePos = maid.getBrainSearchPos();
        BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();

        for(int y = this.verticalSearchStart; y <= this.verticalSearchRange; y = y > 0 ? -y : 1 - y) {
            for(int i = 0; i < this.searchRange; ++i) {
                for(int x = 0; x <= i; x = x > 0 ? -x : 1 - x) {
                    for(int z = x < i && x > -i ? i : 0; z <= i; z = z > 0 ? -z : 1 - z) {
                        mutableBlockPos.setWithOffset(centrePos, x, y - 1, z);
                        if (maid.isWithinRestriction(mutableBlockPos) && this.suitableFishingHook(maid, worldIn, rod, mutableBlockPos)) {
                            maid.getLookControl().setLookAt(mutableBlockPos.getX(), mutableBlockPos.getY(), mutableBlockPos.getZ());
                            this.seaPos = mutableBlockPos;
                            this.setNextCheckTickCount(5);
                            return;
                        }
                    }
                }
            }
        }

    }

    private boolean posCheck(EntityMaid maid) {
        int distanceSqr = this.searchRange * this.searchRange;
        Vec3 waterVec = new Vec3(this.seaPos.getX(), this.seaPos.getY(), this.seaPos.getZ());
        return maid.distanceToSqr(waterVec) < (double)distanceSqr && maid.isWithinRestriction(this.seaPos);
    }

    private boolean suitableFishingHook(EntityMaid maid, Level worldIn, ItemStack rod, BlockPos blockPos){
        return worldIn.getBlockState(blockPos).isAir() && blockPos.getY() <= EndSea.visualY(worldIn);

    }

    public MaidEnderFishingHookEntity getFishingHook(EntityMaid maid, Level level, ItemStack itemStack, Vec3 pos) {
        int lureSpeedBonus = (int)(EnchantmentHelper.getFishingTimeReduction((ServerLevel)level, itemStack, maid) * 20.0F);
        int luckBonus = EnchantmentHelper.getFishingLuckBonus((ServerLevel)level, itemStack, maid);
        return new MaidEnderFishingHookEntity(EndSeaFishing.MAID_ENDER_FISHING_HOOK.get(), maid.level(), maid, luckBonus, lureSpeedBonus);
    }
}
