package io.github.penguincre8te.create_chronoschunkloader.mixin;

import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlock;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandCrankBlock.class)
abstract class HandCrankBlockMixin {
    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void chronos$charge(ItemStack stack, BlockState state, Level level, BlockPos crankPos,
            Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> result) {
        if (level.isClientSide || !(player instanceof ServerPlayer) || player instanceof FakePlayer
                || player.isSpectator() || result.getReturnValue() != ItemInteractionResult.SUCCESS
                || !(level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity)) return;
        Direction facing = state.getValue(HandCrankBlock.FACING);
        BlockPos anchorPos = crankPos.relative(facing.getOpposite());
        BlockState anchorState = level.getBlockState(anchorPos);
        if (!(anchorState.getBlock() instanceof AnchorBlock anchor)
                || !anchor.hasShaftTowards(level, anchorPos, anchorState, facing)
                || !(level.getBlockEntity(anchorPos) instanceof AnchorBlockEntity blockEntity)) return;
        blockEntity.chargeFromCrank();
    }
}
