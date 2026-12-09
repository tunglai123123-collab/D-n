package vn.tung.player.runtimeprobe;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class ProbeActivity extends Activity {
    private static final int GUEST_LIMIT = 64 * 1024;
    private static final int OUTPUT_LIMIT = 4096;
    private static final String GUEST_RESULT = "tung-player-box64-smoke-ok";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        ScrollView screen = new ScrollView(this);
        screen.setFitsSystemWindows(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);
        screen.addView(content);

        TextView title = new TextView(this);
        title.setTextSize(24);
        title.setText("Kiểm tra Box64 trên Android");
        content.addView(title);

        TextView description = new TextView(this);
        description.setText("Ca thử chạy một chương trình Linux x86-64 nhỏ. Chưa dùng Wine hay tệp game.");
        content.addView(description);

        TextView result = new TextView(this);
        result.setTextIsSelectable(true);
        Button run = new Button(this);
        run.setText("Chạy kiểm tra");
        content.addView(run);
        content.addView(result);
        setContentView(screen);

        run.setOnClickListener(view -> {
            run.setEnabled(false);
            result.setText("Đang kiểm tra…");
            worker.execute(() -> {
                String text;
                try {
                    text = runProbe();
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (IOException | SecurityException error) {
                    text = "Chưa chạy được: " + error.getMessage();
                }
                String report = text;
                runOnUiThread(() -> {
                    if (!isDestroyed() && !isFinishing()) {
                        result.setText(report);
                        run.setEnabled(true);
                    }
                });
            });
        });
    }

    private String runProbe() throws IOException, InterruptedException {
        if (!Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a")) {
            throw new IOException("Thiết bị cần hỗ trợ arm64-v8a.");
        }
        File host = new File(getApplicationInfo().nativeLibraryDir, "libtung_box64_probe.so");
        if (!host.isFile()) {
            throw new IOException("APK chưa có Box64 ARM64.");
        }

        File session = Files.createTempDirectory(getCacheDir().toPath(), "box64-probe-").toFile();
        File guest = new File(session, "guest-x64");
        try {
            byte[] bytes;
            try (InputStream asset = getAssets().open("guest-x64")) {
                bytes = readSmallAsset(asset);
            }
            Files.write(guest.toPath(), bytes);
            // Box64 checks the input file's owner-executable mode before reading its ELF.
            // The application starts only the Box64 host bundled in the signed APK.
            if (!guest.setExecutable(true, true)) {
                throw new IOException("Không đặt được quyền tệp thử.");
            }
            return checkGuest(host, guest, session, false) + "\n" + checkGuest(host, guest, session, true);
        } finally {
            // Only these two names are created by the application itself.
            guest.delete();
            session.delete();
        }
    }

    private static String checkGuest(File host, File guest, File session, boolean dynarec)
        throws InterruptedException {
        try {
            String output = runGuest(host, guest, session, dynarec);
            if (GUEST_RESULT.equals(output.trim())) {
                return mode(dynarec) + ": Đạt";
            }
            return mode(dynarec) + ": Đầu ra bất thường.\n" + output;
        } catch (IOException error) {
            return mode(dynarec) + ": " + error.getMessage();
        }
    }

    private static byte[] readSmallAsset(InputStream asset) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int count; (count = asset.read(buffer)) != -1;) {
            if (bytes.size() + count > GUEST_LIMIT) {
                throw new IOException("Tệp thử vượt quá giới hạn.");
            }
            bytes.write(buffer, 0, count);
        }
        if (bytes.size() == 0) {
            throw new IOException("Tệp thử rỗng.");
        }
        return bytes.toByteArray();
    }

    private static String runGuest(File host, File guest, File session, boolean dynarec)
        throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(host.getPath(), guest.getPath())
            .directory(session)
            .redirectErrorStream(true);
        Map<String, String> env = builder.environment();
        env.clear();
        env.put("HOME", session.getPath());
        env.put("TMPDIR", session.getPath());
        env.put("BOX64_NOBANNER", "1");
        env.put("BOX64_LOG", "0");
        env.put("BOX64_DYNAREC", dynarec ? "1" : "0");
        env.put("BOX64_NORCFILES", "1");

        Process process = builder.start();
        try (InputStream stream = process.getInputStream()) {
            process.getOutputStream().close();
            long deadline = SystemClock.elapsedRealtime() + 10_000;
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[512];
            boolean finished;
            do {
                finished = process.waitFor(40, TimeUnit.MILLISECONDS);
                drain(stream, output, buffer);
                if (!finished && SystemClock.elapsedRealtime() >= deadline) {
                    throw new IOException("Box64 hết thời gian chờ (" + mode(dynarec) + ").");
                }
            } while (!finished);

            String text = new String(output.toByteArray(), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException(
                    "Box64 thoát với mã " + process.exitValue() + " (" + mode(dynarec) + ").\n" + text
                );
            }
            return text;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private static void drain(InputStream stream, ByteArrayOutputStream output, byte[] buffer)
        throws IOException {
        for (int ready; (ready = stream.available()) > 0;) {
            int count = stream.read(buffer, 0, Math.min(ready, buffer.length));
            if (count <= 0) {
                break;
            }
            if (output.size() + count > OUTPUT_LIMIT) {
                throw new IOException("Box64 tạo quá nhiều đầu ra.");
            }
            output.write(buffer, 0, count);
        }
    }

    private static String mode(boolean dynarec) {
        return dynarec ? "dynarec" : "interpreter";
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
