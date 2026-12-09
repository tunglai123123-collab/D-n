"""Verify visible dialog pixels and accept the fixture on its private Xvfb display."""
import ctypes as C
from ctypes.util import find_library
import os
import time


def function(lib, name, result, *arguments):
    symbol = getattr(lib, name)
    symbol.restype = result
    symbol.argtypes = arguments
    return symbol


def main():
    address = os.environ["DISPLAY"]
    if not address.startswith(":") or not address[1:].isdecimal():
        raise SystemExit("Expected the local, dedicated Xvfb display")
    x11 = C.CDLL(find_library("X11") or "libX11.so.6")
    xtest = C.CDLL(find_library("Xtst") or "libXtst.so.6")
    display_type = C.c_void_p
    window_type = C.c_ulong
    window_pointer = C.POINTER(window_type)
    open_display = function(x11, "XOpenDisplay", display_type, C.c_char_p)
    close_display = function(x11, "XCloseDisplay", C.c_int, display_type)
    default_root = function(x11, "XDefaultRootWindow", window_type, display_type)
    query_tree = function(
        x11, "XQueryTree", C.c_int, display_type, window_type, window_pointer,
        window_pointer, C.POINTER(window_pointer), C.POINTER(C.c_uint),
    )
    fetch_name = function(x11, "XFetchName", C.c_int, display_type, window_type, C.POINTER(C.c_char_p))
    free = function(x11, "XFree", C.c_int, C.c_void_p)
    int_pointer = C.POINTER(C.c_int)
    uint_pointer = C.POINTER(C.c_uint)
    geometry = function(
        x11, "XGetGeometry", C.c_int, display_type, window_type, window_pointer,
        int_pointer, int_pointer, uint_pointer, uint_pointer, uint_pointer, uint_pointer,
    )
    translate = function(
        x11, "XTranslateCoordinates", C.c_int, display_type, window_type, window_type,
        C.c_int, C.c_int, int_pointer, int_pointer, window_pointer,
    )
    get_image = function(
        x11, "XGetImage", C.c_void_p, display_type, window_type, C.c_int, C.c_int,
        C.c_uint, C.c_uint, C.c_ulong, C.c_int,
    )
    get_pixel = function(x11, "XGetPixel", C.c_ulong, C.c_void_p, C.c_int, C.c_int)
    destroy_image = function(x11, "XDestroyImage", C.c_int, C.c_void_p)
    focus = function(x11, "XSetInputFocus", C.c_int, display_type, window_type, C.c_int, C.c_ulong)
    keycode = function(x11, "XKeysymToKeycode", C.c_uint, display_type, C.c_ulong)
    flush = function(x11, "XSync", C.c_int, display_type, C.c_int)
    fake_key = function(xtest, "XTestFakeKeyEvent", C.c_int, display_type, C.c_uint, C.c_int, C.c_ulong)

    display = open_display(address.encode())
    if not display:
        raise SystemExit(f"Could not connect to dedicated display {address}")
    try:
        root = default_root(display)
        root_window, root_x, root_y = window_type(), C.c_int(), C.c_int()
        root_width, root_height, border, depth = C.c_uint(), C.c_uint(), C.c_uint(), C.c_uint()
        if not geometry(display, root, C.byref(root_window), C.byref(root_x), C.byref(root_y),
                        C.byref(root_width), C.byref(root_height), C.byref(border), C.byref(depth)):
            raise SystemExit("Could not read the Xvfb framebuffer dimensions")
        expected_title_seen = False
        deadline = time.monotonic() + 60
        while time.monotonic() < deadline:
            pending = [root]
            for _ in range(512):
                if not pending:
                    break
                window = pending.pop()
                name = C.c_char_p()
                if fetch_name(display, window, C.byref(name)) and name:
                    try:
                        found = name.value == b"Tung Player Windows smoke test"
                    finally:
                        free(name)
                    if found:
                        expected_title_seen = True
                        # The root image stays readable while Wine maps the window.
                        width, height, x, y = C.c_uint(), C.c_uint(), C.c_int(), C.c_int()
                        values = C.byref(root_window), C.byref(x), C.byref(y), C.byref(width), C.byref(height)
                        if not geometry(display, window, *values, C.byref(border), C.byref(depth)):
                            continue
                        child = window_type()
                        if not translate(display, window, root, 0, 0, C.byref(x), C.byref(y), C.byref(child)):
                            continue
                        left, top = max(0, x.value), max(0, y.value)
                        visible_width = min(x.value + width.value, root_width.value) - left
                        visible_height = min(y.value + height.value, root_height.value) - top
                        if visible_width < 80 or visible_height < 40:
                            continue
                        image = get_image(display, root, left, top, visible_width, visible_height, -1, 2)
                        if not image:
                            continue
                        try:
                            colors = {get_pixel(image, column, row)
                                      for row in range(0, visible_height, 2)
                                      for column in range(0, visible_width, 2)}
                        finally:
                            destroy_image(image)
                        if len(colors) < 3:
                            continue
                        enter = keycode(display, 0xFF0D)
                        if not enter:
                            raise SystemExit("No X11 keycode for Return")
                        focus(display, window, 2, 0)
                        if not fake_key(display, enter, 1, 0) or not fake_key(display, enter, 0, 0):
                            raise SystemExit("XTest rejected the Return key")
                        flush(display, 0)
                        print(f"Rendered dialog: {visible_width}x{visible_height}, {len(colors)} sampled colors")
                        print("Sent Return to the rendered fixture dialog")
                        return
                tree_root, parent = window_type(), window_type()
                children, count = window_pointer(), C.c_uint()
                if query_tree(
                    display, window, C.byref(tree_root), C.byref(parent), C.byref(children), C.byref(count)
                ) and children:
                    try:
                        pending.extend(children[index] for index in range(min(count.value, 512)))
                    finally:
                        free(children)
            time.sleep(0.2)
        if expected_title_seen:
            raise SystemExit("The named Wine dialog had no visible rendered content")
        raise SystemExit("The exact Wine smoke test dialog did not appear")
    finally:
        close_display(display)


if __name__ == "__main__":
    main()
