package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.block.custom.sign.SignGuideIntersectionAdvanceWarning3Wuhan;
import com.beigu.yunbeiuc.entity.SignGuideIntersectionAdvanceWarning3WuhanEntity;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

public class SignGuideIntersectionAdvanceWarning3WuhanEntityRenderer extends AbstractTextDisplayEntityRenderer<SignGuideIntersectionAdvanceWarning3WuhanEntity> {

    public SignGuideIntersectionAdvanceWarning3WuhanEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    protected void applyTransforms(PoseStack matrices, SignGuideIntersectionAdvanceWarning3WuhanEntity entity) {
        Direction facing = entity.getBlockState().getValue(SignGuideIntersectionAdvanceWarning3Wuhan.FACING);
        matrices.translate(0.5, 0.5, 0.5);
        VersionServices.render().rotateY(matrices, -facing.toYRot());
    }

    @Override
    protected float getZOffset(SignGuideIntersectionAdvanceWarning3WuhanEntity entity) {
        return switch (SignTypeConverter.convert(entity.getBlockState().getValue(SignGuideIntersectionAdvanceWarning3Wuhan.TYPE))) {
            case POLE_L -> -0.74f;
            case POLE_H -> -0.81f;
            case NORMAL -> -0.45f;
        };
    }
}
