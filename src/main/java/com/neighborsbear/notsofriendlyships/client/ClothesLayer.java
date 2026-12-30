package com.neighborsbear.notsofriendlyships.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** 두건과 줄무늬 옷, 선장의 외투와 삼각모 */
final class ClothesLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation HAT = NotSoFriendlyShips.id("textures/entity/captain_hat.png");
    private final HumanoidModel<T> clothes, loose;
    private final ModelPart hat;
    private final ResourceLocation[] textures = new ResourceLocation[4];
    private final boolean captain;

    ClothesLayer(RenderLayerParent<T, M> parent, EntityModelSet models, String name) {
        super(parent);
        clothes = new HumanoidModel<>(models.bakeLayer(ClientSetup.CLOTHES));
        loose = new HumanoidModel<>(models.bakeLayer(ClientSetup.LOOSE_CLOTHES));
        hat = models.bakeLayer(ClientSetup.HAT);
        captain = name.equals("captain");
        for (int i = 0; i < 4; i++) textures[i] = NotSoFriendlyShips.id("textures/entity/" + name + "_" + i + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float limb, float amount, float partial, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        // 갑판원은 저마다 다른 옷을, 포수와 선장은 바다의 기후에 맞는 옷을 입는다
        int kind = captain || !(mob instanceof com.neighborsbear.notsofriendlyships.crew.Deckhand) ? ((Pirate) mob).climate() : mob.getUUID().hashCode();
        boolean overSkin = mob instanceof com.neighborsbear.notsofriendlyships.crew.Deckhand && ((Pirate) mob).climate() == Pirate.DROWNED;
        coloredCutoutModelCopyLayerRender(getParentModel(), overSkin ? loose : clothes, textures[((Pirate) mob).climate() == Pirate.DROWNED ? 3 : Math.floorMod(kind, 3)], pose, buffers, light, mob, limb, amount, age, yaw, pitch, partial, -1);
        if (!captain) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        hat.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(HAT)), light, LivingEntityRenderer.getOverlayCoords(mob, 0));
        pose.popPose();
    }
}
