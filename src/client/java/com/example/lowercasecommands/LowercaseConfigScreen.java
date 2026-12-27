package com.example.lowercasecommands;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class LowercaseConfigScreen extends Screen {
    private final Screen parent;
    private Button toggle;

    public LowercaseConfigScreen(Screen parent) {
        super(Component.literal("Lowercase Commands"));
        this.parent = parent;
    }

    private Component toggleLabel() {
        return Component.literal("Lowercase commands: " + (LowercaseConfig.get().enabled ? "ON" : "OFF"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        toggle = Button.builder(toggleLabel(), button -> {
            LowercaseConfig.get().enabled = !LowercaseConfig.get().enabled;
            LowercaseConfig.save();
            button.setMessage(toggleLabel());
        }).bounds(cx - 100, cy - 22, 200, 20).build();
        this.addRenderableWidget(toggle);

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(cx - 100, cy + 4, 200, 20).build());
    }

    @Override
    public void onClose() {
        ScreenCompat.open(this.minecraft, parent);
    }
}
