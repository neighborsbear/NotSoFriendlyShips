package com.neighborsbear.notsofriendlyships.client;

import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.neighborsbear.notsofriendlyships.crew.BoneDart;
import com.neighborsbear.notsofriendlyships.crew.Captain;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** 몸은 바닐라 좀비와 스켈레톤 그대로 그리고, 그 위에 옷만 입힌다. 리소스팩이 바꾼 몸도 그대로 따라간다. */
@Mod(value = NotSoFriendlyShips.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    static final ModelLayerLocation CLOTHES = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "clothes");
    static final ModelLayerLocation HAT = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "hat");
    private static final String[] ZOMBIES = {"zombie/zombie", "zombie/zombie", "zombie/husk", "zombie/drowned"}, SKELETONS = {"skeleton/skeleton", "skeleton/stray", "skeleton/bogged", "skeleton/stray"};

    public ClientSetup(IEventBus bus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(CLOTHES, () -> LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.28F), 0), 64, 32));
            event.registerLayerDefinition(HAT, ClientSetup::hat);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Content.DECKHAND.get(), Deckhands::new);
            event.registerEntityRenderer(Content.BONE_DART.get(), Darts::new);
            event.registerEntityRenderer(Content.GUNNER.get(), context -> new Bones<>(context, "gunner"));
            event.registerEntityRenderer(Content.CAPTAIN.get(), context -> new Bones<Captain>(context, "captain"));
        });
    }

    /** 챙이 세 방향으로 접힌 모자 */
    private static LayerDefinition hat() {
        MeshDefinition mesh = new MeshDefinition();
        var hat = mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -11.0F, -4.5F, 9, 3, 9)
                .texOffs(0, 12).addBox(-6.0F, -8.5F, -5.5F, 12, 1, 11), PartPose.ZERO);
        hat.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 12).addBox(-0.5F, -4, -6.5F, 1, 4, 13), PartPose.offsetAndRotation(5.5F, -7.6F, -0.5F, 0, -0.42F, 0.15F));
        hat.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 12).addBox(-0.5F, -4, -6.5F, 1, 4, 13), PartPose.offsetAndRotation(-5.5F, -7.6F, -0.5F, 0, 0.42F, -0.15F));
        hat.addOrReplaceChild("back", CubeListBuilder.create().texOffs(0, 24).addBox(-7.0F, -4, -0.5F, 14, 4, 1), PartPose.offsetAndRotation(0, -7.6F, 5.4F, -0.15F, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** 헤엄칠 때 몸을 눕힌다 */
    private static void swim(LivingEntity mob, PoseStack pose, float partial, float scale) {
        float amount = mob.getSwimAmount(partial);
        if (amount > 0) pose.rotateAround(Axis.XP.rotationDegrees(Mth.lerp(amount, 0, -65 - mob.getViewXRot(partial) * 0.5F)), 0, mob.getBbHeight() / 2 / scale, 0);
    }

    private static final class Darts extends ArrowRenderer<BoneDart> {
        Darts(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(BoneDart dart) {
            return ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
        }
    }

    private static ResourceLocation body(String[] names, int climate) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + names[Math.floorMod(climate, names.length)] + ".png");
    }

    private static final class Deckhands extends ZombieRenderer {
        Deckhands(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new SeaLayer<>(this, false));
            addLayer(new ClothesLayer<>(this, context.getModelSet(), "deckhand"));
        }

        @Override
        protected void setupRotations(Zombie mob, PoseStack pose, float bob, float yaw, float partial, float scale) {
            super.setupRotations(mob, pose, bob, yaw, partial, scale);
            swim(mob, pose, partial, scale);
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie mob) {
            return body(ZOMBIES, ((Pirate) mob).climate());
        }
    }

    private static final class Bones<T extends AbstractSkeleton & Pirate> extends SkeletonRenderer<T> {
        Bones(EntityRendererProvider.Context context, String clothes) {
            super(context, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR, ModelLayers.SKELETON_OUTER_ARMOR);
            addLayer(new SeaLayer<>(this, true));
            addLayer(new ClothesLayer<>(this, context.getModelSet(), clothes));
        }

        @Override
        protected void setupRotations(T mob, PoseStack pose, float bob, float yaw, float partial, float scale) {
            super.setupRotations(mob, pose, bob, yaw, partial, scale);
            swim(mob, pose, partial, scale);
        }

        @Override
        public ResourceLocation getTextureLocation(T mob) {
            return body(SKELETONS, mob.climate());
        }
    }
}
