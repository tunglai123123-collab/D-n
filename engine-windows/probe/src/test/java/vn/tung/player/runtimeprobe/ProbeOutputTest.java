package vn.tung.player.runtimeprobe;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class ProbeOutputTest {
    private static final String MARKER = "tung-player-box64-smoke-ok\n";

    @Test
    public void missingLscpuDiagnosticDoesNotFailGuest() {
        String warning = "sh: lscpu: inaccessible or not found\n";
        ProbeOutput result = new ProbeOutput(0, MARKER, warning);
        assertTrue(result.passed());
        assertTrue(result.describe("dynarec").contains("dynarec: Đạt"));
        assertTrue(result.describe("dynarec").contains(warning.trim()));
    }

    @Test
    public void nonzeroStatusFailsEvenWithMarker() {
        ProbeOutput result = new ProbeOutput(1, MARKER, "");
        assertFalse(result.passed());
        assertTrue(result.describe("interpreter").contains("thoát với mã 1"));
    }

    @Test
    public void markerMustBeTheExactGuestOutput() {
        assertFalse(new ProbeOutput(0, "unexpected\n" + MARKER, "").passed());
        assertFalse(new ProbeOutput(0, "", MARKER).passed());
        assertFalse(new ProbeOutput(0, "", "").passed());
    }
}
