package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import io.github.penguincre8te.create_chronoschunkloader.Config;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Bounded temporary probes let registered, unloaded loaders rejoin scheduling. */
public final class LoaderWakeEvents {
    private static final Map<MinecraftServer, State> STATES = new WeakHashMap<>();
    private LoaderWakeEvents() { }

    private static final class State {
        final WakeRotation<LoaderRegistry.Key> rotation = new WakeRotation<>(Comparator
                .comparing((LoaderRegistry.Key key) -> key.dimension().toString())
                .thenComparingLong(key -> key.pos().asLong()));
        LoaderRegistry.Key key;
        ServerLevel level;
        int loadWaitTicks;
        int loadedTicks;
        long onlineTicks;
        final Map<LoaderRegistry.Key, Long> retryAfter = new HashMap<>();

        void release() {
            if (key != null && level != null) {
                var pos = key.pos();
                CreateChronosChunkloader.WAKE_TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, false, true);
                retryAfter.put(key, onlineTicks + Config.WAKE_RETRY_DELAY_TICKS.get());
            }
            key = null;
            level = null;
            loadWaitTicks = loadedTicks = 0;
        }
    }

    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        State state = STATES.computeIfAbsent(server, ignored -> new State());
        boolean online = server.getPlayerList().getPlayers().stream().anyMatch(player -> !(player instanceof FakePlayer));
        if (!online || !Config.WAKE_ENABLED.get() || LoadedSchedulerEvents.isOverTarget(server)) {
            state.release();
            return;
        }
        state.onlineTicks++;
        LoaderRegistry registry = LoaderRegistry.get(server);
        if (state.key != null) {
            if (!registry.snapshot().containsKey(state.key)) {
                state.release();
                return;
            }
            var pos = state.key.pos();
            LevelChunk chunk = state.level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != null) {
                state.loadedTicks++;
                // Wait for chunk initialization before checking for a removed loader.
                if (state.loadedTicks >= 40 && !(chunk.getBlockState(pos).getBlock() instanceof AnchorBlock)) {
                    registry.remove(state.key);
                    state.release();
                    return;
                }
            } else if (++state.loadWaitTicks >= Config.WAKE_LOAD_TIMEOUT_TICKS.get()) {
                state.release();
                return;
            }
            if (state.loadedTicks >= Config.WAKE_PROBE_TICKS.get()) state.release();
            return;
        }
        var registered = registry.snapshot().keySet();
        state.retryAfter.keySet().retainAll(registered);
        LoaderRegistry.Key key = state.rotation.next(registered.stream()
                .filter(candidate -> state.retryAfter.getOrDefault(candidate, 0L) <= state.onlineTicks).toList());
        if (key == null) return;
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, key.dimension()));
        if (level == null) return; // The dimension may be temporarily unavailable.
        var pos = key.pos();
        if (CreateChronosChunkloader.WAKE_TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, true, true)) {
            state.key = key;
            state.level = level;
        }
    }

    public static void onStopping(ServerStoppingEvent event) {
        State state = STATES.get(event.getServer());
        if (state != null) state.release();
    }

    public static void onStopped(ServerStoppedEvent event) { STATES.remove(event.getServer()); }
}
