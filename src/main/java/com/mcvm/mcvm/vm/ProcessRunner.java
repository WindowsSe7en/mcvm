package com.mcvm.mcvm.vm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class ProcessRunner {
    private ProcessRunner() {
    }

    public record Result(int exitCode, String stdout, String stderr) {
        public boolean isSuccess() {
            return exitCode == 0;
        }
    }

    public static Result run(List<String> command, long timeoutSeconds) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        Process process = pb.start();

        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();

        Thread outReader = Thread.ofVirtual().start(() -> copyQuietly(process.getInputStream(), outBuf));
        Thread errReader = Thread.ofVirtual().start(() -> copyQuietly(process.getErrorStream(), errBuf));

        boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            outReader.join(500);
            errReader.join(500);
            return new Result(-1, outBuf.toString(StandardCharsets.UTF_8), "Process timed out after " + timeoutSeconds + "s");
        }

        outReader.join(1000);
        errReader.join(1000);
        return new Result(
                process.exitValue(),
                outBuf.toString(StandardCharsets.UTF_8),
                errBuf.toString(StandardCharsets.UTF_8)
        );
    }

    private static void copyQuietly(InputStream in, ByteArrayOutputStream out) {
        try (in) {
            in.transferTo(out);
        } catch (IOException ignored) {
        }
    }
}
