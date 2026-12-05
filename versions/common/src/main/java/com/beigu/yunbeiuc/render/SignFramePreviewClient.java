package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.gui.RenderPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.network.SignFramePlacePacket;
import com.beigu.yunbeiuc.screen.Screen;
import com.beigu.yunbeiuc.screen.SignFrameScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 关闭拼搭界面后的世界悬浮预览与 Ctrl 组合键控制。
 */
public final class SignFramePreviewClient {
    private static final int KEY_ENTER = 257;
    private static final int KEY_X = 88;
    private static final int KEY_W = 87;
    private static final int KEY_A = 65;
    private static final int KEY_S = 83;
    private static final int KEY_D = 68;
    private static final int KEY_SPACE = 32;
    private static final int KEY_LEFT_SHIFT = 340;

    private static final int[] PALETTE = {
            0x66CCFF, 0x66FF99, 0xFFD966, 0xFF9966,
            0xCC99FF, 0x66FFEE, 0xFFFF99, 0xFF88AA
    };

    private static final Map<BlockPos, Map<Integer, Integer>> DRAFTS = new HashMap<>();

    private static boolean s2cRegistered;
    private static boolean active;
    private static BlockPos anchor = BlockPos.ZERO;
    private static Direction facing = Direction.NORTH;
    private static int offsetRight;
    private static int offsetUp;
    private static int offsetForward;
    private static Map<Integer, Integer> cells = new LinkedHashMap<>();

    private static boolean prevEnter;
    private static boolean prevX;
    private static boolean prevW;
    private static boolean prevA;
    private static boolean prevS;
    private static boolean prevD;
    private static boolean prevSpace;
    private static boolean prevShift;

    private SignFramePreviewClient() {
    }

    public static void saveDraft(BlockPos pos, Map<Integer, Integer> layout) {
        if (layout == null || layout.isEmpty()) {
            DRAFTS.remove(pos);
        } else {
            DRAFTS.put(pos, new LinkedHashMap<>(layout));
        }
    }

    public static Map<Integer, Integer> draft(BlockPos pos) {
        Map<Integer, Integer> layout = DRAFTS.get(pos);
        return layout == null ? null : new LinkedHashMap<>(layout);
    }

    public static void start(BlockPos pos, Direction dir, Map<Integer, Integer> layout) {
        anchor = pos;
        facing = dir;
        offsetRight = 0;
        offsetUp = 0;
        offsetForward = 0;
        cells = new LinkedHashMap<>(layout);
        active = !cells.isEmpty();
        resetKeys();
    }

    public static boolean isActive() {
        return active;
    }

    public static void render(PoseStack matrices, Camera camera) {
        if (!s2cRegistered) {
            s2cRegistered = true;
            com.beigu.yunbeiuc.network.ModMessages.registerS2CPackets();
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            return;
        }
        net.minecraft.client.gui.screens.Screen current = ApiCompat.currentScreen(client);
        if (current instanceof SignFrameScreen frameScreen) {
            renderCells(matrices, camera, frameScreen.anchorPos(), frameScreen.anchorPos(),
                    frameScreen.facingDir(), frameScreen.previewCells());
            return;
        }
        tick();
        if (!active) {
            return;
        }
        if (current != null) {
            return;
        }
        Direction right = facing.getClockWise();
        BlockPos base = anchor.relative(facing, offsetForward)
                .relative(right, offsetRight)
                .above(offsetUp);
        renderCells(matrices, camera, anchor, base, facing, cells);
    }

    private static void renderCells(PoseStack matrices, Camera camera, BlockPos outlinePos, BlockPos base,
                                    Direction face, Map<Integer, Integer> layout) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        Vec3 cameraPos = ApiCompat.cameraPos(camera);
        Direction right = face.getClockWise();
        Level level = client.level;

        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        ApiCompat.enableBlend();
        ApiCompat.defaultBlendFunc();
        ApiCompat.disableDepthTest();
        ApiCompat.disableCull();
        ApiCompat.lineWidth(2.0f);

        RenderPlatform render = VersionServices.render();
        VertexConsumer buffer = render.beginLines(RenderPlatform.LinePrimitive.LINES);
        if (buffer != null) {
            PoseStack.Pose pose = matrices.last();
            drawBox(render, buffer, pose, outlinePos, 0xFFFF66, 0.75f);
            for (Map.Entry<Integer, Integer> entry : layout.entrySet()) {
                int key = entry.getKey();
                int localX = (key >> 8) & 0xFF;
                int localY = key & 0xFF;
                BlockPos target = base.relative(right, localX).above(localY);
                BlockState state = level.getBlockState(target);
                boolean free = target.equals(outlinePos) || state.canBeReplaced();
                int rgb = free ? PALETTE[Math.floorMod(entry.getValue(), PALETTE.length)] : 0xFF4444;
                drawBox(render, buffer, pose, target, rgb, free ? 0.55f : 0.35f);
            }
        }
        render.endLines();

