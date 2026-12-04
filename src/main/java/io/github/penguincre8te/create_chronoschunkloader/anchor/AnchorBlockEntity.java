package io.github.penguincre8te.create_chronoschunkloader.anchor;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import io.github.penguincre8te.create_chronoschunkloader.scheduling.LoaderRegistry;
import io.github.penguincre8te.create_chronoschunkloader.scheduling.LoadedSchedulerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Ticket-based loader; the current scheduler can only see loaded block entities. */
public class AnchorBlockEntity extends KineticBlockEntity {
    public static final long FULL_CHARGE_TICKS = 24L * 60 * 60 * 20;
    private UUID owner;
    private String ownerName;
    private long remainingTicks;
    private final Set<AnchorTier.Chunk> forced = new HashSet<>();
    private int observedWidth;
    private int stableWidth;
    private int widthStableTicks;
    private boolean active;
    private int lastComparatorSignal;
    private boolean registryRegistered;

    public int comparatorSignal() {
        return remainingTicks <= 0 ? 0 : (int) ((remainingTicks * 14) / FULL_CHARGE_TICKS) + 1;
    }

    private void updateComparator() {
        int signal = comparatorSignal();
        if (signal != lastComparatorSignal && level != null && !level.isClientSide) {
            lastComparatorSignal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(CreateChronosChunkloader.ANCHOR_ENTITY.get(), pos, state);
    }

    public void setOwner(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
        registryRegistered = false;
        setChanged();
        sendData();
    }

    public void chargeFromCrank() {
        setCharge(FULL_CHARGE_TICKS);
    }

    public boolean setCharge(long ticks) {
        if (owner == null) return false;
        if (ticks < 0 || ticks > FULL_CHARGE_TICKS) throw new IllegalArgumentException("invalid charge");
        remainingTicks = ticks;
        setChanged();
        updateComparator();
        sendData();
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (owner != null && !registryRegistered) {
            LoaderRegistry.get(serverLevel.getServer()).register(registryKey(serverLevel), owner);
            registryRegistered = true;
        }
        if (owner != null && ownerName == null && serverLevel.getGameTime() % 200 == 0) {
            serverLevel.getServer().getProfileCache().get(owner).ifPresent(profile -> {
                ownerName = profile.getName();
                setChanged();
                sendData();
            });
        }
        boolean online = serverLevel.getServer().getPlayerList().getPlayers().stream().anyMatch(player -> !(player instanceof FakePlayer));
        float speed = getSpeed();
        if (!online || owner == null || remainingTicks <= 0 || speed == 0) {
            releaseAll(serverLevel);
            observedWidth = stableWidth = widthStableTicks = 0;
            setActive(false);
            return;
        }
        if (!LoadedSchedulerEvents.observe(serverLevel, worldPosition, owner, active)) {
            releaseAll(serverLevel);
            setActive(false);
            return;
        }
        AnchorTier tier = ((AnchorBlock) getBlockState().getBlock()).isBrass() ? AnchorTier.BRASS : AnchorTier.ANDESITE;
        int width = tier.width(speed);
        if (width != observedWidth) {
            observedWidth = width;
            widthStableTicks = 0;
        } else if (widthStableTicks < 40) widthStableTicks++;
        if (widthStableTicks >= 40) stableWidth = observedWidth;
        if (stableWidth == 0) {
            setActive(false);
            return;
        }
        // Select a representative RPM for the stable width so the requested footprint
        // does not change until speed has settled.
        float representativeSpeed = tier == AnchorTier.ANDESITE ? (stableWidth == 1 ? 1 : 64)
                : switch (stableWidth) { case 1 -> 1; case 2 -> 32; case 3 -> 64; case 4 -> 128; default -> 256; };
        Set<AnchorTier.Chunk> target = Set.copyOf(tier.footprint(worldPosition.getX(), worldPosition.getZ(), representativeSpeed));
        AnchorTier.Chunk add = target.stream().filter(chunk -> !forced.contains(chunk))
                .min(java.util.Comparator.comparingInt(AnchorTier.Chunk::x).thenComparingInt(AnchorTier.Chunk::z)).orElse(null);
        if (add != null) {
            if (CreateChronosChunkloader.TICKETS.forceChunk(serverLevel, worldPosition, add.x(), add.z(), true, true)) {
                forced.add(add);
                sendData();
            }
        } else {
            AnchorTier.Chunk remove = forced.stream().filter(chunk -> !target.contains(chunk))
                    .min(java.util.Comparator.comparingInt(AnchorTier.Chunk::x).thenComparingInt(AnchorTier.Chunk::z)).orElse(null);
            if (remove != null) {
                CreateChronosChunkloader.TICKETS.forceChunk(serverLevel, worldPosition, remove.x(), remove.z(), false, true);
                forced.remove(remove);
                sendData();
            }
        }
        setActive(forced.equals(target) && width == stableWidth);
        if (active) {
            remainingTicks--;
            setChanged();
            updateComparator();
            if (remainingTicks == 0) {
                releaseAll(serverLevel);
                setActive(false);
            } else if (remainingTicks % 20 == 0) sendData();
        }
    }

    private void setActive(boolean value) {
        if (active != value) {
            active = value;
            setChanged();
            sendData();
        }
    }

    private void releaseAll(ServerLevel serverLevel) {
        boolean changed = !forced.isEmpty();
        for (AnchorTier.Chunk chunk : forced)
            CreateChronosChunkloader.TICKETS.forceChunk(serverLevel, worldPosition, chunk.x(), chunk.z(), false, true);
        forced.clear();
        if (changed) sendData();
    }

    @Override
    public void destroy() {
        if (level instanceof ServerLevel serverLevel) {
            releaseAll(serverLevel);
            LoaderRegistry.get(serverLevel.getServer()).remove(registryKey(serverLevel));
        }
        super.destroy();
    }

    private LoaderRegistry.Key registryKey(ServerLevel serverLevel) {
        return new LoaderRegistry.Key(serverLevel.dimension().location(), worldPosition);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (owner != null) tag.putUUID("Owner", owner);
        if (ownerName != null) tag.putString("OwnerName", ownerName);
        tag.putLong("RemainingTicks", remainingTicks);
        if (clientPacket) {
            tag.putBoolean("Active", active);
            tag.putLongArray("ForcedChunks", forced.stream().mapToLong(chunk -> ChunkPos.asLong(chunk.x(), chunk.z())).toArray());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.contains("OwnerName") && !tag.getString("OwnerName").isBlank() ? tag.getString("OwnerName") : null;
        remainingTicks = Math.clamp(tag.getLong("RemainingTicks"), 0, FULL_CHARGE_TICKS);
        if (clientPacket) {
            active = tag.getBoolean("Active");
            forced.clear();
            for (long chunk : tag.getLongArray("ForcedChunks"))
                forced.add(new AnchorTier.Chunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)));
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.charge", remainingTicks / 20));
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.owner", ownerName == null ? Component.translatable("createchronoschunkloader.anchor.unknown_owner") : Component.literal(ownerName)));
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.speed", Math.abs(getSpeed())));
        AnchorTier tier = ((AnchorBlock) getBlockState().getBlock()).isBrass() ? AnchorTier.BRASS : AnchorTier.ANDESITE;
        int width = tier.width(getSpeed());
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.footprint", width, width));
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.ticket_count", forced.size()));
        if (!forced.isEmpty()) {
            int minX = forced.stream().mapToInt(AnchorTier.Chunk::x).min().orElseThrow();
            int maxX = forced.stream().mapToInt(AnchorTier.Chunk::x).max().orElseThrow();
            int minZ = forced.stream().mapToInt(AnchorTier.Chunk::z).min().orElseThrow();
            int maxZ = forced.stream().mapToInt(AnchorTier.Chunk::z).max().orElseThrow();
            tooltip.add(Component.translatable("createchronoschunkloader.anchor.ticket_bounds", minX, maxX, minZ, maxZ));
        }
        tooltip.add(Component.translatable(active ? "createchronoschunkloader.anchor.active" : "createchronoschunkloader.anchor.paused"));
        tooltip.add(Component.translatable("createchronoschunkloader.anchor.fairness_pending"));
        return true;
    }
}
