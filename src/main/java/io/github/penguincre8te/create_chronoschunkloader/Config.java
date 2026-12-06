package io.github.penguincre8te.create_chronoschunkloader;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_LOADED_SLOTS = BUILDER
            .comment("Maximum concurrently scheduled loaders across all owners. Eligible loaders of each observed owner are admitted as a group.")
            .defineInRange("maxLoadedLoaderSlots", 64, 1, 256);

    public static final ModConfigSpec.BooleanValue WAKE_ENABLED = BUILDER
            .comment("Periodically probe registered unloaded loaders while players are online. Probes temporarily tick the loader's chunk, even if it stays paused.")
            .define("wakeEnabled", true);

    public static final ModConfigSpec.IntValue WAKE_PROBE_TICKS = BUILDER
            .comment("How long a loaded probe remains ticking, in server ticks (20 ticks = 1 second). Minimum 300 accommodates the scheduler and kinetic settling.")
            .defineInRange("wakeProbeTicks", 300, 300, 12000);

    public static final ModConfigSpec.IntValue WAKE_LOAD_TIMEOUT_TICKS = BUILDER
            .comment("Maximum ticks spent waiting for a probe chunk to load; this does not limit the subsequent loaded probe.")
            .defineInRange("wakeLoadTimeoutTicks", 1200, 40, 72000);

    public static final ModConfigSpec.IntValue WAKE_RETRY_DELAY_TICKS = BUILDER
            .comment("Minimum online server ticks before probing the same loader again. More loaders can increase the wait.")
            .defineInRange("wakeRetryDelayTicks", 1200, 20, 72000);

    static final ModConfigSpec SPEC = BUILDER.build();

}
