package com.mcvm.mcvm.client.render;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Manages GPU DynamicTextures for running VMs (local or remote-streamed) on the render thread without blocking.
 */
public final class VmTextureCache {
    private static final class Entry {
        DynamicTexture texture;
        ResourceLocation location;
        int width;
        int height;
    }

    private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, AtomicReference<NativeImage>> REMOTE_FRAMES = new ConcurrentHashMap<>();

    public static void putRemoteFrame(String vmId, NativeImage img) {
        if (vmId == null || img == null) {
            return;
        }
        AtomicReference<NativeImage> ref = REMOTE_FRAMES.computeIfAbsent(vmId, k -> new AtomicReference<>());
        NativeImage old = ref.getAndSet(img);
        if (old != null) {
            old.close();
        }
    }

    public static EntryHandle getUpdatedTexture(String vmId) {
        NativeImage newFrame = null;
        VmInstance vm = VmManager.get().getIfPresent(vmId);
        if (vm != null) {
            newFrame = vm.pollPendingFrame();
        }
        if (newFrame == null) {
            AtomicReference<NativeImage> ref = REMOTE_FRAMES.get(vmId);
            if (ref != null) {
                newFrame = ref.getAndSet(null);
            }
        }

        Entry entry = CACHE.get(vmId);
        if (newFrame != null) {
            if (entry == null || entry.width != newFrame.getWidth() || entry.height != newFrame.getHeight()) {
                if (entry != null && entry.texture != null) {
                    entry.texture.close();
                }
                entry = new Entry();
                entry.width = newFrame.getWidth();
                entry.height = newFrame.getHeight();
                entry.texture = new DynamicTexture(newFrame);
                entry.location = Minecraft.getInstance().getTextureManager().register(
                        McvmMod.MOD_ID + "/vm_screen_" + vmId, entry.texture
                );
                CACHE.put(vmId, entry);
            } else {
                entry.texture.setPixels(newFrame);
                entry.texture.upload();
            }
        }
        if (entry == null || entry.location == null) {
            return null;
        }
        return new EntryHandle(entry.location, entry.width, entry.height);
    }

    public static void clearAll() {
        for (Entry e : CACHE.values()) {
            if (e.texture != null) {
                e.texture.close();
            }
        }
        CACHE.clear();
        for (AtomicReference<NativeImage> ref : REMOTE_FRAMES.values()) {
            NativeImage old = ref.getAndSet(null);
            if (old != null) {
                old.close();
            }
        }
        REMOTE_FRAMES.clear();
    }

    public record EntryHandle(ResourceLocation location, int width, int height) {
    }

    private VmTextureCache() {
    }
}
