package io.github.penguincre8te.create_chronoschunkloader.anchor;

import java.util.List;
import java.util.UUID;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Anchor prototype. Scheduling and chunk tickets are deliberately not enabled yet. */
public class AnchorBlockEntity extends KineticBlockEntity {
    public static final long FULL_CHARGE_TICKS = 24L * 60 * 60 * 20;
    private UUID owner;
    private long remainingTicks;

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(CreateChronosChunkloader.ANCHOR_ENTITY.get(), pos, state);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
        sendData();
    }

    public void chargeFromCrank() {
        if (owner == null) return;
        remainingTicks = FULL_CHARGE_TICKS;
        setChanged();
        sendData();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putLong("RemainingTicks", remainingTicks);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        remainingTicks = Math.clamp(tag.getLong("RemainingTicks"), 0, FULL_CHARGE_TICKS);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.charge", remainingTicks / 20));
        AnchorTier tier = ((AnchorBlock) getBlockState().getBlock()).isBrass() ? AnchorTier.BRASS : AnchorTier.ANDESITE;
        int width = tier.width(getSpeed());
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.footprint", width, width));
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.prototype"));
        return true;
    }
}
