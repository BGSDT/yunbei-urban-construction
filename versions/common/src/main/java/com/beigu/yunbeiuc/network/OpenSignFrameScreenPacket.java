package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.network.NetworkCompat;
import com.beigu.yunbeiuc.screen.SignFrameScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * 服务端通知放置者立即打开路牌框架拼搭页面。
 */
public final class OpenSignFrameScreenPacket {
    private final BlockPos pos;
    private final Direction facing;

    public OpenSignFrameScreenPacket(BlockPos pos, Direction facing) {
        this.pos = pos;
        this.facing = facing;
    }

    public OpenSignFrameScreenPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.facing = Direction.from3DDataValue(buf.readByte());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeByte(facing.get3DDataValue());
    }

    public void open() {
        Minecraft.getInstance().setScreen(new SignFrameScreen(pos, facing));
    }

    public static void send(ServerPlayer player, BlockPos pos, Direction facing) {
        OpenSignFrameScreenPacket packet = new OpenSignFrameScreenPacket(pos, facing);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToPlayer(player, ModMessages.OPEN_SIGN_FRAME, buf);
    }
}
