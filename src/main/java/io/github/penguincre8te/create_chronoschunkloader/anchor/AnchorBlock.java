package io.github.penguincre8te.create_chronoschunkloader.anchor;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

public class AnchorBlock extends RotatedPillarKineticBlock implements IBE<AnchorBlockEntity> {
    private final boolean brass;

    public AnchorBlock(Properties properties, boolean brass) {
        super(properties);
        this.brass = brass;
    }

    public boolean isBrass() { return brass; }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        AnchorBlockEntity anchor = getBlockEntity(level, pos);
        return anchor == null ? 0 : anchor.comparatorSignal();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) { return state.getValue(AXIS); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof WinderItem winder) || player.isSpectator() || player instanceof FakePlayer)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            AnchorBlockEntity anchor = getBlockEntity(level, pos);
            if (anchor != null && !anchor.setCharge(winder.chargeTicks()))
                serverPlayer.displayClientMessage(Component.translatable("createchronoschunkloader.anchor.no_owner"), true);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player && !(player instanceof FakePlayer))
            withBlockEntityDo(level, pos, anchor -> anchor.setOwner(player.getUUID(), player.getGameProfile().getName()));
    }

    @Override
    public Class<AnchorBlockEntity> getBlockEntityClass() { return AnchorBlockEntity.class; }

    @Override
    public BlockEntityType<? extends AnchorBlockEntity> getBlockEntityType() { return CreateChronosChunkloader.ANCHOR_ENTITY.get(); }
}
