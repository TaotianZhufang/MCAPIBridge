package org.taskchou.mcapibridge.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
// #if >=1.19.4
import net.minecraft.client.gui.components.StringWidget;
// #endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.taskchou.mcapibridge.Wire;

final class DeviceScreen extends Screen {
    private final Wire.Config config;
    private final String prefix;
    private String text;
    private boolean output;

    DeviceScreen(Wire.Config config) {
        super(Component.translatable(config.screen() ? "mcapibridge.gui.title" : "mcapibridge.gui.io.title"));
        this.config = config;
        prefix = config.screen() ? "mcapibridge.gui." : "mcapibridge.gui.io.";
        text = Integer.toString(config.id());
        output = config.mode();
    }

    @Override protected void init() {
        int left = width / 2 - 100, top = height / 2 - (config.screen() ? 56 : 70);
        // #if >=1.19.4
        addRenderableWidget(new StringWidget(left, top, 200, 16, title, font));
        // #endif
        var label = Component.translatable(prefix + "label.id");
        // #if >=1.19.4
        addRenderableWidget(new StringWidget(left, top + 21, 200, 14, label, font));
        // #endif
        // #if >=1.16
        var edit = addRenderableWidget(new EditBox(font, left, top + 39, 200, 20, label));
        // #else
        var edit = addRenderableWidget(new EditBox(font, left, top + 39, 200, 20, label.getString()));
        // #endif
        edit.setMaxLength(11);
        edit.setValue(text);
        // #if >=1.19.4
        var warning = addRenderableWidget(new StringWidget(left, top + 62, 200, 14, Component.empty(), font));
        // #endif
        if (!config.screen()) {
            buttonAt(left, top + 79, modeLabel(), button -> {
                output = !output;
                // #if >=1.16
                button.setMessage(modeLabel());
                // #else
                button.setMessage(modeLabel().getString());
                // #endif
            });
        }
        var save = buttonAt(left, top + (config.screen() ? 80 : 105),
                Component.translatable(prefix + "button.save"), button -> {
            int action = config.screen() ? Wire.Input.SCREEN : Wire.Input.IO;
            ClientBridge.send(new Wire.Input(action, config.pos(), Integer.parseInt(text), output));
            onClose();
        });
        // #if <1.19.3
        buttonAt(left, top + (config.screen() ? 105 : 130), Component.translatable("options.sounds"),
                button -> minecraft.setScreen(new AudioSettings(this)));
        // #endif
        edit.setResponder(value -> {
            text = value;
            try {
                Integer.parseInt(value);
                save.active = true;
                // #if >=1.19.4
                warning.setMessage(Component.empty());
                // #else
                invalid = false;
                // #endif
            } catch (NumberFormatException ex) {
                save.active = false;
                // #if >=1.19.4
                warning.setMessage(Component.translatable(prefix + "error.nan").withStyle(net.minecraft.ChatFormatting.RED));
                // #else
                invalid = true;
                // #endif
            }
        });
        edit.setValue(text);
        setInitialFocus(edit);
    }

    private Button buttonAt(int x, int y, Component label, Button.OnPress action) {
        // #if >=1.19.3
        return addRenderableWidget(Button.builder(label, action).bounds(x, y, 200, 20).build());
        // #else
        // #if >=1.16
        return addRenderableWidget(new Button(x, y, 200, 20, label, action));
        // #else
        return addRenderableWidget(new Button(x, y, 200, 20, label.getString(), action));
        // #endif
        // #endif
    }

    // #if <1.19.4
    private boolean invalid;
    // #if >=1.16
    @Override public void render(com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, float delta) {
        renderBackground(pose);
        int top = height / 2 - (config.screen() ? 56 : 70);
        drawCenteredString(pose, font, title, width / 2, top + 4, 0xffffff);
        drawCenteredString(pose, font, Component.translatable(prefix + "label.id"), width / 2, top + 24, 0xffffff);
        if (invalid) drawCenteredString(pose, font, Component.translatable(prefix + "error.nan"), width / 2, top + 65, 0xff5555);
        super.render(pose, x, y, delta);
    }
    // #else
    @Override public void render(int x, int y, float delta) {
        renderBackground();
        int top = height / 2 - (config.screen() ? 56 : 70);
        drawCenteredString(font, title.getString(), width / 2, top + 4, 0xffffff);
        drawCenteredString(font, Component.translatable(prefix + "label.id").getString(), width / 2, top + 24, 0xffffff);
        if (invalid) drawCenteredString(font, Component.translatable(prefix + "error.nan").getString(), width / 2, top + 65, 0xff5555);
        super.render(x, y, delta);
    }
    // #endif
    // #endif

    private Component modeLabel() { return Component.translatable(prefix + "mode." + (output ? "output" : "input")); }
    @Override public boolean isPauseScreen() { return false; }
}
