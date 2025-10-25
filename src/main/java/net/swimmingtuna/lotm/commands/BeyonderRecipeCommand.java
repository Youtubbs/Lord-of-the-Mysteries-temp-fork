package net.swimmingtuna.lotm.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.capabilities.potion_recipes_data.PotionRecipesUtil;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.item.BeyonderPotions.BeyonderPotion;
import net.swimmingtuna.lotm.item.OtherItems.UnlockRecipeItem;
import net.swimmingtuna.lotm.world.worlddata.BeyonderRecipeData;

import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;
import static net.swimmingtuna.lotm.util.BeyonderUtil.registerAllRecipes;

public class BeyonderRecipeCommand {
    public static final List<String> validPathwayNames = List.of(
            "apothecary",
            "apprentice",
            "arbiter",
            "assassin",
            "bard",
            "corpse_collector",
            "criminal",
            "hunter",
            "lawyer",
            "marauder",
            "monster",
            "mystery_pryer",
            "planter",
            "prisoner",
            "reader",
            "sailor",
            "savant",
            "secrets_supplicant",
            "seer",
            "sleepless",
            "spectator",
            "warrior"
    );

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(
                literal("beyonderrecipe")
                        .requires(source -> source.hasPermission(0))
                        .then(literal("unlock")
                                .requires(source -> source.hasPermission(2))
                                .then(argument("player", EntityArgument.player())
                                        .then(literal("single")
                                                .then(argument("pathway_name", StringArgumentType.string())
                                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                                validPathwayNames,
                                                                builder
                                                        )))
                                                        .then(argument("sequence", IntegerArgumentType.integer(0, 9))
                                                                .executes(BeyonderRecipeCommand::unlockSingleRecipe)
                                                        )
                                                )
                                        )
                                        .then(literal("pathway")
                                                .then(argument("pathway_name", StringArgumentType.string())
                                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                                validPathwayNames,
                                                                builder
                                                        )))
                                                        .executes(BeyonderRecipeCommand::unlockPathwayRecipes)
                                                )
                                        )
                                        .then(literal("all")
                                                .executes(BeyonderRecipeCommand::unlockAllRecipes)
                                        )
                                )
                        )
                        .then(literal("forget")
                                .requires(source -> source.hasPermission(2))
                                .then(argument("player", EntityArgument.player())
                                        .then(literal("single")
                                                .then(argument("pathway_name", StringArgumentType.string())
                                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                                validPathwayNames,
                                                                builder
                                                        )))
                                                        .then(argument("sequence", IntegerArgumentType.integer(0, 9))
                                                                .executes(BeyonderRecipeCommand::forgetSingleRecipe)
                                                        )
                                                )
                                        )
                                        .then(literal("pathway")
                                                .then(argument("pathway_name", StringArgumentType.string())
                                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                                validPathwayNames,
                                                                builder
                                                        )))
                                                        .executes(BeyonderRecipeCommand::forgetPathwayRecipes)
                                                )
                                        )
                                        .then(literal("all")
                                                .executes(BeyonderRecipeCommand::forgetAllRecipes)
                                        )
                                )
                        )
                        .then(literal("give")
                                .requires(source -> source.hasPermission(2))
                                .then(argument("player", EntityArgument.player())
                                        .then(argument("pathway_name", StringArgumentType.string())
                                                .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                        validPathwayNames,
                                                        builder
                                                )))
                                                .then(argument("sequence", IntegerArgumentType.integer(0, 9))
                                                        .executes(BeyonderRecipeCommand::givePotion)
                                                )
                                        ))
                        )
                        .then(literal("write")
                                .then(argument("pathway_name", StringArgumentType.string())
                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                validPathwayNames,
                                                builder
                                        )))
                                        .then(argument("sequence", IntegerArgumentType.integer(0, 9))
                                                .executes(BeyonderRecipeCommand::writePathway)
                                        )
                                )
                        )
                        .then(literal("load")
                                .requires(source -> source.hasPermission(2))
                                .executes(BeyonderRecipeCommand::loadModpackRecipes)
                        )
        );
    }

    private static int loadModpackRecipes(CommandContext<CommandSourceStack> context) {
        try {
            ServerLevel level = context.getSource().getLevel();
            BeyonderRecipeData recipeData = BeyonderRecipeData.getInstance(level);
            recipeData.clearRecipes();
            registerAllRecipes(context);
            context.getSource().sendSuccess(() -> Component.literal("Successfully loaded all modpack recipes!")
                    .withStyle(ChatFormatting.GREEN), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error loading modpack recipes: " + e.getMessage())
                    .withStyle(ChatFormatting.DARK_RED));
            return 0;
        }
    }


    public static void executeRecipeCommand(CommandContext<CommandSourceStack> context, String command) {
        try {
            context.getSource().getServer().getCommands().performPrefixedCommand(
                    context.getSource(), command.substring(1));
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Failed to execute recipe: " + command)
                    .withStyle(ChatFormatting.RED));
        }
    }

    private static int unlockSingleRecipe(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }

        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.giveRecipe(targetPlayer, pathway, sequence);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully unlocked the " + pathway.sequenceNames().get(sequence) + " Potion recipe"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while unlocking the recipe"));
            return 0;
        }
    }

    private static int forgetSingleRecipe(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }

        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.removeRecipe(targetPlayer, pathway, sequence);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully removed the " + pathway.sequenceNames().get(sequence) + " Potion recipe"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while removing the recipe"));
            return 0;
        }
    }

    private static int unlockPathwayRecipes(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }
        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.giveAllRecipesFromPathway(targetPlayer, pathway);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully unlocked recipes for " + pathway), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while unlocking the recipes for the pathway"));
            return 0;
        }
    }

    private static int forgetPathwayRecipes(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }
        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.removeAllRecipesFromPathway(targetPlayer, pathway);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully removed recipes for " + pathway), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while removing the recipes for the pathway"));
            return 0;
        }
    }

    private static int unlockAllRecipes(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.giveAllRecipes(targetPlayer);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully unlocked all recipes"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while unlocking all recipes"));
            return 0;
        }
    }

    private static int forgetAllRecipes(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            PotionRecipesUtil.removeAllRecipes(targetPlayer);
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully removed all recipes"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while removing all recipes"));
            return 0;
        }
    }

    private static int givePotion(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }

        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(ctx, "player");
            targetPlayer.addItem(BeyonderPotion.createPotion(pathway, sequence));
            ctx.getSource().sendSuccess(() -> Component.literal("Potion successfully given"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while unlocking all recipes"));
            return 0;
        }
    }

    private static int writePathway(CommandContext<CommandSourceStack> ctx) {
        String pathwayName = StringArgumentType.getString(ctx, "pathway_name").toLowerCase();
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");

        if (!validPathwayNames.contains(pathwayName)) {
            ctx.getSource().sendFailure(Component.literal("Invalid pathway name!"));
            return 0;
        }

        BeyonderClass pathway = BeyonderClassInit.getBeyonderClassByName(pathwayName).orElse(BeyonderClassInit.SEER.get());

        try {
            ServerPlayer targetPlayer = ctx.getSource().getPlayerOrException();
            if (!PotionRecipesUtil.haveRecipe(targetPlayer, pathway, sequence)) {
                ctx.getSource().sendFailure(Component.literal("You don't have the recipe unlocked"));
                return 0;
            }
            if (targetPlayer.getItemInHand(InteractionHand.MAIN_HAND).getItem() != Items.PAPER) {
                ctx.getSource().sendFailure(Component.literal("You aren't holding paper"));
                return 0;
            }
            Item recipeItem = UnlockRecipeItem.getByPathwayAndSequence(pathway, sequence);
            if (recipeItem == null) {
                ctx.getSource().sendFailure(Component.literal("Currently, this sequence haven't been made"));
                return 0;
            }
            targetPlayer.getItemInHand(InteractionHand.MAIN_HAND).shrink(1);
            targetPlayer.addItem(new ItemStack(recipeItem));
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully written the " + pathway.sequenceNames().get(sequence) + " Potion recipe"), false);
            return 1;
        } catch (CommandSyntaxException e) {
            ctx.getSource().sendFailure(Component.literal("A problem occurred while writing the recipe"));
            return 0;
        }
    }
}

