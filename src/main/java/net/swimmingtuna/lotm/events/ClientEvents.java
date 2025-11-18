package net.swimmingtuna.lotm.events;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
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
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.attributes.ModAttributes;
import net.swimmingtuna.lotm.attributes.NightVisionLightHandler;
import net.swimmingtuna.lotm.client.*;
import net.swimmingtuna.lotm.client.render.AntiDivinationBubbleRenderer;
import net.swimmingtuna.lotm.client.render.DivinationPathWorldRenderer;
import net.swimmingtuna.lotm.item.BeyonderAbilities.Apprentice.DimensionalSight;
import net.swimmingtuna.lotm.item.SealedArtifacts.DeathKnell;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.DimensionalSightSealC2S;
import net.swimmingtuna.lotm.util.ClientData.ClientGrayscaleData;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;
import net.swimmingtuna.lotm.util.ClientData.ClientShouldntRenderInvisibilityData;
import net.swimmingtuna.lotm.util.SpiritWorld.SpiritWorldHandler;
import net.swimmingtuna.lotm.util.effect.ModEffects;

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


    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderWorld(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        DivinationPathWorldRenderer.debugEventHook(event);
        if (mc.player.getAttribute(ModAttributes.NIGHT_VISION.get()) != null) {
            float boost = (float) mc.player.getAttributeValue(ModAttributes.NIGHT_VISION.get());
            if (boost != 1.0f) {
                boolean tooBrightDaytime = mc.level.getRawBrightness(mc.player.blockPosition(), 0) > 6 && NightVisionLightHandler.checkDay(mc.level);
                boolean hasArtificialLight = mc.level.getBrightness(LightLayer.BLOCK, mc.player.blockPosition()) != 0;
                if (!tooBrightDaytime && !hasArtificialLight) {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.setShaderColor(boost, boost, boost, 1.0F);
                    RenderSystem.disableBlend();
                }
            }
        }

    DivinationPathWorldRenderer.render(event);
    AntiDivinationBubbleRenderer.render(event);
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
        event.registerAboveAll("anger_overlay", AngerOverlay.INSTANCE);
        //event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "lotm_health_overlay", HealthBarOverlay.INSTANCE);
        event.registerAboveAll("ability_overlay", AbilityOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "monster_perception_overlay", LuckPerceptionOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "monster_prophecy_overlay", LuckProphesizingOverlay.INSTANCE);
    // Divination ribbon overlay
    event.registerAboveAll("divination_ribbon_overlay", DivinationRibbonOverlay.INSTANCE);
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

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        DivinationRibbonClient.tick();
        DivinationResultClient.tick();
        AntiDivinationBubbleClient.tick();
    }

}