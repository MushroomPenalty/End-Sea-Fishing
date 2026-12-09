package dev.mushroomp.endseafishing.content;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

public class EnderFishingHookRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath("end_sea_fishing", "textures/entity/ender_fishing_hook.png");
    private static final RenderType RENDER_TYPE = RenderType.entityCutout(TEXTURE_LOCATION);
    private final Function<T, ? extends LivingEntity> ownerGetter;

    public EnderFishingHookRenderer(EntityRendererProvider.Context context, Function<T, ? extends LivingEntity> ownerGetter) {
        super(context);
        this.ownerGetter = ownerGetter;
    }

    @Override
    public void render(@NotNull T entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        LivingEntity owner = this.ownerGetter.apply(entity);
        if (owner == null) {
            return;
        }

        poseStack.pushPose();
        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vertexConsumer = buffer.getBuffer(RENDER_TYPE);
        vertex(vertexConsumer, pose, packedLight, 0.0F, 0, 0, 1);
        vertex(vertexConsumer, pose, packedLight, 1.0F, 0, 1, 1);
        vertex(vertexConsumer, pose, packedLight, 1.0F, 1, 1, 0);
        vertex(vertexConsumer, pose, packedLight, 0.0F, 1, 0, 0);
        poseStack.popPose();

        float swing = owner.getAttackAnim(partialTicks);
        float swingSqrt = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
        Vec3 handPos = this.getHandPos(owner, swingSqrt, partialTicks);
        Vec3 hookPos = entity.getPosition(partialTicks).add(0.0D, 0.25D, 0.0D);
        float x = (float) (handPos.x - hookPos.x);
        float y = (float) (handPos.y - hookPos.y);
        float z = (float) (handPos.z - hookPos.z);

        VertexConsumer lineConsumer = buffer.getBuffer(RenderType.lineStrip());
        PoseStack.Pose linePose = poseStack.last();
        for (int i = 0; i <= 16; ++i) {
            stringVertex(x, y, z, lineConsumer, linePose, fraction(i, 16), fraction(i + 1, 16));
        }

        poseStack.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull T entity) {
        return TEXTURE_LOCATION;
    }

    private Vec3 getHandPos(LivingEntity owner, float swing, float partialTick) {
        int side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        ItemStack stack = owner.getMainHandItem();
        if (!stack.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
            side = -side;
        }

        if (owner instanceof Player player && this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && player == Minecraft.getInstance().player) {
            double fovScale = 960.0F / (double) this.entityRenderDispatcher.options.fov().get();
            Vec3 offset = this.entityRenderDispatcher.camera.getNearPlane()
                    .getPointOnPlane((float) side * 0.525F, -0.1F)
                    .scale(fovScale)
                    .yRot(swing * 0.5F)
                    .xRot(-swing * 0.7F);
            return player.getEyePosition(partialTick).add(offset);
        }

        float bodyRot = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * ((float) Math.PI / 180.0F);
        double sin = Mth.sin(bodyRot);
        double cos = Mth.cos(bodyRot);
        float scale = owner.getScale();
        double lateral = (double) side * 0.35D * (double) scale;
        double forward = 0.8D * (double) scale;
        float crouch = owner instanceof Player player && player.isCrouching() ? -0.1875F : 0.0F;
        return owner.getEyePosition(partialTick).add(-cos * lateral - sin * forward, (double) crouch - 0.45D * (double) scale, -sin * lateral + cos * forward);
    }

    private static float fraction(int numerator, int denominator) {
        return (float) numerator / (float) denominator;
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int packedLight, float x, int y, int u, int v) {
        consumer.addVertex(pose, x - 0.5F, (float) y - 0.5F, 0.0F)
                .setColor(-1)
                .setUv((float) u, (float) v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static void stringVertex(float x, float y, float z, VertexConsumer consumer, PoseStack.Pose pose, float stringFraction, float nextStringFraction) {
        float f = x * stringFraction;
        float f1 = y * (stringFraction * stringFraction + stringFraction) * 0.5F + 0.25F;
        float f2 = z * stringFraction;
        float f3 = x * nextStringFraction - f;
        float f4 = y * (nextStringFraction * nextStringFraction + nextStringFraction) * 0.5F + 0.25F - f1;
        float f5 = z * nextStringFraction - f2;
        float f6 = Mth.sqrt(f3 * f3 + f4 * f4 + f5 * f5);
        f3 /= f6;
        f4 /= f6;
        f5 /= f6;
        consumer.addVertex(pose, f, f1, f2).setColor(-16777216).setNormal(pose, f3, f4, f5);
    }
}
