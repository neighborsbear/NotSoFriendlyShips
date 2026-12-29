package com.neighborsbear.notsofriendlyships.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** 물에 잠긴 해적의 이끼와 따개비, 어두운 물속에서 빛나는 눈 */
final class SeaLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation GROWTH = NotSoFriendlyShips.id("textures/entity/drowned_bones.png");
    private static final RenderType EYES = RenderType.eyes(NotSoFriendlyShips.id("textures/entity/drowned_eyes.png")), SKULL_EYES = RenderType.eyes(NotSoFriendlyShips.id("textures/entity/drowned_skull_eyes.png"));
    private final boolean bones;

    SeaLayer(RenderLayerParent<T, M> parent, boolean bones) {
        super(parent);
        this.bones = bones;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float limb, float amount, float partial, float age, float yaw, float pitch) {
        if (((Pirate) mob).climate() != Pirate.DROWNED || mob.isInvisible()) return;
        if (bones) getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GROWTH)), light, LivingEntityRenderer.getOverlayCoords(mob, 0));
        getParentModel().renderToBuffer(pose, buffers.getBuffer(bones ? SKULL_EYES : EYES), LightTexture.FULL_BLOCK, OverlayTexture.NO_OVERLAY);
    }
}
