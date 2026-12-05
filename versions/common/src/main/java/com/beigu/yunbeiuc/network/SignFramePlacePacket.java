package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.network.NetworkCompat;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.block.SignBlocks;
import com.beigu.yunbeiuc.block.custom.sign.CustomSignFrameBlock;
import com.beigu.yunbeiuc.block.custom.sign.CustomSignTypeBlock;
import com.beigu.yunbeiuc.block.custom.sign.SignFrameTypeRegistry;
import com.beigu.yunbeiuc.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * 客户端确认后一次性把拼搭好的路牌发送到服务端批量放置。
 */
public class SignFramePlacePacket {
    private static final int MAX_CELLS = 512;
    private static final int MAX_DISTANCE = 64;

    private final BlockPos anchor;
    private final Direction facing;
    private final int offsetRight;
    private final int offsetUp;
    private final int offsetForward;
    private final int[] localXs;
    private final int[] localYs;
    private final int[] types;

    public SignFramePlacePacket(BlockPos anchor, Direction facing, int offsetRight, int offsetUp,
                                int offsetForward, Map<Integer, Integer> cells) {
        this.anchor = anchor;
        this.facing = facing;
        this.offsetRight = offsetRight;
        this.offsetUp = offsetUp;
        this.offsetForward = offsetForward;
        int size = Math.min(cells.size(), MAX_CELLS);
        this.localXs = new int[size];
        this.localYs = new int[size];
        this.types = new int[size];
        int i = 0;
        for (Map.Entry<Integer, Integer> entry : cells.entrySet()) {
            if (i >= size) {
                break;
            }
            int key = entry.getKey();
            this.localXs[i] = (key >> 8) & 0xFF;
            this.localYs[i] = key & 0xFF;
            this.types[i] = entry.getValue();
            i++;
        }
    }

    public SignFramePlacePacket(FriendlyByteBuf buf) {
        this.anchor = buf.readBlockPos();
        this.facing = Direction.values()[Math.floorMod(buf.readInt(), Direction.values().length)];
        this.offsetRight = buf.readInt();
        this.offsetUp = buf.readInt();
        this.offsetForward = buf.readInt();
        int size = Math.max(0, Math.min(buf.readInt(), MAX_CELLS));
        this.localXs = new int[size];
        this.localYs = new int[size];
        this.types = new int[size];
        for (int i = 0; i < size; i++) {
            this.localXs[i] = buf.readInt();
            this.localYs[i] = buf.readInt();
            this.types[i] = buf.readInt();
        }
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(anchor);
        buf.writeInt(facing.ordinal());
        buf.writeInt(offsetRight);
        buf.writeInt(offsetUp);
        buf.writeInt(offsetForward);
        buf.writeInt(localXs.length);
        for (int i = 0; i < localXs.length; i++) {
            buf.writeInt(localXs[i]);
            buf.writeInt(localYs[i]);
            buf.writeInt(types[i]);
        }
    }

    public static void send(BlockPos anchor, Direction facing, int offsetRight, int offsetUp,
                            int offsetForward, Map<Integer, Integer> cells) {
        SignFramePlacePacket packet = new SignFramePlacePacket(anchor, facing, offsetRight,
                offsetUp, offsetForward, cells);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.PLACE_SIGN_FRAME, buf);
    }

    public void apply(ServerPlayer player) {
        Level level = ApiCompat.level(player);
        if (!level.hasChunkAt(anchor)) {
            return;
        }
        if (player.blockPosition().distSqr(anchor) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            return;
        }
        BlockState anchorState = level.getBlockState(anchor);
        if (!(anchorState.getBlock() instanceof CustomSignFrameBlock)) {
            return;
        }
        if (localXs.length == 0) {
            return;
        }

        Direction right = facing.getClockWise();
        BlockPos base = anchor.relative(facing, offsetForward)
                .relative(right, offsetRight)
                .above(offsetUp);

        level.removeBlock(anchor, false);

        int placed = 0;
        for (int i = 0; i < localXs.length; i++) {
            Block block = SignFrameTypeRegistry.byIndex(types[i]);
            if (!(block instanceof CustomSignTypeBlock)) {
                continue;
            }
            BlockPos target = base.relative(right, localXs[i]).above(localYs[i]);
            BlockState current = level.getBlockState(target);
            if (!current.canBeReplaced()) {
                continue;
            }
            BlockState state = block.defaultBlockState()
                    .setValue(CustomSignTypeBlock.FACING, facing);
            if (level.setBlock(target, state, 3)) {
                placed++;
            }
        }

        ItemStack frameItem = new ItemStack(ModItems.CUSTOM_SIGN_FRAME.get());
        if (!player.getInventory().add(frameItem)) {
            player.drop(frameItem, false);
        }
        ApiCompat.message(player, Text.translatable("text.yunbeiuc.sign_frame.placed", placed), true);
    }
}
