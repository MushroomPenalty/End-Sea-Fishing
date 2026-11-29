package dev.mushroomp.endseafishing.mixin.endsea;

import dev.mushroomp.endseafishing.endsea.EntityShadowProxies;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.simulated_team.simulated.content.end_sea.EndSeaShadowRenderer;
import dev.simulated_team.simulated.util.SimpleSubLevelGroupRenderer;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

@Mixin(EndSeaShadowRenderer.class)
public abstract class EndSeaShadowRendererMixin {
    @Redirect(method = "renderShadowMap", at = @At(value = "INVOKE", target = "Ldev/simulated_team/simulated/util/SimpleSubLevelGroupRenderer;renderGroup(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/Collection;Lfoundry/veil/api/client/render/framebuffer/AdvancedFbo;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Vector3d;Lorg/joml/Quaternionf;FZ)V"))
    private static void endseafishing$renderEntityProxies(ClientLevel level, Collection<ClientSubLevel> subLevels, AdvancedFbo fbo, Matrix4f pose, Matrix4f projection, Vector3d cameraPosition, Quaternionf rotation, float nearPlane, boolean flag) {
        SimpleSubLevelGroupRenderer.renderGroup(level, subLevels, fbo, pose, projection, cameraPosition, rotation, nearPlane, flag);
        EntityShadowProxies.render(level, fbo, pose, projection, cameraPosition, rotation);
    }
}
