package dev.mushroomp.endseafishing.endsea;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.mushroomp.endseafishing.EndSeaFishingConfig;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.lwjgl.opengl.GL11;

public final class EntityShadowProxies {
    private static final int SEGMENTS = 12;
    private static final float TAU = (float) (Math.PI * 2.0);
    private static final double END_SEA_VISUAL_Y = -42D;
    private static final double MIN_PROXY_DEPTH = 0.5;
    private static final double MAX_PROXY_DEPTH = 127.0;

    private EntityShadowProxies() {
    }

    public static void render(ClientLevel level, AdvancedFbo fbo, Matrix4f pose, Matrix4f projection, Vector3d cameraPosition, Quaternionf rotation) {
        float scale = EndSeaFishingConfig.ENTITY_END_SEA_SHADOW_SCALE.get().floatValue();
        if (scale <= 0.5F) return;

        Minecraft minecraft = Minecraft.getInstance();
        Matrix4f previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ShaderInstance previousShader = RenderSystem.getShader();

        fbo.bind(true);
        RenderSystem.viewport(0, 0, fbo.getWidth(), fbo.getHeight());
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableScissor();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        RenderSystem.getModelViewStack().pushMatrix();
        RenderSystem.getModelViewStack().identity();
        RenderSystem.getModelViewStack().mul(new Matrix4f(pose).rotate(rotation));
        RenderSystem.applyModelViewMatrix();
        minecraft.gameRenderer.resetProjectionMatrix(projection);

        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        boolean hasVertices = false;

        if (scale >= 256F) {
            float seaY = (float) (END_SEA_VISUAL_Y - cameraPosition.y);
            float seaRadius = 256.0F;
            addSquare(builder, seaY, seaRadius, 1F);
            hasVertices = true;
        } else {

            for (Entity entity : level.entitiesForRendering()) {
                if (!entity.isAlive() || entity.isSpectator()) {
                    continue;
                }
                double dx = entity.getX() - cameraPosition.x;
                double dz = entity.getZ() - cameraPosition.z;
                double relativeY = entity.getY() + 0.02 - cameraPosition.y;
//            if (dx * dx + dz * dz > MAX_DISTANCE_SQR || relativeY > MAX_HEIGHT_ABOVE_SURFACE) {
//                continue;
//            }
                relativeY = Mth.clamp(relativeY, MIN_PROXY_DEPTH, MAX_PROXY_DEPTH);

                // 随下落，海视觉效果范围变大
                float h = (float) (entity.getY() - END_SEA_VISUAL_Y);
                float b = entity.getBbWidth();

                float hc = Mth.clamp(h, 0.0F, scale);

                float alpha = 1.0F - hc / scale;
                float radius = scale * b - (b - 0.12F) * hc;
                // 尽力了，deepseek也尽力了

                addDisc(builder, (float) dx, (float) relativeY, (float) dz, radius, alpha);
                hasVertices = true;
            }
        }
        if (hasVertices) {
            BufferUploader.drawWithShader(builder.buildOrThrow());
        } else {
            builder.build();
        }

        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        minecraft.gameRenderer.resetProjectionMatrix(previousProjection);
        if (previousShader != null) {
            RenderSystem.setShader(() -> previousShader);
        }
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        AdvancedFbo.unbind();
        RenderSystem.viewport(0, 0, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
    }

    private static void addDisc(BufferBuilder builder, float x, float y, float z, float radius, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = i * TAU / SEGMENTS;
            float a1 = (i + 1) * TAU / SEGMENTS;
            builder.addVertex(x, y, z).setColor(1.0F, 1.0F, 1.0F, alpha);
            builder.addVertex(x + Mth.cos(a0) * radius, y, z + Mth.sin(a0) * radius).setColor(1.0F, 1.0F, 1.0F, alpha);
            builder.addVertex(x + Mth.cos(a1) * radius, y, z + Mth.sin(a1) * radius).setColor(1.0F, 1.0F, 1.0F, alpha);
        }
    }

    private static void addSquare(BufferBuilder builder, float y, float r, float alpha) {
        float x0 = -r, x1 = r;
        float z0 = -r, z1 = r;
        builder.addVertex(x0, y, z0).setColor(1.0F, 1.0F, 1.0F, alpha);
        builder.addVertex(x0, y, z1).setColor(1.0F, 1.0F, 1.0F, alpha);
        builder.addVertex(x1, y, z1).setColor(1.0F, 1.0F, 1.0F, alpha);
        builder.addVertex(x0, y, z0).setColor(1.0F, 1.0F, 1.0F, alpha);
        builder.addVertex(x1, y, z1).setColor(1.0F, 1.0F, 1.0F, alpha);
        builder.addVertex(x1, y, z0).setColor(1.0F, 1.0F, 1.0F, alpha);
    }
}
