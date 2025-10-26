package net.swimmingtuna.lotm.commands;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
import net.minecraft.commands.arguments.item.ItemArgument;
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

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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
                        .then(literal("add")
                                .requires(source -> source.hasPermission(2))
                                .then(argument("pathway_name", StringArgumentType.string())
                                        .suggests(((context, builder) -> SharedSuggestionProvider.suggest(
                                                validPathwayNames,
                                                builder
                                        )))
                                        .then(argument("sequence", IntegerArgumentType.integer(0, 9))
                                                .then(argument("flask", ItemArgument.item(buildContext))
                                                        .then(argument("main_count", IntegerArgumentType.integer(1, 5))
                                                                .then(argument("ingredient1", ItemArgument.item(buildContext))
                                                                        .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 1))
                                                                        .then(argument("ingredient2", ItemArgument.item(buildContext))
                                                                                .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 2))
                                                                                .then(argument("ingredient3", ItemArgument.item(buildContext))
                                                                                        .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 3))
                                                                                        .then(argument("ingredient4", ItemArgument.item(buildContext))
                                                                                                .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 4))
                                                                                                .then(argument("ingredient5", ItemArgument.item(buildContext))
                                                                                                        .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 5))
                                                                                                        .then(argument("ingredient6", ItemArgument.item(buildContext))
                                                                                                                .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 6))
                                                                                                                .then(argument("ingredient7", ItemArgument.item(buildContext))
                                                                                                                        .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 7))
                                                                                                                        .then(argument("ingredient8", ItemArgument.item(buildContext))
                                                                                                                                .executes(ctx -> addRecipeWithIngredients(ctx, buildContext, 8))
                                                                                                                        )
                                                                                                                )
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                                )
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                        .then(literal("clear")
                                .requires(source -> source.hasPermission(2))
                                .executes(BeyonderRecipeCommand::clearAllRecipes)
                        )
                        .then(literal("load")
                                .requires(source -> source.hasPermission(2))
                                .executes(BeyonderRecipeCommand::loadModpackRecipes)
                        )
        );
    }

    private static int loadModpackRecipes(CommandContext<CommandSourceStack> context) {
        try {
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

    private static int addRecipeWithIngredients(CommandContext<CommandSourceStack> context, CommandBuildContext buildContext, int ingredientCount) {
        try {
            String pathwayName = StringArgumentType.getString(context, "pathway_name").toLowerCase();
            int sequence = IntegerArgumentType.getInteger(context, "sequence");

            if (!validPathwayNames.contains(pathwayName)) {
                context.getSource().sendFailure(Component.literal("Invalid pathway name!")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }

            // Get flask item
            ItemStack flask = ItemArgument.getItem(context, "flask").createItemStack(1, false);

            // Get main ingredient count
            int mainCount = IntegerArgumentType.getInteger(context, "main_count");

            if (mainCount > ingredientCount) {
                context.getSource().sendFailure(Component.literal("Main ingredient count cannot exceed total ingredient count!")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }

            // Build JSON recipe
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "lotm:potion_cauldron");
            recipe.addProperty("pathway", pathwayName);
            recipe.addProperty("sequence", sequence);

            // Add flask
            JsonObject flaskJson = new JsonObject();
            flaskJson.addProperty("item", flask.getItem().builtInRegistryHolder().key().location().toString());
            recipe.add("flask", flaskJson);

            // Add main ingredients
            JsonArray mainArray = new JsonArray();
            for (int i = 1; i <= mainCount; i++) {
                ItemStack ingredient = ItemArgument.getItem(context, "ingredient" + i).createItemStack(1, false);
                JsonObject ingredientJson = new JsonObject();
                ingredientJson.addProperty("item", ingredient.getItem().builtInRegistryHolder().key().location().toString());
                mainArray.add(ingredientJson);
            }
            recipe.add("main", mainArray);

            // Add supplementary ingredients
            JsonArray suppArray = new JsonArray();
            for (int i = mainCount + 1; i <= ingredientCount; i++) {
                ItemStack ingredient = ItemArgument.getItem(context, "ingredient" + i).createItemStack(1, false);
                JsonObject ingredientJson = new JsonObject();
                ingredientJson.addProperty("item", ingredient.getItem().builtInRegistryHolder().key().location().toString());
                suppArray.add(ingredientJson);
            }
            recipe.add("supplementary", suppArray);

            // Write to file
            String potionName = pathwayName + "_" + sequence;
            boolean success = writeRecipeToFile(potionName, recipe, context);

            if (success) {
                context.getSource().sendSuccess(() -> Component.literal("Successfully added recipe for " + pathwayName + " sequence " + sequence)
                        .withStyle(ChatFormatting.GREEN), true);
                return 1;
            }

            return 0;

        } catch (CommandSyntaxException e) {
            context.getSource().sendFailure(Component.literal("Error getting item: " + e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error adding recipe: " + e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static boolean writeRecipeToFile(String potionName, JsonObject recipe, CommandContext<CommandSourceStack> context) {
        try {
            ServerLevel level = context.getSource().getLevel();

            // Get the saves directory (overworld level)
            Path worldDir = level.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR);
            Path datapackRoot = worldDir.resolve("lotm_custom_recipes");
            Path recipesDir = datapackRoot.resolve("data/lotm/recipes");

            Files.createDirectories(recipesDir);

            // Create pack.mcmeta
            createPackMcmeta(datapackRoot);

            String fileName = potionName + "_potion_recipe.json";
            Path filePath = recipesDir.resolve(fileName);

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            try (FileWriter writer = new FileWriter(filePath.toFile())) {
                gson.toJson(recipe, writer);
            }

            context.getSource().sendSuccess(() -> Component.literal("Recipe file created at: " + filePath.toAbsolutePath())
                    .withStyle(ChatFormatting.GRAY), false);

            context.getSource().sendSuccess(() -> Component.literal("Datapack created. Restart the world or use /reload to load!")
                    .withStyle(ChatFormatting.YELLOW), false);

            return true;

        } catch (IOException e) {
            context.getSource().sendFailure(Component.literal("Failed to write recipe file: " + e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return false;
        }
    }

    private static void createPackMcmeta(Path datapackRoot) throws IOException {
        Path mcmetaPath = datapackRoot.resolve("pack.mcmeta");
        if (!Files.exists(mcmetaPath)) {
            JsonObject packMcmeta = new JsonObject();
            JsonObject pack = new JsonObject();
            pack.addProperty("pack_format", 15); // Adjust based on your Minecraft version
            pack.addProperty("description", "Custom LOTM Potion Recipes");
            packMcmeta.add("pack", pack);

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            try (FileWriter writer = new FileWriter(mcmetaPath.toFile())) {
                gson.toJson(packMcmeta, writer);
            }
        }
    }

    private static int clearAllRecipes(CommandContext<CommandSourceStack> context) {
        try {
            ServerLevel level = context.getSource().getLevel();

            // Get the correct datapack directory
            Path worldDir = level.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR);
            Path recipesDir = worldDir.resolve("lotm_custom_recipes/data/lotm/recipes");

            if (Files.exists(recipesDir)) {
                Files.walk(recipesDir)
                        .filter(Files::isRegularFile)
                        .filter(path -> path.toString().endsWith(".json"))
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                                context.getSource().sendSuccess(() ->
                                        Component.literal("Deleted: " + path.getFileName())
                                                .withStyle(ChatFormatting.GRAY), false);
                            } catch (IOException e) {
                                context.getSource().sendFailure(
                                        Component.literal("Failed to delete: " + path.getFileName())
                                                .withStyle(ChatFormatting.RED));
                            }
                        });

                context.getSource().sendSuccess(() -> Component.literal("Successfully cleared all recipe files")
                        .withStyle(ChatFormatting.GREEN), true);

                context.getSource().sendSuccess(() -> Component.literal("Use /reload to apply changes")
                        .withStyle(ChatFormatting.YELLOW), false);
            } else {
                context.getSource().sendSuccess(() -> Component.literal("No recipes directory found")
                        .withStyle(ChatFormatting.YELLOW), false);
            }

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error clearing recipes: " + e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    public static void executeRecipeCommand(CommandContext<CommandSourceStack> context, String command) {
        try {
            CommandDispatcher<CommandSourceStack> dispatcher = context.getSource().getServer().getCommands().getDispatcher();
            dispatcher.execute(command, context.getSource());
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Failed to execute: " + command).withStyle(ChatFormatting.RED));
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