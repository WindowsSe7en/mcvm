package com.mcvm.mcvm.vm;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps GLFW key codes to PS/2 Set 1 make/break scancode byte sequences
 * for VirtualBox's {@code VBoxManage controlvm keyboardputscancode}.
 */
public final class ScancodeMapper {
    private record Scancode(int[] make, int[] breakSeq) {
        static Scancode simple(int code) {
            return new Scancode(new int[]{code}, new int[]{code | 0x80});
        }

        static Scancode extended(int code) {
            return new Scancode(new int[]{0xE0, code}, new int[]{0xE0, code | 0x80});
        }
    }

    private static final Map<Integer, Scancode> MAP = new HashMap<>();

    static {
        MAP.put(GLFW.GLFW_KEY_ESCAPE, Scancode.simple(0x01));
        MAP.put(GLFW.GLFW_KEY_1, Scancode.simple(0x02));
        MAP.put(GLFW.GLFW_KEY_2, Scancode.simple(0x03));
        MAP.put(GLFW.GLFW_KEY_3, Scancode.simple(0x04));
        MAP.put(GLFW.GLFW_KEY_4, Scancode.simple(0x05));
        MAP.put(GLFW.GLFW_KEY_5, Scancode.simple(0x06));
        MAP.put(GLFW.GLFW_KEY_6, Scancode.simple(0x07));
        MAP.put(GLFW.GLFW_KEY_7, Scancode.simple(0x08));
        MAP.put(GLFW.GLFW_KEY_8, Scancode.simple(0x09));
        MAP.put(GLFW.GLFW_KEY_9, Scancode.simple(0x0A));
        MAP.put(GLFW.GLFW_KEY_0, Scancode.simple(0x0B));
        MAP.put(GLFW.GLFW_KEY_MINUS, Scancode.simple(0x0C));
        MAP.put(GLFW.GLFW_KEY_EQUAL, Scancode.simple(0x0D));
        MAP.put(GLFW.GLFW_KEY_BACKSPACE, Scancode.simple(0x0E));
        MAP.put(GLFW.GLFW_KEY_TAB, Scancode.simple(0x0F));

        MAP.put(GLFW.GLFW_KEY_Q, Scancode.simple(0x10));
        MAP.put(GLFW.GLFW_KEY_W, Scancode.simple(0x11));
        MAP.put(GLFW.GLFW_KEY_E, Scancode.simple(0x12));
        MAP.put(GLFW.GLFW_KEY_R, Scancode.simple(0x13));
        MAP.put(GLFW.GLFW_KEY_T, Scancode.simple(0x14));
        MAP.put(GLFW.GLFW_KEY_Y, Scancode.simple(0x15));
        MAP.put(GLFW.GLFW_KEY_U, Scancode.simple(0x16));
        MAP.put(GLFW.GLFW_KEY_I, Scancode.simple(0x17));
        MAP.put(GLFW.GLFW_KEY_O, Scancode.simple(0x18));
        MAP.put(GLFW.GLFW_KEY_P, Scancode.simple(0x19));
        MAP.put(GLFW.GLFW_KEY_LEFT_BRACKET, Scancode.simple(0x1A));
        MAP.put(GLFW.GLFW_KEY_RIGHT_BRACKET, Scancode.simple(0x1B));
        MAP.put(GLFW.GLFW_KEY_ENTER, Scancode.simple(0x1C));
        MAP.put(GLFW.GLFW_KEY_LEFT_CONTROL, Scancode.simple(0x1D));

        MAP.put(GLFW.GLFW_KEY_A, Scancode.simple(0x1E));
        MAP.put(GLFW.GLFW_KEY_S, Scancode.simple(0x1F));
        MAP.put(GLFW.GLFW_KEY_D, Scancode.simple(0x20));
        MAP.put(GLFW.GLFW_KEY_F, Scancode.simple(0x21));
        MAP.put(GLFW.GLFW_KEY_G, Scancode.simple(0x22));
        MAP.put(GLFW.GLFW_KEY_H, Scancode.simple(0x23));
        MAP.put(GLFW.GLFW_KEY_J, Scancode.simple(0x24));
        MAP.put(GLFW.GLFW_KEY_K, Scancode.simple(0x25));
        MAP.put(GLFW.GLFW_KEY_L, Scancode.simple(0x26));
        MAP.put(GLFW.GLFW_KEY_SEMICOLON, Scancode.simple(0x27));
        MAP.put(GLFW.GLFW_KEY_APOSTROPHE, Scancode.simple(0x28));
        MAP.put(GLFW.GLFW_KEY_GRAVE_ACCENT, Scancode.simple(0x29));
        MAP.put(GLFW.GLFW_KEY_LEFT_SHIFT, Scancode.simple(0x2A));
        MAP.put(GLFW.GLFW_KEY_BACKSLASH, Scancode.simple(0x2B));

        MAP.put(GLFW.GLFW_KEY_Z, Scancode.simple(0x2C));
        MAP.put(GLFW.GLFW_KEY_X, Scancode.simple(0x2D));
        MAP.put(GLFW.GLFW_KEY_C, Scancode.simple(0x2E));
        MAP.put(GLFW.GLFW_KEY_V, Scancode.simple(0x2F));
        MAP.put(GLFW.GLFW_KEY_B, Scancode.simple(0x30));
        MAP.put(GLFW.GLFW_KEY_N, Scancode.simple(0x31));
        MAP.put(GLFW.GLFW_KEY_M, Scancode.simple(0x32));
        MAP.put(GLFW.GLFW_KEY_COMMA, Scancode.simple(0x33));
        MAP.put(GLFW.GLFW_KEY_PERIOD, Scancode.simple(0x34));
        MAP.put(GLFW.GLFW_KEY_SLASH, Scancode.simple(0x35));
        MAP.put(GLFW.GLFW_KEY_RIGHT_SHIFT, Scancode.simple(0x36));
        MAP.put(GLFW.GLFW_KEY_KP_MULTIPLY, Scancode.simple(0x37));
        MAP.put(GLFW.GLFW_KEY_LEFT_ALT, Scancode.simple(0x38));
        MAP.put(GLFW.GLFW_KEY_SPACE, Scancode.simple(0x39));
        MAP.put(GLFW.GLFW_KEY_CAPS_LOCK, Scancode.simple(0x3A));

        MAP.put(GLFW.GLFW_KEY_F1, Scancode.simple(0x3B));
        MAP.put(GLFW.GLFW_KEY_F2, Scancode.simple(0x3C));
        MAP.put(GLFW.GLFW_KEY_F3, Scancode.simple(0x3D));
        MAP.put(GLFW.GLFW_KEY_F4, Scancode.simple(0x3E));
        MAP.put(GLFW.GLFW_KEY_F5, Scancode.simple(0x3F));
        MAP.put(GLFW.GLFW_KEY_F6, Scancode.simple(0x40));
        MAP.put(GLFW.GLFW_KEY_F7, Scancode.simple(0x41));
        MAP.put(GLFW.GLFW_KEY_F8, Scancode.simple(0x42));
        MAP.put(GLFW.GLFW_KEY_F9, Scancode.simple(0x43));
        MAP.put(GLFW.GLFW_KEY_F10, Scancode.simple(0x44));
        MAP.put(GLFW.GLFW_KEY_F11, Scancode.simple(0x57));
        MAP.put(GLFW.GLFW_KEY_F12, Scancode.simple(0x58));

        // Extended keys
        MAP.put(GLFW.GLFW_KEY_KP_ENTER, Scancode.extended(0x1C));
        MAP.put(GLFW.GLFW_KEY_RIGHT_CONTROL, Scancode.extended(0x1D));
        MAP.put(GLFW.GLFW_KEY_RIGHT_ALT, Scancode.extended(0x38));
        MAP.put(GLFW.GLFW_KEY_HOME, Scancode.extended(0x47));
        MAP.put(GLFW.GLFW_KEY_UP, Scancode.extended(0x48));
        MAP.put(GLFW.GLFW_KEY_PAGE_UP, Scancode.extended(0x49));
        MAP.put(GLFW.GLFW_KEY_LEFT, Scancode.extended(0x4B));
        MAP.put(GLFW.GLFW_KEY_RIGHT, Scancode.extended(0x4D));
        MAP.put(GLFW.GLFW_KEY_END, Scancode.extended(0x4F));
        MAP.put(GLFW.GLFW_KEY_DOWN, Scancode.extended(0x50));
        MAP.put(GLFW.GLFW_KEY_PAGE_DOWN, Scancode.extended(0x51));
        MAP.put(GLFW.GLFW_KEY_INSERT, Scancode.extended(0x52));
        MAP.put(GLFW.GLFW_KEY_DELETE, Scancode.extended(0x53));
        MAP.put(GLFW.GLFW_KEY_LEFT_SUPER, Scancode.extended(0x5B));
        MAP.put(GLFW.GLFW_KEY_RIGHT_SUPER, Scancode.extended(0x5C));
    }

    public static List<String> toHexBytes(int glfwKeyCode, boolean pressed) {
        Scancode sc = MAP.get(glfwKeyCode);
        if (sc == null) {
            return List.of();
        }
        int[] seq = pressed ? sc.make() : sc.breakSeq();
        List<String> hex = new ArrayList<>(seq.length);
        for (int b : seq) {
            hex.add(String.format("%02x", b & 0xFF));
        }
        return hex;
    }

    private ScancodeMapper() {
    }
}
