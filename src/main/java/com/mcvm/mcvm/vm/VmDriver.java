package com.mcvm.mcvm.vm;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;

public interface VmDriver {
    VmBackendType getType();

    boolean isAvailable();

    String getExecutablePath();

    void start(VmSpec spec, Path vmDir) throws Exception;

    void stop(String vmId, Path vmDir) throws Exception;

    void forceStop(String vmId, Path vmDir) throws Exception;

    void reset(String vmId, Path vmDir) throws Exception;

    default void pause(String vmId, Path vmDir) throws Exception {
        throw new UnsupportedOperationException("Pause not supported on this backend.");
    }

    default void resume(String vmId, Path vmDir) throws Exception {
        throw new UnsupportedOperationException("Resume not supported on this backend.");
    }

    default String swapIso(String vmId, Path vmDir, Path isoPath) throws Exception {
        throw new UnsupportedOperationException("ISO swap not supported on this backend.");
    }

    void sendCtrlAltDel(String vmId, Path vmDir) throws Exception;

    byte[] captureScreenPng(String vmId, Path vmDir, Path tempFile) throws Exception;

    default NativeImage captureFrame(String vmId, Path vmDir, Path tempFile) throws Exception {
        byte[] png = captureScreenPng(vmId, vmDir, tempFile);
        if (png == null || png.length == 0) {
            return null;
        }
        return NativeImage.read(new ByteArrayInputStream(png));
    }

    void sendKey(String vmId, Path vmDir, int glfwKeyCode, boolean pressed) throws Exception;

    void sendMouseEvent(String vmId, Path vmDir, int dx, int dy, int absX, int absY, int buttonsMask) throws Exception;

    default String mountToolsIso(String vmId, Path vmDir) throws Exception {
        throw new UnsupportedOperationException("Tools ISO mounting not supported on this backend.");
    }

    default void setVideoModeHint(String vmId, Path vmDir, int width, int height) throws Exception {
    }

    default java.util.List<String> listImportableVms() {
        return java.util.List.of();
    }
}
