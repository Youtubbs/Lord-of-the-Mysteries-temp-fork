package net.swimmingtuna.lotm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.swimmingtuna.lotm.beyonder.MonsterClass;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.RequestLuckFutureTellingOnEntityC2S;
import net.swimmingtuna.lotm.util.ClientData.ClientProphecyData;
import net.swimmingtuna.lotm.util.ClientData.ClientSequenceData;

import java.util.List;

import static net.swimmingtuna.lotm.client.OverlayUtil.getEntityLookedAt;
import static net.swimmingtuna.lotm.client.OverlayUtil.getEntitySkin;

public class LuckProphesizingOverlay implements IGuiOverlay {

    private static final double MAX_DISTANCE = 10.0;
    public static LuckProphesizingOverlay INSTANCE = new LuckProphesizingOverlay();

    private long lastRequestTick = 0;
    private static final int REQUEST_INTERVAL = 30;

    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || ClientSequenceData.getPathway() == null
                || !(ClientSequenceData.getPathway() instanceof MonsterClass)
                || ClientSequenceData.getCurrentSequence() > 5) return;

        LivingEntity target = getEntityLookedAt(player, MAX_DISTANCE);

        if (mc.level.getGameTime() - lastRequestTick >= REQUEST_INTERVAL) {
            lastRequestTick = mc.level.getGameTime();
            if (target == null) {
                target = player;
                LOTMNetworkHandler.sendToServer(new RequestLuckFutureTellingOnEntityC2S(target.getId(), false));
            } else {
                LOTMNetworkHandler.sendToServer(new RequestLuckFutureTellingOnEntityC2S(target.getId(), true));
            }
        } else if (target == null) {
            target = player;
        }
        List<Object> msg = ClientProphecyData.getMessage();
        if (msg == null || msg.isEmpty()) return;
        ResourceLocation skin = getEntitySkin(target);
        if (skin == null) return;
        ClientConfigs.OverlayPosition position = ClientConfigs.LUCK_OVERLAY_POSITION.get();

        int x, y;
        int headSize = 16;

        switch (position) {
            case TOP_RIGHT:
                x = screenWidth - headSize - 5;
                y = 45;
                break;
            case TOP_LEFT:
            default:
                x = 5;
                y = 45;
                break;
        }

        RenderSystem.enableBlend();
        guiGraphics.blit(skin, x, y, headSize, headSize, 8, 8, 8, 8, 64, 64);
        guiGraphics.blit(skin, x, y, headSize, headSize, 40, 8, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        boolean rightAligned = position == ClientConfigs.OverlayPosition.TOP_RIGHT;
        int textX = rightAligned ? x - 2 : x + 22;
        int textY = y + 4;

        float headerScale = 0.8f;
        float messageScale = 0.5f;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(headerScale, headerScale, 1.0f);
        String nameText = target.getName().getString();
        int nameWidth = mc.font.width(nameText);
        int nameX = rightAligned ? (int) ((textX - nameWidth * headerScale) / headerScale) : (int) (textX / headerScale);
        guiGraphics.drawString(mc.font, nameText,
                nameX, (int) ((textY - 10) / headerScale), 0xFFFFFF, true);
        guiGraphics.pose().popPose();

        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(headerScale, headerScale, 1.0f);
        String propheciesText = "Prophecies:";
        int propheciesWidth = mc.font.width(propheciesText);
        int propheciesX = rightAligned ? (int) ((textX - propheciesWidth * headerScale) / headerScale) : (int) (textX / headerScale);
        guiGraphics.drawString(mc.font, propheciesText,
                propheciesX, (int) (textY / headerScale), 0x00FF00, true);
        guiGraphics.pose().popPose();

        textY += 3;
        for (Object obj : msg) {
            textY += (int) (10 * messageScale);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().scale(messageScale, messageScale, 1.0f);

            if (obj instanceof Component component) {
                String compText = component.getString();
                int compWidth = mc.font.width(compText);
                int compX = rightAligned ? (int) ((textX - compWidth * messageScale) / messageScale) : (int) (textX / messageScale);
                guiGraphics.drawString(mc.font, compText,
                        compX, (int) (textY / messageScale), 0x00FF00, true);
            } else if (obj instanceof ResourceLocation location) {
                int iconX = rightAligned ? (int) ((textX - 28 * messageScale) / messageScale) : (int) (textX / messageScale);
                RenderSystem.enableBlend();
                guiGraphics.blit(location,
                        iconX,
                        (int) (textY / messageScale),
                        0, 0, 28, 28, 28, 28);
                RenderSystem.disableBlend();
                textY += 16;
            }

            guiGraphics.pose().popPose();
        }
    }
}