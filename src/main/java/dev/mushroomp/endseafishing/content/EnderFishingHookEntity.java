package dev.mushroomp.endseafishing.content;

import dev.mushroomp.endseafishing.endsea.EndSea;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class EnderFishingHookEntity extends FishingHook {
    private static final EntityDataAccessor<Boolean> DATA_BITING = SynchedEntityData.defineId(EnderFishingHookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_HOOKED_ENTITY = SynchedEntityData.defineId(EnderFishingHookEntity.class, EntityDataSerializers.INT);

    private final int luckBonus;
    private final int lureReduction;
    private int life;
    private int nibble;
    private int timeUntilHooked;
    private int timeUntilLured;
    private boolean bobbing;
    private Entity hookedEntity;

    public EnderFishingHookEntity(EntityType<? extends EnderFishingHookEntity> type, Level level) {
        this(type, level, null, 0, 0);
    }

    public EnderFishingHookEntity(EntityType<? extends EnderFishingHookEntity> type, Level level, Player player, int luck, int lure) {
        super(type, level);
        this.luckBonus = Math.max(0, luck);
        this.lureReduction = Math.max(0, lure);
        if (player != null) {
            this.setOwner(player);
            float f = player.getXRot();
            float f1 = player.getYRot();
            float f2 = Mth.cos(-f1 * ((float) Math.PI / 180F) - (float) Math.PI);
            float f3 = Mth.sin(-f1 * ((float) Math.PI / 180F) - (float) Math.PI);
            float f4 = -Mth.cos(-f * ((float) Math.PI / 180F));
            float f5 = Mth.sin(-f * ((float) Math.PI / 180F));
            double d0 = player.getX() - (double) f3 * 0.3D;
            double d1 = player.getEyeY() - 0.1D;
            double d2 = player.getZ() - (double) f2 * 0.3D;
            this.moveTo(d0, d1, d2, f1, f);
            Vec3 vec3 = new Vec3(-f3, Mth.clamp(-(f5 / f4), -5.0F, 5.0F), -f2);
            double d3 = vec3.length();
            vec3 = vec3.multiply(0.6D / d3 + this.random.triangle(0.5D, 0.0103365D), 0.6D / d3 + this.random.triangle(0.5D, 0.0103365D), 0.6D / d3 + this.random.triangle(0.5D, 0.0103365D));
            this.setDeltaMovement(vec3);
            //noinspection SuspiciousNameCombination
            this.setYRot((float) (Mth.atan2(vec3.x, vec3.z) * (double) (180F / (float) Math.PI)));
            this.setXRot((float) (Mth.atan2(vec3.y, vec3.horizontalDistance()) * (double) (180F / (float) Math.PI)));
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BITING, false);
        builder.define(DATA_HOOKED_ENTITY, 0);
    }

    @Override
    public Entity getHookedIn() {
        if (this.level().isClientSide) {
            int id = this.getEntityData().get(DATA_HOOKED_ENTITY);
            return id > 0 ? this.level().getEntity(id - 1) : null;
        }
        return this.hookedEntity;
    }

    @Override
    public void tick() {
        this.baseTick();
        Player player = this.getPlayerOwner();
        if (player == null) {
            this.discard();
            return;
        }
        if (!this.level().isClientSide && this.shouldStopFishing(player)) {
            this.discard();
            return;
        }
        if (this.onGround()) {
            this.life++;
            if (this.life >= 1200) {
                this.discard();
                return;
            }
        } else {
            this.life = 0;
        }

        FluidState fluidState = this.level().getFluidState(this.blockPosition());
        boolean isInEndSea = this.getY() <= EndSea.visualY(this.level()) && EndSea.levelHasEndSea(this.level());
        boolean isInWater = fluidState.is(FluidTags.WATER) && fluidState.getHeight(this.level(), this.blockPosition()) > 0.0F;
        Entity hooked = this.getHookedIn();
        if (hooked == null && !this.level().isClientSide && !isInEndSea && !isInWater) {
            this.checkHit();
            hooked = this.getHookedIn();
        }
        if (hooked != null) {
            this.followHookedEntity(hooked);
            return;
        }

        if (isInEndSea || isInWater) {
            if (!this.bobbing) {
                this.bobbing = true;
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.3D, 0.2D, 0.3D));
            }
            if (isInEndSea) {
                this.tickEndSeaFishing();
            } else {
                this.tickWaterFishing();
            }
        } else {
            this.bobbing = false;
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.03D, 0.0D));
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.updateRotation();
            if (this.onGround() || this.horizontalCollision) {
                this.setDeltaMovement(Vec3.ZERO);
            }
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(0.92D));
        this.reapplyPosition();
    }

    private void tickEndSeaFishing() {
        if (!this.level().isClientSide) {
            this.catchingFishInEndSea();
        }
        double dip = this.getEntityData().get(DATA_BITING) ? -0.06D * Mth.sin((float) this.tickCount * 0.7F) : 0.0D;
        double targetY = dip + EndSea.visualY(this.level());
        Vec3 velocity = this.getDeltaMovement();
        double dy = Mth.clamp((targetY - this.getY()) * 0.2D, -0.12D, 0.12D);
        this.setDeltaMovement(velocity.x * 0.9D, dy, velocity.z * 0.9D);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.updateRotation();
    }

    private void tickWaterFishing() {
        if (!this.level().isClientSide) {
            this.catchingFishInWater();
        }
        double dip = this.getEntityData().get(DATA_BITING) ? -0.06D * Mth.sin((float) this.tickCount * 0.7F) : 0.0D;
        BlockPos pos = this.blockPosition();
        double surfaceY = this.level().getFluidState(pos).getHeight(this.level(), pos) + pos.getY();
        double targetY = surfaceY + dip;
        Vec3 velocity = this.getDeltaMovement();
        double dy = Mth.clamp((targetY - this.getY()) * 0.2D, -0.12D, 0.12D);
        this.setDeltaMovement(velocity.x * 0.9D, dy, velocity.z * 0.9D);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.updateRotation();
    }

    private void checkHit() {
        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult instanceof EntityHitResult entityHitResult) {
            this.onHitEntity(entityHitResult);
        }
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity entity) {
        return entity != this.getOwner() && !(entity instanceof FishingHook) && entity.isAlive() && entity.isPickable() && !entity.isSpectator();
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        Entity entity = entityHitResult.getEntity();
        this.hookedEntity = entity;
        this.getEntityData().set(DATA_HOOKED_ENTITY, entity.getId() + 1);
        this.nibble = 0;
        this.timeUntilHooked = 0;
        this.timeUntilLured = 0;
        this.getEntityData().set(DATA_BITING, false);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void followHookedEntity(Entity entity) {
        if (entity.isRemoved() || entity.level().dimension() != this.level().dimension()) {
            this.hookedEntity = null;
            this.getEntityData().set(DATA_HOOKED_ENTITY, 0);
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(entity.getX(), entity.getY(0.8D), entity.getZ());
        this.updateRotation();
    }

    private void onHookedEntityReeled() {
        if (this.level().isClientSide()) return;
        Player owner = this.getPlayerOwner();
        if (owner != null) {
            Vec3 ownerPos = owner.position();

            ServerLevel serverLevel = (ServerLevel) this.level();
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, ownerPos.x, ownerPos.y + 1.0, ownerPos.z, 50, 1, 1, 1, 0.1);
            serverLevel.playSound(null, owner.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);

            hookedEntity.setPos(ownerPos);
        }
        this.hookedEntity = null;
    }

    private boolean shouldStopFishing(Player player) {
        if (player.isRemoved() || !player.isAlive()) {
            return true;
        }
        boolean mainHand = player.getMainHandItem().canPerformAction(ItemAbilities.FISHING_ROD_CAST);
        boolean offHand = player.getOffhandItem().canPerformAction(ItemAbilities.FISHING_ROD_CAST);
        return (!mainHand && !offHand) || this.distanceToSqr(player) > 1024.0D;
    }

    private void catchingFishInEndSea() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int i = 1;
        if (this.nibble > 0) {
            this.nibble -= i;
            if (this.nibble <= 0) {
                this.getEntityData().set(DATA_BITING, false);
                this.timeUntilLured = 0;
            }
            return;
        }
        if (this.timeUntilHooked > 0) {
            this.timeUntilHooked -= i;
            if (this.timeUntilHooked <= 0) {
                this.nibble = Mth.nextInt(this.random, 20, 40);
                this.getEntityData().set(DATA_BITING, true);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_EYE_DEATH, this.getSoundSource(), 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
                Vec3 position = this.position();
                serverLevel.sendParticles(ParticleTypes.END_ROD, position.x, position.y, position.z, 8, 0, 0.0D, 0.0D, 0.02D);
            }
            return;
        }
        if (this.timeUntilLured > 0) {
            this.timeUntilLured -= i;
            if (this.timeUntilLured <= 0) {
                this.timeUntilHooked = Mth.nextInt(this.random, 20, 80);
            }
            return;
        }
        this.timeUntilLured = Mth.nextInt(this.random, 100, 600);
        this.timeUntilLured -= this.lureReduction * 100;
        if (this.timeUntilLured < 20) {
            this.timeUntilLured = 20;
        }
    }

    private void catchingFishInWater() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int i = 1;
        BlockPos above = this.blockPosition().above();
        if (this.random.nextFloat() < 0.25F && this.level().isRainingAt(above)) {
            i++;
        }
        if (this.random.nextFloat() < 0.5F && !this.level().canSeeSky(above)) {
            i--;
        }
        if (this.nibble > 0) {
            this.nibble -= i;
            if (this.nibble <= 0) {
                this.getEntityData().set(DATA_BITING, false);
                this.timeUntilLured = 0;
                this.timeUntilHooked = 0;
            }
            return;
        }
        if (this.timeUntilHooked > 0) {
            this.timeUntilHooked -= i;
            if (this.timeUntilHooked <= 0) {
                this.nibble = Mth.nextInt(this.random, 20, 40);
                this.getEntityData().set(DATA_BITING, true);
                this.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
                double y = this.getY() + 0.5D;
                int count = (int) (1.0F + this.getBbWidth() * 20.0F);
                serverLevel.sendParticles(ParticleTypes.BUBBLE, this.getX(), y, this.getZ(), count, this.getBbWidth(), 0.0D, this.getBbWidth(), 0.2F);
                serverLevel.sendParticles(ParticleTypes.FISHING, this.getX(), y, this.getZ(), count, this.getBbWidth(), 0.0D, this.getBbWidth(), 0.2F);
            }
            return;
        }
        if (this.timeUntilLured > 0) {
            this.timeUntilLured -= i;
            float chance = 0.15F;
            if (this.timeUntilLured < 20) {
                chance += (float) (20 - this.timeUntilLured) * 0.05F;
            } else if (this.timeUntilLured < 40) {
                chance += (float) (40 - this.timeUntilLured) * 0.02F;
            } else if (this.timeUntilLured < 60) {
                chance += (float) (60 - this.timeUntilLured) * 0.01F;
            }
            if (this.random.nextFloat() < chance) {
                float angle = Mth.nextFloat(this.random, 0.0F, 360.0F) * ((float) Math.PI / 180F);
                float distance = Mth.nextFloat(this.random, 25.0F, 60.0F);
                double x = this.getX() + (double) (Mth.sin(angle) * distance) * 0.1D;
                double y = (float) Mth.floor(this.getY()) + 1.0D;
                double z = this.getZ() + (double) (Mth.cos(angle) * distance) * 0.1D;
                if (this.level().getBlockState(BlockPos.containing(x, y - 1.0D, z)).is(Blocks.WATER)) {
                    serverLevel.sendParticles(ParticleTypes.SPLASH, x, y, z, 2 + this.random.nextInt(2), 0.1F, 0.0D, 0.1F, 0.0D);
                }
            }
            if (this.timeUntilLured <= 0) {
                this.timeUntilHooked = Mth.nextInt(this.random, 20, 80);
            }
            return;
        }
        this.timeUntilLured = Mth.nextInt(this.random, 100, 600);
        this.timeUntilLured -= this.lureReduction * 100;
        if (this.timeUntilLured < 20) {
            this.timeUntilLured = 20;
        }
    }

    @Override
    public int retrieve(@NotNull ItemStack stack) {
        Player player = this.getPlayerOwner();
        if (this.level().isClientSide || player == null || this.shouldStopFishing(player)) {
            return 0;
        }
        int damage = 0;
        if (this.hookedEntity != null) {
            this.onHookedEntityReeled();
            damage = 1;
        } else if (this.nibble > 0) {
            LootParams lootParams = new LootParams.Builder((ServerLevel) this.level())
                    .withParameter(LootContextParams.ORIGIN, this.position())
                    .withParameter(LootContextParams.TOOL, stack)
                    .withParameter(LootContextParams.THIS_ENTITY, this)
                    .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                    .withLuck((float) this.luckBonus + player.getLuck())
                    .create(LootContextParamSets.FISHING);
            boolean isInEndSea = this.getY() <= EndSea.actualY(this.level()) && EndSea.levelHasEndSea(this.level());

            ResourceKey<LootTable> lootTableResourceKey = EndSea.FISHING_LOOT_TABLE;
            if (isInEndSea) {
                if (ModList.get().isLoaded("kaleidoscope_end"))
                    lootTableResourceKey = EndSea.FISHING_LOOT_TABLE_WITH_KALEIDOSCOPE_END;
            } else lootTableResourceKey = BuiltInLootTables.FISHING;


            LootTable lootTable = ((ServerLevel) this.level()).getServer().reloadableRegistries().getLootTable(lootTableResourceKey);
            List<ItemStack> items = lootTable.getRandomItems(lootParams);
            ItemFishedEvent event = new ItemFishedEvent(items, this.onGround() ? 2 : 1, this);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                this.discard();
                return event.getRodDamage();
            }
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger((ServerPlayer) player, stack, this, items);
            for (ItemStack item : items) {
                ItemEntity itemEntity = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), item);
                ExperienceOrb experienceOrb = new ExperienceOrb(this.level(), this.getX(), this.getY(), this.getZ(), this.random.nextInt(6) + 1);
                Vec3 playerEyePos = player.getEyePosition(1);
                this.level().addFreshEntity(itemEntity);
                this.level().addFreshEntity(experienceOrb);
                itemEntity.setPos(playerEyePos);
                experienceOrb.setPos(playerEyePos);
                ServerLevel serverLevel = (ServerLevel) this.level();
                serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, playerEyePos.x, playerEyePos.y - 0.6, playerEyePos.z, 10, 0.3, 0.3, 0.3, 0.1);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
                if (item.is(ItemTags.FISHES)) {
                    player.awardStat(Stats.FISH_CAUGHT, 1);
                }
            }
            damage = 1;
        }
        if (this.onGround()) {
            damage = 2;
        }
        this.discard();
        return damage;
    }
}
