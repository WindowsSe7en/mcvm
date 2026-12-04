package com.mcvm.mcvm.vm;

import com.mcvm.mcvm.McvmConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VirtualBoxDriver implements VmDriver {
    private static final Logger LOGGER = LoggerFactory.getLogger(VirtualBoxDriver.class);
    private static final Pattern LIST_VMS_PATTERN = Pattern.compile("^\"([^\"]+)\"\\s+\\{");
    private final Map<String, String> activeVmNames = new ConcurrentHashMap<>();

    private String resolveVmName(String vmId) {
        return activeVmNames.getOrDefault(vmId, "mcvm_" + VmSecurity.sanitizeId(vmId));
    }

    @Override
    public VmBackendType getType() {
        return VmBackendType.VIRTUALBOX;
    }

    @Override
    public boolean isAvailable() {
        return getExecutablePath() != null;
    }

    @Override
    public String getExecutablePath() {
        String configured = McvmConfig.CLIENT.virtualBoxPath.get();
        if (configured != null && !configured.isBlank()) {
            String trimmed = configured.trim();
            if (VmSecurity.isValidExecutable(trimmed, VmBackendType.VIRTUALBOX) && Files.isRegularFile(Path.of(trimmed))) {
                return trimmed;
            }
        }

        List<String> candidates = List.of(
                "C:\\Program Files\\Oracle\\VirtualBox\\VBoxManage.exe",
                "C:\\Program Files (x86)\\Oracle\\VirtualBox\\VBoxManage.exe",
                "/usr/bin/VBoxManage",
                "/usr/local/bin/VBoxManage",
                "/Applications/VirtualBox.app/Contents/MacOS/VBoxManage"
        );
        for (String candidate : candidates) {
            if (VmSecurity.isValidExecutable(candidate, VmBackendType.VIRTUALBOX) && Files.isRegularFile(Path.of(candidate))) {
                return candidate;
            }
        }

        // Check PATH
        try {
            ProcessRunner.Result res = ProcessRunner.run(List.of("VBoxManage", "--version"), 3);
            if (res.isSuccess()) {
                return "VBoxManage";
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String requireExe() {
        String exe = getExecutablePath();
        if (exe == null || !VmSecurity.isValidExecutable(exe, VmBackendType.VIRTUALBOX)) {
            throw new IllegalStateException("VirtualBox (VBoxManage) not found or invalid executable path.");
        }
        return exe;
    }

    @Override
    public void start(VmSpec spec, Path vmDir) throws Exception {
        String exe = requireExe();
        Files.createDirectories(vmDir);
        boolean isImported = spec.importedVmRef() != null && !spec.importedVmRef().isBlank();
        String vmName = isImported ? spec.importedVmRef().trim() : ("mcvm_" + VmSecurity.sanitizeId(spec.vmId()));
        activeVmNames.put(spec.vmId(), vmName);

        // Check if VM already exists in VirtualBox
        ProcessRunner.Result showRes = ProcessRunner.run(List.of(exe, "showvminfo", vmName, "--machinereadable"), 10);
        if (isImported) {
            if (!showRes.isSuccess()) {
                throw new IOException("Imported VirtualBox VM not found: " + vmName);
            }
            if (showRes.stdout().contains("VMState=\"running\"")) {
                return;
            }
        } else if (!showRes.isSuccess()) {
            ProcessRunner.Result createRes = ProcessRunner.run(
                    List.of(exe, "createvm", "--name", vmName, "--ostype", "Other_64", "--register"),
                    15
            );
            if (!createRes.isSuccess()) {
                throw new IOException("VBoxManage createvm failed: " + createRes.stderr());
            }

            ProcessRunner.run(List.of(exe, "storagectl", vmName, "--name", "SATA", "--add", "sata", "--controller", "IntelAhci"), 10);
            ProcessRunner.run(List.of(exe, "storagectl", vmName, "--name", "IDE", "--add", "ide"), 10);
        } else if (showRes.stdout().contains("VMState=\"running\"")) {
            return;
        }

        if (!isImported) {
            String nicMode = switch (spec.networkMode() != null ? spec.networkMode().toUpperCase() : "NAT") {
                case "BRIDGED" -> "bridged";
                case "NONE" -> "none";
                default -> "nat";
            };
            String osType = switch (spec.guestOsPreset() != null ? spec.guestOsPreset().toUpperCase() : "WINDOWS_7") {
                case "WINDOWS_7" -> "Windows7_64";
                case "WINDOWS_10" -> "Windows10_64";
                case "LINUX" -> "Ubuntu_64";
                default -> "Other_64";
            };
            List<String> modCmd = new ArrayList<>(List.of(
                    exe, "modifyvm", vmName,
                    "--ostype", osType,
                    "--memory", String.valueOf(Math.max(512, spec.ramMb())),
                    "--cpus", String.valueOf(Math.max(1, spec.cpuCores())),
                    "--vram", String.valueOf(Math.max(16, Math.min(256, spec.vramMb()))),
                    "--graphicscontroller", "vboxvga",
                    "--accelerate3d", spec.accel3d() ? "on" : "off",
                    "--mouse", "usbtablet",
                    "--keyboard", "ps2",
                    "--acpi", "on",
                    "--ioapic", "on",
                    "--nic1", nicMode,
                    "--audio-enabled", spec.audioEnabled() ? "on" : "off"
            ));
            if (spec.audioEnabled()) {
                modCmd.add("--audio-out");
                modCmd.add("on");
                modCmd.add("--audio-controller");
                modCmd.add("hda");
            }
            ProcessRunner.run(modCmd, 10);

            if (spec.diskId() != null && !spec.diskId().isBlank()) {
                Path vdiPath = vmDir.resolve(VmSecurity.sanitizeId(spec.diskId()) + ".vdi");
                if (!Files.exists(vdiPath)) {
                    long sizeMb = Math.max(1024L, spec.diskSizeGb() * 1024L);
                    ProcessRunner.Result diskRes = ProcessRunner.run(
                            List.of(exe, "createmedium", "disk", "--filename", vdiPath.toString(), "--size", String.valueOf(sizeMb), "--format", "VDI"),
                            20
                    );
                    if (!diskRes.isSuccess()) {
                        throw new IOException("Failed to create VDI disk: " + diskRes.stderr());
                    }
                }
                ProcessRunner.run(List.of(
                        exe, "storageattach", vmName,
                        "--storagectl", "SATA", "--port", "0", "--device", "0",
                        "--type", "hdd", "--medium", vdiPath.toString()
                ), 10);
            }

            if (spec.isoPath() != null && Files.isRegularFile(spec.isoPath())) {
                ProcessRunner.run(List.of(
                        exe, "storageattach", vmName,
                        "--storagectl", "IDE", "--port", "0", "--device", "0",
                        "--type", "dvddrive", "--medium", spec.isoPath().toString()
                ), 10);
            } else {
                ProcessRunner.run(List.of(
                        exe, "storageattach", vmName,
                        "--storagectl", "IDE", "--port", "0", "--device", "0",
                        "--type", "dvddrive", "--medium", "emptydrive"
                ), 10);
            }
        }

        ProcessRunner.Result startRes = ProcessRunner.run(List.of(exe, "startvm", vmName, "--type", "headless"), 30);
        if (!startRes.isSuccess()) {
            throw new IOException("VBoxManage startvm failed: " + startRes.stderr());
        }
        try {
            setVideoModeHint(spec.vmId(), vmDir, 1280, 720);
        } catch (Exception ignored) {
        }
        LOGGER.info("Started VirtualBox VM {}", vmName);
    }

    @Override
    public void stop(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.Result res = ProcessRunner.run(List.of(exe, "controlvm", vmName, "acpipowerbutton"), 10);
        if (!res.isSuccess()) {
            forceStop(vmId, vmDir);
        }
    }

    @Override
    public void forceStop(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.run(List.of(exe, "controlvm", vmName, "poweroff"), 10);
    }

    @Override
    public void reset(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.run(List.of(exe, "controlvm", vmName, "reset"), 10);
    }

    @Override
    public void pause(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.Result res = ProcessRunner.run(List.of(exe, "controlvm", vmName, "pause"), 8);
        if (!res.isSuccess()) {
            throw new IOException("Pause failed: " + res.stderr().trim());
        }
    }

    @Override
    public void resume(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.Result res = ProcessRunner.run(List.of(exe, "controlvm", vmName, "resume"), 8);
        if (!res.isSuccess()) {
            throw new IOException("Resume failed: " + res.stderr().trim());
        }
    }

    @Override
    public String swapIso(String vmId, Path vmDir, Path isoPath) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        String medium = (isoPath != null && Files.isRegularFile(isoPath)) ? isoPath.toString() : "emptydrive";
        ProcessRunner.Result res = ProcessRunner.run(List.of(
                exe, "storageattach", vmName,
                "--storagectl", "IDE", "--port", "0", "--device", "0",
                "--type", "dvddrive", "--medium", medium
        ), 10);
        if (!res.isSuccess()) {
            throw new IOException("ISO swap failed: " + res.stderr().trim());
        }
        return "emptydrive".equals(medium) ? "Ejected ISO" : "Mounted " + isoPath.getFileName();
    }

    @Override
    public void sendCtrlAltDel(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.run(List.of(exe, "controlvm", vmName, "keyboardputscancode",
                "1d", "38", "e0", "53", "e0", "d3", "b8", "9d"), 5);
    }

    @Override
    public byte[] captureScreenPng(String vmId, Path vmDir, Path tempFile) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.Result res = ProcessRunner.run(List.of(exe, "controlvm", vmName, "screenshotpng", tempFile.toString()), 5);
        if (!res.isSuccess()) {
            throw new IOException("VBox screenshotpng failed (" + res.exitCode() + "): " + res.stderr().trim());
        }
        if (!Files.exists(tempFile)) {
            throw new IOException("VBox screenshotpng did not create output file");
        }
        return Files.readAllBytes(tempFile);
    }

    @Override
    public void sendKey(String vmId, Path vmDir, int glfwKeyCode, boolean pressed) throws Exception {
        List<String> hexBytes = ScancodeMapper.toHexBytes(glfwKeyCode, pressed);
        if (hexBytes.isEmpty()) {
            return;
        }
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        List<String> cmd = new ArrayList<>(4 + hexBytes.size());
        cmd.add(exe);
        cmd.add("controlvm");
        cmd.add(vmName);
        cmd.add("keyboardputscancode");
        cmd.addAll(hexBytes);
        ProcessRunner.run(cmd, 3);
    }

    @Override
    public void sendMouseEvent(String vmId, Path vmDir, int dx, int dy, int absX, int absY, int buttonsMask) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.run(List.of(
                exe, "controlvm", vmName, "mouseputevent",
                String.valueOf(dx), String.valueOf(dy), "0", String.valueOf(buttonsMask)
        ), 2);
    }

    @Override
    public String mountToolsIso(String vmId, Path vmDir) throws Exception {
        String exe = requireExe();
        Path toolsIso = findGuestAdditionsIso(exe);
        if (toolsIso == null) {
            throw new IOException("VBoxGuestAdditions.iso not found in VirtualBox folder.");
        }
        String vmName = resolveVmName(vmId);
        ProcessRunner.Result res = ProcessRunner.run(List.of(
                exe, "storageattach", vmName,
                "--storagectl", "IDE", "--port", "0", "--device", "0",
                "--type", "dvddrive", "--medium", toolsIso.toString()
        ), 10);
        if (!res.isSuccess()) {
            throw new IOException("Failed to mount Guest Additions: " + res.stderr().trim());
        }
        return "Mounted VBoxGuestAdditions.iso";
    }

    @Override
    public void setVideoModeHint(String vmId, Path vmDir, int width, int height) throws Exception {
        String exe = requireExe();
        String vmName = resolveVmName(vmId);
        ProcessRunner.run(List.of(
                exe, "controlvm", vmName, "setvideomodehint",
                String.valueOf(Math.max(640, width)), String.valueOf(Math.max(480, height)), "32"
        ), 5);
    }

    @Override
    public List<String> listImportableVms() {
        List<String> result = new ArrayList<>();
        String exe = getExecutablePath();
        if (exe == null) {
            return result;
        }
        try {
            ProcessRunner.Result res = ProcessRunner.run(List.of(exe, "list", "vms"), 5);
            if (res.isSuccess()) {
                for (String line : res.stdout().split("\\R")) {
                    Matcher m = LIST_VMS_PATTERN.matcher(line.trim());
                    if (m.find()) {
                        String name = m.group(1);
                        if (!name.startsWith("mcvm_")) {
                            result.add(name);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private Path findGuestAdditionsIso(String exe) {
        Path exeParent = Path.of(exe).getParent();
        List<Path> candidates = new ArrayList<>();
        if (exeParent != null) {
            candidates.add(exeParent.resolve("VBoxGuestAdditions.iso"));
        }
        candidates.add(Path.of("C:\\Program Files\\Oracle\\VirtualBox\\VBoxGuestAdditions.iso"));
        candidates.add(Path.of("/usr/share/virtualbox/VBoxGuestAdditions.iso"));
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }
}
