package net.swimmingtuna.lotm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.swimmingtuna.lotm.beyonder.MonsterClass;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.RequestEntityLuckC2S;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;

import static net.swimmingtuna.lotm.client.OverlayUtil.*;

public final class LuckPerceptionOverlay implements IGuiOverlay {

    private static final double MAX_DISTANCE = 10.0;
    public static  LuckPerceptionOverlay INSTANCE =  new LuckPerceptionOverlay();

    private long lastRequestTick = 0;
    private static final int REQUEST_INTERVAL = 20;


    private LuckPerceptionOverlay() {

    }

    @Override
    public void render(ForgeGui forgeGui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || ClientSequenceData.getPathway() == null
                || !(ClientSequenceData.getPathway() instanceof MonsterClass)
                || ClientSequenceData.getCurrentSequence() > 7) return;

        LivingEntity target = getEntityLookedAt(player, MAX_DISTANCE);
        if (target == null) {
            target = player;
        }

        if (mc.level.getGameTime() - lastRequestTick >= REQUEST_INTERVAL) {
            lastRequestTick = mc.level.getGameTime();
            LOTMNetworkHandler.sendToServer(new RequestEntityLuckC2S(target.getId()));
        }

        ResourceLocation skin = getEntitySkin(target);
        if (skin == null) return;

        // Get position from config
        ClientConfigs.OverlayPosition position = ClientConfigs.LUCK_OVERLAY_POSITION.get();

        int x, y;
        int headSize = 16;

        switch (position) {
            case TOP_RIGHT:
                x = screenWidth - headSize - 5;
                y = 5 + 5;
                break;
            case TOP_LEFT:
            default:
                x = 5;
                y = 5 + 5;
                break;
        }

        RenderSystem.enableBlend();
        guiGraphics.blit(skin, x, y, headSize, headSize, 8, 8, 8, 8, 64, 64);
        guiGraphics.blit(skin, x, y, headSize, headSize, 40, 8, 8, 8, 64, 64);
        RenderSystem.disableBlend();
        boolean rightAligned = position == ClientConfigs.OverlayPosition.TOP_RIGHT;

        int textX = rightAligned ? x - 2 : x + 22;
        int textY = y + 4;

        CompoundTag tag = target.getPersistentData();
        double luck = tag.getDouble("luck");
        double misfortune = tag.getDouble("misfortune");

        float headerScale = 0.8f;

        // Render entity name
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(headerScale, headerScale, 1.0f);
        String nameText = target.getName().getString();
        int nameWidth = mc.font.width(nameText);
        int nameX = rightAligned ? (int) ((textX - nameWidth * headerScale) / headerScale) : (int) (textX / headerScale);
        guiGraphics.drawString(mc.font, nameText,
                nameX, (int) ((textY - 10) / headerScale), 0xFFFFFF, true);
        guiGraphics.pose().popPose();

        // Render luck value
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(headerScale, headerScale, 1.0f);
        String luckText = "Luck: " + luck;
        int luckWidth = mc.font.width(luckText);
        int luckX = rightAligned ? (int) ((textX - luckWidth * headerScale) / headerScale) : (int) (textX / headerScale);
        guiGraphics.drawString(mc.font, luckText,
                luckX, (int) ((textY) / headerScale), 0x00FF00, true);
        guiGraphics.pose().popPose();

        // Render misfortune value
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(headerScale, headerScale, 1.0f);
        String misfortuneText = "Misfortune: " + misfortune;
        int misfortuneWidth = mc.font.width(misfortuneText);
        int misfortuneX = rightAligned ? (int) ((textX - misfortuneWidth * headerScale) / headerScale) : (int) (textX / headerScale);
        guiGraphics.drawString(mc.font, misfortuneText,
                misfortuneX, (int) ((textY + 10) / headerScale), 0xFFAA00, true);
        guiGraphics.pose().popPose();
    }

}