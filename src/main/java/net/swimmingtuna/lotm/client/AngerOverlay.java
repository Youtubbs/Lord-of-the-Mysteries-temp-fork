package net.swimmingtuna.lotm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.ClientData.ClientAngerData;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;
import net.swimmingtuna.lotm.util.ClientData.ClientWormOfStarData;

public class AngerOverlay implements IGuiOverlay {
    public static final AngerOverlay INSTANCE = new AngerOverlay();
    public static final ResourceLocation EMPTY_TEXTURE = new ResourceLocation(LOTM.MOD_ID, "textures/gui/anger_meter_empty.png");
    public static final ResourceLocation FULL_TEXTURE = new ResourceLocation(LOTM.MOD_ID, "textures/gui/anger_meter_full.png");

    static final int ICON_WIDTH = 25;
    static final int ICON_HEIGHT = 97;
    static final float SCALE = 0.35f;
    static final int MARGIN_FROM_HEALTH_BAR = 10;
    static final int MAX_ANGER = 100;


    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null || player.isSpectator() || ClientAngerData.getAnger() <= 0 || ClientSequenceData.getPathway() != BeyonderClassInit.SAILOR.get()) {
            LOTM.LOGGER.info("CLIENT ANGER DATA IS " + ClientAngerData.getAnger());
            LOTM.LOGGER.info("CLIENT SEQUENCE DATA IS " + ClientSequenceData.getPathway());
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        int centerX = screenWidth / 2;
        int baseX = centerX - 91 - MARGIN_FROM_HEALTH_BAR;
        int baseY = screenHeight - 39 - 20;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(baseX, baseY, 0);
        guiGraphics.pose().scale(SCALE, SCALE, 1.0f);
        guiGraphics.blit(EMPTY_TEXTURE, 0, 0, 0, 0, ICON_WIDTH, ICON_HEIGHT, ICON_WIDTH, ICON_HEIGHT);
        int currentAnger = ClientAngerData.getAnger();
        float fillPercentage = 1.0f - Math.min(currentAnger / (float) MAX_ANGER, 1.0f);
        int fillHeight = (int) (ICON_HEIGHT * fillPercentage);
        if (fillHeight > 0) {
            int vOffset = ICON_HEIGHT - fillHeight;
            guiGraphics.blit(FULL_TEXTURE, 0, vOffset, 0, vOffset, ICON_WIDTH, fillHeight, ICON_WIDTH, ICON_HEIGHT);
        }
        guiGraphics.pose().popPose();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}