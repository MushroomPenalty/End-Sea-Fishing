package dev.mushroomp.endseafishing.endsea;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber
public class PlacingBoatOnEndSea {
    @SubscribeEvent
    public static void placingBoatOnEndSea(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        Level level = serverPlayer.level();
        ServerLevel serverLevel = (ServerLevel) level;

        Vec3 playerEyePos = player.getEyePosition(1.0F);
        Vec3 direction = player.getViewVector(1.0F);
        double range = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        Vec3 end = playerEyePos.add(direction.scale(range));

        if (player.pick(range, 1.0f, true) instanceof BlockHitResult blockHitResult) {
            BlockPos pos = blockHitResult.getBlockPos();
            if(!player.level().getBlockState(pos).isAir()) return;
        }

        ItemStack itemStack = event.getItemStack();
        Item item = itemStack.getItem();
        if (!(item instanceof BoatItem boatItem)) return;

        double endSeaY = EndSea.visualY(serverLevel);
        boolean isUsedOnEndSea = EndSea.levelHasEndSea(serverLevel) && end.y < endSeaY;
        if (!isUsedOnEndSea) return;

        Vec3 v = end.subtract(playerEyePos).scale((endSeaY - playerEyePos.y) / (end.y - playerEyePos.y));
        Vec3 usedOnPos = playerEyePos.add(v);

        Boat boat = (itemStack.is(ItemTags.CHEST_BOATS) ? new ChestBoat(serverLevel, usedOnPos.x, usedOnPos.y, usedOnPos.z) : new Boat(serverLevel, usedOnPos.x, usedOnPos.y, usedOnPos.z));
        EntityType.createDefaultStackConfig(serverLevel, itemStack, player).accept(boat);
        boat.setVariant(boatItem.type);
        boat.setYRot(player.getYRot());
        if (!level.noCollision(boat, boat.getBoundingBox())) return;
        player.swing(event.getHand(), true);
        serverLevel.addFreshEntity(boat);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, usedOnPos);
        itemStack.consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(boatItem));
    }
}