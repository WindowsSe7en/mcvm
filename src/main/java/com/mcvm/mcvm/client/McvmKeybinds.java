package com.mcvm.mcvm.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class McvmKeybinds {
    public static final String CATEGORY = "key.categories.mcvm";

    public static final KeyMapping UNFOCUS_VM = new KeyMapping(
            "key.mcvm.unfocus",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_ALT,
            CATEGORY
    );

    public static boolean matchesUnfocusKey(int keyCode, int scanCode) {
        return UNFOCUS_VM.matches(keyCode, scanCode);
    }

    public static void rebindUnfocusKey(int keyCode, int scanCode) {
        UNFOCUS_VM.setKey(InputConstants.getKey(keyCode, scanCode));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    public static String getUnfocusKeyDisplayName() {
        return UNFOCUS_VM.getTranslatedKeyMessage().getString();
    }

    private McvmKeybinds() {
    }
}
