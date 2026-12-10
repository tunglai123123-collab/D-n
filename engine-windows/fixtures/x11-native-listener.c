#define _GNU_SOURCE
#include <assert.h>
#include <fcntl.h>
#include <stdio.h>

#include "tung_x11_socket.h"

int main(void)
{
    char name[64];
    const int length = snprintf(name, sizeof(name), "@/tmp/.X11-unix/X%d", (int)getpid());
    assert(length > 0 && (size_t)length < sizeof(name));
    assert(tung_open_x11_listener("@", 2) < 0 && errno == EINVAL);

    const int listener = tung_open_x11_listener(name, 2);
    if (listener < 0) {
        perror("open native X11 endpoint");
        return 1;
    }
    const int listener_flags = fcntl(listener, F_GETFD);
    assert(listener_flags >= 0 && (listener_flags & FD_CLOEXEC));

    struct sockaddr_un address = { .sun_family = AF_UNIX };
    memcpy(address.sun_path + 1, name + 1, (size_t)length - 1);
    const int sender = socket(AF_UNIX, SOCK_STREAM | SOCK_CLOEXEC, 0);
    assert(sender >= 0);
    assert(connect(sender, (struct sockaddr *)&address, offsetof(struct sockaddr_un, sun_path) + length) == 0);

    const int peer = tung_accept_x11_client(listener);
    assert(peer >= 0);
    const int peer_flags = fcntl(peer, F_GETFD);
    assert(peer_flags >= 0 && (peer_flags & FD_CLOEXEC));
    assert(write(sender, "X", 1) == 1);
    char byte;
    assert(read(peer, &byte, 1) == 1 && byte == 'X');

    close(peer);
    close(sender);
    close(listener);
    puts("tung-player-native-x11-listener-ok");
    return 0;
}
