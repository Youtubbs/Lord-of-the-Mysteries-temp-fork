package net.swimmingtuna.lotm.blocks.stations.ritual_table.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.items.ItemStackHandler;
import net.swimmingtuna.lotm.beyonder.api.BeyonderClass;
import net.swimmingtuna.lotm.blocks.StructureBlockEntity;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EFunctions;
import net.swimmingtuna.lotm.events.NewEventLoop.EventManager.EventManager;
import net.swimmingtuna.lotm.init.BlockEntityInit;
import net.swimmingtuna.lotm.init.ItemInit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

import java.util.ArrayList;
import java.util.List;

public class RitualTableBlockEntity extends StructureBlockEntity implements GeoBlockEntity {
    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
    private final ItemStackHandler itemHandler = new ItemStackHandler(6) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null) {
                if (!level.isClientSide) {
                    level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
                }
            }
        }
    };

    private final int CANDLE_1_SLOT = 0;
    private final int CANDLE_2_SLOT = 1;
    private final int CANDLE_3_SLOT = 2;
    private final int SACRIFICE_1_SLOT = 3;
    private final int SACRIFICE_2_SLOT = 4;
    private final int PAPER_SLOT = 5;

    private int particleTickCounter = 0;
    private List<ParticleSpawnData> particleDataList = null;
    protected final ContainerData data;
    private int progress = 0;

    public RitualTableBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityInit.RITUAL_TABLE_BLOCK_ENTITY.get(), pPos, pBlockState);
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return progress;
            }

            @Override
            public void set(int pIndex, int pValue) {
                if (pIndex == 0) {
                    progress = pValue;
                }
            }

            @Override
            public int getCount() {
                return 1;
            }
        };
    }

    public static void doRitual(LivingEntity entity, int candles, ItemStack[] sacrifices, RitualTableBlockEntity blockEntity) {
        if (candles == 3) {
            CompoundTag tag = entity.getPersistentData();
            BeyonderClass deity = RitualUtil.getDeity(sacrifices);
            String pray = blockEntity.getPaper().getDisplayName().getString().replace("[", "").replace("]", "");
            if (deity == null) {
                if (entity instanceof Player player)
                    player.displayClientMessage(Component.literal("No Deity answered your call.").withStyle(ChatFormatting.BLACK).withStyle(ChatFormatting.BOLD), true);
                return;
            }
            String answer = RitualUtil.getAnswer(deity, pray);
            if (answer == null) {
                if (entity instanceof Player player)
                    player.displayClientMessage(Component.literal("The " + RitualUtil.getDeityName(deity) + " didn't answer your call.").withStyle(ChatFormatting.BLACK).withStyle(ChatFormatting.BOLD), true);
                return;
            }
            tag.putInt("prayTimerTick", 240);
            tag.putString("pathwayPraying", deity.sequenceNames().get(9).toLowerCase().replace(" ", "_"));
            tag.putString("prayType", answer);
            EventManager.addToRegularLoop(entity, EFunctions.RITUAL_PRAY_MESSAGES_TICK.get());
            blockEntity.setProgress(1);
        }
    }

    @Override
    public void tick(Level level, BlockPos pos, BlockState state) {
        super.tick(level, pos, state);

        particleTick();
        updateStates();

        if (progress > 0) {
            if (particleDataList == null && progress == 1) {
                ItemStack[] sacrifices = getSacrifices();
                BeyonderClass deity = RitualUtil.getDeity(sacrifices);
                if (deity != null) {
                    float[][] relativePositions = {
                            {0.5625f, 1.4375f, 0.25f},
                            {0f, 1.4375f, 0.875f},
                            {-0.5625f, 1.4375f, 0.25f}
                    };

                    float[][] positions = rotatePositions(relativePositions, state, getBlockPos());
                    spawnParticles(deity, 180, positions);
                }
            }

            progress++;

            if (progress == 179) {
                ItemStack[] sacrifices = getSacrifices();
                BeyonderClass deity = RitualUtil.getDeity(sacrifices);
                if (deity != null) {
                    spawnSphereExplosion(deity);
                }
            }

            if (progress >= 180) {
                progress = 0;
                particleDataList = null;
                clearSlots();
            }
        }
    }

    public void spawnParticles(BeyonderClass pathway, int lifetimeTicks, float[][] positions) {
        ChatFormatting color = pathway.getColorFormatting();
        Integer colorValue = color.getColor();
        if (colorValue == null) {
            colorValue = 0xFFFFFF;
        }
        float r = ((colorValue >> 16) & 0xFF) / 255.0f;
        float g = ((colorValue >> 8) & 0xFF) / 255.0f;
        float b = (colorValue & 0xFF) / 255.0f;

        DustParticleOptions particleOptions = new DustParticleOptions(
                new Vector3f(r, g, b),
                1.0f
        );

        this.particleDataList = new ArrayList<>();
        for (float[] pos : positions) {
            this.particleDataList.add(new ParticleSpawnData(particleOptions, pos[0], pos[1], pos[2], lifetimeTicks));
        }
        this.particleTickCounter = 0;
    }

    public void particleTick() {
        if (particleDataList != null && level != null && !level.isClientSide) {
            if (particleTickCounter < particleDataList.get(0).lifetimeTicks) {
                if (particleTickCounter % 2 == 0) {
                    for (ParticleSpawnData data : particleDataList) {
                        ((ServerLevel) level).sendParticles(
                                data.options,
                                data.x, data.y, data.z,
                                1, 0, 0, 0, 0
                        );
                    }
                }
                particleTickCounter++;
            } else {
                particleDataList = null;
            }
        }
    }

    private void spawnSphereExplosion(BeyonderClass deity) {
        if (level == null || level.isClientSide) return;

        ChatFormatting color = deity.getColorFormatting();
        Integer colorValue = color.getColor();
        if (colorValue == null) {
            colorValue = 0xFFFFFF;
        }

        float r = ((colorValue >> 16) & 0xFF) / 255.0f;
        float g = ((colorValue >> 8) & 0xFF) / 255.0f;
        float b = (colorValue & 0xFF) / 255.0f;

        DustParticleOptions particleOptions = new DustParticleOptions(
                new Vector3f(r, g, b),
                1.0f
        );

        float[][] relativePositions = {
                {0.5625f, 1.4375f, 0.25f},
                {0f, 1.4375f, 0.875f},
                {-0.5625f, 1.4375f, 0.25f}
        };

        BlockState state = level.getBlockState(worldPosition);
        float[][] candlePositions = rotatePositions(relativePositions, state, getBlockPos());

        int particleCount = 30;
        double radius = 0.5;

        for (float[] candlePos : candlePositions) {
            double centerX = candlePos[0];
            double centerY = candlePos[1];
            double centerZ = candlePos[2];

            for (int i = 0; i < particleCount; i++) {
                double theta = Math.random() * 2 * Math.PI;
                double phi = Math.acos(2 * Math.random() - 1);

                double x = radius * Math.sin(phi) * Math.cos(theta);
                double y = radius * Math.sin(phi) * Math.sin(theta);
                double z = radius * Math.cos(phi);

                ((ServerLevel) level).sendParticles(
                        particleOptions,
                        centerX, centerY, centerZ,
                        1,
                        x * 0.3, y * 0.3, z * 0.3,
                        0.1
                );
            }
        }
    }

    private float[][] rotatePositions(float[][] relativePositions, BlockState state, BlockPos blockPos) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);

        float[][] worldPositions = new float[relativePositions.length][3];

        for (int i = 0; i < relativePositions.length; i++) {
            float x = relativePositions[i][0];
            float y = relativePositions[i][1];
            float z = relativePositions[i][2];

            float rotatedX, rotatedZ, offsetX, offsetZ;
            switch (facing) {
                case NORTH:
                    rotatedX = x;
                    rotatedZ = z;
                    offsetX = 0;
                    offsetZ = 0;
                    break;
                case EAST:
                    rotatedX = -z;
                    rotatedZ = x;
                    offsetX = 1;
                    offsetZ = 0;
                    break;
                case SOUTH:
                    rotatedX = -x;
                    rotatedZ = -z;
                    offsetX = 1;
                    offsetZ = 1;
                    break;
                case WEST:
                    rotatedX = z;
                    rotatedZ = -x;
                    offsetX = 0;
                    offsetZ = 1;
                    break;
                default:
                    rotatedX = x;
                    rotatedZ = z;
                    offsetX = 0;
                    offsetZ = 0;
            }

            worldPositions[i][0] = blockPos.getX() + rotatedX + offsetX;
            worldPositions[i][1] = blockPos.getY() + y;
            worldPositions[i][2] = blockPos.getZ() + rotatedZ + offsetZ;
        }

        return worldPositions;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public void clearSlots() {
        itemHandler.setStackInSlot(SACRIFICE_1_SLOT, ItemStack.EMPTY);
        itemHandler.setStackInSlot(SACRIFICE_2_SLOT, ItemStack.EMPTY);
        itemHandler.setStackInSlot(PAPER_SLOT, ItemStack.EMPTY);
    }

    public boolean setCandle() {
        if (level != null) {
            int[] candleSlots = {CANDLE_1_SLOT, CANDLE_2_SLOT, CANDLE_3_SLOT};
            for (int slot : candleSlots) {
                if (itemHandler.getStackInSlot(slot).isEmpty()) {
                    itemHandler.setStackInSlot(slot, Items.CANDLE.getDefaultInstance());
                    setChanged();
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateStates();
                    return true;
                }
            }
        }
        return false;
    }

    public void setPaper(ItemStack paper) {
        if (level != null) {
            if (itemHandler.getStackInSlot(PAPER_SLOT).isEmpty()) {
                ItemStack ritualPaper = paper.copy();
                ritualPaper.setCount(1);
                itemHandler.setStackInSlot(PAPER_SLOT, ritualPaper);
                paper.shrink(1);
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateStates();
            }
        }
        ;
    }

    public void setSacrificeItem(ItemStack item) {
        if (level != null) {

            int[] sacrificeSlots = {SACRIFICE_1_SLOT, SACRIFICE_2_SLOT};
            for (int slot : sacrificeSlots) {
                if (itemHandler.getStackInSlot(slot).isEmpty()) {
                    ItemStack ritualItem = item.copy();
                    ritualItem.setCount(1);
                    itemHandler.setStackInSlot(slot, ritualItem);
                    item.shrink(1);
                    setChanged();
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateStates();
                    return;
                }
            }
        }
    }

    public void removeLastItem() {
        if (level != null) {
            for (int i = itemHandler.getSlots() - 1; i >= 0; i--) {
                if (!itemHandler.getStackInSlot(i).isEmpty()) {
                    ItemEntity entity = new ItemEntity(level, this.worldPosition.getX(), this.worldPosition.getY() + 1.0, this.worldPosition.getZ(), itemHandler.getStackInSlot(i));
                    itemHandler.extractItem(i, 1, false);
                    level.addFreshEntity(entity);
                    setChanged();
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateStates();
                    return;
                }
            }
        }
    }

    public int getDataCandles() {
        if (level != null && level.getBlockState(worldPosition).getBlock() instanceof RitualTableBlock)
            return level.getBlockState(worldPosition).getValue(RitualTableBlock.CANDLE);
        return 0;
    }

    public boolean getDataPaper() {
        if (level != null && level.getBlockState(worldPosition).getBlock() instanceof RitualTableBlock)
            return level.getBlockState(worldPosition).getValue(RitualTableBlock.PAPER);
        return false;
    }

    public void updateStates() {
        Level level = this.level;
        if (level != null && !level.isClientSide()) {
            BlockState state = level.getBlockState(worldPosition);
            Block block = state.getBlock();
            if (block instanceof RitualTableBlock) {
                int candles = 0;
                for (int i = 0; i <= CANDLE_3_SLOT; i++) {
                    if (!itemHandler.getStackInSlot(i).isEmpty()) {
                        candles++;
                    }
                }
                boolean paper = !itemHandler.getStackInSlot(PAPER_SLOT).isEmpty();
                BlockState newState = state.setValue(RitualTableBlock.CANDLE, candles)
                        .setValue(RitualTableBlock.PAPER, paper);
                level.setBlock(worldPosition, newState, 3);
            }
        }
    }


    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "candle_controller", 0, this::candlePredicate));
        controllers.add(new AnimationController<>(this, "paper_controller", 0, this::paperPredicate));
    }

    private PlayState candlePredicate(AnimationState<RitualTableBlockEntity> animationState) {
        AnimationController<RitualTableBlockEntity> controller = animationState.getController();
        if (getDataCandles() > 0)
            controller.setAnimation(RawAnimation.begin().then("candle_" + getDataCandles(), Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    private PlayState paperPredicate(AnimationState<RitualTableBlockEntity> animationState) {
        AnimationController<RitualTableBlockEntity> controller = animationState.getController();
        if (getDataPaper()) controller.setAnimation(RawAnimation.begin().then("paper", Animation.LoopType.LOOP));
        else return PlayState.STOP;
        return PlayState.CONTINUE;
    }

    public ItemStack[] getSacrifices() {
        return new ItemStack[]{itemHandler.getStackInSlot(SACRIFICE_1_SLOT), itemHandler.getStackInSlot(SACRIFICE_2_SLOT)};
    }

    public ItemStack getPaper() {
        return itemHandler.getStackInSlot(PAPER_SLOT);
    }

    public void drops() {
        if (level != null) {
            SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots() + 1);
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                inventory.setItem(i, itemHandler.getStackInSlot(i));
            }
            if (this.getMasterPos(this.worldPosition).equals(this.worldPosition))
                inventory.setItem(itemHandler.getSlots(), new ItemStack(ItemInit.RITUAL_TABLE.get()));
            Containers.dropContents(this.level, this.worldPosition, inventory);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        tag.put("inventory", itemHandler.serializeNBT());
        tag.putInt("ritual_table_progress", progress);
        super.saveAdditional(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("inventory"));
        }
        progress = tag.getInt("ritual_table_progress");
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    private static class ParticleSpawnData {
        DustParticleOptions options;
        double x, y, z;
        int lifetimeTicks;

        ParticleSpawnData(DustParticleOptions options, double x, double y, double z, int lifetimeTicks) {
            this.options = options;
            this.x = x;
            this.y = y;
            this.z = z;
            this.lifetimeTicks = lifetimeTicks;
        }
    }
}