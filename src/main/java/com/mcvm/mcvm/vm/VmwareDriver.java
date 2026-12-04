package com.mcvm.mcvm.vm;

import com.mcvm.mcvm.McvmConfig;
import com.mojang.blaze3d.platform.NativeImage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class VmwareDriver implements VmDriver {
    private static final Logger LOGGER = LoggerFactory.getLogger(VmwareDriver.class);
    private static final String VNC_PASSWORD = "mcvm1234";

    private final Map<String, Integer> vncPorts = new ConcurrentHashMap<>();
    private final Map<String, VncClient> vncClients = new ConcurrentHashMap<>();
    private final Map<String, Path> activeVmxPaths = new ConcurrentHashMap<>();
    private final Map<String, Path> mountedToolsIso = new ConcurrentHashMap<>();
    private final Map<String, String> vmPasswords = new ConcurrentHashMap<>();

    @Override
    public VmBackendType getType() {
        return VmBackendType.VMWARE;
    }

    @Override
    public boolean isAvailable() {
        return getExecutablePath() != null;
    }

    @Override
    public String getExecutablePath() {
        String configured = McvmConfig.CLIENT.vmwarePath.get();
        if (configured != null && !configured.isBlank()) {
            String trimmed = configured.trim();
            if (VmSecurity.isValidExecutable(trimmed, VmBackendType.VMWARE) && Files.isRegularFile(Path.of(trimmed))) {
                return trimmed;
            }
        }

        List<String> candidates = List.of(
                "C:\\Program Files (x86)\\VMware\\VMware Workstation\\vmrun.exe",
                "C:\\Program Files\\VMware\\VMware Workstation\\vmrun.exe",
                "C:\\Program Files (x86)\\VMware\\VMware Player\\vmrun.exe",
                "C:\\Program Files\\VMware\\VMware Player\\vmrun.exe",
                "/usr/bin/vmrun",
                "/Applications/VMware Fusion.app/Contents/Library/vmrun"
        );
        for (String candidate : candidates) {
            if (VmSecurity.isValidExecutable(candidate, VmBackendType.VMWARE) && Files.isRegularFile(Path.of(candidate))) {
                return candidate;
            }
        }

        try {
            ProcessRunner.Result res = ProcessRunner.run(List.of("vmrun"), 3);
            if (res.exitCode() != -1 && !res.stderr().isEmpty()) {
                return "vmrun";
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String requireExe() {
        String exe = getExecutablePath();
        if (exe == null || !VmSecurity.isValidExecutable(exe, VmBackendType.VMWARE)) {
            throw new IllegalStateException("VMware (vmrun) not found or invalid executable path.");
        }
        return exe;
    }

    private Path resolveVmxPath(String vmId, Path vmDir) {
        Path active = activeVmxPaths.get(vmId);
        if (active != null && Files.exists(active)) {
            return active;
        }
        return vmDir.resolve("vmware_" + VmSecurity.sanitizeId(vmId)).resolve("mcvm_" + VmSecurity.sanitizeId(vmId) + ".vmx");
    }

    private String detectProductType(String exe) {
        return exe.toLowerCase().contains("player") ? "player" : "ws";
    }

    private static int findFreePort() {
        for (int port = 5901; port <= 5999; port++) {
            try (ServerSocket s = new ServerSocket(port)) {
                return port;
            } catch (IOException ignored) {
            }
        }
        return 5901;
    }

    private List<String> buildVmrunCmd(String exe, String product, String vmId, String... args) {
        List<String> cmd = new ArrayList<>();
        cmd.add(exe);
        cmd.add("-T");
        cmd.add(product);
        String pw = vmId != null ? vmPasswords.get(vmId) : null;
        if (pw != null && !pw.isEmpty()) {
            cmd.add("-vp");
            cmd.add(pw);
        }
        cmd.addAll(List.of(args));
        return cmd;
    }

    @Override
    public void start(VmSpec spec, Path vmDir) throws Exception {
        String exe = requireExe();
        String product = detectProductType(exe);
        int vncPort = findFreePort();
        vncPorts.put(spec.vmId(), vncPort);

        String pw = VmManager.get().getVmPassword(spec.vmId());
        if (pw != null && !pw.isEmpty()) {
            vmPasswords.put(spec.vmId(), pw);
        } else {
            vmPasswords.remove(spec.vmId());
        }

        boolean isImported = spec.importedVmRef() != null && !spec.importedVmRef().isBlank();
        Path vmxPath;
        if (isImported) {
            vmxPath = Path.of(spec.importedVmRef().trim());
            if (!Files.isRegularFile(vmxPath) || !vmxPath.toString().toLowerCase().endsWith(".vmx")) {
                throw new IOException("Imported VMX file not found: " + vmxPath);
            }
            activeVmxPaths.put(spec.vmId(), vmxPath);
            stopIfAlreadyRunning(exe, product, vmxPath);
            patchExistingVmx(vmxPath, vncPort, mountedToolsIso.get(spec.vmId()));
        } else {
            Path instanceDir = vmDir.resolve("vmware_" + VmSecurity.sanitizeId(spec.vmId()));
            Files.createDirectories(instanceDir);
            vmxPath = instanceDir.resolve("mcvm_" + VmSecurity.sanitizeId(spec.vmId()) + ".vmx");
            activeVmxPaths.put(spec.vmId(), vmxPath);

            Path vmdkPath = instanceDir.resolve((spec.diskId() != null ? VmSecurity.sanitizeId(spec.diskId()) : "disk") + ".vmdk");
            if (!Files.exists(vmdkPath)) {
                createVmdkIfPossible(exe, vmdkPath, Math.max(4, spec.diskSizeGb()));
            }
            stopIfAlreadyRunning(exe, product, vmxPath);

            String guestOs = switch (spec.guestOsPreset() != null ? spec.guestOsPreset().toUpperCase() : "WINDOWS_7") {
                case "WINDOWS_7" -> "windows7-64";
                case "WINDOWS_10" -> "windows9-64";
                case "LINUX" -> "ubuntu-64";
                default -> "other-64";
            };
            StringBuilder vmx = new StringBuilder();
            vmx.append(".encoding = \"UTF-8\"\n");
            vmx.append("config.version = \"8\"\n");
            vmx.append("virtualHW.version = \"19\"\n");
            vmx.append("displayName = \"MCVM_").append(VmSecurity.sanitizeId(spec.vmId())).append("\"\n");
            vmx.append("guestOS = \"").append(guestOs).append("\"\n");
            vmx.append("memsize = \"").append(Math.max(512, spec.ramMb())).append("\"\n");
            vmx.append("numvcpus = \"").append(Math.max(1, spec.cpuCores())).append("\"\n");
            vmx.append("svga.vramSize = \"").append(Math.max(16, spec.vramMb()) * 1024 * 1024L).append("\"\n");
            vmx.append("mks.enable3d = \"").append(spec.accel3d() ? "TRUE" : "FALSE").append("\"\n");
            vmx.append("pciBridge0.present = \"TRUE\"\n");
            vmx.append("sata0.present = \"TRUE\"\n");
            if (Files.exists(vmdkPath)) {
                vmx.append("sata0:0.present = \"TRUE\"\n");
                vmx.append("sata0:0.fileName = \"").append(vmdkPath.getFileName()).append("\"\n");
            }
            if (spec.isoPath() != null && Files.isRegularFile(spec.isoPath())) {
                vmx.append("sata0:1.present = \"TRUE\"\n");
                vmx.append("sata0:1.deviceType = \"cdrom-image\"\n");
                vmx.append("sata0:1.fileName = \"").append(spec.isoPath().toString().replace("\\", "/")).append("\"\n");
            }
            Path toolsIso = mountedToolsIso.get(spec.vmId());
            if (toolsIso != null && Files.isRegularFile(toolsIso)) {
                vmx.append("sata0:2.present = \"TRUE\"\n");
                vmx.append("sata0:2.deviceType = \"cdrom-image\"\n");
                vmx.append("sata0:2.fileName = \"").append(toolsIso.toString().replace("\\", "/")).append("\"\n");
                vmx.append("sata0:2.startConnected = \"TRUE\"\n");
            }

            // Audio
            if (spec.audioEnabled()) {
                vmx.append("sound.present = \"TRUE\"\n");
                vmx.append("sound.virtualDev = \"hdaudio\"\n");
                vmx.append("sound.autodetect = \"TRUE\"\n");
                vmx.append("sound.fileName = \"-1\"\n");
            }

            // Network
            String netMode = spec.networkMode() != null ? spec.networkMode().toUpperCase() : "NAT";
            if (!"NONE".equals(netMode)) {
                vmx.append("ethernet0.present = \"TRUE\"\n");
                vmx.append("ethernet0.connectionType = \"").append("BRIDGED".equals(netMode) ? "bridged" : "nat").append("\"\n");
                vmx.append("ethernet0.virtualDev = \"e1000\"\n");
                vmx.append("ethernet0.addressType = \"generated\"\n");
                vmx.append("ethernet0.startConnected = \"TRUE\"\n");
            }

            vmx.append("usb.present = \"TRUE\"\n");
            vmx.append("ehci.present = \"TRUE\"\n");
            vmx.append("vmmouse.present = \"TRUE\"\n");
            vmx.append("mouse.vusb.enable = \"TRUE\"\n");
            vmx.append("usb:1.present = \"TRUE\"\n");
            vmx.append("usb:1.deviceType = \"hid\"\n");
            vmx.append("RemoteDisplay.vnc.enabled = \"TRUE\"\n");
            vmx.append("RemoteDisplay.vnc.port = \"").append(vncPort).append("\"\n");
            vmx.append("RemoteDisplay.vnc.password = \"").append(VNC_PASSWORD).append("\"\n");

            Files.writeString(vmxPath, vmx.toString(), StandardCharsets.UTF_8);
        }

        boolean isEncryptedNoPw = isImported
                && (pw == null || pw.isEmpty())
                && Files.readString(vmxPath, StandardCharsets.UTF_8).contains("encryption.keySafe");

        if (isEncryptedNoPw) {
            Path vmwareGui = Path.of(exe).getParent() != null
                    ? Path.of(exe).getParent().resolve("vmware.exe")
                    : null;
            if (vmwareGui != null && Files.isRegularFile(vmwareGui)) {
                new ProcessBuilder(vmwareGui.toString(), "-x", vmxPath.toString()).start();
                // Wait briefly for VMware Workstation to unlock & open VNC
                Thread.sleep(3000L);
                LOGGER.info("Launched VMware Workstation GUI for encrypted VM {} with VNC on port {}", vmxPath, vncPort);
                return;
            }
        }

        ProcessRunner.Result res = isEncryptedNoPw
                ? ProcessRunner.run(buildVmrunCmd(exe, product, spec.vmId(), "start", vmxPath.toString()), 90)
                : ProcessRunner.run(buildVmrunCmd(exe, product, spec.vmId(), "start", vmxPath.toString(), "nogui"), 90);
        if (!res.isSuccess()) {
            String details = (res.stdout() + " " + res.stderr()).trim();
            if (isEncryptedNoPw) {
                throw new IOException("Encrypted Windows 11 VM failed to start. Unlock it in VMware Workstation or enter TPM/Enc PW in VM Settings. (" + details + ")");
            }
            throw new IOException("vmrun start failed: " + details);
        }
        LOGGER.info("Started VMware VM {} with VNC on port {}", vmxPath, vncPort);
    }

    private void stopIfAlreadyRunning(String exe, String product, Path vmxPath) throws Exception {
        if (Files.exists(vmxPath)) {
            ProcessRunner.Result listRes = ProcessRunner.run(List.of(exe, "-T", product, "list"), 5);
            if (listRes.isSuccess() && listRes.stdout().toLowerCase().contains(vmxPath.toString().toLowerCase())) {
                LOGGER.info("Stopping stale running VMware VM {} before restart", vmxPath);
                ProcessRunner.run(List.of(exe, "-T", product, "stop", vmxPath.toString(), "hard"), 15);
            }
        }
    }

    private void patchExistingVmx(Path vmxPath, int vncPort, Path toolsIso) throws IOException {
        List<String> lines = Files.readAllLines(vmxPath, StandardCharsets.UTF_8);
        boolean hasUsb = lines.stream().anyMatch(l ->
                l.trim().startsWith("usb.present") || l.trim().startsWith("usb_xhci.present"));

        Map<String, String> overrides = new LinkedHashMap<>();
        overrides.put("msg.autoAnswer", "TRUE");
        overrides.put("RemoteDisplay.vnc.enabled", "TRUE");
        overrides.put("RemoteDisplay.vnc.port", String.valueOf(vncPort));
        overrides.put("RemoteDisplay.vnc.password", VNC_PASSWORD);
        overrides.put("vmmouse.present", "TRUE");
        overrides.put("mouse.vusb.enable", "TRUE");
        if (!hasUsb) {
            overrides.put("usb.present", "TRUE");
            overrides.put("ehci.present", "TRUE");
        }
        overrides.put("usb:9.present", "TRUE");
        overrides.put("usb:9.deviceType", "hid");
        if (toolsIso != null && Files.isRegularFile(toolsIso)) {
            overrides.put("sata0.present", "TRUE");
            overrides.put("sata0:2.present", "TRUE");
            overrides.put("sata0:2.deviceType", "cdrom-image");
            overrides.put("sata0:2.fileName", toolsIso.toString().replace("\\", "/"));
            overrides.put("sata0:2.startConnected", "TRUE");
        }

        List<String> updated = new ArrayList<>();
        for (String line : lines) {
            boolean replaced = false;
            for (String key : overrides.keySet()) {
                if (line.trim().startsWith(key + " ") || line.trim().startsWith(key + "=")) {
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                updated.add(line);
            }
        }
        for (Map.Entry<String, String> e : overrides.entrySet()) {
            updated.add(e.getKey() + " = \"" + e.getValue() + "\"");
        }
        Files.write(vmxPath, updated, StandardCharsets.UTF_8);
    }

    private void createVmdkIfPossible(String vmrunExe, Path vmdkPath, int sizeGb) throws Exception {
        Path vdiskManager = Path.of(vmrunExe).getParent() != null
                ? Path.of(vmrunExe).getParent().resolve("vmware-vdiskmanager.exe")
                : Path.of("vmware-vdiskmanager");
        if (Files.isRegularFile(vdiskManager)) {
            ProcessRunner.run(List.of(
                    vdiskManager.toString(), "-c", "-s", sizeGb + "GB", "-a", "lsilogic", "-t", "0", vmdkPath.toString()
            ), 20);
        }
    }

    private void closeVnc(String vmId) {
        VncClient client = vncClients.remove(vmId);
        if (client != null) {
            client.close();
        }
    }

    private VncClient getOrConnectVnc(String vmId) throws IOException {
        VncClient existing = vncClients.get(vmId);
        if (existing != null && existing.isConnected()) {
            return existing;
        }
        Integer port = vncPorts.get(vmId);
        if (port == null) {
            throw new IOException("VNC port not initialized for VM " + vmId);
        }
        VncClient client = new VncClient("127.0.0.1", port, VNC_PASSWORD, 2000);
        vncClients.put(vmId, client);
        return client;
    }

    @Override
    public void stop(String vmId, Path vmDir) throws Exception {
        closeVnc(vmId);
        String exe = requireExe();
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (Files.exists(vmxPath)) {
            ProcessRunner.Result res = ProcessRunner.run(
                    buildVmrunCmd(exe, detectProductType(exe), vmId, "stop", vmxPath.toString(), "soft"), 8
            );
            if (!res.isSuccess()) {
                forceStop(vmId, vmDir);
            }
        }
    }

    @Override
    public void forceStop(String vmId, Path vmDir) throws Exception {
        closeVnc(vmId);
        String exe = requireExe();
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (Files.exists(vmxPath)) {
            ProcessRunner.run(buildVmrunCmd(exe, detectProductType(exe), vmId, "stop", vmxPath.toString(), "hard"), 10);
        }
    }

    @Override
    public void reset(String vmId, Path vmDir) throws Exception {
        closeVnc(vmId);
        String exe = requireExe();
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (Files.exists(vmxPath)) {
            ProcessRunner.run(buildVmrunCmd(exe, detectProductType(exe), vmId, "reset", vmxPath.toString(), "soft"), 10);
        }
    }

    @Override
    public void pause(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (!Files.exists(vmxPath)) {
            throw new IOException("VMX file not found");
        }
        ProcessRunner.Result res = ProcessRunner.run(
                buildVmrunCmd(exe, detectProductType(exe), vmId, "pause", vmxPath.toString()), 10
        );
        if (!res.isSuccess()) {
            throw new IOException("VMware pause failed: " + res.stdout().trim() + " " + res.stderr().trim());
        }
    }

    @Override
    public void resume(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (!Files.exists(vmxPath)) {
            throw new IOException("VMX file not found");
        }
        ProcessRunner.Result res = ProcessRunner.run(
                buildVmrunCmd(exe, detectProductType(exe), vmId, "unpause", vmxPath.toString()), 10
        );
        if (!res.isSuccess()) {
            throw new IOException("VMware resume failed: " + res.stdout().trim() + " " + res.stderr().trim());
        }
    }

    @Override
    public String swapIso(String vmId, Path vmDir, Path isoPath) throws Exception {
        Path vmxPath = resolveVmxPath(vmId, vmDir);
        if (!Files.exists(vmxPath)) {
            return "Saved ISO selection (starts on next boot)";
        }
        List<String> lines = Files.readAllLines(vmxPath, StandardCharsets.UTF_8);
        List<String> updated = new ArrayList<>();
        for (String line : lines) {
            if (!line.trim().startsWith("sata0:1.")) {
                updated.add(line);
            }
        }
        if (isoPath != null && Files.isRegularFile(isoPath)) {
            updated.add("sata0:1.present = \"TRUE\"");
            updated.add("sata0:1.deviceType = \"cdrom-image\"");
            updated.add("sata0:1.fileName = \"" + isoPath.toString().replace("\\", "/") + "\"");
        }
        Files.write(vmxPath, updated, StandardCharsets.UTF_8);
        return (isoPath != null ? "Updated ISO to " + isoPath.getFileName() : "Ejected ISO") + " (takes effect on reboot)";
    }

    @Override
    public void sendCtrlAltDel(String vmId, Path vmDir) throws Exception {
        VncClient client = getOrConnectVnc(vmId);
        client.sendKey(0xFFE3, true);
        client.sendKey(0xFFE9, true);
        client.sendKey(0xFFFF, true);
        client.sendKey(0xFFFF, false);
        client.sendKey(0xFFE9, false);
        client.sendKey(0xFFE3, false);
    }

    @Override
    public byte[] captureScreenPng(String vmId, Path vmDir, Path tempFile) {
        return null;
    }

    @Override
    public NativeImage captureFrame(String vmId, Path vmDir, Path tempFile) throws Exception {
        try {
            return getOrConnectVnc(vmId).requestAndReadFrame();
        } catch (IOException e) {
            closeVnc(vmId);
            throw e;
        }
    }

    @Override
    public void sendKey(String vmId, Path vmDir, int glfwKeyCode, boolean pressed) throws Exception {
        int keysym = X11KeysymMapper.toKeysym(glfwKeyCode);
        if (keysym != 0) {
            getOrConnectVnc(vmId).sendKey(keysym, pressed);
        }
    }

    @Override
    public void sendMouseEvent(String vmId, Path vmDir, int dx, int dy, int absX, int absY, int buttonsMask) throws Exception {
        getOrConnectVnc(vmId).sendPointer(absX, absY, buttonsMask);
    }

    @Override
    public String mountToolsIso(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        if (mountedToolsIso.containsKey(vmId)) {
            mountedToolsIso.remove(vmId);
            return "Ejected VMware Tools CD (takes effect on next boot)";
        }
        Path toolsIso = findVmwareToolsIso(exe);
        if (toolsIso == null) {
            throw new IOException("VMware Tools ISO (windows.iso / linux.iso) not found in VMware folder.");
        }
        mountedToolsIso.put(vmId, toolsIso);

        Path vmxPath = resolveVmxPath(vmId, vmDir);
        String product = detectProductType(exe);
        if (Files.exists(vmxPath)) {
            ProcessRunner.Result listRes = ProcessRunner.run(List.of(exe, "-T", product, "list"), 5);
            if (listRes.isSuccess() && listRes.stdout().toLowerCase().contains(vmxPath.toString().toLowerCase())) {
                return "Queued " + toolsIso.getFileName() + " on CD 2 — Power Off & On to mount!";
            }
        }
        return "Mounted " + toolsIso.getFileName() + " on CD 2! Click Power On to use it.";
    }

    @Override
    public List<String> listImportableVms() {
        List<String> results = new ArrayList<>();
        String home = System.getProperty("user.home", "");
        List<Path> roots = List.of(
                Path.of(home, "Documents", "Virtual Machines"),
                Path.of(home, "Virtual Machines")
        );
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(root, 3)) {
                walk.filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".vmx"))
                        .map(Path::toString)
                        .sorted()
                        .forEach(results::add);
            } catch (IOException ignored) {
            }
        }
        return results;
    }

    private Path findVmwareToolsIso(String exe) {
        Path parent = Path.of(exe).getParent();
        List<Path> dirs = new ArrayList<>();
        if (parent != null) {
            dirs.add(parent);
        }
        dirs.add(Path.of("C:\\Program Files (x86)\\VMware\\VMware Workstation"));
        dirs.add(Path.of("C:\\Program Files\\VMware\\VMware Workstation"));
        for (Path dir : dirs) {
            for (String isoName : List.of("windows.iso", "linux.iso")) {
                Path candidate = dir.resolve(isoName);
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
