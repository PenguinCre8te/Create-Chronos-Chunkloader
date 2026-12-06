package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import io.github.penguincre8te.create_chronoschunkloader.Config;

/** Server-wide coordination for loaders whose block entities are currently ticking. */
public final class LoadedSchedulerEvents {
    private static final Map<MinecraftServer, LoadedFairScheduler> SCHEDULERS = new WeakHashMap<>();
    private static final Map<MinecraftServer, LoadThrottle> THROTTLES = new WeakHashMap<>();
    private static final double BALANCE_LIMIT = 12000;

    private LoadedSchedulerEvents() { }

    private static LoadedFairScheduler scheduler(MinecraftServer server) {
        return SCHEDULERS.computeIfAbsent(server, ignored -> {
            var result = new LoadedFairScheduler(BALANCE_LIMIT, 200);
            result.restore(LoaderRegistry.get(server).schedulerSnapshot());
            return result;
        });
    }

    public static boolean observe(ServerLevel level, BlockPos pos, UUID owner, boolean active) {
        MinecraftServer server = level.getServer();
        UUID id = UUID.nameUUIDFromBytes((level.dimension().location() + "/" + pos.asLong()).getBytes(StandardCharsets.UTF_8));
        LoadedFairScheduler scheduler = scheduler(server);
        scheduler.observe(new ServiceFairSelector.Loader(owner, id, 1), active);
        return scheduler.admitted(id);
    }

    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        boolean online = server.getPlayerList().getPlayers().stream().anyMatch(player -> !(player instanceof FakePlayer));
        Runtime runtime = Runtime.getRuntime();
        double heap = (double) (runtime.totalMemory() - runtime.freeMemory()) / runtime.maxMemory();
        double mspt = LoadThrottle.effectiveMspt(server.getAverageTickTimeNanos() / 1_000_000.0,
                server.tickRateManager().tickrate());
        LoadThrottle throttle = THROTTLES.computeIfAbsent(server, ignored -> new LoadThrottle(200));
        int capacity = throttle.sample(online, mspt, heap, Config.MAX_LOADED_SLOTS.get());
        LoadedFairScheduler scheduler = SCHEDULERS.get(server);
        if (scheduler == null) return;
        scheduler.endTick(online, capacity);
        if (server.getTickCount() % 20 == 0)
            LoaderRegistry.get(server).setSchedulerSnapshot(scheduler.snapshot());
    }

    public static boolean isEmergency(MinecraftServer server) {
        LoadThrottle throttle = THROTTLES.get(server);
        return throttle != null && throttle.emergency();
    }

    public static void onStop(ServerStoppedEvent event) {
        SCHEDULERS.remove(event.getServer());
        THROTTLES.remove(event.getServer());
    }

    public static void onStopping(ServerStoppingEvent event) {
        LoadedFairScheduler scheduler = SCHEDULERS.get(event.getServer());
        if (scheduler != null) LoaderRegistry.get(event.getServer()).setSchedulerSnapshot(scheduler.snapshot());
    }
}
