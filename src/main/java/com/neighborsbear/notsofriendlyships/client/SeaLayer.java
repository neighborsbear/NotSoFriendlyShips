package com.neighborsbear.notsofriendlyships.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.crew.Foundered;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** 물에 잠긴 스켈레톤의 이끼와 따개비, 등이나 머리에 붙은 조개껍데기, 어두운 물속에서 빛나는 눈 */
final class SeaLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation GROWTH = NotSoFriendlyShips.id("textures/entity/drowned_bones.png");
    private static final ResourceLocation OUTER_GROWTH = NotSoFriendlyShips.id("textures/entity/foundered_growth.png");
    private static final ResourceLocation SHELL_TEXTURE = NotSoFriendlyShips.id("textures/entity/nautilus_growth.png");
    private static final RenderType EYES = RenderType.eyes(NotSoFriendlyShips.id("textures/entity/drowned_skull_eyes.png"));
    private final HumanoidModel<T> outer;
    private final ModelPart shell;

    SeaLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        outer = new HumanoidModel<>(models.bakeLayer(ClientSetup.GROWTH));
        shell = models.bakeLayer(ClientSetup.SHELL);
    }

    /** 물에 잠긴 선원인지. 파운더드이거나, 기후가 물에 잠긴 해적이면 그렇다. */
    static boolean drowned(LivingEntity mob) {
        return mob instanceof Foundered || mob instanceof Pirate pirate && pirate.climate() == Pirate.DROWNED;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float limb, float amount, float partial, float age, float yaw, float pitch) {
        if (!drowned(mob) || mob.isInvisible()) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GROWTH)), light, overlay);
        // 겉으로 한 겹 더 자란 이끼. 자세는 앞에서 그린 몸을 그대로 따른다
        getParentModel().copyPropertiesTo(outer);
        outer.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(OUTER_GROWTH)), light, overlay);
        pose.pushPose();
        if (mob instanceof Foundered) {
            getParentModel().head.translateAndRotate(pose);
            shell.getChild("head").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SHELL_TEXTURE)), light, overlay);
        } else {
            getParentModel().body.translateAndRotate(pose);
            shell.getChild("body").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SHELL_TEXTURE)), light, overlay);
        }
        pose.popPose();
        getParentModel().renderToBuffer(pose, buffers.getBuffer(EYES), LightTexture.FULL_BLOCK, OverlayTexture.NO_OVERLAY);
    }
}
