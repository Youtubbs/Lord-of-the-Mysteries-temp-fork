package net.swimmingtuna.lotm.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.entity.Mobs.LOTMob;

import static net.minecraft.commands.Commands.argument;

public class LOTMobCommand {

    private static final SimpleCommandExceptionType SUMMON_FAILED =
            new SimpleCommandExceptionType(Component.literal("Failed to summon LOTMob"));
    private static final SimpleCommandExceptionType INVALID_POS =
            new SimpleCommandExceptionType(Component.literal("Invalid summon position"));
    private static final SimpleCommandExceptionType INVALID_MOB =
            new SimpleCommandExceptionType(Component.literal("Invalid LOTMob ID"));

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {

        dispatcher.register(Commands.literal("lotmob")
                .requires(src -> src.hasPermission(2))

                .then(Commands.literal("summon")
                        .then(argument("mob", ResourceArgument.resource(buildContext, Registries.ENTITY_TYPE))
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .then(Commands.argument("pathway", BeyonderClassArgument.beyonderClass())
                                                .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                                        .executes(ctx -> summonLOTMob(
                                                                ctx.getSource(),
                                                                ResourceArgument.getResource(ctx, "mob", Registries.ENTITY_TYPE).key().location().toString(),
                                                                Vec3Argument.getVec3(ctx, "pos"),
                                                                BeyonderClassArgument.getBeyonderClass(ctx, "pathway"),
                                                                IntegerArgumentType.getInteger(ctx, "sequence")
                                                        ))
                                                ))))));
    }

    private static int summonLOTMob(CommandSourceStack source, String mobid, Vec3 pos, BeyonderClass pathway, int sequence) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        ResourceLocation rl = new ResourceLocation(mobid);
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
        if (!(type != null && type.create(level) instanceof LOTMob lotMob)) {
            throw INVALID_MOB.create();
        }
        BlockPos blockPos = BlockPos.containing(pos);
        if (!level.isInWorldBounds(blockPos)) {
            throw INVALID_POS.create();
        }
        lotMob.moveTo(pos.x, pos.y, pos.z, source.getRotation().y, source.getRotation().x);
        lotMob.setPathway(pathway);
        lotMob.setSequence(sequence);
        lotMob.setPersistenceRequired();
        if (!level.addFreshEntity(lotMob)) {
            throw SUMMON_FAILED.create();
        }
        source.sendSuccess(() -> Component.literal("Spawned " + lotMob.getName().getString() + " at " + (int) pos.x + ", " + (int) pos.y + ", " + (int) pos.z + ". Pathway is " + pathway.sequenceNames().get(9) + " and Sequence is " + sequence).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }
}
