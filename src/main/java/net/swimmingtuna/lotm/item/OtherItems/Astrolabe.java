package net.swimmingtuna.lotm.item.OtherItems;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.entity.SpaceRiftEntity;
import net.swimmingtuna.lotm.entity.SpatialCageEntity;
import net.swimmingtuna.lotm.init.BeyonderClassInit;
import net.swimmingtuna.lotm.init.EntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import net.swimmingtuna.lotm.item.divination.DivinationChannelMode;
import net.swimmingtuna.lotm.item.divination.DivinationConfig;
import net.swimmingtuna.lotm.item.divination.DivinationQuery;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.swimmingtuna.lotm.item.divination.DivinationTargetType;
import net.swimmingtuna.lotm.item.divination.task.DivinationTaskManager;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;
import net.swimmingtuna.lotm.util.BeyonderUtil;
import net.swimmingtuna.lotm.util.PositionUtils;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Astrolabe item:
 * <ul>
 *     <li>Retains “danger bar” durability behavior on use.</li>
 *     <li>Chat hook is converted to enqueue an async {@link DivinationQuery} via {@link DivinationTaskManager} for
 *     BLOCK/BIOME/ENTITY searches.</li>
 *     <li>Player-specific divinations (sequence/location/inventory/etc.) remain handled here for now.</li>
 * </ul>
 */
public class Astrolabe extends DivinationItemBase {

    public Astrolabe(Properties pProperties) {
        super(pProperties.durability(2000), DivinationChannelMode.FROZEN);
    }

    @Override
    public DivinationSearchTask beginSearch(ServerPlayer player, DivinationQuery query) {
        DivinationChannelMode mode = resolveChannelMode(player);
        return DivinationTaskManager.get().start(player, query, mode);
    }

    /**
     * Original “danger sense” use. Kept intact.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pHand) {
        ItemStack stack = pPlayer.getItemInHand(pHand);
        if (!pLevel.isClientSide()) {
            for (LivingEntity living : BeyonderUtil.getNonAlliesNearby(pPlayer, 30)) {
                int totalDamage = 10 - Math.min(10, BeyonderUtil.getSequence(living));
                if (totalDamage > 0) {
                    stack.hurtAndBreak(totalDamage, pPlayer, (player) -> {
                        player.broadcastBreakEvent(pHand);
                    });
                }
            }
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, pLevel.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack pStack) {
        return pStack.isDamaged();
    }

    private static Registry<Structure> getStructureRegistry(ServerLevel level) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE);
    }

    /**
     * Chat entrypoint for the astrolabe. Only handles the old text-based suggestion helper now;
     * actual divination requests must flow through the /divinate command so focus penalties can
     * apply consistently regardless of held items.
     */
    public static void astrolabeChatMessage(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String message = event.getMessage().getString();

        boolean holdingAstrolabe = !player.level().isClientSide()
                && (player.getMainHandItem().getItem() == ItemInit.ASTROLABE.get()
                || player.getOffhandItem().getItem() == ItemInit.ASTROLABE.get());

        // Lightweight autocomplete: users can type 'suggest <prefix>' to get clickable
        // suggestions (fills the chat box). This is a server-side helper used as a
        // quick fallback. It searches blocks and entities by substring and path,
        // including modded entries. Suggestions are grouped and separated by lines
        // of equals signs for clarity.
        if (holdingAstrolabe && message.startsWith("suggest ")) {
            // Syntax: suggest <prefix> [filter]
            String tail = message.substring(8).trim();
            String[] parts = tail.split(" ");
            String filter = "all";
            String prefix;
            if (parts.length >= 2) {
                String maybeFilter = parts[parts.length - 1].toLowerCase(Locale.ROOT);
                if (maybeFilter.equals("block") || maybeFilter.equals("entity") || maybeFilter.equals("biome") || maybeFilter.equals("structure") || maybeFilter.equals("poi") || maybeFilter.equals("player")) {
                    filter = maybeFilter;
                    prefix = String.join(" ", java.util.Arrays.copyOf(parts, parts.length - 1)).toLowerCase(Locale.ROOT);
                } else {
                    prefix = tail.toLowerCase(Locale.ROOT);
                }
            } else {
                prefix = tail.toLowerCase(Locale.ROOT);
            }

            player.sendSystemMessage(Component.literal("================================").withStyle(ChatFormatting.DARK_GRAY));

            int limit = 0;
            // Helper to emit suggestion component
            java.util.function.Consumer<String> emit = (id) -> {
                String command = "/divinate " + id;
                var comp = Component.literal(id).withStyle(net.minecraft.ChatFormatting.AQUA);
                comp = comp.withStyle(s -> s.withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, command)));
                player.sendSystemMessage(Component.literal("= ").withStyle(ChatFormatting.GRAY).append(comp));
            };

