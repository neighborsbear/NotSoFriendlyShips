package com.neighborsbear.notsofriendlyships.client;

import com.neighborsbear.notsofriendlyships.Content;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.neighborsbear.notsofriendlyships.crew.BoneDart;
import com.neighborsbear.notsofriendlyships.crew.Captain;
import com.neighborsbear.notsofriendlyships.crew.Pirate;
import com.neighborsbear.notsofriendlyships.crew.FathomBow;
import com.neighborsbear.notsofriendlyships.crew.Foundered;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** 몸은 바닐라 좀비와 스켈레톤 그대로 그리고, 그 위에 옷만 입힌다. 리소스팩이 바꾼 몸도 그대로 따라간다. */
@Mod(value = NotSoFriendlyShips.ID, dist = Dist.CLIENT)
public final class ClientSetup {
    static final ModelLayerLocation CLOTHES = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "clothes");
    static final ModelLayerLocation HAT = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "hat");
    /** 물에 잠긴 갑판원은 바닐라 드라운드의 겉살 위에 입으므로 조금 더 크다 */
    static final ModelLayerLocation LOOSE_CLOTHES = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "loose_clothes");
    /** 물에 잠긴 선원의 겉에 덧붙는 이끼. 팔과 다리만 있다. */
    static final ModelLayerLocation GROWTH = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "growth");
    /** 등이나 머리에 붙는 조개껍데기 */
    static final ModelLayerLocation SHELL = new ModelLayerLocation(NotSoFriendlyShips.id("pirate"), "shell");
    private static final String[] ZOMBIES = {"zombie/zombie", "zombie/zombie", "zombie/husk", "zombie/drowned"}, SKELETONS = {"skeleton/skeleton", "skeleton/stray", "skeleton/bogged", "skeleton/stray"};

    public ClientSetup(IEventBus bus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        // 심해활은 바닐라 활과 같은 자세와 당김 그림을 쓴다
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(Content.FATHOM_BOW.get(), ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) -> {
                if (entity == null) return 0.0F;
                return entity.getUseItem() != stack ? 0.0F : (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
            });
            ItemProperties.register(Content.FATHOM_BOW.get(), ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        }));
        // 바닐라는 활을 당기면 시야가 좁아지는데, 그 검사가 활만 본다
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent event) -> {
            Player player = event.getPlayer();
            if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof FathomBow)) return;
            float f1 = Math.min((float) player.getTicksUsingItem() / 20.0F, 1.0F);
            event.setNewFovModifier(event.getNewFovModifier() * (1.0F - f1 * f1 * 0.15F));
        });
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(CLOTHES, () -> LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.28F), 0), 64, 32));
            event.registerLayerDefinition(LOOSE_CLOTHES, () -> LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.5F), 0), 64, 32));
            event.registerLayerDefinition(HAT, ClientSetup::hat);
            event.registerLayerDefinition(GROWTH, ClientSetup::growth);
            event.registerLayerDefinition(SHELL, ClientSetup::shell);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Content.DECKHAND.get(), Deckhands::new);
            event.registerEntityRenderer(Content.BONE_DART.get(), Darts::new);
            event.registerEntityRenderer(Content.GUNNER.get(), context -> new Bones<>(context, "gunner"));
            event.registerEntityRenderer(Content.CAPTAIN.get(), context -> new Bones<Captain>(context, "captain"));
            event.registerEntityRenderer(Content.FOUNDERED.get(), FounderedBones::new);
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

    /** 팔과 다리에만 얇은 이끼를 한 겹 더한다 */
    private static LayerDefinition growth() {
        CubeDeformation deform = new CubeDeformation(0.25F);
        MeshDefinition mesh = HumanoidModel.createMesh(deform, 0);
        mesh.getRoot().addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-1, -2, -1, 2, 12, 2, deform), PartPose.offset(-5, 2, 0));
        mesh.getRoot().addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1, -2, -1, 2, 12, 2, deform), PartPose.offset(5, 2, 0));
        mesh.getRoot().addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-1, 0, -1, 2, 12, 2, deform), PartPose.offset(-2, 12, 0));
        mesh.getRoot().addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1, 0, -1, 2, 12, 2, deform), PartPose.offset(2, 12, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** 등과 머리에 붙은 앵무조개 껍데기 */
    private static LayerDefinition shell() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -2, -1, 6, 4, 2).texOffs(0, 8).addBox(-2, -3, -1, 4, 6, 2), PartPose.offsetAndRotation(4.6F, -6.2F, -0.8F, 0, -1.1F, 0));
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -2, -1, 6, 4, 2).texOffs(0, 8).addBox(-2, -3, -1, 4, 6, 2), PartPose.offsetAndRotation(1.0F, 3.6F, 3.1F, 0, 0, 0.25F));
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
        private final ZombieModel<Zombie> dry, drowned;

        Deckhands(EntityRendererProvider.Context context) {
            super(context);
            dry = model;
            drowned = new DrownedModel<>(context.bakeLayer(ModelLayers.DROWNED));
            addLayer(new DrownedSkinLayer(this, context.getModelSet()));
            addLayer(new ClothesLayer<>(this, context.getModelSet(), "deckhand"));
        }

        /** 물에 잠긴 갑판원은 바닐라 드라운드의 몸을 쓴다 */
        @Override
        public void render(Zombie mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            model = ((Pirate) mob).climate() == Pirate.DROWNED ? drowned : dry;
            super.render(mob, yaw, partial, pose, buffers, light);
        }

        /** 바닐라 드라운드와 같은 헤엄 자세 */
        @Override
        protected void setupRotations(Zombie mob, PoseStack pose, float bob, float yaw, float partial, float scale) {
            super.setupRotations(mob, pose, bob, yaw, partial, scale);
            float amount = mob.getSwimAmount(partial);
            if (amount > 0) pose.rotateAround(Axis.XP.rotationDegrees(Mth.lerp(amount, 0, -10 - mob.getXRot())), 0, mob.getBbHeight() / 2 / scale, 0);
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie mob) {
            return body(ZOMBIES, ((Pirate) mob).climate());
        }
    }

    /** 바다 밑에서 올라온 스켈레톤. 스트레이처럼 그리고 이끼와 껍데기를 붙인다. */
    private static final class FounderedBones extends SkeletonRenderer<Foundered> {
        FounderedBones(EntityRendererProvider.Context context) {
            super(context, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR, ModelLayers.SKELETON_OUTER_ARMOR);
            addLayer(new SeaLayer<>(this, context.getModelSet()));
        }

        @Override
        protected void setupRotations(Foundered mob, PoseStack pose, float bob, float yaw, float partial, float scale) {
            super.setupRotations(mob, pose, bob, yaw, partial, scale);
            swim(mob, pose, partial, scale);
        }

        @Override
        public ResourceLocation getTextureLocation(Foundered mob) {
            return ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray.png");
        }
    }

    private static final class Bones<T extends AbstractSkeleton & Pirate> extends SkeletonRenderer<T> {
        Bones(EntityRendererProvider.Context context, String clothes) {
            super(context, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR, ModelLayers.SKELETON_OUTER_ARMOR);
            addLayer(new SeaLayer<>(this, context.getModelSet()));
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
