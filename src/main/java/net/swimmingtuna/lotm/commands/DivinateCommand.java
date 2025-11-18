package net.swimmingtuna.lotm.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.swimmingtuna.lotm.caps.BeyonderHolder;
import net.swimmingtuna.lotm.caps.BeyonderHolderAttacher;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.task.AntiDivinationBubbleManager;
import net.swimmingtuna.lotm.item.OtherItems.Astrolabe;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.minecraft.util.Mth;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import java.util.Locale;

/**
 * Command entrypoint for divination queries. Mirrors the old chat-based flow but requires
 * explicit usage so we can scale penalties based on held items and apply focus tiers.
 */
public final class DivinateCommand {

    private DivinateCommand() {}

    private static final SuggestionProvider<CommandSourceStack> DIVINATION_SCAN_BOX_SUGGESTIONS = (ctx, builder) -> {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            int recommended = Math.max(1, Mth.ceil(BeyonderUtil.getDivination(player) / 2.5f));
            builder.suggest(Integer.toString(recommended), Component.literal("Max size you can sustain"));
            builder.suggest("5");
            builder.suggest("9");
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> ANTI_DIV_RADIUS_SUGGESTIONS = (ctx, builder) -> {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            double maxRadius = AntiDivinationBubbleManager.get().computeMaxRadius(player);
            double minRadius = DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS;
            builder.suggest(String.format(Locale.ROOT, "%.1f", maxRadius), Component.literal("Maximum radius"));
            double midway = Math.max(minRadius, Math.max(minRadius, maxRadius * 0.5));
            builder.suggest(String.format(Locale.ROOT, "%.1f", midway), Component.literal("Balanced radius"));
            builder.suggest(String.format(Locale.ROOT, "%.1f", minRadius), Component.literal("Minimum radius"));
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("divinate")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("stop")
                        .executes(ctx -> stop(ctx.getSource())))
                .then(Commands.literal("set_divination_scanning_box")
                        .then(Commands.argument("size", IntegerArgumentType.integer(1))
                .suggests(DIVINATION_SCAN_BOX_SUGGESTIONS)
                .executes(ctx -> setScanBox(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "size")))))
                .then(Commands.literal("clear_divination_scanning_box")
                        .executes(ctx -> clearScanBox(ctx.getSource())))
        .then(Commands.literal("anti_div_bubble_size")
            .then(Commands.argument("value", DoubleArgumentType.doubleArg(DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS))
                .suggests(ANTI_DIV_RADIUS_SUGGESTIONS)
                .executes(ctx -> setBubbleRadius(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "value")))))
        .then(Commands.literal("clear_anti_div_bubble_size")
            .executes(ctx -> clearBubbleRadius(ctx.getSource())))
        .then(Commands.literal("anti_div_bubble_status")
            .then(Commands.literal("on").executes(ctx -> toggleBubble(ctx.getSource(), true)))
            .then(Commands.literal("off").executes(ctx -> toggleBubble(ctx.getSource(), false)))
            .then(Commands.literal("hidden")
                .then(Commands.argument("value", BoolArgumentType.bool())
                    .executes(ctx -> setBubbleHidden(ctx.getSource(), BoolArgumentType.getBool(ctx, "value"))))))
        .then(Commands.argument("query", StringArgumentType.greedyString())
                        .executes(ctx -> execute(ctx.getSource(), StringArgumentType.getString(ctx, "query"))))
                .executes(ctx -> usage(ctx.getSource())));
    }

    private static int execute(CommandSourceStack source, String rawQuery) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean handled = Astrolabe.handleDivinationCommand(player, rawQuery);
        return handled ? 1 : 0;
    }

    private static int stop(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean stopped = DivinationTaskManager.get().stopTask(player);
        if (!stopped) {
            source.sendFailure(Component.literal("No active divination to stop."));
            return 0;
        }
        return 1;
    }

    private static int usage(CommandSourceStack source) {
        source.sendFailure(Component.literal("Usage: /divinate <registry id | player query>"));
        source.sendFailure(Component.literal("Utilities: '/divinate stop', '/divinate set_divination_scanning_box <n>', '/divinate clear_divination_scanning_box'."));
        return 0;
    }

    private static int setScanBox(CommandSourceStack source, int requestedSize) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        float divination = BeyonderUtil.getDivination(player);
        int maxSide = Math.max(1, Mth.ceil(divination / 2.5f));
        if (requestedSize > maxSide) {
            source.sendFailure(Component.literal("Scanning box too large. Maximum permitted is " + maxSide + "."));
            return 0;
        }

        DivinationTaskManager.get().setScanBoxOverride(player.getUUID(), requestedSize);
        source.sendSuccess(() -> Component.literal("Divination scanning square set to " + requestedSize + " blocks."), false);
        return 1;
    }

    private static int clearScanBox(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        DivinationTaskManager.get().clearScanBoxOverride(player.getUUID());
        source.sendSuccess(() -> Component.literal("Divination scanning square reset to default."), false);
        return 1;
    }

    private static int setBubbleRadius(CommandSourceStack source, double requested) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (holder == null) {
            source.sendFailure(Component.literal("Unable to modify anti-divination bubble; capability missing."));
            return 0;
        }
        double min = DivinationConfig.ANTI_DIV_BUBBLE_MIN_RADIUS;
        double max = AntiDivinationBubbleManager.get().computeMaxRadius(player);
        double clamped = Mth.clamp(requested, min, max);
        holder.setAntiDivBubbleOverride(clamped);
        AntiDivinationBubbleManager.get().markDirty(player.getUUID());
        double shownMax = Math.round(max * 10.0) / 10.0;
        double shownRadius = Math.round(clamped * 10.0) / 10.0;
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "Anti-divination bubble radius set to %.1f blocks (max %.1f).", shownRadius, shownMax)), false);
        return 1;
    }

    private static int clearBubbleRadius(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (holder == null) {
            source.sendFailure(Component.literal("Unable to modify anti-divination bubble; capability missing."));
            return 0;
        }
        holder.clearAntiDivBubbleOverride();
        AntiDivinationBubbleManager.get().markDirty(player.getUUID());
        source.sendSuccess(() -> Component.literal("Anti-divination bubble radius reset to automatic."), false);
        return 1;
    }

    private static int toggleBubble(CommandSourceStack source, boolean enabled) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (holder == null) {
            source.sendFailure(Component.literal("Unable to modify anti-divination bubble; capability missing."));
            return 0;
        }
        holder.setAntiDivBubbleEnabled(enabled);
        if (enabled) {
            AntiDivinationBubbleManager.get().requestImmediateBroadcast(player.getUUID());
            source.sendSuccess(() -> Component.literal("Anti-divination bubble enabled."), false);
        } else {
            AntiDivinationBubbleManager.get().markDirty(player.getUUID());
            source.sendSuccess(() -> Component.literal("Anti-divination bubble disabled."), false);
        }
        return 1;
    }

    private static int setBubbleHidden(CommandSourceStack source, boolean hidden) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BeyonderHolder holder = BeyonderHolderAttacher.getHolderUnwrap(player);
        if (holder == null) {
            source.sendFailure(Component.literal("Unable to modify anti-divination bubble; capability missing."));
            return 0;
        }
        holder.setAntiDivBubbleHidden(hidden);
        AntiDivinationBubbleManager.get().markDirty(player.getUUID());
        if (hidden) {
            source.sendSuccess(() -> Component.literal("Anti-divination bubble now hides from low-diviners."), false);
        } else {
            source.sendSuccess(() -> Component.literal("Anti-divination bubble visibility restored."), false);
        }
        return 1;
    }
}
