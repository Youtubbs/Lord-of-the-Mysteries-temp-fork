package net.swimmingtuna.lotm.proximitychat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.swimmingtuna.lotm.beyonder.CorpseCollectorClass;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.util.BeyonderUtil;

public class ChatManager {

    public static void sendRangedMessage(ServerPlayer sender, String message) {
        int maxDistance;
        Component prefix;
        maxDistance = 30;
        ChatFormatting color = ChatFormatting.WHITE;
        prefix = Component.empty();
        if (sender.getServer() != null) {
        for (ServerPlayer player : sender.getServer().getPlayerList().getPlayers()) {
            double distance = sender.distanceTo(player);
            if (distance <= maxDistance) {
                Component distanceText = Component.literal(String.format("(%s away) ", formatDistance(distance)))
                        .withStyle(ChatFormatting.GRAY);

                Component nameText = Component.literal(String.format("[%s] ", getDisplayName(sender)))
                        .withStyle(color);

                Component messageText = Component.literal(message)
                        .withStyle(color);

                Component finalMessage = prefix.copy()
                        .append(distanceText)
                        .append(nameText)
                        .append(messageText);

                if (distance > maxDistance * 0.8) {
                    finalMessage = finalMessage.copy().withStyle(ChatFormatting.DARK_GRAY);
                }
                player.sendSystemMessage(finalMessage);
            }
        }
        }
    }

    public static void sendProximityMessage(ServerPlayer sender, String message) {
        double maxDistance = 100;
        ChatFormatting color = ChatFormatting.WHITE;
        if (sender.getServer() != null) {
            for (ServerPlayer player : sender.getServer().getPlayerList().getPlayers()) {
                double distance = sender.distanceTo(player);
                double maxListenDistance = 30;
                if (BeyonderUtil.currentPathwayMatchesNoException(player, BeyonderClassInit.CORPSECOLLECTOR.get())) {
                    maxListenDistance = CorpseCollectorClass.getMaxListenDistance(BeyonderUtil.getSequence(player));
                }
                if (distance <= maxListenDistance) {
                    Component finalMessage = Component.empty()
                            .append(Component.literal(String.format("(%dm away) ", (int) distance))
                                    .withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("[")
                                    .withStyle(color))
                            .append(Component.literal(getDisplayName(sender) + "] ")
                                    .withStyle(color))
                            .append(Component.literal(message)
                                    .withStyle(color));

                    player.sendSystemMessage(finalMessage);
                }
            }
        }
    }

    public static void sendPrivateMessage(ServerPlayer sender, ServerPlayer recipient, String message) {
        ChatFormatting color = ChatFormatting.LIGHT_PURPLE;

        Component recipientMessage = Component.literal(
                String.format("[%s -> you]: %s",
                        getDisplayName(sender),
                        message
                )
        ).withStyle(color);
        recipient.sendSystemMessage(recipientMessage);

        Component senderMessage = Component.literal(
                String.format("[you -> %s]: %s",
                        getDisplayName(recipient),
                        message
                )
        ).withStyle(color);
        sender.sendSystemMessage(senderMessage);
    }

    public static void broadcastAdminMessage(ServerPlayer sender, String message) {
        ChatFormatting color = ChatFormatting.RED;
        Component adminMessage = Component.literal(
                String.format("[ADMIN] %s: %s",
                        getDisplayName(sender),
                        message
                )
        ).withStyle(color);

        for (ServerPlayer player : sender.getServer().getPlayerList().getPlayers()) {
            player.sendSystemMessage(adminMessage);
        }
    }

    public static void sendErrorMessage(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
    }

    public static void sendSuccessMessage(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.GREEN));
    }

    public static void sendInfoMessage(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW));
    }

    private static String getDisplayName(ServerPlayer player) {
        return player.getName().getString();
    }

    private static String formatDistance(double distance) {
        if (distance < 1000) {
            return String.format("%dm", (int) distance);
        } else {
            return String.format("%.1fkm", distance / 1000);
        }
    }
}
