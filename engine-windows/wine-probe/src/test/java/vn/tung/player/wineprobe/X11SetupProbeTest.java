package vn.tung.player.wineprobe;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;

public class X11SetupProbeTest {
    @Test
    public void returnsValidSetupFailedWithReasonAndPadding() throws IOException {
        byte[] request = {'l', 0, 11, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        X11SetupProbe.respond(new ByteArrayInputStream(request), output);
        byte[] reply = output.toByteArray();
        assertEquals(0, reply[0]);
        assertEquals(11, reply[2]);
        assertEquals(reply.length - 8, (reply[6] & 0xff) * 4);
        assertEquals("TungPlayer X11 endpoint verified", new String(reply, 8, reply[1], StandardCharsets.US_ASCII));
    }

    @Test(expected = EOFException.class)
    public void rejectsTruncatedSetup() throws IOException {
        X11SetupProbe.respond(new ByteArrayInputStream(new byte[]{'l', 0, 11}), new ByteArrayOutputStream());
    }

    @Test(expected = IOException.class)
    public void rejectsUnrelatedTraffic() throws IOException {
        X11SetupProbe.respond(new ByteArrayInputStream(new byte[12]), new ByteArrayOutputStream());
    }
}
