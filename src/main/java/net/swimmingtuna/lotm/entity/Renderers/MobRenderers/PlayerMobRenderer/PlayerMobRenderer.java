package net.swimmingtuna.lotm.entity.Renderers.MobRenderers.PlayerMobRenderer;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.swimmingtuna.lotm.entity.Mobs.PlayerMobEntity;
import net.swimmingtuna.lotm.util.PlayerMobs.TextureUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerMobRenderer extends HumanoidMobRenderer<PlayerMobEntity, PlayerModel<PlayerMobEntity>> {

    private final PlayerModel<PlayerMobEntity> steveModel;
    private final PlayerModel<PlayerMobEntity> alexModel;
    private final RenderLayer<PlayerMobEntity, PlayerModel<PlayerMobEntity>> steveArmorModel;
    private final RenderLayer<PlayerMobEntity, PlayerModel<PlayerMobEntity>> alexArmorModel;

    private static final Map<UUID, Boolean> skinLoadRequested = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> skinLoadFailed = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> lastProfileVersion = new ConcurrentHashMap<>();

    public enum ColorMode {
        NORMAL(1.0f, 1.0f, 1.0f),
        GRAY(0.5f, 0.5f, 0.5f),
        BLACK(0.2f, 0.2f, 0.2f),
        RED(1.0f, 0.3f, 0.3f),
        BLUE(0.3f, 0.5f, 1.0f),
        YELLOW(1.0f, 1.0f, 0.3f),
        PURPLE(0.8f, 0.3f, 1.0f),
        GREEN(0.3f, 1.0f, 0.3f);

        public final float red, green, blue;

        ColorMode(float red, float green, float blue) {
            this.red = red;
            this.green = green;
            this.blue = blue;
        }
    }

    private final int armorLayerIndex;

    public PlayerMobRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        steveModel = this.model;
        alexModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        steveArmorModel = new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager());
        alexArmorModel = new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)), new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)), context.getModelManager());

        var arrowLayer = new ArrowLayer<>(context, this);
        this.addLayer(arrowLayer);
        armorLayerIndex = layers.indexOf(arrowLayer);
        this.addLayer(new PlayerMobDeadmau5EarsLayer(this));
        this.addLayer(new PlayerMobCapeLayer(this));
        this.addLayer(new ColoredOverlayLayer(this));
    }

    @Override
    public void render(PlayerMobEntity entity, float entityYaw, float partialTicks, PoseStack matrixStack, MultiBufferSource buffer, int packedLight) {
        checkAndLoadSkin(entity);
        boolean slim = TextureUtils.getPlayerSkinType(entity.getProfile()) == TextureUtils.SkinType.SLIM;
        model = slim ? alexModel: steveModel;
        layers.remove(steveArmorModel);
        layers.remove(alexArmorModel);
        layers.add(armorLayerIndex, slim ? alexArmorModel: steveArmorModel);

        model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        model.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        ItemStack stack = entity.getMainHandItem();
        if (!stack.isEmpty()) {
            if (stack.getItem() instanceof CrossbowItem) {
                if (entity.isChargingCrossbow())
                    setHandPose(entity, HumanoidModel.ArmPose.CROSSBOW_CHARGE);
                else
                    setHandPose(entity, HumanoidModel.ArmPose.CROSSBOW_HOLD);
            } else if (stack.getItem() instanceof BowItem && entity.isAggressive())
                setHandPose(entity, HumanoidModel.ArmPose.BOW_AND_ARROW);
            else {
                setHandPose(entity, HumanoidModel.ArmPose.ITEM);
            }
        }

        super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    private void checkAndLoadSkin(PlayerMobEntity entity) {
        GameProfile profile = entity.getProfile();
        if (profile == null || profile.getId() == null || profile.getName() == null || profile.getName().isEmpty()) {
            return;
        }
        UUID entityId = entity.getUUID();
        if (skinLoadFailed.getOrDefault(entityId, false)) {
            return;
        }
        if (skinLoadRequested.getOrDefault(entityId, false)) {
            return;
        }
        skinLoadRequested.put(entityId, true);
        UUID offlineUUID = UUID.nameUUIDFromBytes(("OfflinePlayer:" + profile.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (profile.getId().equals(offlineUUID)) {
            skinLoadFailed.put(entityId, true);
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        try {
            mc.getSkinManager().registerSkins(profile, (type, location, profileTexture) -> {
                if (type == com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN) {
                    skinLoadFailed.remove(entityId);
                }
            }, true);
        } catch (Exception e) {
            skinLoadFailed.put(entityId, true);
        }
    }

    private void setHandPose(PlayerMobEntity entity, HumanoidModel.ArmPose pose) {
        if (entity.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = pose;
        } else {
            model.leftArmPose = pose;
        }
    }

    public ColorMode getColorModeFromEntity(PlayerMobEntity entity) {
        try {
            return ColorMode.valueOf(entity.getColorMode().toUpperCase());
        } catch (Exception e) {
            return ColorMode.NORMAL;
        }
    }

    private static class ColoredOverlayLayer extends RenderLayer<PlayerMobEntity, PlayerModel<PlayerMobEntity>> {
        private final PlayerMobRenderer renderer;

        public ColoredOverlayLayer(PlayerMobRenderer renderer) {
            super(renderer);
            this.renderer = renderer;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, PlayerMobEntity entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            ColorMode colorMode = renderer.getColorModeFromEntity(entity);
            if (colorMode != ColorMode.NORMAL) {
                ResourceLocation texture = renderer.getTextureLocation(entity);
                RenderType renderType = RenderType.entityTranslucent(texture);
                VertexConsumer vertexConsumer = buffer.getBuffer(renderType);
                getParentModel().renderToBuffer(poseStack, vertexConsumer, packedLight,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                        colorMode.red, colorMode.green, colorMode.blue, 0.3f);
            }
        }
    }

    @Override
    protected void scale(PlayerMobEntity entity, PoseStack matrix, float partialTickTime) {
        matrix.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerMobEntity entity) {
        return TextureUtils.getPlayerSkin(entity);
    }
}