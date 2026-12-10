package vn.tung.player.internal.glibc;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;

import vn.tung.player.windows.PackagedGlibcHost;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public final class GlibcInstrumentation extends Instrumentation {
    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle report = new Bundle();
        int status = Activity.RESULT_CANCELED;
        try {
            Context app = getTargetContext();
            Path nativeDir = new File(app.getApplicationInfo().nativeLibraryDir).toPath();
            Path libraries = app.getDir("glibc", Context.MODE_PRIVATE).toPath();
            Path libc = libraries.resolve("libc.so.6");
            Path installedLibc = nativeDir.resolve("libtung_glibc_fixture_libc.so");
            if (!Files.exists(libc)) Files.createSymbolicLink(libc, installedLibc);
            if (!Files.readSymbolicLink(libc).equals(installedLibc)) {
                throw new IllegalStateException("fixture libc is outside the package's native directory");
            }

            Path outputFile = app.getCacheDir().toPath().resolve("glibc-output.txt");
            ProcessBuilder processBuilder = PackagedGlibcHost.newProcess(app, libraries.toFile(), app.getCacheDir(),
                    Arrays.asList("parent", "fixture with spaces"))
                .redirectErrorStream(true)
                .redirectOutput(outputFile.toFile());
            processBuilder.environment().put("TUNG_GLIBC_TRACE", "1");
            Process process = processBuilder.start();
            try {
                if (!process.waitFor(20, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("packaged launcher timed out");
                }
                String output = new String(Files.readAllBytes(outputFile), StandardCharsets.UTF_8);
                String[] lines = output.split("\\R");
                long invocations = Arrays.stream(lines).filter("tung-player-glibc-launch"::equals).count();
                report.putString("stream", output);
                if (process.exitValue() != 0 || invocations != 2
                    || Arrays.stream(lines).noneMatch("tung-player-android-glibc-reexec-ok"::equals)) {
                    throw new IllegalStateException("launcher status=" + process.exitValue() + ", calls=" + invocations);
                }
                status = Activity.RESULT_OK;
            } finally {
                if (process.isAlive()) process.destroyForcibly();
            }
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            report.putString("failure", failure.toString());
        } catch (Exception failure) {
            report.putString("failure", failure.toString());
        }
        finish(status, report);
    }
}
