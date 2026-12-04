package com.mcvm.mcvm.vm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Security utilities for validating hypervisor executables, VM identifiers,
 * and file paths before passing them to ProcessBuilder.
 */
public final class VmSecurity {
    private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");
    private static final Pattern UNSAFE_CHARS = Pattern.compile("[;&|`$<>\\r\\n\\x00\"']");

    private VmSecurity() {
    }

    public static boolean isValidExecutable(String rawPath, VmBackendType type) {
        if (rawPath == null || rawPath.isBlank() || rawPath.contains("..") || UNSAFE_CHARS.matcher(rawPath).find()) {
            return false;
        }
        Path p = Path.of(rawPath.trim());
        Path fileName = p.getFileName();
        if (fileName == null) {
            return false;
        }
        String name = fileName.toString().toLowerCase(Locale.ROOT);
        boolean nameMatches = switch (type) {
            case VIRTUALBOX -> name.equals("vboxmanage") || name.equals("vboxmanage.exe");
            case VMWARE -> name.equals("vmrun") || name.equals("vmrun.exe");
        };
        if (!nameMatches) {
            return false;
        }
        // If it's a full/relative path (not just bare binary name on PATH), verify it's an existing regular file
        if (p.getNameCount() > 1) {
            return Files.isRegularFile(p);
        }
        return true;
    }

    public static String sanitizeId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return "default";
        }
        String cleaned = rawId.replaceAll("[^a-zA-Z0-9_-]", "");
        if (cleaned.isEmpty()) {
            return "default";
        }
        if (cleaned.length() > 32) {
            cleaned = cleaned.substring(0, 32);
        }
        return SAFE_ID_PATTERN.matcher(cleaned).matches() ? cleaned : "default";
    }

    public static String sanitizeIsoName(String rawIsoName) {
        if (rawIsoName == null || rawIsoName.isBlank()) {
            return "";
        }
        String trimmed = rawIsoName.trim();
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")
                || UNSAFE_CHARS.matcher(trimmed).find()) {
            return "";
        }
        if (!trimmed.toLowerCase(Locale.ROOT).endsWith(".iso")) {
            return "";
        }
        return trimmed;
    }

    public static Path resolveSafeChild(Path baseDir, String fileName) {
        if (fileName == null || fileName.isBlank() || fileName.contains("..")
                || fileName.contains("/") || fileName.contains("\\")
                || UNSAFE_CHARS.matcher(fileName).find()) {
            throw new SecurityException("Unsafe filename rejected: " + fileName);
        }
        Path normalizedBase = baseDir.toAbsolutePath().normalize();
        Path resolved = normalizedBase.resolve(fileName).normalize();
        if (!resolved.startsWith(normalizedBase)) {
            throw new SecurityException("Path traversal attempt rejected: " + fileName);
        }
        return resolved;
    }
}
