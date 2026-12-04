package com.mcvm.mcvm.vm;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps GLFW key codes to X11 KeySyms for RFB/VNC KeyEvent messages.
 */
public final class X11KeysymMapper {
    private static final Map<Integer, Integer> MAP = new HashMap<>();

    static {
        MAP.put(GLFW.GLFW_KEY_BACKSPACE, 0xFF08);
        MAP.put(GLFW.GLFW_KEY_TAB, 0xFF09);
        MAP.put(GLFW.GLFW_KEY_ENTER, 0xFF0D);
        MAP.put(GLFW.GLFW_KEY_KP_ENTER, 0xFF8D);
        MAP.put(GLFW.GLFW_KEY_ESCAPE, 0xFF1B);
        MAP.put(GLFW.GLFW_KEY_INSERT, 0xFF63);
        MAP.put(GLFW.GLFW_KEY_DELETE, 0xFFFF);
        MAP.put(GLFW.GLFW_KEY_HOME, 0xFF50);
        MAP.put(GLFW.GLFW_KEY_END, 0xFF57);
        MAP.put(GLFW.GLFW_KEY_PAGE_UP, 0xFF55);
        MAP.put(GLFW.GLFW_KEY_PAGE_DOWN, 0xFF56);
        MAP.put(GLFW.GLFW_KEY_LEFT, 0xFF51);
        MAP.put(GLFW.GLFW_KEY_UP, 0xFF52);
        MAP.put(GLFW.GLFW_KEY_RIGHT, 0xFF53);
        MAP.put(GLFW.GLFW_KEY_DOWN, 0xFF54);

        MAP.put(GLFW.GLFW_KEY_LEFT_SHIFT, 0xFFE1);
        MAP.put(GLFW.GLFW_KEY_RIGHT_SHIFT, 0xFFE2);
        MAP.put(GLFW.GLFW_KEY_LEFT_CONTROL, 0xFFE3);
        MAP.put(GLFW.GLFW_KEY_RIGHT_CONTROL, 0xFFE4);
        MAP.put(GLFW.GLFW_KEY_CAPS_LOCK, 0xFFE5);
        MAP.put(GLFW.GLFW_KEY_LEFT_ALT, 0xFFE9);
        MAP.put(GLFW.GLFW_KEY_RIGHT_ALT, 0xFFEA);
        MAP.put(GLFW.GLFW_KEY_LEFT_SUPER, 0xFFEB);
        MAP.put(GLFW.GLFW_KEY_RIGHT_SUPER, 0xFFEC);

        for (int i = 0; i < 12; i++) {
            MAP.put(GLFW.GLFW_KEY_F1 + i, 0xFFBE + i);
        }

        // Printable ASCII keys in GLFW match their KeySym codes (except uppercase letters -> lowercase by default)
        MAP.put(GLFW.GLFW_KEY_SPACE, 0x0020);
        MAP.put(GLFW.GLFW_KEY_APOSTROPHE, 0x0027);
        MAP.put(GLFW.GLFW_KEY_COMMA, 0x002C);
        MAP.put(GLFW.GLFW_KEY_MINUS, 0x002D);
        MAP.put(GLFW.GLFW_KEY_PERIOD, 0x002E);
        MAP.put(GLFW.GLFW_KEY_SLASH, 0x002F);
        for (int c = '0'; c <= '9'; c++) {
            MAP.put(c, c);
        }
        MAP.put(GLFW.GLFW_KEY_SEMICOLON, 0x003B);
        MAP.put(GLFW.GLFW_KEY_EQUAL, 0x003D);
        for (int c = 'A'; c <= 'Z'; c++) {
            MAP.put(c, c + 32); // lowercase keysym
        }
        MAP.put(GLFW.GLFW_KEY_LEFT_BRACKET, 0x005B);
        MAP.put(GLFW.GLFW_KEY_BACKSLASH, 0x005C);
        MAP.put(GLFW.GLFW_KEY_RIGHT_BRACKET, 0x005D);
        MAP.put(GLFW.GLFW_KEY_GRAVE_ACCENT, 0x0060);
    }

    public static int toKeysym(int glfwKeyCode) {
        return MAP.getOrDefault(glfwKeyCode, 0);
    }

    private X11KeysymMapper() {
    }
}
