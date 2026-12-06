package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.network.NetworkCompat;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.block.custom.sign.CustomSignTypeBlock;
import com.beigu.yunbeiuc.block.custom.sign.SignFrameEntryRegistry;
import com.beigu.yunbeiuc.block.custom.sign.SignFrameTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 魔杖选好两个位置后，一次性把矩形区域内的拼接路牌发送到服务端生成。
 */
public class SignFramePlacePacket {
    private static final int MAX_SPAN = 32;
    private static final int MAX_DISTANCE = 64;

    private final BlockPos base;
    private final Direction facing;
    private final int width;
    private final int height;
    private final String familyKey;

    public SignFramePlacePacket(BlockPos base, Direction facing, int width, int height, String familyKey) {
        this.base = base;
        this.facing = facing;
        this.width = width;
        this.height = height;
        this.familyKey = familyKey == null ? "" : familyKey;
    }

    public SignFramePlacePacket(FriendlyByteBuf buf) {
        this.base = buf.readBlockPos();
        this.facing = Direction.values()[Math.floorMod(buf.readInt(), Direction.values().length)];
        this.width = buf.readInt();
        this.height = buf.readInt();
        this.familyKey = buf.readUtf(128);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(base);
        buf.writeInt(facing.ordinal());
        buf.writeInt(width);
        buf.writeInt(height);
        buf.writeUtf(familyKey, 128);
    }

    public static void send(BlockPos base, Direction facing, int width, int height, String familyKey) {
        SignFramePlacePacket packet = new SignFramePlacePacket(base, facing, width, height, familyKey);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.PLACE_SIGN_FRAME, buf);
    }

    public void apply(ServerPlayer player) {
        Level level = ApiCompat.level(player);
        if (level == null || !level.hasChunkAt(base)) {
            return;
        }
        if (player.blockPosition().distSqr(base) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            return;
        }
        if (width <= 0 || height <= 0 || width > MAX_SPAN || height > MAX_SPAN) {
            return;
        }

        SignFrameEntryRegistry.Entry entry = SignFrameEntryRegistry.entryByKey(familyKey);
        if (entry == null || !entry.isFamily()) {
            ApiCompat.message(player, Text.literal("§c未找到所选路牌类型"), true);
            return;
        }

        Direction right = facing.getCounterClockWise();
        int placed = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int number = SignFrameEntryRegistry.variantNumber(x, y, width, height);
                Block block = SignFrameTypeRegistry.byIndex(entry.typeForNumber(number));
                if (!(block instanceof CustomSignTypeBlock)) {
                    continue;
                }
                BlockPos target = base.relative(right, x).above(y);
                BlockState current = level.getBlockState(target);
                if (!current.isAir()) {
                    continue;
                }
                BlockState state = block.defaultBlockState()
                        .setValue(CustomSignTypeBlock.FACING, facing);
                if (level.setBlock(target, state, 3)) {
                    placed++;
                }
            }
        }
        ApiCompat.message(player, Text.translatable("text.yunbeiuc.sign_frame.placed", placed), true);
    }
}
