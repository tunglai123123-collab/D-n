package vn.tung.player.wineprobe;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public final class WineProbeActivity extends Activity {
    private static final Object INSTALL_LOCK = new Object();
    private static final int STREAM_LIMIT = 8192;
    private static final Pattern ANSI_COLOR = Pattern.compile("\\x1B\\[[0-9;]*m");
    private static final String WINE_MARKER = "tung-player-wine-win64-ok";
    private static final String GLIBC_MARKER = "tung-player-glibc-stdio-ok";
    private static final String X11_MARKER = "tung-player-x11-abstract-ok";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView screen = new ScrollView(this);
        screen.setFitsSystemWindows(true);
        LinearLayout content = new LinearLayout(this);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);
        content.setOrientation(LinearLayout.VERTICAL);
        screen.addView(content);
        TextView title = new TextView(this);
        title.setTextSize(24);
        title.setText("Kiểm tra Wine trên Android");
        content.addView(title);
        TextView description = new TextView(this);
        description.setText("Kiểm tra kết nối X11 và chạy mẫu Windows x64 dòng lệnh. Lần đầu cần giải gói Wine trong vùng riêng của app.");
        content.addView(description);
        Button run = new Button(this);
        run.setText("Chạy mẫu Windows");
        content.addView(run);
        TextView status = new TextView(this);
        status.setTextIsSelectable(true);
        content.addView(status);
        setContentView(screen);

        run.setOnClickListener(view -> {
            run.setEnabled(false);
            status.setText("Đang chuẩn bị Wine…");
            worker.execute(() -> {
                String result;
                try {
                    result = probe(status);
                } catch (InterruptedException cancelled) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (IOException | SecurityException failure) {
                    result = "Chưa chạy được: " + failure.getMessage();
                }
                String report = result;
                runOnUiThread(() -> {
                    if (!isDestroyed() && !isFinishing()) {
                        status.setText(report);
                        run.setEnabled(true);
                    }
                });
            });
        });
    }

    private String probe(TextView status) throws IOException, InterruptedException {
        if (!Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a")) {
            throw new IOException("Yêu cầu thiết bị Android ARM64.");
        }
        Path host = Paths.get(getApplicationInfo().nativeLibraryDir, "libtung_box64_probe.so");
        if (!Files.isRegularFile(host)) {
            throw new IOException("APK thiếu Box64 ARM64.");
        }
        Path runtime = runtimeTree();
        Path session = Files.createTempDirectory(getCacheDir().toPath(), "wine-check-");
        Path wine = runtime.resolve("usr/lib/wine/wine64");
        Path server = runtime.resolve("usr/lib/wine/wineserver64");
        boolean started = false;
        try {
            Path guest = session.resolve("console-smoke-x64.exe");
            try (InputStream asset = getAssets().open("console-smoke-x64.exe")) {
                Files.copy(asset, guest);
            }
            Path system32 = Files.createDirectories(session.resolve("prefix/drive_c/windows/system32"));
            Files.copy(runtime.resolve("usr/lib/x86_64-linux-gnu/wine/x86_64-windows/zlib1.dll"),
                system32.resolve("zlib1.dll"));

            runOnUiThread(() -> status.setText("Đang kiểm tra kết nối X11 cục bộ…"));
            String x11 = checkX11(runtime, session, host);
            runOnUiThread(() -> status.setText(x11 + "\nĐang kiểm tra ABI glibc và thư viện x86-64…"));
            String preflight = x11 + "\n" + checkGlibc(runtime, session, host);

            runOnUiThread(() -> status.setText(preflight + "\nĐang kiểm tra trình nạp Wine…"));
            Output version = run(runtime, session, host, wine, 15, "--version");
            if (version.exitCode != 0 || !version.stdout.startsWith("wine-")) {
                return preflight + "\nTrình nạp Wine chưa đạt. " + version.describe();
            }
            runOnUiThread(() -> status.setText(preflight + "\nĐang khởi chạy mẫu Windows x64…"));
            started = true;
            Output result = run(runtime, session, host, wine, 90, guest.toString());
            if (result.passed(WINE_MARKER)) {
                return preflight + "\nĐạt: chương trình Windows x64 đã chạy và thoát mã 0."
                    + "\n" + version.stdout.trim()
                    + (result.stderr.trim().isEmpty() ? "" : "\nChẩn đoán:\n" + result.stderr.trim());
            }
            return preflight + "\nTrình nạp: " + version.stdout.trim() + "\nMẫu Windows chưa đạt. " + result.describe();
        } finally {
            try {
                if (started && !Thread.currentThread().isInterrupted()) {
                    run(runtime, session, host, server, 5, "-k");
                }
            } catch (IOException cleanupError) {
                android.util.Log.w("WineProbe", "Wine test process cleanup did not finish", cleanupError);
            } finally {
                ProbeBundle.deleteTree(session);
            }
        }
    }

    private String checkX11(Path runtime, Path session, Path host) throws InterruptedException {
        try {
            Path fixture = stageElfFixture(session, "x11-socket-smoke-x64");
            try (X11SocketProbe endpoint = X11SocketProbe.open()) {
                Output result = run(runtime, session, host, fixture, 15, Integer.toString(endpoint.display), "probe");
                if (!result.passed(X11_MARKER)) {
                    return "Socket X11 chưa đạt. " + result.describe();
                }
                endpoint.awaitResponse();
                return "Socket X11 qua Box64: Đạt";
            }
        } catch (IOException failure) {
            return "Socket X11 chưa đạt: " + failure.getMessage();
        }
    }

    private String checkGlibc(Path runtime, Path session, Path host) throws InterruptedException {
        try {
            Path fixture = stageElfFixture(session, "glibc-errno-smoke-x64");
            Output result = run(runtime, session, host, fixture, 20);
            if (result.passed(GLIBC_MARKER)) {
                return "ABI glibc, liblzma và libunwind: Đạt";
            }
            return "Kiểm tra glibc chưa đạt. " + result.describe();
        } catch (IOException error) {
            return "Kiểm tra glibc chưa đạt: " + error.getMessage();
        }
    }

    private Path stageElfFixture(Path session, String name) throws IOException {
        Path fixture = session.resolve(name);
        try (InputStream asset = getAssets().open(name)) {
            Files.copy(asset, fixture);
        }
        if (!fixture.toFile().setExecutable(true, true)) {
            throw new IOException("Không đặt được quyền cho tệp kiểm tra.");
        }
        return fixture;
    }

    private Path runtimeTree() throws IOException, InterruptedException {
        synchronized (INSTALL_LOCK) {
            Path home = getNoBackupFilesDir().toPath();
            Path target = home.resolve("wine-ubuntu-noble-v1");
            if (Files.isRegularFile(target.resolve(".complete"))) {
                return target;
            }
            Path partial = Files.createTempDirectory(home, "wine-unpack-");
            try {
                ProbeBundle.unpack(getAssets().open("wine-runtime.zip"), partial);
                for (String name : Arrays.asList("wine64", "wineserver64", "wineserver")) {
                    Path path = partial.resolve("usr/lib/wine").resolve(name);
                    if (!Files.isRegularFile(path) || !path.toFile().setExecutable(true, true)) {
                        throw new IOException("Không chuẩn bị được tệp Wine: " + name);
                    }
                }
                Files.createFile(partial.resolve(".complete"));
                Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
                return target;
            } finally {
                ProbeBundle.deleteTree(partial);
            }
        }
    }

    private static Output run(Path runtime, Path session, Path host, Path guest, int seconds, String... arguments)
        throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(2 + arguments.length);
        command.add(host.toString());
        command.add(guest.toString());
        command.addAll(Arrays.asList(arguments));
        ProcessBuilder builder = new ProcessBuilder(command).directory(session.toFile());
        Map<String, String> env = builder.environment();
        env.clear();
        Path wineBin = runtime.resolve("usr/lib/wine");
        Path prefix = session.resolve("prefix");
        env.put("HOME", session.toString());
        env.put("TMPDIR", session.toString());
        env.put("PATH", "/system/bin");
        env.put("WINEPREFIX", prefix.toString());
        env.put("TUNG_PLAYER_WINE_SERVER_DIR", prefix.resolve(".wineserver").toString());
        env.put("WINEARCH", "win64");
        env.put("WINELOADER", wineBin.resolve("wine64").toString());
        env.put("WINESERVER", wineBin.resolve("wineserver64").toString());
        env.put("WINEDLLOVERRIDES", "winemenubuilder.exe=d;mscoree,mshtml=;zlib1=n");
        env.put("WINEDEBUG", "-all,err+module");
        env.put("BOX64_PATH", wineBin.toString());
        env.put("BOX64_LD_LIBRARY_PATH", runtime.resolve("usr/lib/x86_64-linux-gnu").toString());
        env.put("BOX64_EMULATED_LIBS", "liblzma.so.5");
        env.put("BOX64_DYNAREC", "0");
        env.put("BOX64_LOG", "0");
        env.put("BOX64_NOBANNER", "1");
        env.put("BOX64_NORCFILES", "1");
        env.put("BOX64_SYSINFO_CACHED", "1");
        env.put("BOX64_SYSINFO_NCPU", Integer.toString(Runtime.getRuntime().availableProcessors()));
        Process process = builder.start();
        try (InputStream stdout = process.getInputStream(); InputStream stderr = process.getErrorStream()) {
            process.getOutputStream().close();
            var output = new ByteArrayOutputStream();
            var errors = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            long deadline = SystemClock.elapsedRealtime() + seconds * 1000L;
            boolean finished;
            do {
                finished = process.waitFor(50, TimeUnit.MILLISECONDS);
                drain(stdout, output, buffer);
                drain(stderr, errors, buffer);
                if (!finished && SystemClock.elapsedRealtime() >= deadline) {
                    throw new IOException("Hết thời gian chờ tiến trình Wine.\n"
                        + readOutput(errors));
                }
            } while (!finished);
            return new Output(process.exitValue(), new String(output.toByteArray(), StandardCharsets.UTF_8),
                readOutput(errors));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private static String readOutput(ByteArrayOutputStream bytes) {
        String text = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        return ANSI_COLOR.matcher(text).replaceAll("");
    }

    private static void drain(InputStream input, ByteArrayOutputStream output, byte[] buffer) throws IOException {
        for (int i = 0, ready; i < 64 && (ready = input.available()) > 0; i++) {
            int count = input.read(buffer, 0, Math.min(ready, buffer.length));
            if (count <= 0) {
                break;
            }
            int length = Math.min(count, STREAM_LIMIT - output.size());
            output.write(buffer, 0, length);
        }
    }

    private static final class Output {
        final int exitCode;
        final String stdout;
        final String stderr;

        Output(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }

        boolean passed(String marker) {
            return exitCode == 0 && Arrays.asList(stdout.split("\n", -1)).contains(marker);
        }

        String describe() {
            return "Mã thoát " + exitCode + "\n" + stdout.trim() + "\n" + stderr.trim();
        }
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
