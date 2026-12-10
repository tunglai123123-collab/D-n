package vn.tung.player.wineprobe;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class X11SetupProbe {
    private static final byte[] LITTLE_ENDIAN_SETUP = {'l', 0, 11, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final byte[] REASON = "TungPlayer X11 endpoint verified".getBytes(StandardCharsets.US_ASCII);

    private X11SetupProbe() {}

    static void respond(InputStream input, OutputStream output) throws IOException {
        byte[] request = new byte[LITTLE_ENDIAN_SETUP.length];
        new DataInputStream(input).readFully(request);
        if (!Arrays.equals(LITTLE_ENDIAN_SETUP, request)) {
            throw new IOException("Yêu cầu handshake X11 không khớp mẫu kiểm tra.");
        }

        // SetupFailed reports that this endpoint only validates transport.
        int words = (REASON.length + 3) / 4;
        output.write(new byte[]{0, (byte) REASON.length, 11, 0, 0, 0, (byte) words, 0});
        output.write(REASON);
        output.write(new byte[words * 4 - REASON.length]);
        output.flush();
    }
}
