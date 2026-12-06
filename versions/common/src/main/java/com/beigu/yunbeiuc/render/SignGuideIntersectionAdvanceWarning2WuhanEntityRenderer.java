package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.block.custom.sign.SignGuideIntersectionAdvanceWarning2Wuhan;
import com.beigu.yunbeiuc.entity.SignGuideIntersectionAdvanceWarning2WuhanEntity;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

public class SignGuideIntersectionAdvanceWarning2WuhanEntityRenderer extends AbstractTextDisplayEntityRenderer<SignGuideIntersectionAdvanceWarning2WuhanEntity> {

    public SignGuideIntersectionAdvanceWarning2WuhanEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    protected void applyTransforms(PoseStack matrices, SignGuideIntersectionAdvanceWarning2WuhanEntity entity) {
        Direction facing = entity.getBlockState().getValue(SignGuideIntersectionAdvanceWarning2Wuhan.FACING);
        matrices.translate(0.5, 0.5, 0.5);
        VersionServices.render().rotateY(matrices, -facing.toYRot());
    }

    @Override
    protected float getZOffset(SignGuideIntersectionAdvanceWarning2WuhanEntity entity) {
        return switch (SignTypeConverter.convert(entity.getBlockState().getValue(SignGuideIntersectionAdvanceWarning2Wuhan.TYPE))) {
            case POLE_L -> -0.74f;
            case POLE_H -> -0.81f;
            case NORMAL -> -0.45f;
        };
    }
}
