package org.taskchou.mcapibridge.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.taskchou.mcapibridge.Mcapibridge;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.taskchou.mcapibridge.client.gui.IOConfigScreen;
import org.taskchou.mcapibridge.client.gui.ScreenConfigScreen;
import org.taskchou.mcapibridge.client.render.IOBlockRenderer;
import org.taskchou.mcapibridge.client.render.ScreenBlockRenderer;
import org.taskchou.mcapibridge.payload.IOPayloads;
import org.taskchou.mcapibridge.payload.ScreenFramePayload;
import org.taskchou.mcapibridge.payload.ScreenPayloads;

public class McapibridgeClient implements ClientModInitializer {

    private static final KeyBinding[] MACRO_KEYS = new KeyBinding[5];

    @Override
    public void onInitializeClient() {

        ModConfig.load();

        BlockEntityRendererRegistry.register(Mcapibridge.IO_BLOCK_ENTITY, IOBlockRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(ScreenFramePayload.ID, (payload, context) -> {
            context.client().execute(() -> ScreenTextureManager.updateTexture(
                    payload.screenId(), payload.imageData(), payload.timestamp()));
        });

        ClientPlayNetworking.registerGlobalReceiver(Mcapibridge.AudioDataPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                AudioPlayer.accept(payload.action(), payload.id(), payload.sampleRate(), payload.data());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ScreenPayloads.OpenConfig.ID, (payload, context) -> {
            context.client().execute(() -> {
                context.client().setScreen(new ScreenConfigScreen(payload.pos(), payload.currentId()));
            });
        });

        BlockEntityRendererRegistry.register(Mcapibridge.SCREEN_BLOCK_ENTITY, ScreenBlockRenderer::new);

        final boolean[] wasAttackPressed = {false};
        final boolean[] wasUsePressed = {false};

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(() -> {
                wasAttackPressed[0] = wasUsePressed[0] = false;
                AudioPlayer.cleanup();
                ScreenTextureManager.clear();
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(IOPayloads.OpenConfig.ID, (payload, context) -> {
            context.client().execute(() -> {
                context.client().setScreen(new IOConfigScreen(payload.pos(), payload.currentId(), payload.currentMode()));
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
                ClientPlayNetworking.send(new Mcapibridge.ClickPayload(1));
            }
            wasAttackPressed[0] = isAttackDown;

            boolean isUseDown = client.options.useKey.isPressed();
            if (isUseDown && !wasUsePressed[0]) {
                ClientPlayNetworking.send(new Mcapibridge.ClickPayload(2));
            }
            wasUsePressed[0] = isUseDown;

            for (int i = 0; i < 5; i++) {
                while (MACRO_KEYS[i].wasPressed()) {
                    ClientPlayNetworking.send(new Mcapibridge.ClickPayload(100 + (i + 1)));
                }
            }
        });
    }
}
