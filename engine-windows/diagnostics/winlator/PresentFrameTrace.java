package com.winlator.renderer;

import java.nio.ByteBuffer;

/** Correlates one sampled X11 window pixel with its renderer draw. */
final class PresentFrameTrace {
    private static final long SAMPLE_INTERVAL_NANOS = 250_000_000L;
    private static final int MAX_SAMPLES = 24;
    private int recorded;
    private long lastSampleAt;
    private Object pendingDrawable;
    private Sample pending;

    static final class Sample {
        final int serial;
        final boolean hasWaitFence;
        final boolean hasIdleFence;
        final int x;
        final int y;
        final int rgb;
        final long sampledAt;

        Sample(int serial, int waitFence, int idleFence, int x, int y, int rgb, long sampledAt) {
            this.serial = serial;
            this.hasWaitFence = waitFence != 0;
            this.hasIdleFence = idleFence != 0;
            this.x = x;
            this.y = y;
            this.rgb = rgb;
            this.sampledAt = sampledAt;
        }
    }

    synchronized void recordCopy(Object drawable, int serial, int waitFence, int idleFence,
                                 boolean fullCopy, ByteBuffer bgra, int width, int height, int stride, long now) {
        if (pendingDrawable == drawable || (pending != null && now - pending.sampledAt >= SAMPLE_INTERVAL_NANOS)) {
            pendingDrawable = null;
            pending = null;
        }
        if (!fullCopy || pending != null || recorded >= MAX_SAMPLES
                || (recorded != 0 && now - lastSampleAt < SAMPLE_INTERVAL_NANOS)) return;

        int x = width / 2;
        int y = height / 2;
        int rgb = readBgra(bgra, width, height, stride, x, y);
        if (rgb < 0) return;
        pending = new Sample(serial, waitFence, idleFence, x, y, rgb, now);
        pendingDrawable = drawable;
        lastSampleAt = now;
        recorded++;
    }

    synchronized Sample takeForDraw(Object drawable, ByteBuffer bgra, int width, int height,
                                    int stride, long now) {
        if (pending == null) return null;
        if (now - pending.sampledAt >= SAMPLE_INTERVAL_NANOS) {
            pending = null;
            pendingDrawable = null;
            return null;
        }
        if (pendingDrawable != drawable) return null;

        Sample sample = pending;
        pending = null;
        pendingDrawable = null;
        return sample.rgb == readBgra(bgra, width, height, stride, sample.x, sample.y) ? sample : null;
    }

    private static int readBgra(ByteBuffer buffer, int width, int height, int stride, int x, int y) {
        if (buffer == null || stride < width || x < 0 || x >= width || y < 0 || y >= height) return -1;
        long pixelIndex = (long)y * stride + x;
        if (pixelIndex >= buffer.limit() / 4) return -1;
        int index = (int)pixelIndex * 4;
        return rgb(buffer.get(index + 2), buffer.get(index + 1), buffer.get(index));
    }

    static int rgb(byte red, byte green, byte blue) {
        return ((red & 255) << 16) | ((green & 255) << 8) | (blue & 255);
    }

    // X11 has a top-left origin, while glReadPixels uses the bottom-left of the framebuffer.
    static long framebufferPixel(float x, float y, int screenWidth, int screenHeight,
                                 int viewportX, int viewportY, int viewportWidth, int viewportHeight,
                                 int framebufferWidth, int framebufferHeight) {
        if (!(x >= 0 && x < screenWidth && y >= 0 && y < screenHeight)
                || viewportWidth <= 0 || viewportHeight <= 0) return -1;
        long column = (long)viewportX + (int)(x * viewportWidth / screenWidth);
        long row = (long)viewportY + viewportHeight - 1 - (int)(y * viewportHeight / screenHeight);
        if (column < 0 || column >= framebufferWidth || row < 0 || row >= framebufferHeight) return -1;
        return (column << 32) | row;
    }
}
