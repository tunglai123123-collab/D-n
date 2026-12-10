package vn.tung.player.wineprobe;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Process;

import java.io.Closeable;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class X11SocketProbe implements Closeable {
    private static final String SOCKET_PREFIX = "/tmp/.X11-unix/X";
    private final LocalServerSocket server;
    private final FutureTask<Void> response;
    final int display;

    static X11SocketProbe open() throws IOException {
        for (int attempt = 0; attempt < 8; attempt++) {
            int display = ThreadLocalRandom.current().nextInt(1000, 10000);
            LocalServerSocket server;
            try {
                server = new LocalServerSocket(SOCKET_PREFIX + display);
            } catch (IOException bindFailure) {
                if (attempt == 7) throw bindFailure;
                continue;
            }
            return new X11SocketProbe(display, server);
        }
        throw new IOException("Không bind được socket X11 cho phiên.");
    }

    private X11SocketProbe(int display, LocalServerSocket server) {
        this.display = display;
        this.server = server;
        response = new FutureTask<>(() -> {
            try (LocalSocket peer = server.accept()) {
                if (peer.getPeerCredentials().getUid() != Process.myUid()) {
                    throw new IOException("Kết nối X11 có UID khác ứng dụng.");
                }
                peer.setSoTimeout(2500);
                X11SetupProbe.respond(peer.getInputStream(), peer.getOutputStream());
            }
            return null;
        });
        new Thread(response, "tung-x11-probe").start();
    }

    void awaitResponse() throws IOException, InterruptedException {
        try {
            response.get(3, TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException failure) {
            throw new IOException("Socket X11 không hoàn tất handshake.", failure);
        }
    }

    @Override
    public void close() throws IOException {
        response.cancel(true);
        server.close();
    }
}
