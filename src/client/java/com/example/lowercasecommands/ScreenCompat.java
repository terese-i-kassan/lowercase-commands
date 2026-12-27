package com.example.lowercasecommands;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens a screen on any 26.x version. Minecraft renamed setScreen to setScreenAndShow in 26.2,
 * so the method is looked up by name at runtime instead of being compiled in.
 */
final class ScreenCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("lowercasecommands");

    private ScreenCompat() {}

    static void open(Minecraft minecraft, Screen screen) {
        for (String name : new String[] {"setScreenAndShow", "setScreen"}) {
            try {
                Method method = Minecraft.class.getMethod(name, Screen.class);
                method.invoke(minecraft, screen);
                return;
            } catch (NoSuchMethodException e) {
                // try the next name
            } catch (Exception e) {
                LOGGER.error("Could not open screen with {}", name, e);
                return;
            }
        }

        // Fallback: some versions moved it onto the gui object.
        try {
            Field gui = Minecraft.class.getField("gui");
            Object guiObject = gui.get(minecraft);
            guiObject.getClass().getMethod("setScreen", Screen.class).invoke(guiObject, screen);
        } catch (Exception e) {
            LOGGER.error("Could not open screen: no known method found", e);
        }
    }
}
