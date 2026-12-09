"""Accept the test fixture's exact dialog on its private Xvfb display."""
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
    focus = function(x11, "XSetInputFocus", C.c_int, display_type, window_type, C.c_int, C.c_ulong)
    keycode = function(x11, "XKeysymToKeycode", C.c_uint, display_type, C.c_ulong)
    flush = function(x11, "XSync", C.c_int, display_type, C.c_int)
    fake_key = function(xtest, "XTestFakeKeyEvent", C.c_int, display_type, C.c_uint, C.c_int, C.c_ulong)

    display = open_display(address.encode())
    if not display:
        raise SystemExit(f"Could not connect to dedicated display {address}")
    try:
        root = default_root(display)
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
                        # Wine sets the title during window creation, before mapping it.
                        time.sleep(0.4)
                        enter = keycode(display, 0xFF0D)
                        if not enter:
                            raise SystemExit("No X11 keycode for Return")
                        focus(display, window, 2, 0)
                        if not fake_key(display, enter, 1, 0) or not fake_key(display, enter, 0, 0):
                            raise SystemExit("XTest rejected the Return key")
                        flush(display, 0)
                        print("Found the fixture dialog and sent Return")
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
        raise SystemExit("The exact Wine smoke test dialog did not appear")
    finally:
        close_display(display)


if __name__ == "__main__":
    main()
