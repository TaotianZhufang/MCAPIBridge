package org.taskchou.mcapibridge.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
// #if >=1.19.3
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.OptionsList;
// #endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import org.taskchou.mcapibridge.GameApi;
import org.taskchou.mcapibridge.Wire;
import java.util.Locale;
import java.util.function.Consumer;

final class ClientBridge {
    private static final KeyMapping[] macros = new KeyMapping[5];
    private static boolean attack, use;
    private static Consumer<Wire.Input> sender;

    static void init(Consumer<Wire.Input> network) {
        ModConfig.load();
        sender = network;
        Wire.client = message -> {
            if (message instanceof Wire.Config config) {
                // #if >=26.2
                Minecraft.getInstance().gui.setScreen(new DeviceScreen(config));
                // #else
                Minecraft.getInstance().setScreen(new DeviceScreen(config));
                // #endif
            }
            // #if <1.18
            if (message instanceof Wire.State state) {
                var level = Minecraft.getInstance().level;
                if (level != null && level.hasChunkAt(state.pos())
                        && level.getBlockEntity(state.pos()) instanceof org.taskchou.mcapibridge.block.DeviceEntity entity
                        && entity.screen == state.screen()) {
                    entity.id = state.id();
                    entity.power = Math.min(15, Math.max(0, state.power()));
                    entity.width = Math.max(1, state.width());
                    entity.height = Math.max(1, state.height());
                    entity.gridX = state.gridX();
                    entity.gridY = state.gridY();
                    entity.sanitizeLayout();
                }
            }
            // #endif
            if (message instanceof Wire.Frame frame) VideoTextures.accept(frame);
            if (message instanceof Wire.Audio audio) AudioOutput.accept(audio);
        };
    }

    static void keys(Consumer<KeyMapping> register) {
        // #if >=1.21.9
        var category = KeyMapping.Category.register(GameApi.id("mcapibridge:macros"));
        // #else
        String category = "category.mcapibridge";
        // #endif
        for (int i = 0; i < macros.length; i++) {
            // #if <26.3
            macros[i] = new KeyMapping("key.mcapibridge.macro" + (i + 1), org.lwjgl.glfw.GLFW.GLFW_KEY_KP_1 + i, category);
            // #else
            macros[i] = new KeyMapping("key.mcapibridge.macro" + (i + 1), InputConstants.KEY_NUMPAD1 + i, category);
            // #endif
            register.accept(macros[i]);
        }
    }

    static void send(Wire.Input input) { sender.accept(input); }
    private static void press(int action) { send(new Wire.Input(action, BlockPos.ZERO, 0, false)); }

    static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        AudioOutput.tick();
        boolean attacking = client.options.keyAttack.isDown(), using = client.options.keyUse.isDown();
        if (attacking && !attack) press(1);
        if (using && !use) press(2);
        attack = attacking;
        use = using;
        for (int i = 0; i < macros.length; i++) {
            while (macros[i] != null && macros[i].consumeClick()) press(101 + i);
        }
    }

    static void disconnect() {
        attack = use = false;
        VideoTextures.disconnect();
        AudioOutput.clear();
    }

    static void options(Screen screen) {
        // #if >=1.19.3
        // #if >=1.21
        if (!(screen instanceof net.minecraft.client.gui.screens.options.SoundOptionsScreen)) return;
        // #else
        if (!(screen instanceof net.minecraft.client.gui.screens.SoundOptionsScreen)) return;
        // #endif
        for (var widget : screen.children()) {
            if (!(widget instanceof OptionsList list)) continue;
            var config = ModConfig.get();
            list.addBig(new OptionInstance<Double>("mcapibridge.options.customAudioVolume", OptionInstance.noTooltip(),
                    (caption, value) -> Component.translatable("mcapibridge.options.volumeValue", caption, Math.round(value * 100)),
                    OptionInstance.UnitDouble.INSTANCE, (double)config.customAudioVolume,
                    value -> config.setCustomAudioVolume(value.floatValue())));
            list.addBig(new OptionInstance<Double>("mcapibridge.options.audioSync", OptionInstance.noTooltip(),
                    (caption, value) -> Component.translatable("mcapibridge.options.offsetValue", caption,
                            String.format(Locale.ROOT, "%+.2f", (value - 0.5) * 10)),
                    OptionInstance.UnitDouble.INSTANCE, config.audioSyncOffset / 10.0 + 0.5,
                    value -> {
                        config.audioSyncOffset = (float)((value - 0.5) * 10);
                        config.save();
                    }));
            return;
        }
        // #endif
    }
}
