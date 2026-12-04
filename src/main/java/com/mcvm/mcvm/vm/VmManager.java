package com.mcvm.mcvm.vm;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.item.PcPartItem;
import com.mcvm.mcvm.network.VmStatusPayload;
import com.mcvm.mcvm.registry.McvmDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class VmManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(VmManager.class);
    private static final VmManager INSTANCE = new VmManager();

    private final Map<VmBackendType, VmDriver> drivers = new EnumMap<>(VmBackendType.class);
    private final Map<String, VmInstance> instances = new ConcurrentHashMap<>();
    private final Map<String, String> vmPasswords = new ConcurrentHashMap<>();

    private final ExecutorService commandExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "MCVM-Command-Worker");
        t.setDaemon(true);
        return t;
    });

    private final ExecutorService inputExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "MCVM-Input-Worker");
        t.setDaemon(true);
        return t;
    });

    private final ScheduledExecutorService captureScheduler = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "MCVM-Capture-Worker");
        t.setDaemon(true);
        return t;
    });

    private VmManager() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            throw new IllegalStateException("VmManager must only be initialized on the physical client!");
        }
        drivers.put(VmBackendType.VIRTUALBOX, new VirtualBoxDriver());
        drivers.put(VmBackendType.VMWARE, new VmwareDriver());

        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdownAllSync, "MCVM-Shutdown"));
    }

    public static VmManager get() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            throw new IllegalStateException("VmManager is client-only!");
        }
        return INSTANCE;
    }

    public Path getVmStorageDir() {
        Path dir = FMLPaths.GAMEDIR.get().resolve("mcvm_vms");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public Path getIsoDir() {
        Path dir = FMLPaths.GAMEDIR.get().resolve("mcvm_isos");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public List<String> listAvailableIsos() {
        Path isoDir = getIsoDir();
        List<String> isos = new ArrayList<>();
        try (Stream<Path> stream = Files.list(isoDir)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.toLowerCase().endsWith(".iso"))
                    .sorted(Comparator.naturalOrder())
                    .forEach(isos::add);
        } catch (IOException e) {
            LOGGER.warn("Failed to list ISOs in {}", isoDir, e);
        }
        return isos;
    }

    public boolean isBackendAvailable(VmBackendType type) {
        VmDriver driver = drivers.get(type);
        return driver != null && driver.isAvailable();
    }

    public String getBackendExecutablePath(VmBackendType type) {
        VmDriver driver = drivers.get(type);
        return driver != null ? driver.getExecutablePath() : null;
    }

    public void runAsync(Runnable task) {
        commandExecutor.submit(task);
    }

    public VmInstance getOrCreate(String vmId, VmBackendType type) {
        return instances.compute(vmId, (id, existing) -> {
            VmDriver driver = drivers.get(type);
            if (existing == null) {
                return new VmInstance(id, getVmStorageDir(), driver);
            }
            if (existing.getState() == VmState.STOPPED || existing.getState() == VmState.ERROR) {
                existing.setDriver(driver);
            }
            return existing;
        });
    }

    public VmInstance getIfPresent(String vmId) {
        return instances.get(vmId);
    }

    public void setVmPassword(String vmId, String password) {
        String id = VmSecurity.sanitizeId(vmId);
        if (password == null || password.isEmpty()) {
            vmPasswords.remove(id);
        } else {
            vmPasswords.put(id, password);
        }
    }

    public String getVmPassword(String vmId) {
        return vmPasswords.getOrDefault(VmSecurity.sanitizeId(vmId), "");
    }

    public VmSpec buildSpec(PcCaseBlockEntity pc) {
        int cpuCores = 2;
        if (pc.getInventory().getStackInSlot(PcCaseBlockEntity.SLOT_CPU).getItem() instanceof PcPartItem cpu) {
            cpuCores = cpu.getValue();
        }
        int ramMb = 2048;
        if (pc.getInventory().getStackInSlot(PcCaseBlockEntity.SLOT_RAM).getItem() instanceof PcPartItem ram) {
            ramMb = ram.getValue();
        }
        int vramMb = 32;
        if (pc.getInventory().getStackInSlot(PcCaseBlockEntity.SLOT_GPU).getItem() instanceof PcPartItem gpu) {
            vramMb = gpu.getValue();
        }

        String vmId = VmSecurity.sanitizeId(pc.getOrCreateVmId());
        String diskId = null;
        int diskSizeGb = 20;
        ItemStack hddStack = pc.getInventory().getStackInSlot(PcCaseBlockEntity.SLOT_HDD);
        if (!hddStack.isEmpty() && hddStack.getItem() instanceof PcPartItem hdd) {
            McvmDataComponents.DiskData data = hddStack.get(McvmDataComponents.DISK_DATA.get());
            if (data != null && !data.diskId().isBlank()) {
                diskId = VmSecurity.sanitizeId(data.diskId());
                diskSizeGb = Math.max(4, Math.min(512, data.sizeGb()));
            } else {
                diskId = "disk_" + vmId;
                diskSizeGb = hdd.getValue();
            }
        }

        String safeIso = VmSecurity.sanitizeIsoName(pc.getSelectedIso());
        Path isoPath = !safeIso.isEmpty() ? VmSecurity.resolveSafeChild(getIsoDir(), safeIso) : null;

        return new VmSpec(
                vmId,
                pc.getBackendType(),
                ramMb,
                cpuCores,
                vramMb,
                diskSizeGb,
                diskId,
                isoPath,
                pc.isAudioEnabled(),
                pc.getNetworkMode(),
                pc.getImportedVmRef(),
                pc.getGuestOsPreset(),
                pc.isAccel3d()
        );
    }

    public List<String> listImportableVms(VmBackendType type) {
        VmDriver driver = drivers.get(type);
        return driver != null ? driver.listImportableVms() : List.of();
    }

    public void startVmAsync(VmSpec spec) {
        startVmAsync(spec, null);
    }

    public void startVmAsync(VmSpec spec, net.minecraft.core.BlockPos pcPos) {
        VmInstance vm = getOrCreate(spec.vmId(), spec.backendType());
        if (pcPos != null) {
            vm.setPcPos(pcPos);
        }
        if (vm.getState() == VmState.STARTING || vm.getState() == VmState.RUNNING) {
            return;
        }
        vm.setState(VmState.STARTING);
        vm.setLastError("");

        commandExecutor.submit(() -> {
            try {
                vm.getDriver().start(spec, vm.getVmDir());
                vm.setState(VmState.RUNNING);
                notifyServerMonitorLit(vm.getPcPos(), true);
                int fps = Math.max(2, Math.min(30, McvmConfig.CLIENT.frameRateLimit.get()));
                long periodMs = Math.max(33L, 1000L / fps);
                ScheduledFuture<?> task = captureScheduler.scheduleAtFixedRate(
                        vm::captureOnceOffThread, 200L, periodMs, TimeUnit.MILLISECONDS
                );
                vm.setCaptureTask(task);
            } catch (Exception e) {
                LOGGER.error("Failed to start VM {}", spec.vmId(), e);
                vm.setLastError(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                vm.setState(VmState.ERROR);
                vm.cancelCaptureTask();
            }
        });
    }

    public void stopVmAsync(String vmId, boolean force) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() == VmState.STOPPED) {
            return;
        }
        vm.cancelCaptureTask();
        vm.setState(VmState.STOPPING);

        commandExecutor.submit(() -> {
            try {
                if (force) {
                    vm.getDriver().forceStop(vmId, vm.getVmDir());
                } else {
                    vm.getDriver().stop(vmId, vm.getVmDir());
                }
                vm.setState(VmState.STOPPED);
                vm.setLastError("");
                notifyServerMonitorLit(vm.getPcPos(), false);
            } catch (Exception e) {
                LOGGER.error("Failed to stop VM {}", vmId, e);
                vm.setLastError(e.getMessage());
                vm.setState(VmState.ERROR);
            } finally {
                vm.cleanupTemp();
            }
        });
    }

    public void resetVmAsync(String vmId) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() != VmState.RUNNING) {
            return;
        }
        commandExecutor.submit(() -> {
            try {
                vm.getDriver().reset(vmId, vm.getVmDir());
            } catch (Exception e) {
                LOGGER.error("Failed to reset VM {}", vmId, e);
            }
        });
    }

    public void pauseOrResumeVmAsync(String vmId, java.util.function.Consumer<String> onResult) {
        VmInstance vm = instances.get(vmId);
        if (vm == null) {
            return;
        }
        VmState current = vm.getState();
        if (current != VmState.RUNNING && current != VmState.PAUSED) {
            return;
        }
        commandExecutor.submit(() -> {
            try {
                if (current == VmState.RUNNING) {
                    vm.getDriver().pause(vmId, vm.getVmDir());
                    vm.setState(VmState.PAUSED);
                    onResult.accept("VM Paused");
                } else {
                    vm.getDriver().resume(vmId, vm.getVmDir());
                    vm.setState(VmState.RUNNING);
                    onResult.accept("VM Resumed");
                }
            } catch (Exception e) {
                onResult.accept(e.getMessage() != null ? e.getMessage() : "Pause/Resume failed");
            }
        });
    }

    public void swapIsoAsync(String vmId, VmBackendType fallbackType, String isoName, java.util.function.Consumer<String> onResult) {
        VmInstance vm = getOrCreate(VmSecurity.sanitizeId(vmId), fallbackType);
        commandExecutor.submit(() -> {
            try {
                String safeIso = VmSecurity.sanitizeIsoName(isoName);
                Path isoPath = !safeIso.isEmpty() ? VmSecurity.resolveSafeChild(getIsoDir(), safeIso) : null;
                String msg = vm.getDriver().swapIso(vm.getVmId(), vm.getVmDir(), isoPath);
                onResult.accept(msg);
            } catch (Exception e) {
                onResult.accept(e.getMessage() != null ? e.getMessage() : "ISO swap failed");
            }
        });
    }

    public void sendCtrlAltDelAsync(String vmId) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() != VmState.RUNNING) {
            return;
        }
        commandExecutor.submit(() -> {
            try {
                vm.getDriver().sendCtrlAltDel(vmId, vm.getVmDir());
            } catch (Exception e) {
                LOGGER.debug("Ctrl+Alt+Del failed for {}: {}", vmId, e.getMessage());
            }
        });
    }

    public void sendKeyAsync(String vmId, int glfwKeyCode, boolean pressed) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() != VmState.RUNNING) {
            return;
        }
        inputExecutor.submit(() -> {
            try {
                vm.getDriver().sendKey(vmId, vm.getVmDir(), glfwKeyCode, pressed);
            } catch (Exception e) {
                LOGGER.debug("sendKey failed for {}: {}", vmId, e.getMessage());
            }
        });
    }

    public void sendMouseAsync(String vmId, int dx, int dy, int absX, int absY, int buttonsMask) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() != VmState.RUNNING) {
            return;
        }
        inputExecutor.submit(() -> {
            try {
                vm.getDriver().sendMouseEvent(vmId, vm.getVmDir(), dx, dy, absX, absY, buttonsMask);
            } catch (Exception e) {
                LOGGER.debug("sendMouse failed for {}: {}", vmId, e.getMessage());
            }
        });
    }

    public void mountToolsIsoAsync(String vmId, VmBackendType fallbackType, java.util.function.Consumer<String> onResult) {
        VmInstance vm = getOrCreate(VmSecurity.sanitizeId(vmId), fallbackType);
        commandExecutor.submit(() -> {
            try {
                String msg = vm.getDriver().mountToolsIso(vm.getVmId(), vm.getVmDir());
                onResult.accept(msg);
            } catch (Exception e) {
                onResult.accept(e.getMessage() != null ? e.getMessage() : "Failed to mount tools ISO");
            }
        });
    }

    public void sendResolutionHintAsync(String vmId, int width, int height) {
        VmInstance vm = instances.get(vmId);
        if (vm == null || vm.getState() != VmState.RUNNING) {
            return;
        }
        commandExecutor.submit(() -> {
            try {
                vm.getDriver().setVideoModeHint(vmId, vm.getVmDir(), width, height);
            } catch (Exception ignored) {
            }
        });
    }

    public void stopAllAsync() {
        for (String vmId : instances.keySet()) {
            stopVmAsync(vmId, false);
        }
    }

    private void notifyServerMonitorLit(BlockPos pcPos, boolean lit) {
        if (pcPos == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.getConnection() != null) {
                PacketDistributor.sendToServer(new VmStatusPayload(pcPos, lit));
            }
        });
    }

    private void shutdownAllSync() {
        for (VmInstance vm : instances.values()) {
            vm.cancelCaptureTask();
            if (vm.getState() == VmState.RUNNING || vm.getState() == VmState.STARTING) {
                try {
                    vm.getDriver().forceStop(vm.getVmId(), vm.getVmDir());
                } catch (Exception ignored) {
                }
            }
            vm.cleanupTemp();
        }
        captureScheduler.shutdownNow();
        inputExecutor.shutdownNow();
        commandExecutor.shutdownNow();
    }
}
