package io.github.penguincre8te.create_chronoschunkloader.anchor;

import java.util.ArrayList;
import java.util.List;
import com.mojang.brigadier.context.CommandContext;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ForcedChunksSavedData;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Reports NeoForge's persisted ticket tracker, not the anchor's local HUD cache. */
public final class TicketCommands {
    private TicketCommands() { }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("chronos")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("tickets").executes(TicketCommands::tickets)));
    }

    private static int tickets(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ForcedChunksSavedData data = level.getDataStorage().get(ForcedChunksSavedData.factory(), "chunks");
        List<Component> entries = new ArrayList<>();
        if (data != null) {
            CompoundTag snapshot = data.save(new CompoundTag(), level.registryAccess());
            ListTag controllers = snapshot.getList("ModForced", Tag.TAG_COMPOUND);
            for (int i = 0; i < controllers.size(); i++) {
                CompoundTag controller = controllers.getCompound(i);
                if (!CreateChronosChunkloader.TICKETS.id().toString().equals(controller.getString("Controller"))) continue;
                ListTag chunks = controller.getList("ModForced", Tag.TAG_COMPOUND);
                for (int j = 0; j < chunks.size(); j++) {
                    CompoundTag chunk = chunks.getCompound(j);
                    ChunkPos pos = new ChunkPos(chunk.getLong("Chunk"));
                    ListTag owners = chunk.getList("TickingBlocks", Tag.TAG_COMPOUND);
                    for (int k = 0; k < owners.size(); k++) {
                        CompoundTag owner = owners.getCompound(k);
                        BlockPos anchor = new BlockPos(owner.getInt("X"), owner.getInt("Y"), owner.getInt("Z"));
                        entries.add(Component.translatable("createchronoschunkloader.command.tickets.entry", pos.x, pos.z, anchor.getX(), anchor.getY(), anchor.getZ()));
                    }
                }
            }
        }
        source.sendSuccess(() -> Component.translatable("createchronoschunkloader.command.tickets.header", level.dimension().location().toString(), entries.size()), false);
        entries.stream().limit(100).forEach(entry -> source.sendSuccess(() -> entry, false));
        if (entries.size() > 100) source.sendSuccess(() -> Component.translatable("createchronoschunkloader.command.tickets.more", 100), false);
        return entries.size();
    }
}
