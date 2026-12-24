package org.taskchou.mcapibridge.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import org.taskchou.mcapibridge.Mcapibridge;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.taskchou.mcapibridge.client.gui.IOConfigScreen;
import org.taskchou.mcapibridge.client.gui.ScreenConfigScreen;
import org.taskchou.mcapibridge.client.render.IOBlockRenderer;
import org.taskchou.mcapibridge.client.render.ScreenBlockRenderer;

public class McapibridgeClient implements ClientModInitializer {

    private static final KeyBinding[] MACRO_KEYS = new KeyBinding[5];

    @Override
    public void onInitializeClient() {

        ModConfig.load();

        BlockEntityRendererRegistry.register(Mcapibridge.IO_BLOCK_ENTITY, IOBlockRenderer::new);
        BlockEntityRendererRegistry.register(Mcapibridge.SCREEN_BLOCK_ENTITY, ScreenBlockRenderer::new);


        ClientPlayNetworking.registerGlobalReceiver(Mcapibridge.SCREEN_FRAME_ID, (client, handler, buf, responseSender) -> {
            int screenId = buf.readInt();
            long timestamp = buf.readLong();
            int len = buf.readInt();
            if (len <= 0 || len > 1024 * 1024 || len > buf.readableBytes()) return;
            byte[] imgData = new byte[len];
            buf.readBytes(imgData);

            client.execute(() -> {
                ScreenTextureManager.updateTexture(screenId, imgData, timestamp);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Mcapibridge.AUDIO_PACKET_ID, (client, handler, buf, responseSender) -> {
            String action = buf.readString(32);
            String id = buf.readString(256);
            int sampleRate = buf.readInt();
            int len = buf.readInt();
            if (len < 0 || len > 240 * 1024 || len > buf.readableBytes()) return;
            byte[] data = new byte[len];
            buf.readBytes(data);

            client.execute(() -> {
                AudioPlayer.accept(action, id, sampleRate, data);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Mcapibridge.SCREEN_OPEN_CONFIG_ID, (client, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int currentId = buf.readInt();

            client.execute(() -> {
                client.setScreen(new ScreenConfigScreen(pos, currentId));
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Mcapibridge.IO_OPEN_CONFIG_ID, (client, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int currentId = buf.readInt();
            boolean currentMode = buf.readBoolean();

            client.execute(() -> {
                client.setScreen(new IOConfigScreen(pos, currentId, currentMode));
            });
        });


        final boolean[] wasAttackPressed = {false};
        final boolean[] wasUsePressed = {false};

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(() -> {
                wasAttackPressed[0] = wasUsePressed[0] = false;
                AudioPlayer.cleanup();
                ScreenTextureManager.clear();
            });
        });

        for (int i = 0; i < 5; i++) {
            MACRO_KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.mcapibridge.macro" + (i + 1),
                    InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_1 + i,
                    "category.mcapibridge"
            ));
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            AudioPlayer.update();

            boolean isAttackDown = client.options.attackKey.isPressed();
            if (isAttackDown && !wasAttackPressed[0]) {
                sendClickPacket(1);
            }
            wasAttackPressed[0] = isAttackDown;

            boolean isUseDown = client.options.useKey.isPressed();
            if (isUseDown && !wasUsePressed[0]) {
                sendClickPacket(2);
            }
            wasUsePressed[0] = isUseDown;

            for (int i = 0; i < 5; i++) {
                while (MACRO_KEYS[i].wasPressed()) {
                    sendClickPacket(100 + (i + 1));
                }
            }
        });
    }

    private void sendClickPacket(int action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(action);
        ClientPlayNetworking.send(Mcapibridge.CLICK_PACKET_ID, buf);
    }
}