            try {
                // Blocks
                if (filter.equals("all") || filter.equals("block")) {
                    for (ResourceLocation b : ForgeRegistries.BLOCKS.getKeys()) {
                        if (limit >= 12) break;
                        String full = b.toString().toLowerCase(Locale.ROOT);
                        String path = b.getPath().toLowerCase(Locale.ROOT);
                        if (full.contains(prefix) || path.contains(prefix)) {
                            emit.accept(b.toString());
                            limit++;
                        }
                    }
                }

                // Entities
                if ((filter.equals("all") || filter.equals("entity")) && limit < 24) {
                    for (ResourceLocation e : ForgeRegistries.ENTITY_TYPES.getKeys()) {
                        if (limit >= 24) break;
                        String full = e.toString().toLowerCase(Locale.ROOT);
                        String path = e.getPath().toLowerCase(Locale.ROOT);
                        if (full.contains(prefix) || path.contains(prefix)) {
                            emit.accept(e.toString());
                            limit++;
                        }
                    }
                }

                // Biomes (vanilla registry)
                if ((filter.equals("all") || filter.equals("biome")) && limit < 36) {
                    Registry<Biome> biomeReg = player.level().registryAccess().registryOrThrow(Registries.BIOME);
                    for (var entry : biomeReg.entrySet()) {
                        if (limit >= 36) break;
                        ResourceKey<Biome> k = entry.getKey();
                        String id = k.location().toString();
                        String path = k.location().getPath().toLowerCase(Locale.ROOT);
                        if (id.toLowerCase(Locale.ROOT).contains(prefix) || path.contains(prefix)) {
                            emit.accept(id);
                            limit++;
                        }
                    }
                }

                // Structures
                if ((filter.equals("all") || filter.equals("structure")) && limit < 60) {
                    Registry<Structure> sreg = getStructureRegistry((ServerLevel) player.level());
                    for (var entry : sreg.entrySet()) {
                        if (limit >= 60) break;
                        ResourceKey<Structure> rk = entry.getKey();
                        String id = rk.location().toString();
                        String path = rk.location().getPath().toLowerCase(Locale.ROOT);
                        if (id.toLowerCase(Locale.ROOT).contains(prefix) || path.contains(prefix)) {
                            emit.accept(id);
                            limit++;
                        }
                    }
                }

                // POIs
                if ((filter.equals("all") || filter.equals("poi")) && limit < 80) {
                    Registry<?> poiReg = player.level().registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE);
                    for (Object o : poiReg.keySet()) {
                        if (limit >= 80) break;
                        if (o instanceof ResourceKey<?> rk) {
                            String id = rk.location().toString();
                            String path = rk.location().getPath().toLowerCase(Locale.ROOT);
                            if (id.toLowerCase(Locale.ROOT).contains(prefix) || path.contains(prefix)) {
                                emit.accept(id);
                                limit++;
                            }
                        }
                    }
                }

            } catch (Exception ignored) {}

            player.sendSystemMessage(Component.literal("================================").withStyle(ChatFormatting.DARK_GRAY));
            event.setCanceled(true);
        }
    }

    public static boolean handleDivinationCommand(ServerPlayer player, String rawInput) {
        String trimmed = rawInput == null ? "" : rawInput.trim();
        if (trimmed.isEmpty()) {
            player.sendSystemMessage(Component.literal("Specify what you wish to divine.").withStyle(ChatFormatting.RED));
            return false;
        }

        boolean hasPositionPrefix = trimmed.regionMatches(true, 0, "position:", 0, "position:".length());
        String queryBody = hasPositionPrefix ? trimmed.substring("position:".length()).trim() : trimmed;
        if (queryBody.isEmpty()) {
            player.sendSystemMessage(Component.literal("Provide a valid target after 'position:'.").withStyle(ChatFormatting.RED));
            return false;
        }

        String searchQuery = queryBody.toLowerCase(Locale.ROOT);
        double divinationLevel = BeyonderUtil.getDivination(player);
        int maxPlayerDistance = computeRange(divinationLevel, DivinationConfig.LARGE_TARGET_RANGE_COEFFICIENT);
        if (hasPositionPrefix && BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.APPRENTICE.get(), 1)) {
            maxPlayerDistance = (int) Math.min(DivinationConfig.MAX_DIVINATION_DISTANCE, maxPlayerDistance * 2.5f);
        }

        MinecraftServer server = player.getServer();
        if (server != null) {
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            for (ServerPlayer targetPlayer : players) {
                if (searchQuery.contains(targetPlayer.getGameProfile().getName().toLowerCase(Locale.ROOT))) {
                    boolean handled = handlePlayerDivination(player, targetPlayer, searchQuery, player.getPersistentData(), maxPlayerDistance, hasPositionPrefix);
                    if (handled) {
                        return true;
                    }
                }
            }
        }

        boolean submitted = false;
        String resourceKey = searchQuery.replace(' ', '_');
        ResourceLocation rl = null;
        try {
            rl = new ResourceLocation(resourceKey);
        } catch (Exception ignored) {}

        if (rl != null) {
            DivinationTargetType type = null;

            if (ForgeRegistries.BLOCKS.containsKey(rl)) {
                type = DivinationTargetType.BLOCK;
            } else if (ForgeRegistries.ENTITY_TYPES.containsKey(rl)) {
                type = DivinationTargetType.ENTITY;
            } else {
                Registry<Biome> biomeReg = player.level().registryAccess().registryOrThrow(Registries.BIOME);
                if (biomeReg.containsKey(ResourceKey.create(Registries.BIOME, rl))) {
                    type = DivinationTargetType.BIOME;
                }
            }

            try {
                Registry<Structure> sreg = player.level().registryAccess().registryOrThrow(Registries.STRUCTURE);
                ResourceKey<Structure> structKey = ResourceKey.create(Registries.STRUCTURE, rl);
                if (sreg.entrySet().stream().anyMatch(e -> e.getKey().equals(structKey))) {
                    type = DivinationTargetType.STRUCTURE;
                }
            } catch (Throwable ignored) {}

            try {
                Registry<?> poiReg = player.level().registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE);
                for (Object o : poiReg.keySet()) {
                    if (o instanceof ResourceKey<?> rk && rk.location().equals(rl)) {
                        type = DivinationTargetType.POI;
                        break;
                    }
                }
            } catch (Throwable ignored) {}

            if (type != null) {
                int maxDistance = computeRangeForType(divinationLevel, type);
                if (hasPositionPrefix && BeyonderUtil.currentPathwayAndSequenceMatchesNoException(player, BeyonderClassInit.APPRENTICE.get(), 1)) {
                    maxDistance = (int) Math.min(DivinationConfig.MAX_DIVINATION_DISTANCE, maxDistance * 2.5f);
                }

                int searchPoints = Math.max(1024, maxDistance * 4);
                int perTickBudget = 256;
                int minChannelTicks = 40;

                DivinationQuery query = new DivinationQuery(
                        type,
                        rl.toString(),
                        maxDistance,
                        searchPoints,
                        perTickBudget,
                        minChannelTicks
                );

                FocusState focusState = resolveFocusState(player);
                DivinationChannelMode channelMode = resolveChannelMode(focusState, DivinationChannelMode.FROZEN);
                double costMultiplier = focusState.submitMultiplier;
                double distanceFactor = Math.pow(Math.max(1.0, maxDistance), DivinationConfig.SUBMIT_COST_DISTANCE_EXPONENT)
                        * DivinationConfig.SUBMIT_COST_DISTANCE_FACTOR;
                int baseCost = (int) Math.ceil(distanceFactor);
                baseCost = Mth.clamp(baseCost, DivinationConfig.SUBMIT_COST_MIN, DivinationConfig.SUBMIT_COST_MAX);
                int submitCost = (int) Math.ceil(baseCost * costMultiplier);
                int available = BeyonderUtil.getSpirituality(player);
                if (available < submitCost) {
                    return false;
                }

                DivinationTaskManager.get().start(player, query, channelMode);
                BeyonderUtil.useSpirituality(player, submitCost);

                Component started = Component.literal("Divination started: ").withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(Component.literal(type.name() + " " + rl).withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(started);

                if (!focusState.hasFocus) {
                    player.sendSystemMessage(Component.literal("Hold a divination focus to steady the threads and reduce upkeep.").withStyle(ChatFormatting.DARK_RED));
                }

                submitted = true;
            }
        }

        if (!submitted) {
            player.sendSystemMessage(
                    Component.literal("No matching registry id for: " + queryBody + ".")
                            .withStyle(ChatFormatting.RED)
                            .append(Component.literal(" Tip: try full ids like 'minecraft:oak_log', 'minecraft:plains', or structure/poi ids (e.g. 'minecraft:village').").withStyle(ChatFormatting.GRAY))
            );
        }

        return submitted;
    }

    private static FocusState resolveFocusState(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        boolean mainFocus = !main.isEmpty() && main.getItem() instanceof DivinationItemBase;
        boolean offFocus = !off.isEmpty() && off.getItem() instanceof DivinationItemBase;
        if (mainFocus || offFocus) {
            return FocusState.FOCUS;
        }
        boolean hasItem = !main.isEmpty() || !off.isEmpty();
        return hasItem ? FocusState.NON_FOCUS_ITEM : FocusState.EMPTY_HANDS;
    }

    private DivinationChannelMode resolveChannelMode(ServerPlayer player) {
        return resolveChannelMode(resolveFocusState(player), defaultChannelMode());
    }

    private static DivinationChannelMode resolveChannelMode(FocusState focusState, DivinationChannelMode focusMode) {
        return focusState.hasFocus ? focusMode : DivinationChannelMode.LIVE;
    }

    private enum FocusState {
        FOCUS(true, DivinationConfig.SUBMIT_MULTIPLIER_FOCUS, DivinationConfig.CHANNEL_MIN_COST_FOCUS),
        NON_FOCUS_ITEM(false, DivinationConfig.SUBMIT_MULTIPLIER_NON_FOCUS, DivinationConfig.CHANNEL_MIN_COST_NON_FOCUS),
        EMPTY_HANDS(false, DivinationConfig.SUBMIT_MULTIPLIER_EMPTY, DivinationConfig.CHANNEL_MIN_COST_EMPTY);

        final boolean hasFocus;
        final double submitMultiplier;
        final int channelMinCost;

        FocusState(boolean hasFocus, double submitMultiplier, int channelMinCost) {
            this.hasFocus = hasFocus;
            this.submitMultiplier = submitMultiplier;
            this.channelMinCost = channelMinCost;
        }
    }

    private static boolean handlePlayerDivination(ServerPlayer player, ServerPlayer targetPlayer, String message, CompoundTag tag, int maxDistance, boolean position) {
        boolean spatialIntegration = true;
        if (BeyonderUtil.currentPathwayAndSequenceMatchesNoException(targetPlayer, BeyonderClassInit.APPRENTICE.get(), 3)) {
            if (BeyonderUtil.getSequence(player) != 0 && BeyonderUtil.getSequence(player) != 1) {
                spatialIntegration = false;
            }
        }

        if (!spatialIntegration) {
            player.sendSystemMessage(Component.literal("The target can't have divination used against them at your sequence")
                    .withStyle(ChatFormatting.RED));
            return true;
        }
        if (BeyonderUtil.isConcealed(targetPlayer)) {
            player.sendSystemMessage(Component.literal("The target is concealed and can't be divined about.").withStyle(ChatFormatting.RED));
            return true;
        }

        // Use PositionUtils to calculate distance
        double distance = PositionUtils.getDistance(player.blockPosition(), targetPlayer.blockPosition());

        if (distance > maxDistance * 10 || BeyonderUtil.getAntiDivination(targetPlayer) > BeyonderUtil.getDivination(player)) {
            player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() +
                    " is too far away or has anti-divination too high for you"));
            return true;
        }
        int amountToCorrupt = (BeyonderUtil.getSequence(player) - BeyonderUtil.getSequence(targetPlayer) * 25);
        boolean startedLocationTask = false;
        if (message.contains("sequence")) {
            handleSequenceDivination(player, targetPlayer, tag, amountToCorrupt);
        } else if (message.contains("location") || message.contains("coordinates")) {
            startPlayerLocationRibbonTask(player, targetPlayer, maxDistance);
            startedLocationTask = true;
            handleLocationDivination(player, targetPlayer, tag, amountToCorrupt);
        } else if (message.contains("inventory") || message.contains("item")) {
            handleInventoryDivination(player, targetPlayer, tag, amountToCorrupt);
        } else if (message.contains("health")) {
            handleHealthDivination(player, targetPlayer, tag, amountToCorrupt);
        } else if (message.contains("pathway")) {
            handlePathwayDivination(player, targetPlayer, tag, amountToCorrupt);
        } else if (message.contains("luck") || message.contains("fortune") ||
                message.contains("unluck") || message.contains("misfortune")) {
            handleLuckDivination(player, targetPlayer, tag, amountToCorrupt);
        }
        if (position) {
            if (!startedLocationTask) {
                startPlayerLocationRibbonTask(player, targetPlayer, maxDistance);
                startedLocationTask = true;
            }
            handleLocationDivination(player, targetPlayer, tag, 0);
            if (message.toLowerCase().contains("tear")) {
                SpaceRiftEntity rift = new SpaceRiftEntity(EntityInit.SPACE_RIFT_ENTITY.get(), targetPlayer.level());
                rift.setOwner(player);
                rift.teleportTo(targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ());
                BeyonderUtil.setScale(rift, 6 - BeyonderUtil.getSequence(player));
                rift.setMaxLife((int) (float) BeyonderUtil.getDamage(player, ItemInit.SPATIAL_TEARING.get()));
                targetPlayer.level().addFreshEntity(rift);
            } else if (message.toLowerCase().contains("to me")) {
                Level destination = player.level();
                BeyonderUtil.teleportEntity(targetPlayer, destination, player.getX(), player.getY(), player.getZ());
            } else if (message.toLowerCase().contains("to them")) {
                Level destination = targetPlayer.level();
                BeyonderUtil.teleportEntity(player, destination, targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ());
            } else if (message.toLowerCase().contains("seal")) {
                SpatialCageEntity.setSealed(targetPlayer, player, BeyonderUtil.getSequence(player) - 1, (int) (float) BeyonderUtil.getDamage(player, ItemInit.SPATIAL_CAGE.get()));
            }
        }
        int sequence = BeyonderUtil.getSequence(player);
        int targetSequence = BeyonderUtil.getSequence(targetPlayer);
        float amount = Math.max(1000, 10000 - (targetSequence * 2500));
        if (sequence == 0) {
            amount *= 0.75f;
        }
        BeyonderUtil.useSpirituality(player, (int) amount);
        return true;
    }

    private static void startPlayerLocationRibbonTask(ServerPlayer player, ServerPlayer targetPlayer, int maxDistance) {
        if (player == null || targetPlayer == null) {
            return;
        }
        int range = Math.max(1, maxDistance);
        int searchPoints = Math.max(1024, range * 4);
        int perTickBudget = 256;
        int minChannelTicks = 40;
        DivinationQuery query = new DivinationQuery(
                DivinationTargetType.PLAYER,
                targetPlayer.getUUID().toString(),
                range,
                searchPoints,
                perTickBudget,
                minChannelTicks
        );
        FocusState focusState = resolveFocusState(player);
        DivinationChannelMode channelMode = resolveChannelMode(focusState, DivinationChannelMode.FROZEN);
        DivinationTaskManager.get().start(player, query, channelMode);
    }

    private static int computeRangeForType(double divinationLevel, DivinationTargetType type) {
        double coefficient = switch (type) {
            case BLOCK, ENTITY -> DivinationConfig.BLOCK_ENTITY_RANGE_COEFFICIENT;
            case POI, STRUCTURE, BIOME, PLAYER -> DivinationConfig.LARGE_TARGET_RANGE_COEFFICIENT;
        };
        return Math.max(1, computeRange(divinationLevel, coefficient));
    }

    private static int computeRange(double divinationLevel, double coefficient) {
        if (divinationLevel >= DivinationConfig.MAX_DIVINATION_LEVEL) {
            return DivinationConfig.MAX_DIVINATION_DISTANCE;
        }
        double radius = coefficient * Math.pow(Math.max(1.0, divinationLevel), DivinationConfig.RANGE_EXPONENT);
        radius = Math.min(radius, DivinationConfig.MAX_DIVINATION_DISTANCE);
        return Math.max(1, (int) Math.ceil(radius));
    }

    private static void handleSequenceDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (shouldApplyCorruption(player, targetPlayer)) {
            tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt);
            targetPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " divined about you")
                    .withStyle(ChatFormatting.RED));
        }
        player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() + "'s sequence is " +
                BeyonderUtil.getSequence(targetPlayer)));
    }

    private static void handleLocationDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (shouldApplyCorruption(player, targetPlayer)) {
            tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt);
            targetPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " divined about you")
                    .withStyle(ChatFormatting.RED));
        }
        Vec3 precise = targetPlayer.position();
        long coordSeed = player.getUUID().getMostSignificantBits() ^ targetPlayer.getUUID().getLeastSignificantBits();
        Vec3 reported = DivinationTaskManager.computeReportedPlayerCoordinates(precise, coordSeed);
        if (reported == null) {
            reported = precise;
        }
        int targetX = reported == null ? (int) targetPlayer.getX() : Mth.floor(reported.x);
        int targetY = reported == null ? (int) targetPlayer.getY() : Mth.floor(reported.y);
        int targetZ = reported == null ? (int) targetPlayer.getZ() : Mth.floor(reported.z);
        player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() + "'s location is " + targetX + ", " + targetY + ", " + targetZ).withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.BOLD));
    }

    private static void handleInventoryDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (shouldApplyCorruption(player, targetPlayer)) {
            tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt * 2);
            targetPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " divined about you")
                    .withStyle(ChatFormatting.RED));
        }

        StringBuilder inventoryMessage = new StringBuilder();
        boolean hasItems = false;
        for (int i = 0; i < targetPlayer.getInventory().getContainerSize(); i++) {
            ItemStack itemStack = targetPlayer.getInventory().getItem(i);
            if (!itemStack.isEmpty()) {
                hasItems = true;
                inventoryMessage.append("\n- ").append(itemStack.getDisplayName().getString());
            }
        }

        if (hasItems) {
            String playerName = targetPlayer.getName().getString();
            player.sendSystemMessage(Component.literal(playerName + "'s inventory contains:")
                    .withStyle(ChatFormatting.BOLD)
                    .append(Component.literal(inventoryMessage.toString()).withStyle(ChatFormatting.AQUA)));
        } else {
            player.sendSystemMessage(Component.literal("The target player's inventory is empty.")
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    private static void handleHealthDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (shouldApplyCorruption(player, targetPlayer)) {
            tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt);
        }
        player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() + "'s health is " +
                targetPlayer.getHealth()));
    }

    private static void handlePathwayDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (BeyonderUtil.getPathway(targetPlayer) != null) {
            if (shouldApplyCorruption(player, targetPlayer)) {
                tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt * 0.75);
                targetPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " divined about you")
                        .withStyle(ChatFormatting.RED));
            }
            player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() + "'s pathway is " +
                    BeyonderUtil.getPathway(targetPlayer).toString()));
        } else {
            player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() + " has no pathway"));
        }
    }

    private static void handleLuckDivination(ServerPlayer player, ServerPlayer targetPlayer, CompoundTag tag, int amountToCorrupt) {
        if (shouldApplyCorruption(player, targetPlayer)) {
            tag.putDouble("corruption", tag.getDouble("corruption") + amountToCorrupt * 0.75);
            targetPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " divined about you")
                    .withStyle(ChatFormatting.RED));
        }
        player.sendSystemMessage(Component.literal(targetPlayer.getName().getString() +
                "'s luck and misfortune is " + targetPlayer.getPersistentData().getDouble("luck") +
                " luck and " + targetPlayer.getPersistentData().getDouble("misfortune") + " misfortune"));
    }

    private static boolean shouldApplyCorruption(ServerPlayer player, ServerPlayer targetPlayer) {
        return (BeyonderUtil.getSequence(player) > 4 && BeyonderUtil.getSequence(targetPlayer) <= 4) ||
                (BeyonderUtil.getSequence(targetPlayer) == 0 && BeyonderUtil.getSequence(player) > 1);
    }

    // === The legacy biome/structure helpers remain for now (not invoked by the new async flow). ===

    private static boolean handleBiomeSearch(ServerPlayer player, String message, int maxDistance) {
        Registry<Biome> biomeRegistry = player.level().registryAccess().registryOrThrow(Registries.BIOME);
        ResourceKey<Biome> targetBiomeKey = null;

        for (Map.Entry<ResourceKey<Biome>, Biome> entry : biomeRegistry.entrySet()) {
            ResourceKey<Biome> biomeKey = entry.getKey();
            ResourceLocation biomeId = biomeKey.location();
            String path = biomeId.getPath().toLowerCase(Locale.ROOT);
            String namespaceAndPath = biomeId.toString().toLowerCase(Locale.ROOT);

            if (path.equals(message) || namespaceAndPath.equals(message)) {
                targetBiomeKey = biomeKey;
                break;
            }
        }

        if (targetBiomeKey != null) {
            BlockPos origin = player.blockPosition();
            int radius = maxDistance;
            int step = 16; // Chunk step to make it not too heavy
            BlockPos closest = null;
            double closestDist = Double.MAX_VALUE;

            for (int dx = -radius; dx <= radius; dx += step) {
                for (int dz = -radius; dz <= radius; dz += step) {
                    BlockPos checkPos = origin.offset(dx, 0, dz);
                    ResourceKey<Biome> biomeAtPosKey = player.level().getBiome(checkPos).unwrapKey().orElse(null);
                    if (biomeAtPosKey != null && biomeAtPosKey.equals(targetBiomeKey)) {
                        double distSq = checkPos.distSqr(origin);
                        if (distSq < closestDist) {
                            closest = checkPos;
                            closestDist = distSq;
                        }
                    }
                }
            }

            if (closest != null) {
                String biomeName = Component.translatable("biome." + targetBiomeKey.location().getNamespace() +
                        "." + targetBiomeKey.location().getPath()).getString();
                BeyonderUtil.useSpirituality(player, maxDistance * 4);
                player.sendSystemMessage(Component.literal("Nearest " + biomeName + " found at: ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(closest.toShortString()).withStyle(ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Component.literal("Biome found but no nearby instance within 500 blocks.")
                        .withStyle(ChatFormatting.RED));
            }
            return true;
        }
        return false;
    }

    private static boolean handleStructureSearch(ServerPlayer player, ServerLevel serverLevel, ResourceLocation resourceLocation, int maxDistance) {
        Registry<Structure> structureRegistry = getStructureRegistry(serverLevel);
        ResourceKey<Structure> structureResourceKey = ResourceKey.create(Registries.STRUCTURE, resourceLocation);
        TagKey<Structure> structureTagKey = TagKey.create(Registries.STRUCTURE, resourceLocation);

        boolean isTag = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(structureTagKey.location());
        boolean isResource = structureRegistry.containsKey(structureResourceKey);

        if (isResource) {
            return handleExactStructureSearch(player, serverLevel, structureResourceKey, maxDistance);
        } else if (isTag) {
            return handleStructureTagSearch(player, serverLevel, structureTagKey, maxDistance);
        } else {
            return handlePartialStructureSearch(player, serverLevel, structureRegistry, resourceLocation, maxDistance);
        }
    }

    private static boolean handleExactStructureSearch(ServerPlayer player, ServerLevel serverLevel, ResourceKey<Structure> structureResourceKey, int maxDistance) {
        int searchRadius = maxDistance * 2;
        BlockPos playerPos = player.blockPosition();
        BlockPos nearestStructurePos = serverLevel.findNearestMapStructure(
                TagKey.create(Registries.STRUCTURE, structureResourceKey.location()),
                playerPos,
                searchRadius,
                false
        );

        if (nearestStructurePos != null) {
            double distance = PositionUtils.getDistance(playerPos, nearestStructurePos);
            String structureName = structureResourceKey.location().getPath().replace('_', ' ');

            if (distance <= searchRadius) {
                BeyonderUtil.useSpirituality(player, maxDistance * 4);
                player.sendSystemMessage(Component.literal("Found " + structureName + " near: ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(Component.literal("X: " + nearestStructurePos.getX() + " Z: " + nearestStructurePos.getZ())
                                .withStyle(ChatFormatting.GREEN)));
            } else {
                player.sendSystemMessage(Component.literal("No " + structureName + " found")
                        .withStyle(ChatFormatting.RED));
            }
        } else {
            player.sendSystemMessage(Component.literal("No " + structureResourceKey.location().getPath().replace('_', ' ') + " found")
                    .withStyle(ChatFormatting.RED));
        }
        return true;
    }

    private static boolean handleStructureTagSearch(ServerPlayer player, ServerLevel serverLevel, TagKey<Structure> structureTagKey, int maxDistance) {
        int searchRadius = maxDistance * 2;
        BlockPos playerPos = player.blockPosition();
        HolderSet<Structure> structuresInTag = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getTag(structureTagKey).orElse(null);

        if (structuresInTag != null) {
            boolean foundAny = false;
            for (Holder<Structure> structureHolder : structuresInTag) {
                if (structureHolder.unwrapKey().isPresent()) {
                    ResourceKey<Structure> key = structureHolder.unwrapKey().get();
                    TagKey<Structure> structureTypeTag = TagKey.create(Registries.STRUCTURE, key.location());
                    BlockPos nearestPos = serverLevel.findNearestMapStructure(structureTypeTag, playerPos, searchRadius, false);

                    if (nearestPos != null) {
                        foundAny = true;
                        String structureName = key.location().getPath().replace('_', ' ');
                        double distance = PositionUtils.getDistance(playerPos, nearestPos);

                        if (distance <= searchRadius) {
                            BeyonderUtil.useSpirituality(player, maxDistance * 4);
                            player.sendSystemMessage(Component.literal("Found " + structureName + " near: ")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                                    .append(Component.literal("X: " + nearestPos.getX() + " Z: " + nearestPos.getZ())
                                            .withStyle(ChatFormatting.GREEN)));
                        } else {
                            player.sendSystemMessage(Component.literal("No " + structureName + " found")
                                    .withStyle(ChatFormatting.RED));
                        }
                        break;
                    }
                }
            }
            if (!foundAny) {
                player.sendSystemMessage(Component.literal("No structures from tag " +
                        structureTagKey.location().getPath().replace('_', ' ') +
                        " found within " + searchRadius + " blocks").withStyle(ChatFormatting.RED));
            }
        }
        return true;
    }

    private static boolean handlePartialStructureSearch(ServerPlayer player, ServerLevel serverLevel, Registry<Structure> structureRegistry, ResourceLocation resourceLocation, int maxDistance) {
        String searchName = resourceLocation.getPath().toLowerCase(Locale.ROOT);
        boolean structureFound = false;

        for (Map.Entry<ResourceKey<Structure>, Structure> entry : structureRegistry.entrySet()) {
            ResourceKey<Structure> key = entry.getKey();
            String structurePath = key.location().getPath().toLowerCase(Locale.ROOT);

            if (structurePath.contains(searchName)) {
                structureFound = true;
                BlockPos playerPos = player.blockPosition();
                BlockPos nearestStructurePos = serverLevel.findNearestMapStructure(
                        TagKey.create(Registries.STRUCTURE, key.location()),
                        playerPos,
                        maxDistance * 2,
                        false
                );

                if (nearestStructurePos != null) {
                    String structureName = key.location().getPath().replace('_', ' ');
                    double distance = PositionUtils.getDistance(playerPos, nearestStructurePos);
                    int searchRadius = maxDistance * 2;

                    if (distance <= searchRadius) {
                        BeyonderUtil.useSpirituality(player, maxDistance * 4);
                        player.sendSystemMessage(Component.literal("Found " + structureName + " near: ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(Component.literal("X: " + nearestStructurePos.getX() + " Z: " + nearestStructurePos.getZ())
                                        .withStyle(ChatFormatting.GREEN)));
                    } else {
                        player.sendSystemMessage(Component.literal("No " + structureName + " found")
                                .withStyle(ChatFormatting.RED));
                    }
                    break;
                }
            }
        }
        return structureFound;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Use in order to gauge the danger around you, with the more damage this item takes, the higher the danger level.")
                .withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.literal("Run /divinate <registry id> to locate blocks, entities, biomes, structures, or POIs.")
                .withStyle(ChatFormatting.GREEN).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("For modded content, use the full namespaced id such as /divinate lotm:corpse_cathedral.")
                .withStyle(ChatFormatting.AQUA).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("You can also type in a player's name followed by either (sequence, location, inventory, luck, misfortune, health, or pathway) to get that data")
                .withStyle(ChatFormatting.LIGHT_PURPLE).withStyle(ChatFormatting.BOLD));
        tooltipComponents.add(Component.literal("Be warned, if you try to divine information about a player who is many sequences above you, they might know.")
                .withStyle(ChatFormatting.RED).withStyle(ChatFormatting.BOLD));
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);
    }
}
