package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent locations for loaders, independent of block entity chunk loading. */
public final class LoaderRegistry extends SavedData {
    private static final String DATA_NAME = "createchronoschunkloader_loaders";
    public record Key(ResourceLocation dimension, BlockPos pos) {
        public Key {
            if (dimension == null || pos == null) throw new IllegalArgumentException("invalid loader location");
            pos = pos.immutable();
        }
    }

    private final Map<Key, UUID> owners = new HashMap<>();
    private ServiceFairSelector.Snapshot scheduler = new ServiceFairSelector.Snapshot(Map.of(), Map.of());

    public static LoaderRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(LoaderRegistry::new, LoaderRegistry::load), DATA_NAME);
    }

    public void register(Key key, UUID owner) {
        if (key == null || owner == null) throw new IllegalArgumentException("invalid loader");
        if (!owner.equals(owners.put(key, owner))) setDirty();
    }

    public void remove(Key key) {
        if (owners.remove(key) != null) setDirty();
    }

    public Map<Key, UUID> snapshot() { return Map.copyOf(owners); }

    public ServiceFairSelector.Snapshot schedulerSnapshot() { return scheduler; }

    public void setSchedulerSnapshot(ServiceFairSelector.Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("null scheduler snapshot");
        if (!scheduler.equals(snapshot)) {
            scheduler = snapshot;
            setDirty();
        }
    }

    public static LoaderRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        LoaderRegistry data = new LoaderRegistry();
        ListTag entries = tag.getList("Loaders", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (dimension == null || !entry.hasUUID("Owner") || !entry.contains("Position", Tag.TAG_LONG)) continue;
            data.owners.put(new Key(dimension, BlockPos.of(entry.getLong("Position"))), entry.getUUID("Owner"));
        }
        Map<UUID, Double> balances = new HashMap<>();
        Map<UUID, Map<UUID, Double>> credits = new HashMap<>();
        ListTag accounts = tag.getList("SchedulerAccounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < accounts.size(); i++) {
            CompoundTag account = accounts.getCompound(i);
            if (!account.hasUUID("Owner")) continue;
            UUID owner = account.getUUID("Owner");
            double balance = account.getDouble("Balance");
            if (!Double.isFinite(balance)) continue;
            if (account.contains("Balance", Tag.TAG_DOUBLE)) balances.put(owner, balance);
            Map<UUID, Double> values = new HashMap<>();
            ListTag loaders = account.getList("Credits", Tag.TAG_COMPOUND);
            for (int j = 0; j < loaders.size(); j++) {
                CompoundTag loader = loaders.getCompound(j);
                double credit = loader.getDouble("Credit");
                if (loader.hasUUID("Id") && loader.contains("Credit", Tag.TAG_DOUBLE) && Double.isFinite(credit))
                    values.put(loader.getUUID("Id"), credit);
            }
            if (!values.isEmpty()) credits.put(owner, values);
        }
        data.scheduler = new ServiceFairSelector.Snapshot(balances, credits);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        owners.forEach((key, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Dimension", key.dimension().toString());
            entry.putLong("Position", key.pos().asLong());
            entry.putUUID("Owner", owner);
            entries.add(entry);
        });
        tag.put("Loaders", entries);
        ListTag accounts = new ListTag();
        var ownersWithState = new java.util.HashSet<>(scheduler.balances().keySet());
        ownersWithState.addAll(scheduler.credits().keySet());
        for (UUID owner : ownersWithState) {
            CompoundTag account = new CompoundTag();
            account.putUUID("Owner", owner);
            if (scheduler.balances().containsKey(owner)) account.putDouble("Balance", scheduler.balances().get(owner));
            ListTag loaders = new ListTag();
            scheduler.credits().getOrDefault(owner, Map.of()).forEach((id, credit) -> {
                CompoundTag loader = new CompoundTag();
                loader.putUUID("Id", id);
                loader.putDouble("Credit", credit);
                loaders.add(loader);
            });
            account.put("Credits", loaders);
            accounts.add(account);
        }
        tag.put("SchedulerAccounts", accounts);
        return tag;
    }
}
