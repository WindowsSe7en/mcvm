package com.mcvm.mcvm.vm;

import com.mcvm.mcvm.network.ScreenFrameUploadPayload;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class VmInstance {
    private static final Logger LOGGER = LoggerFactory.getLogger(VmInstance.class);
    private static final int STREAM_MAX_W = 854;
    private static final int STREAM_MAX_H = 480;
    private static final long STREAM_INTERVAL_MS = 66L; // ~15 FPS

    private final String vmId;
    private final Path vmDir;
    private final Path tempScreenshotPath;
    private volatile VmDriver driver;
    private volatile BlockPos pcPos;
    private volatile VmState state = VmState.STOPPED;
    private volatile String lastError = "";
    private volatile String lastCaptureError = "";
    private volatile long lastStreamMs = 0L;
    private volatile long lastFrameHash = 0L;
    private final AtomicReference<NativeImage> pendingFrame = new AtomicReference<>();
    private final AtomicBoolean captureInFlight = new AtomicBoolean(false);
    private volatile ScheduledFuture<?> captureTask;

    public VmInstance(String vmId, Path vmDir, VmDriver driver) {
        this.vmId = vmId;
        this.vmDir = vmDir;
        this.tempScreenshotPath = vmDir.resolve("screen_" + vmId + ".png");
        this.driver = driver;
    }

    public String getVmId() {
        return vmId;
    }

    public Path getVmDir() {
        return vmDir;
    }

    public VmDriver getDriver() {
        return driver;
    }

    public void setDriver(VmDriver driver) {
        this.driver = driver;
    }

    public BlockPos getPcPos() {
        return pcPos;
    }

    public void setPcPos(BlockPos pcPos) {
        this.pcPos = pcPos;
    }

    public VmState getState() {
        return state;
    }

    public void setState(VmState state) {
        this.state = state;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError != null ? lastError : "";
    }

    public String getLastCaptureError() {
        return lastCaptureError;
    }

    public void setCaptureTask(ScheduledFuture<?> task) {
        ScheduledFuture<?> prev = this.captureTask;
        if (prev != null) {
            prev.cancel(false);
        }
        this.captureTask = task;
    }

    public void cancelCaptureTask() {
        ScheduledFuture<?> prev = this.captureTask;
        if (prev != null) {
            prev.cancel(false);
            this.captureTask = null;
        }
    }

    /**
     * Runs on a background thread. Captures the VM screen and decodes it to NativeImage off the render thread.
     */
    public void captureOnceOffThread() {
        if (state != VmState.RUNNING || !captureInFlight.compareAndSet(false, true)) {
            return;
        }
        try {
            NativeImage img = driver.captureFrame(vmId, vmDir, tempScreenshotPath);
            if (img != null) {
                maybeStreamToServer(img);
                NativeImage old = pendingFrame.getAndSet(img);
                if (old != null) {
                    old.close();
                }
                lastCaptureError = "";
            }
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            lastCaptureError = msg;
            LOGGER.warn("Capture tick failed for {}: {}", vmId, msg);
        } finally {
            captureInFlight.set(false);
        }
    }

    private void maybeStreamToServer(NativeImage img) {
        BlockPos pos = this.pcPos;
        if (pos == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null || mc.level.players().size() <= 1) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastStreamMs < STREAM_INTERVAL_MS) {
            return;
        }

        int w = img.getWidth();
        int h = img.getHeight();
        long hash = 1469598103934665603L;
        int stepX = Math.max(1, w / 32);
        int stepY = Math.max(1, h / 24);
        for (int y = 0; y < h; y += stepY) {
            for (int x = 0; x < w; x += stepX) {
                hash = (hash ^ img.getPixelRGBA(x, y)) * 1099511628211L;
            }
        }
        if (hash == lastFrameHash) {
            return;
        }
        lastFrameHash = hash;
        lastStreamMs = now;

        int targetW = w;
        int targetH = h;
        if (targetW > STREAM_MAX_W || targetH > STREAM_MAX_H) {
            double scale = Math.min((double) STREAM_MAX_W / targetW, (double) STREAM_MAX_H / targetH);
            targetW = Math.max(1, (int) Math.round(targetW * scale));
            targetH = Math.max(1, (int) Math.round(targetH * scale));
        }

        BufferedImage src = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int abgr = img.getPixelRGBA(x, y);
                int r = abgr & 0xFF;
                int g = (abgr >> 8) & 0xFF;
                int b = (abgr >> 16) & 0xFF;
                src.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }

        BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, targetW, targetH, null);
        g2.dispose();

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(32768);
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
            if (!writers.hasNext()) {
                return;
            }
            ImageWriter writer = writers.next();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                ImageWriteParam param = writer.getDefaultWriteParam();
                if (param.canWriteCompressed()) {
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(0.70f);
                }
                writer.write(null, new IIOImage(scaled, null, null), param);
            } finally {
                writer.dispose();
            }
            byte[] jpeg = baos.toByteArray();
            if (jpeg.length > 0 && jpeg.length <= ScreenFrameUploadPayload.MAX_BYTES) {
                mc.execute(() -> {
                    if (mc.getConnection() != null) {
                        PacketDistributor.sendToServer(new ScreenFrameUploadPayload(pos, vmId, jpeg));
                    }
                });
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Called on the Minecraft render thread. Returns a decoded NativeImage if a new frame is ready, or null.
     * Caller owns closing the returned NativeImage (or letting DynamicTexture own it).
     */
    public NativeImage pollPendingFrame() {
        return pendingFrame.getAndSet(null);
    }

    public void cleanupTemp() {
        NativeImage old = pendingFrame.getAndSet(null);
        if (old != null) {
            old.close();
        }
        try {
            Files.deleteIfExists(tempScreenshotPath);
        } catch (Exception ignored) {
        }
    }
}
