"""Check the X11 Present wait fence against a dedicated 24-bit Xvfb screen."""

import ctypes as C
import os
import time

from click_wine_smoke_dialog import function


class RequestCookie(C.Structure):
    _fields_ = [("sequence", C.c_uint)]


def verify(display):
    x11 = C.CDLL("libX11.so.6")
    sync = C.CDLL("libXext.so.6")
    xlib_xcb = C.CDLL("libX11-xcb.so.1")
    xcb = C.CDLL("libxcb.so.1")
    present = C.CDLL("libxcb-present.so.0")
    pointer, xid = C.c_void_p, C.c_ulong
    u32, i16, u64 = C.c_uint32, C.c_int16, C.c_uint64
    root_window = function(x11, "XDefaultRootWindow", xid, pointer)
    create_window = function(
        x11, "XCreateSimpleWindow", xid, pointer, xid, C.c_int, C.c_int,
        C.c_uint, C.c_uint, C.c_uint, xid, xid,
    )
    map_window = function(x11, "XMapWindow", C.c_int, pointer, xid)
    create_pixmap = function(x11, "XCreatePixmap", xid, pointer, xid, C.c_uint, C.c_uint, C.c_uint)
    create_gc = function(x11, "XCreateGC", pointer, pointer, xid, xid, pointer)
    set_foreground = function(x11, "XSetForeground", C.c_int, pointer, pointer, xid)
    fill = function(x11, "XFillRectangle", C.c_int, pointer, xid, pointer, C.c_int, C.c_int, C.c_uint, C.c_uint)
    get_image = function(
        x11, "XGetImage", pointer, pointer, xid, C.c_int, C.c_int,
        C.c_uint, C.c_uint, xid, C.c_int,
    )
    get_pixel = function(x11, "XGetPixel", xid, pointer, C.c_int, C.c_int)
    destroy_image = function(x11, "XDestroyImage", C.c_int, pointer)
    flush = function(x11, "XSync", C.c_int, pointer, C.c_int)
    create_fence = function(sync, "XSyncCreateFence", xid, pointer, xid, C.c_int)
    trigger_fence = function(sync, "XSyncTriggerFence", C.c_int, pointer, xid)
    query_fence = function(sync, "XSyncQueryFence", C.c_int, pointer, xid, C.POINTER(C.c_int))
    connection_for = function(xlib_xcb, "XGetXCBConnection", pointer, pointer)
    present_pixmap = function(
        present, "xcb_present_pixmap_checked", RequestCookie, pointer,
        u32, u32, u32, u32, u32, i16, i16, u32, u32, u32, u32, u64, u64, u64, u32, pointer,
    )
    check_request = function(xcb, "xcb_request_check", pointer, pointer, RequestCookie)
    free_error = function(C.CDLL(None), "free", None, pointer)

    root = root_window(display)
    red, green = 0xFF0000, 0x00FF00
    size, offset = 64, 16
    window = create_window(display, root, offset, offset, size, size, 0, 0, red)
    pixmap = create_pixmap(display, window, size, size, 24)
    gc = create_gc(display, pixmap, 0, None)
    if not window or not pixmap or not gc:
        raise SystemExit("Failed to create the X11 test window and pixmap")
    set_foreground(display, gc, green)
    fill(display, pixmap, gc, 0, 0, size, size)
    map_window(display, window)
    wait_fence = create_fence(display, window, 0)
    idle_fence = create_fence(display, window, 0)
    if not wait_fence or not idle_fence:
        raise SystemExit("Failed to create the untriggered X11 fences")
    flush(display, 0)

    def visible_pixel():
        center = offset + size // 2
        image = get_image(display, root, center, center, 1, 1, xid(-1).value, 2)
        if not image:
            raise SystemExit("Could not read the X11 screen pixel")
        try:
            return get_pixel(image, 0, 0)
        finally:
            destroy_image(image)

    def is_idle():
        triggered = C.c_int()
        if not query_fence(display, idle_fence, C.byref(triggered)):
            raise SystemExit("Could not read the X11 idle fence")
        return bool(triggered.value)

    if visible_pixel() != red:
        raise SystemExit("The initial red frame is missing")
    connection = connection_for(display)
    if not connection:
        raise SystemExit("The Xlib display has no XCB connection")
    # PresentOptionCopy asks for a blit into this test window rather than a flip.
    request = present_pixmap(
        connection, window, pixmap, 1, 0, 0, 0, 0, 0, wait_fence, idle_fence, 2, 0, 0, 0, 0, None,
    )
    error = check_request(connection, request)
    if error:
        code = (C.c_ubyte * 2).from_address(error)[1]
        free_error(error)
        raise SystemExit(f"X11 rejected PresentPixmap with error code {code}")

    deadline = time.monotonic() + 0.25
    while time.monotonic() < deadline:
        if visible_pixel() != red:
            raise SystemExit("The visible frame changed before its wait fence was triggered")
        if is_idle():
            raise SystemExit("The pixmap was released before its wait fence was triggered")
        time.sleep(0.01)

    if not trigger_fence(display, wait_fence):
        raise SystemExit("The test process failed to trigger the wait fence")
    flush(display, 0)
    deadline = time.monotonic() + 3
    while time.monotonic() < deadline:
        if visible_pixel() == green and is_idle():
            print("tung-player-x11-present-wait-fence-ok")
            return
        time.sleep(0.01)
    raise SystemExit("Expected a green frame and pixmap release after triggering the wait fence")


def main():
    address = os.environ["DISPLAY"]
    if not address.startswith(":") or not address[1:].isdecimal():
        raise SystemExit("Expected a dedicated local Xvfb display")
    x11 = C.CDLL("libX11.so.6")
    open_display = function(x11, "XOpenDisplay", C.c_void_p, C.c_char_p)
    close_display = function(x11, "XCloseDisplay", C.c_int, C.c_void_p)
    display = open_display(address.encode())
    if not display:
        raise SystemExit("Could not connect to the dedicated Xvfb display")
    try:
        verify(display)
    finally:
        close_display(display)


if __name__ == "__main__":
    main()
