package com.winlator.renderer;

import java.nio.ByteBuffer;

public final class PresentFrameTraceTest {
    private static final int WIDTH = 3;
    private static final int HEIGHT = 3;
    private static final int STRIDE = 8;
    private static final long PERIOD = 250_000_000L;

    private static void expect(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static ByteBuffer paddedPixels() {
        ByteBuffer pixels = ByteBuffer.allocateDirect(STRIDE * HEIGHT * 4);
        int middle = (STRIDE + 1) * 4;
        pixels.put(middle, (byte)0x56);
        pixels.put(middle + 1, (byte)0x34);
        pixels.put(middle + 2, (byte)0x12);
        pixels.position(3);
        return pixels;
    }

    private static void checkCorrelation() {
        PresentFrameTrace trace = new PresentFrameTrace();
        Object first = new Object();
        Object second = new Object();
        ByteBuffer pixels = paddedPixels();
        trace.recordCopy(first, -1, 7, 8, true, pixels, WIDTH, HEIGHT, STRIDE, 5);
        expect(trace.takeForDraw(second, pixels, WIDTH, HEIGHT, STRIDE, 6) == null, "window identity");
        PresentFrameTrace.Sample sample = trace.takeForDraw(first, pixels, WIDTH, HEIGHT, STRIDE, 7);
        expect(sample != null && sample.serial == -1 && sample.hasWaitFence && sample.hasIdleFence, "present metadata");
        expect(sample.x == 1 && sample.y == 1 && sample.rgb == 0x123456, "BGRA ordering and stride padding");
        expect(pixels.position() == 3, "readback does not move the buffer cursor");
        expect(trace.takeForDraw(first, pixels, WIDTH, HEIGHT, STRIDE, 8) == null, "take once");
        trace.recordCopy(first, 2, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, 9);
        expect(trace.takeForDraw(first, pixels, WIDTH, HEIGHT, STRIDE, 10) == null, "rate limit");
    }

    private static void checkStaleAndInvalidInputs() {
        PresentFrameTrace trace = new PresentFrameTrace();
        Object window = new Object();
        ByteBuffer pixels = paddedPixels();
        trace.recordCopy(window, 1, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, 0);
        trace.recordCopy(window, 2, 0, 0, false, pixels, WIDTH, HEIGHT, STRIDE, 1);
        expect(trace.takeForDraw(window, pixels, WIDTH, HEIGHT, STRIDE, 2) == null, "overwritten by a partial frame");
        trace.recordCopy(window, 3, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, PERIOD);
        expect(trace.takeForDraw(window, pixels, WIDTH, HEIGHT, STRIDE, 2 * PERIOD) == null, "expired frame");
        trace.recordCopy(window, 4, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, 2 * PERIOD);
        pixels.put((STRIDE + 1) * 4, (byte)0);
        expect(trace.takeForDraw(window, pixels, WIDTH, HEIGHT, STRIDE, 2 * PERIOD + 1) == null, "source pixel changed");
        pixels.limit(5);
        trace.recordCopy(window, 5, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, 3 * PERIOD);
        expect(trace.takeForDraw(window, pixels, WIDTH, HEIGHT, STRIDE, 3 * PERIOD + 1) == null, "short buffer");
    }

    private static void checkBudgetAndCoordinates() {
        PresentFrameTrace trace = new PresentFrameTrace();
        Object window = new Object();
        ByteBuffer pixels = paddedPixels();
        for (int i = 0; i <= 24; i++) {
            long now = i * PERIOD;
            trace.recordCopy(window, i, 0, 0, true, pixels, WIDTH, HEIGHT, STRIDE, now);
            expect((trace.takeForDraw(window, pixels, WIDTH, HEIGHT, STRIDE, now + 1) != null) == (i < 24),
                "bounded capture budget");
        }
        long viewCenter = PresentFrameTrace.framebufferPixel(320.5f, 180.5f, 640, 360, 100, 20, 1280, 720, 1480, 760);
        expect(viewCenter >>> 32 == 741 && (int)viewCenter == 378, "letterboxed coordinates and GL origin");
        expect(PresentFrameTrace.framebufferPixel(641, 0, 640, 360, 0, 0, 640, 360, 640, 360) == -1, "clipping");
        expect(PresentFrameTrace.framebufferPixel(0, 0, 640, 360, 0, 0, 0, 360, 640, 360) == -1, "empty viewport");
    }

    public static void main(String[] args) {
        checkCorrelation();
        checkStaleAndInvalidInputs();
        checkBudgetAndCoordinates();
        System.out.println("tung-player-present-frame-trace-ok");
    }
}
