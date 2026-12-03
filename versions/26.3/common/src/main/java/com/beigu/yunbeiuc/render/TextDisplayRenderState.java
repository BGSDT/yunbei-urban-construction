package com.beigu.yunbeiuc.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;


public class TextDisplayRenderState extends BlockEntityRenderState {
    private Object entity;
    private float partialTick;

    public void set(Object entity, float partialTick) {
        this.entity = entity;
        this.partialTick = partialTick;
    }

    @SuppressWarnings("unchecked")
    public <T> T entity() {
        return (T) entity;
    }

    public float partialTick() {
        return partialTick;
    }
}
