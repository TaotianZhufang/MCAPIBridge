// #if <1.19.3
package org.taskchou.mcapibridge.client;

import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** The older sound menu has no extensible OptionsList. Open from either device instead. */
final class AudioSettings extends Screen {
    private final Screen parent;

    AudioSettings(Screen parent) {
        super(Component.translatable("options.sounds"));
        this.parent = parent;
    }

    @Override protected void init() {
        int x = width / 2 - 110, y = height / 2 - 38;
        var config = ModConfig.get();
        addRenderableWidget(new Slider(x, y, config.customAudioVolume, true));
        addRenderableWidget(new Slider(x, y + 24, config.audioSyncOffset / 10 + 0.5, false));
        var done = Component.translatable("gui.done");
        // #if >=1.16
        addRenderableWidget(new Button(x, y + 54, 220, 20, done, b -> onClose()));
        // #else
        addRenderableWidget(new Button(x, y + 54, 220, 20, done.getString(), b -> onClose()));
        // #endif
    }

    @Override public void onClose() {
        ModConfig.get().save();
        minecraft.setScreen(parent);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static final class Slider extends AbstractSliderButton {
        private final boolean volume;

        Slider(int x, int y, double v, boolean volume) {
            // #if >=1.16
            super(x, y, 220, 20, Component.empty(), v);
            // #else
            super(x, y, 220, 20, v);
            // #endif
            this.volume = volume;
            updateMessage();
        }
        @Override protected void updateMessage() {
            String key = volume ? "customAudioVolume" : "audioSync";
            var name = Component.translatable("mcapibridge.options." + key);
            var text = volume ? Component.translatable("mcapibridge.options.volumeValue", name, Math.round(value * 100))
                    : Component.translatable("mcapibridge.options.offsetValue", name,
                            String.format(Locale.ROOT, "%+.2f", (value - 0.5) * 10));
            // #if >=1.16
            setMessage(text);
            // #else
            setMessage(text.getString());
            // #endif
        }
        @Override protected void applyValue() {
            var config = ModConfig.get();
            if (volume) config.customAudioVolume = (float)value;
            else config.audioSyncOffset = (float)((value - 0.5) * 10);
        }
    }
}
// #endif
