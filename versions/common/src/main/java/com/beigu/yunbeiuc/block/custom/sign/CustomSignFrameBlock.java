package com.beigu.yunbeiuc.block.custom.sign;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.mapper.BlockCompat;
import com.beigu.yunbeiuc.screen.SignFrameScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 自定义路牌框架：放置后右键打开拼搭界面。
 * 框架本身不存储数据，确认放置后会批量生成自定义路牌并由服务端移除自身。
 */
public class CustomSignFrameBlock extends BlockCompat {
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CustomSignFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.beigu.yunbeiuc.network.OpenSignFrameScreenPacket.send(serverPlayer, pos, state.getValue(FACING));
        }
    }

    @Override
    public InteractionResult useCompat(BlockState state, Level world, BlockPos pos, Player player,
                                       InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            openScreen(pos, state.getValue(FACING));
        }
        return InteractionResult.SUCCESS;
    }

    @Environment(EnvType.CLIENT)
    private void openScreen(BlockPos pos, Direction facing) {
        ApiCompat.setScreen(Minecraft.getInstance(), new SignFrameScreen(pos, facing));
    }
}
