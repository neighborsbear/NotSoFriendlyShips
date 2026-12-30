package com.neighborsbear.notsofriendlyships.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** 바닐라 드라운드의 겉살. 이것이 없으면 속살만 보인다. */
final class DrownedSkinLayer extends RenderLayer<Zombie, ZombieModel<Zombie>> {
    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer.png");
    private final DrownedModel<Zombie> model;

    DrownedSkinLayer(RenderLayerParent<Zombie, ZombieModel<Zombie>> parent, EntityModelSet models) {
        super(parent);
        model = new DrownedModel<>(models.bakeLayer(ModelLayers.DROWNED_OUTER_LAYER));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Zombie mob, float limb, float amount, float partial, float age, float yaw, float pitch) {
        if (((Pirate) mob).climate() == Pirate.DROWNED) coloredCutoutModelCopyLayerRender(getParentModel(), model, SKIN, pose, buffers, light, mob, limb, amount, age, yaw, pitch, partial, -1);
    }
}
