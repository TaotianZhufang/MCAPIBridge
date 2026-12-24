package org.taskchou.mcapibridge.client;

// #if >=1.15
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
// #else
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
// #endif
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
// #if >=1.17
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
// #else
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
// #endif
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.taskchou.mcapibridge.GameApi;
import org.taskchou.mcapibridge.block.DeviceEntity;
import org.taskchou.mcapibridge.block.IoBlock;
import org.taskchou.mcapibridge.block.ScreenBlock;
// #if >=1.21.9
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
// #if >=26.1
import net.minecraft.client.renderer.state.level.CameraRenderState;
// #else
import net.minecraft.client.renderer.state.CameraRenderState;
// #endif
// #else
// #if >=1.15
import net.minecraft.client.renderer.MultiBufferSource;
// #endif
// #endif
// #if >=1.21.11
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
// #else
// #if >=1.15
import net.minecraft.client.renderer.RenderType;
// #endif
// #endif

// #if >=1.21.9
public final class DeviceRenderer implements BlockEntityRenderer<DeviceEntity, DeviceRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        private Tile tile;
    }

    // #if >=26.4
    static BlockEntityRendererProvider<DeviceEntity, State> provider() {
        return new BlockEntityRendererProvider<>() {
            @Override public DeviceRenderer create(Context context) { return new DeviceRenderer(context); }
        };
    }
    // #endif

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(DeviceEntity device, State state, float partial, Vec3 camera,
                                             ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(device, state, partial, camera, overlay);
        state.tile = tile(device);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Tile tile = state.tile;
        if (tile != null) collector.submitCustomGeometry(pose, tile.layer(), tile::draw);
    }
// #else
// #if >=1.17
public final class DeviceRenderer implements BlockEntityRenderer<DeviceEntity> {
// #else
public final class DeviceRenderer extends BlockEntityRenderer<DeviceEntity> {
// #endif
    // #if >=1.15
    @Override public void render(DeviceEntity device, float partial, PoseStack pose, MultiBufferSource buffers,
                               // #if >=1.21.5
                               int light, int overlay, Vec3 camera) {
                               // #else
                               int light, int overlay) {
                               // #endif
        Tile tile = tile(device);
        if (tile != null) tile.draw(pose.last(), buffers.getBuffer(tile.layer()));
    }
    // #else
    @Override public void render(DeviceEntity device, double x, double y, double z, float partial, int stage) {
        var tile = tile(device);
        if (tile == null || stage >= 0) return;
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GlStateManager.activeTexture(GL13.GL_TEXTURE1);
        boolean lightMap = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GL13.GL_TEXTURE0);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translated(x, y, z);
            GlStateManager.disableLighting();
            bindTexture(GameApi.id(tile.texture));
            var tess = Tesselator.getInstance();
            var out = tess.getBuilder();
            out.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            tile.draw(null, out);
            tess.end();
        } finally {
            GlStateManager.popMatrix();
            if (lit) GlStateManager.enableLighting();
            GlStateManager.bindTexture(previousTexture);
            GlStateManager.activeTexture(GL13.GL_TEXTURE1);
            if (lightMap) GlStateManager.enableTexture();
            GlStateManager.activeTexture(previousUnit);
        }
    }
    // #endif
// #endif
    // #if >=1.17
    public DeviceRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public int getViewDistance() { return 256; }
    // #else
    // #if >=1.15
    public DeviceRenderer(BlockEntityRenderDispatcher dispatcher) { super(dispatcher); }
    // #else
    public DeviceRenderer(BlockEntityRenderDispatcher dispatcher) { init(dispatcher); }
    // #endif
    // #endif

    private static Tile tile(DeviceEntity device) {
        if (!device.screen) {
            String mode = device.getBlockState().getValue(IoBlock.OUTPUT) ? "out" : "in";
            return new Tile("mcapibridge:textures/block/io_top_" + mode + "_emissive.png", Direction.UP, 0, 1, 0, 1);
        }
        String texture = VideoTextures.texture(device.id);
        if (texture == null) return null;
        return new Tile(texture, device.getBlockState().getValue(ScreenBlock.FACING),
                (float)device.gridX / device.width, (float)(device.gridX + 1) / device.width,
                1 - (float)(device.gridY + 1) / device.height, 1 - (float)device.gridY / device.height);
    }

    // Immutable data only. A deferred render must not read a live block entity.
    private record Tile(String texture, Direction face, float u0, float u1, float v0, float v1) {
        // #if >=1.15
        RenderType layer() {
            // #if >=1.21.11
            return RenderTypes.text(GameApi.id(texture));
            // #else
            return RenderType.text(GameApi.id(texture));
            // #endif
        }

        void draw(PoseStack.Pose pose, VertexConsumer out) {
        // #else
        void draw(Void pose, BufferBuilder out) {
        // #endif
            if (face == Direction.UP) {
                vertex(pose, out, 0, 1.001f, 0, 0, 0);
                vertex(pose, out, 0, 1.001f, 1, 0, 1);
                vertex(pose, out, 1, 1.001f, 1, 1, 1);
                vertex(pose, out, 1, 1.001f, 0, 1, 0);
                return;
            }
            if (VideoStats.ENABLED) VideoStats.draw(texture);
            Direction right = face.getCounterClockWise();
            float x = 0.5f + 0.502f * face.getStepX(), z = 0.5f + 0.502f * face.getStepZ();
            float dx = 0.5f * right.getStepX(), dz = 0.5f * right.getStepZ();
            vertex(pose, out, x - dx, 1, z - dz, u0, v0);
            vertex(pose, out, x - dx, 0, z - dz, u0, v1);
            vertex(pose, out, x + dx, 0, z + dz, u1, v1);
            vertex(pose, out, x + dx, 1, z + dz, u1, v0);
        }
    }

    // #if >=1.15
    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v) {
        // #if >=1.21
        out.addVertex(pose.pose(), x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setLight(0xF000F0);
        // #else
        out.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).uv2(0xF000F0).endVertex();
        // #endif
    }
    // #else
    private static void vertex(Void pose, BufferBuilder out, float x, float y, float z, float u, float v) {
        out.vertex(x, y, z).uv(u, v).color(255, 255, 255, 255).endVertex();
    }
    // #endif
}
