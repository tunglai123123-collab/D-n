package vn.tung.player.runtimeprobe;

final class ProbeOutput {
    private static final String EXPECTED_STDOUT = "tung-player-box64-smoke-ok\n";

    private final int exitCode;
    private final String stdout;
    private final String stderr;

    ProbeOutput(int exitCode, String stdout, String stderr) {
        this.exitCode = exitCode;
        this.stdout = stdout;
        this.stderr = stderr;
    }

    boolean passed() {
        return exitCode == 0 && EXPECTED_STDOUT.equals(stdout);
    }

    String describe(String mode) {
        StringBuilder report = new StringBuilder(mode).append(": ");
        if (passed()) {
            report.append("Đạt");
        } else if (exitCode != 0) {
            report.append("Box64 thoát với mã ").append(exitCode).append('.');
        } else {
            report.append("Đầu ra chương trình thử không khớp.");
        }
        if (!passed() && !stdout.isEmpty()) {
            report.append("\nĐầu ra chương trình thử:\n").append(stdout.trim());
        }
        if (!stderr.isEmpty()) {
            report.append("\nChẩn đoán Box64:\n").append(stderr.trim());
        }
        return report.toString();
    }
}