        ApiCompat.lineWidth(1.0f);
        ApiCompat.enableCull();
        ApiCompat.enableDepthTest();
        ApiCompat.disableBlend();
        matrices.popPose();
    }

    private static void drawBox(RenderPlatform render, VertexConsumer buffer, PoseStack.Pose pose,
                                BlockPos pos, int rgb, float alpha) {
        float x0 = pos.getX();
        float y0 = pos.getY();
        float z0 = pos.getZ();
        float x1 = x0 + 1.0f;
        float y1 = y0 + 1.0f;
        float z1 = z0 + 1.0f;
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;

        edge(render, buffer, pose, x0, y0, z0, x1, y0, z0, r, g, b, alpha);
        edge(render, buffer, pose, x1, y0, z0, x1, y0, z1, r, g, b, alpha);
        edge(render, buffer, pose, x1, y0, z1, x0, y0, z1, r, g, b, alpha);
        edge(render, buffer, pose, x0, y0, z1, x0, y0, z0, r, g, b, alpha);
        edge(render, buffer, pose, x0, y1, z0, x1, y1, z0, r, g, b, alpha);
        edge(render, buffer, pose, x1, y1, z0, x1, y1, z1, r, g, b, alpha);
        edge(render, buffer, pose, x1, y1, z1, x0, y1, z1, r, g, b, alpha);
        edge(render, buffer, pose, x0, y1, z1, x0, y1, z0, r, g, b, alpha);
        edge(render, buffer, pose, x0, y0, z0, x0, y1, z0, r, g, b, alpha);
        edge(render, buffer, pose, x1, y0, z0, x1, y1, z0, r, g, b, alpha);
        edge(render, buffer, pose, x1, y0, z1, x1, y1, z1, r, g, b, alpha);
        edge(render, buffer, pose, x0, y0, z1, x0, y1, z1, r, g, b, alpha);
    }

    private static void edge(RenderPlatform render, VertexConsumer buffer, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, float alpha) {
        render.vertex(buffer, pose, x0, y0, z0, r, g, b, alpha);
        render.vertex(buffer, pose, x1, y1, z1, r, g, b, alpha);
    }

    private static void tick() {
        if (!active) {
            resetKeys();
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            active = false;
            return;
        }
        if (ApiCompat.currentScreen(client) != null) {
            resetKeys();
            return;
        }

        boolean ctrl = Screen.hasControlDown();
        boolean enter = Screen.isKeyDownCompat(KEY_ENTER);
        boolean x = Screen.isKeyDownCompat(KEY_X);
        boolean w = Screen.isKeyDownCompat(KEY_W);
        boolean a = Screen.isKeyDownCompat(KEY_A);
        boolean s = Screen.isKeyDownCompat(KEY_S);
        boolean d = Screen.isKeyDownCompat(KEY_D);
        boolean space = Screen.isKeyDownCompat(KEY_SPACE);
        boolean shift = Screen.isKeyDownCompat(KEY_LEFT_SHIFT);

        if (ctrl) {
            if (enter && !prevEnter) {
                confirm(client);
            } else if (x && !prevX) {
                cancel(client);
            } else if (w && !prevW) {
                offsetForward++;
            } else if (s && !prevS) {
                offsetForward--;
            } else if (a && !prevA) {
                offsetRight--;
            } else if (d && !prevD) {
                offsetRight++;
            } else if (space && !prevSpace) {
                offsetUp++;
            } else if (shift && !prevShift) {
                offsetUp--;
            }
        }

        prevEnter = enter;
        prevX = x;
        prevW = w;
        prevA = a;
        prevS = s;
        prevD = d;
        prevSpace = space;
        prevShift = shift;
    }

    private static void resetKeys() {
        prevEnter = false;
        prevX = false;
        prevW = false;
        prevA = false;
        prevS = false;
        prevD = false;
        prevSpace = false;
        prevShift = false;
    }

    private static void confirm(Minecraft client) {
        if (client.player != null && !cells.isEmpty()) {
            SignFramePlacePacket.send(anchor, facing, offsetRight, offsetUp, offsetForward, cells);
            ApiCompat.message(client.player, Text.translatable("text.yunbeiuc.sign_frame.confirm"), true);
        }
        DRAFTS.remove(anchor);
        active = false;
        cells.clear();
    }

    private static void cancel(Minecraft client) {
        if (client.player != null) {
            ApiCompat.message(client.player, Text.translatable("text.yunbeiuc.sign_frame.cancel"), true);
        }
        active = false;
    }
}
