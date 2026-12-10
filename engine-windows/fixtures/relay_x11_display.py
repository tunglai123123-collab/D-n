"""Forward the CI display from the Android-style abstract endpoint to its Xvfb."""
import errno
import os
import secrets
import select
import socket
import struct
import sys
import threading


def address(display):
    return f"\0/tmp/.X11-unix/X{display}"


def forward(client, target_display):
    with client, socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as target:
        _, uid, _ = struct.unpack("3i", client.getsockopt(socket.SOL_SOCKET, socket.SO_PEERCRED, 12))
        if uid != os.getuid():
            return
        try:
            target.settimeout(5)
            client.settimeout(5)
            target.connect(address(target_display))
            print("Connected same-UID client to Xvfb", file=sys.stderr, flush=True)
            destinations = {client: target, target: client}
            while destinations:
                readable, _, _ = select.select(destinations, [], [])
                for source in readable:
                    data = source.recv(65536)
                    destination = destinations[source]
                    if data:
                        destination.sendall(data)
                    else:
                        destination.shutdown(socket.SHUT_WR)
                        del destinations[source]
        except (BrokenPipeError, ConnectionResetError):
            return
        except OSError as error:
            print(f"X11 forwarder: {error}", file=sys.stderr, flush=True)


def main():
    target = int(sys.argv[1])
    with socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as server:
        for _ in range(8):
            display = 1000 + secrets.randbelow(9000)
            try:
                server.bind(address(display))
                break
            except OSError as error:
                if error.errno != errno.EADDRINUSE:
                    raise
                bind_error = error
        else:
            raise bind_error
        server.listen(8)
        print(display, flush=True)
        while True:
            client, _ = server.accept()
            threading.Thread(target=forward, args=(client, target), daemon=True).start()


if __name__ == "__main__":
    main()
