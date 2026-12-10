#ifndef TUNG_X11_SOCKET_H
#define TUNG_X11_SOCKET_H

#include <errno.h>
#include <stddef.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <unistd.h>

// The caller supplies an abstract X11 address such as @/tmp/.X11-unix/X3456.
static int tung_open_x11_listener(const char *name, int backlog)
{
    struct sockaddr_un address = { .sun_family = AF_UNIX };
    const size_t length = strlen(name);
    if (length < 2 || name[0] != '@' || length > sizeof(address.sun_path)) {
        errno = EINVAL;
        return -1;
    }
    memcpy(address.sun_path + 1, name + 1, length - 1);

    const int fd = socket(AF_UNIX, SOCK_STREAM | SOCK_CLOEXEC, 0);
    if (fd < 0) return -1;
    if (bind(fd, (const struct sockaddr *)&address, offsetof(struct sockaddr_un, sun_path) + length) < 0
        || listen(fd, backlog) < 0) {
        const int failure = errno;
        close(fd);
        errno = failure;
        return -1;
    }
    return fd;
}

static int tung_accept_x11_client(int listener)
{
    const int client = accept4(listener, NULL, NULL, SOCK_CLOEXEC);
    if (client < 0) return -1;

    struct ucred peer;
    socklen_t size = sizeof(peer);
    if (getsockopt(client, SOL_SOCKET, SO_PEERCRED, &peer, &size) != 0
        || size != sizeof(peer) || peer.uid != geteuid()) {
        close(client);
        errno = EACCES;
        return -1;
    }
    return client;
}

#endif
