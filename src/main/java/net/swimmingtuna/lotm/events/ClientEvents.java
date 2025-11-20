package net.swimmingtuna.lotm.events;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.attributes.ModAttributes;
import net.swimmingtuna.lotm.attributes.NightVisionLightHandler;
import net.swimmingtuna.lotm.client.*;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.DimensionalSight;
import net.swimmingtuna.lotm.item.SealedArtifacts.DeathKnell;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.DimensionalSightSealC2S;
import net.swimmingtuna.lotm.util.ClientData.ClientGrayscaleData;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;
import net.swimmingtuna.lotm.util.ClientData.ClientShouldntRenderInvisibilityData;
import net.swimmingtuna.lotm.util.SpiritWorld.SpiritWorldHandler;
import net.swimmingtuna.lotm.util.effect.ModEffects;
import net.swimmingtuna.lotm.world.worldgen.dimension.DimensionInit;

import static net.swimmingtuna.lotm.util.ClientUtil.renderGrayscaleUsingGUI;


@Mod.EventBusSubscriber(modid = LOTM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {
    public static ShaderInstance VOID_SHADER;
    private static long lastRightClickTime = 0;
    private static final long COOLDOWN_MS = 250;

    /*
    @SubscribeEvent
    public static void onPlayerRender(RenderPlayerEvent.Pre event) {
        if (ClientShouldntRenderTransformData.getInstance().isTransformed()) {
            Mob mob = ClientShouldntRenderTransformData.getInstance().getCachedMob();
            event.setCanceled(true);
            Player player = event.getEntity();
            float partialTick = event.getPartialTick();
            double x = player.xo + (player.getX() - player.xo) * partialTick;
            double y = player.yo + (player.getY() - player.yo) * partialTick;
            double z = player.zo + (player.getZ() - player.zo) * partialTick;
            float yRot = lerpAngle(partialTick, player.yRotO, player.getYRot());
            float xRot = lerpAngle(partialTick, player.xRotO, player.getXRot());
            mob.setPos(x, y, z);
            mob.setYRot(yRot);
            mob.setXRot(xRot);
            mob.yHeadRot = player.yHeadRot;
            mob.yBodyRot = player.yBodyRot;

            EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            dispatcher.render(mob, 0, 0, 0, 0, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        }
    }

     */


    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        // Decrement the timer and render overlay before GUI rendering
        if (ClientGrayscaleData.isActive()) {
            renderGrayscaleUsingGUI(event.getGuiGraphics());
        }
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onMouseInput(InputEvent.MouseButton event) {
        if (event.getButton() == 1 && event.getAction() == 1) {
            handleRightClick();
        }
    }

    private static void handleRightClick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastRightClickTime < COOLDOWN_MS) {
            return;
        }
        lastRightClickTime = currentTime;
        Player player = mc.player;
        if (ClientSequenceData.getCurrentSequence() <= 3) {
            ItemStack mainHand = player.getMainHandItem();
            ItemStack offHand = player.getOffhandItem();
            if (mainHand.getItem() instanceof DimensionalSight || offHand.getItem() instanceof DimensionalSight) {
                LOTMNetworkHandler.sendToServer(new DimensionalSightSealC2S());
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderGuiOverlayEvent.Post e) {
        int[] lerp_colors = {0x66BB66, 0x6699CC, 0xCC7777};
        final double SEG = 6.0;    // segment transition
        final float AL = 0.0009f;  // opacity

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(DimensionInit.SPIRIT_WORLD_LEVEL_KEY)) return;

        GuiGraphics g = e.getGuiGraphics();
        double t = (mc.level.getGameTime() + mc.getFrameTime()) / 20.0;

        double c = (t % (SEG * lerp_colors.length)) / SEG;
        int i = (int) Math.floor(c) % lerp_colors.length;
        float f = (float) (c - Math.floor(c));

        int col = lerp(lerp_colors[i], lerp_colors[(i + 1) % lerp_colors.length], f);

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        int argb = ((int) (AL * 255) << 24) | (col & 0xFFFFFF);

        g.fill(0, 0, w, h, argb);
    }


    private static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return (r << 16) | (g << 8) | bl;
    }


    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderWorld(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (mc.player.getAttribute(ModAttributes.NIGHT_VISION.get()) != null) {
            float boost = (float) mc.player.getAttributeValue(ModAttributes.NIGHT_VISION.get());
            if (boost == 1.0) return;
            //NightVisionLightHandler.getLigthLevelInFov(mc.level, mc.player);
            if (mc.level.getRawBrightness(mc.player.blockPosition(), 0) > 6 && NightVisionLightHandler.checkDay(mc.level)) {
                return;
            }
            if (mc.level.getBrightness(LightLayer.BLOCK, mc.player.blockPosition()) != 0) {
                return;
            }
            //float lightFactor = 1.0F -  / 15.0F;
            //float boost = 1.0F + (rawBoost - 1.0F) * lightFactor;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(boost, boost, boost, 1.0F);
            RenderSystem.disableBlend();
        }
    }


    private static float lerpAngle(float partialTick, float prev, float current) {
        return prev + (current - prev) * partialTick;
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("flash_overlay", FlashOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "spirituality_overlay", SpiritualityBarOverlay.INSTANCE);
        event.registerAboveAll("worm_of_star_overlay", WormOfStarOverlay.INSTANCE);
        event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(), "anger_overlay", AngerOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "lotm_health_overlay", HealthBarOverlay.INSTANCE);
        event.registerAboveAll("ability_overlay", AbilityOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "monster_perception_overlay", LuckPerceptionOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "monster_prophecy_overlay", LuckProphesizingOverlay.INSTANCE);
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onRenderGameOverlay(RenderGuiOverlayEvent.Pre event) {
        if (event.isCancelable() && event.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type()) {
            event.setCanceled(true);
            getGui().leftHeight += 15;
        }
    }

    public static ForgeGui getGui() {
        return (ForgeGui) Minecraft.getInstance().gui;
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void zoomEvent(ViewportEvent.ComputeFov event) {
        Player player = event.getRenderer().getMinecraft().player;
        if (player != null && player.getMainHandItem().getItem() instanceof DeathKnell && player.isShiftKeyDown()) {
            event.setFOV(event.getFOV() * (1 - 0.5f));
        }
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onPlaySound(PlaySoundEvent event) {
        Player player = Minecraft.getInstance().player;
        if (event.isCancelable()) {
            if (player != null && player.hasEffect(ModEffects.DEAFNESS.get())) {
                event.setCanceled(true);
            }
            if (event.getSound() instanceof EntityBoundSoundInstance entityBoundSoundInstance) {
                Entity entity = entityBoundSoundInstance.entity;
                if (entity != null) {
                    if (ClientShouldntRenderInvisibilityData.getShouldntRender(entity.getUUID())) {
                        event.setCanceled(true);
                    }
                }
            }
        }
    }


    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void livingRender(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Player player = Minecraft.getInstance().player;
        if (player != null && !SpiritWorldHandler.bothInSameWorld(entity, player)) {
            event.setCanceled(true);
            if (event.getRenderer().shadowRadius == 1.0f) {
                event.getRenderer().shadowRadius = 0.0f;
            }
        }
        if (ClientShouldntRenderInvisibilityData.getShouldntRender(entity.getUUID())) {
            event.setCanceled(true);
            event.getRenderer().shadowRadius = 0.0f;
        }
    }

}