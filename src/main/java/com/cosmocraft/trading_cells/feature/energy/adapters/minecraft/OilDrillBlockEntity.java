package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineBlockEntity;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticSnapshot;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Single authoritative oil rig storage; bounded vertical exploration and deployment. */
public final class OilDrillBlockEntity extends PortableMachineBlockEntity {
    public static final int ENERGY_CAPACITY = 16000;
    public static final int TANK_CAPACITY = 8000;
    public static final int FE_PER_TICK = 20;
    public static final int BATCH_TICKS = 100;
    public static final int BATCH_AMOUNT = 1000;

    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(ENERGY_CAPACITY, 1024, 0) {
        @Override public int insert(int amount, TransactionContext transaction) {
            return structureValid() ? super.insert(amount, transaction) : 0;
        }
        @Override protected void onEnergyChanged(int previous) { setChanged(); }
    };
    private final FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, TANK_CAPACITY) {
        @Override public boolean isValid(int index, FluidResource resource) {
            return index == 0 && resource.equals(oil());
        }
        @Override public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0; // Production only; external pipes may extract but not insert.
        }
        @Override public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return structureValid() ? super.extract(index, resource, amount, transaction) : 0;
        }
        @Override protected void onContentsChanged(int index, FluidStack previous) {
            setChanged();
            if (level != null && !level.isClientSide()
                    && (previous.getAmount() == TANK_CAPACITY) != (storedOil() == TANK_CAPACITY)) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    };
    private int progress;
    private int depth;
    private int deployed;
    private int scanDelay;
    private int scanY = Integer.MAX_VALUE;
    private static final int SCAN_BUDGET = 64;
    private boolean visualDirty;
    private boolean formed;
    private int motion;
    private long motionTick;
    private int motionDepth;
    private float motionAngle;
    private boolean rebaseMotion;

    public boolean structureValid() { return OilRigPattern.formed(this); }
    public boolean formed() { return formed; }
    public int depth() { return depth; }
    public int deployed() { return deployed; }
    public int motion() { return motion; }
    public long motionTick() { return motionTick; }
    public int motionDepth() { return motionDepth; }
    public float motionAngle() { return motionAngle; }

    public void showGuide(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("message.trading_cells.oil_rig.depth", depth, deployed));
        player.sendSystemMessage(Component.translatable("message.trading_cells.oil_drill.status",
                storedFE(), ENERGY_CAPACITY, storedOil(), TANK_CAPACITY, progress, BATCH_TICKS));
    }

    private void updateMotion(int mode) {
        if (motion != mode || rebaseMotion) {
            if (!rebaseMotion && motion != 0) {
                motionAngle = (motionAngle + Math.max(0, level.getGameTime() - motionTick) * 4F) % 360F;
            }
            rebaseMotion = false;
            motion = mode;
            motionTick = level.getGameTime();
            motionDepth = deployed;
            visualDirty = true;
            setChanged();
        }
    }

    private void validateTarget() {
        if (depth > 0 && depth <= worldPosition.getY() - level.getMinY()
                && level.getBlockState(worldPosition.below(depth)).is(OilRegistration.DEPOSIT.get())) {
            return;
        }
        if (depth != 0) {
            depth = deployed = progress = 0;
            scanDelay = 0;
            scanY = Integer.MAX_VALUE;
            rebaseMotion = true;
            visualDirty = true;
            setChanged();
        }
        if (level.getBlockState(worldPosition.below()).is(OilRegistration.DEPOSIT.get())) {
            setTarget(1);
            return;
        }
        if (scanY == Integer.MAX_VALUE) {
            if (scanDelay-- > 0) {
                return;
            }
            scanY = worldPosition.getY() - 1;
        }
        var pos = new BlockPos.MutableBlockPos();
        for (int checked = 0; checked < SCAN_BUDGET && scanY >= level.getMinY(); checked++, scanY--) {
            pos.set(worldPosition.getX(), scanY, worldPosition.getZ());
            if (level.getBlockState(pos).is(OilRegistration.DEPOSIT.get())) {
                setTarget(worldPosition.getY() - scanY);
                return;
            }
        }
        if (scanY < level.getMinY()) {
            scanY = Integer.MAX_VALUE;
            scanDelay = 100;
        }
    }

    private void setTarget(int targetDepth) {
        depth = targetDepth;
        scanY = Integer.MAX_VALUE;
        rebaseMotion = true;
        visualDirty = true;
        setChanged();
    }

    /** A paused machine still validates its structure and refreshes the client state. */
    public void tickRig() {
        if (isPausedByRedstone()) {
            refreshFormation();
            updateMotion(0);
            flushVisual();
        } else {
            processTick();
        }
    }

    private boolean refreshFormation() {
        boolean valid = structureValid();
        if (formed != valid) {
            formed = valid;
            if (valid) { OilRigPattern.refreshFrameConnections(this); }
            Direction facing = getBlockState().getValue(AbstractPortableMachineBlock.FACING);
            level.invalidateCapabilities(OilRigPattern.port(worldPosition, facing, OilRigPattern.Role.ENERGY));
            level.invalidateCapabilities(OilRigPattern.port(worldPosition, facing, OilRigPattern.Role.OUTPUT));
            visualDirty = true;
            setChanged();
        }
        return valid;
    }

    private void writeVisual(CompoundTag tag) {
        tag.putInt("RigDepth", depth);
        tag.putInt("RigDeployed", deployed);
        tag.putBoolean("RigFormed", formed);
        tag.putInt("RigMotion", motion);
        tag.putLong("RigMotionTick", motionTick);
        tag.putInt("RigMotionDepth", motionDepth);
        tag.putFloat("RigMotionAngle", motionAngle);
    }

    private void readVisual(ValueInput input) {
        depth = Math.max(0, input.getIntOr("RigDepth", 0));
        deployed = Math.clamp(input.getIntOr("RigDeployed", 0), 0, depth);
        formed = input.getBooleanOr("RigFormed", false);
        motion = Math.clamp(input.getIntOr("RigMotion", 0), 0, 2);
        motionTick = input.getLongOr("RigMotionTick", 0);
        motionDepth = Math.clamp(input.getIntOr("RigMotionDepth", 0), 0, depth);
        motionAngle = input.getFloatOr("RigMotionAngle", 0);
    }

    /** Send a single small native block-entity packet on transitions, not chunk rebuilds. */
    private void flushVisual() {
        if (!visualDirty || !(level instanceof ServerLevel server)) {
            return;
        }
        visualDirty = false;
        var viewers = server.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(worldPosition), false);
        if (!viewers.isEmpty()) {
            var packet = ClientboundBlockEntityDataPacket.create(this, (entity, registries) -> {
                var tag = new CompoundTag();
                tag.putBoolean("RigVisualOnly", true);
                writeVisual(tag);
                return tag;
            });
            for (var player : viewers) {
                player.connection.send(packet);
            }
        }
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = super.getUpdateTag(registries);
        writeVisual(tag);
        return tag;
    }

    @Override public void onDataPacket(Connection connection, ValueInput input) {
        if (input.getBooleanOr("RigVisualOnly", false)) {
            readVisual(input);
            return;
        }
        super.onDataPacket(connection, input);
    }

    private MachineDiagnosticStatus status = MachineDiagnosticStatus.INACTIVE;
    private String reason = "input_required";

    public OilDrillBlockEntity(BlockPos pos, BlockState state) {
        super(OilRegistration.DRILL_ENTITY.get(), pos, state);
    }

    public EnergyHandler energyHandler() { return energy; }
    public ResourceHandler<FluidResource> fluidHandler() { return tank; }
    public int storedFE() { return energy.getAmountAsInt(); }
    public int storedOil() { return (int) tank.getAmountAsLong(0); }
    public int progress() { return progress; }

    private static FluidResource oil() { return FluidResource.of(OilRegistration.SOURCE.get()); }

    @Override public void processTick() {
        if (level == null || level.isClientSide()) { return; }
        try {
            processRig();
        } finally {
            flushVisual();
        }
    }

    private void processRig() {
        boolean valid = refreshFormation();
        if (!valid) {
            status = MachineDiagnosticStatus.INACTIVE;
            reason = "input_required";
            updateMotion(0);
            return;
        }
        validateTarget();
        if (depth == 0) {
            status = MachineDiagnosticStatus.INACTIVE;
            reason = "input_required";
            updateMotion(0);
            return;
        }
        if (storedOil() > TANK_CAPACITY - BATCH_AMOUNT || storedFE() < FE_PER_TICK) {
            status = MachineDiagnosticStatus.BLOCKED;
            reason = storedOil() > TANK_CAPACITY - BATCH_AMOUNT ? "output_full" : "energy_required";
            updateMotion(0);
            return;
        }
        status = MachineDiagnosticStatus.RUNNING;
        reason = MachineDiagnosticSnapshot.NONE;
        if (deployed < depth - 1) {
            updateMotion(1);
            energy.set(storedFE() - FE_PER_TICK);
            deployed++;
            setChanged();
            return;
        }
        deployed = depth;
        updateMotion(2);
        energy.set(storedFE() - FE_PER_TICK);
        if (++progress == BATCH_TICKS) {
            tank.set(0, oil(), storedOil() + BATCH_AMOUNT);
            progress = 0;
        }
        setChanged();
    }

    @Override public MachineDiagnosticSnapshot machineDiagnosticSnapshot() {
        return applyRedstonePause(new MachineDiagnosticSnapshot(status, reason, progress, BATCH_TICKS,
                0, storedOil(), TANK_CAPACITY));
    }

    @Override protected void beforeBlockDropSnapshot() {
        // A moved controller retains its paid batch progress and storage, not a deployed bore.
        depth = deployed = motion = motionDepth = 0;
        formed = false;
    }

    @Override protected void clearContentsForBlockDrop() {
        progress = 0;
        depth = deployed = motion = motionDepth = 0;
        formed = false;
        energy.set(0);
        tank.set(0, FluidResource.EMPTY, 0);
        setChanged();
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("StoredFE", storedFE());
        out.putInt("StoredOil", storedOil());
        out.putInt("OilProgress", progress);
        out.putInt("RigDepth", depth);
        out.putInt("RigDeployed", deployed);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy.set(Math.clamp(in.getIntOr("StoredFE", 0), 0, ENERGY_CAPACITY));
        int amount = Math.clamp(in.getIntOr("StoredOil", 0), 0, TANK_CAPACITY);
        tank.set(0, amount == 0 ? FluidResource.EMPTY : oil(), amount);
        progress = Math.clamp(in.getIntOr("OilProgress", 0), 0, BATCH_TICKS - 1);
        readVisual(in);
        rebaseMotion = true;
    }
}
