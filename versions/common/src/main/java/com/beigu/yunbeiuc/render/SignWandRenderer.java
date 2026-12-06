package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.gui.RenderPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.item.custom.SignWand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 路牌魔杖：选好起点后，跟随准星绘制待生成路牌的整体描边。
 */
public final class SignWandRenderer {

    private SignWandRenderer() {
    }

    public static void renderPreview(PoseStack matrices, Camera camera) {
        if (matrices == null || camera == null) return;

        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null || client.level == null) return;
        if (!(player.getMainHandItem().getItem() instanceof SignWand)
                && !(player.getOffhandItem().getItem() instanceof SignWand)) {
            return;
        }

        BlockPos first = SignWand.firstCorner();
        if (first == null) return;
        if (!(client.hitResult instanceof BlockHitResult hit)) return;
        if (hit.getType() != HitResult.Type.BLOCK) return;

        Direction face = hit.getDirection();
        BlockPos cell = hit.getBlockPos().relative(face);
        AABB box = SignWand.previewBounds(first, face, cell);
        if (box == null) return;
        box = box.inflate(0.002);

        Vec3 cameraPos = ApiCompat.cameraPos(camera);
        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        ApiCompat.disableDepthTest();
        ApiCompat.disableCull();
        ApiCompat.lineWidth(3.0f);

        RenderPlatform render = VersionServices.render();
        MultiBufferSource.BufferSource buffers = ApiCompat.bufferSource(client);
        VertexConsumer lines = buffers.getBuffer(ApiCompat.lines());
        PoseStack.Pose pose = matrices.last();
        float r = 0.25f;
        float g = 1.0f;
        float b = 0.85f;
        float a = 0.9f;
        double minX = box.minX, minY = box.minY, minZ = box.minZ;
        double maxX = box.maxX, maxY = box.maxY, maxZ = box.maxZ;

        // 下底
        render.line(lines, pose, (float) minX, (float) minY, (float) minZ, (float) maxX, (float) minY, (float) minZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) minY, (float) minZ, (float) maxX, (float) minY, (float) maxZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) minY, (float) maxZ, (float) minX, (float) minY, (float) maxZ, r, g, b, a);
        render.line(lines, pose, (float) minX, (float) minY, (float) maxZ, (float) minX, (float) minY, (float) minZ, r, g, b, a);
        // 上顶
        render.line(lines, pose, (float) minX, (float) maxY, (float) minZ, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) maxY, (float) minZ, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) maxY, (float) maxZ, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);
        render.line(lines, pose, (float) minX, (float) maxY, (float) maxZ, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        // 竖边
        render.line(lines, pose, (float) minX, (float) minY, (float) minZ, (float) minX, (float) maxY, (float) minZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) minY, (float) minZ, (float) maxX, (float) maxY, (float) minZ, r, g, b, a);
        render.line(lines, pose, (float) maxX, (float) minY, (float) maxZ, (float) maxX, (float) maxY, (float) maxZ, r, g, b, a);
        render.line(lines, pose, (float) minX, (float) minY, (float) maxZ, (float) minX, (float) maxY, (float) maxZ, r, g, b, a);

        ApiCompat.endBatch(buffers);

        ApiCompat.lineWidth(1.0f);
        ApiCompat.enableCull();
        ApiCompat.enableDepthTest();
        matrices.popPose();
    }
}
