/* Exercise the Linux X11 abstract socket from a guest ELF. */
#include <errno.h>
#include <stddef.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <unistd.h>

static int receive(int fd, unsigned char *buffer, size_t length)
{
    while (length) {
        ssize_t count = read(fd, buffer, length);
        if (count < 0 && errno == EINTR) continue;
        if (count <= 0) return 0;
        buffer += count;
        length -= (size_t)count;
    }
    return 1;
}

int main(int argc, char **argv)
{
    if (argc != 3 || strlen(argv[1]) != 4 || strspn(argv[1], "0123456789") != 4
        || (strcmp(argv[2], "probe") && strcmp(argv[2], "xvfb"))) {
        fputs("Expected a four-digit display and probe or xvfb\n", stderr);
        return 1;
    }
    const int probe = strcmp(argv[2], "probe") == 0;
    struct sockaddr_un address = {.sun_family = AF_UNIX};
    const int name_length = snprintf(address.sun_path + 1, sizeof(address.sun_path) - 1,
                                     "/tmp/.X11-unix/X%s", argv[1]);
    if (name_length < 0 || (size_t)name_length >= sizeof(address.sun_path) - 1) return 1;
    int fd = socket(AF_UNIX, SOCK_STREAM, 0);
    if (fd < 0) {
        perror("socket");
        return 2;
    }
    socklen_t length = offsetof(struct sockaddr_un, sun_path) + 1 + name_length;
    if (connect(fd, (struct sockaddr *)&address, length) != 0) {
        perror("connect X11 abstract socket");
        close(fd);
        return 2;
    }

    const unsigned char request[12] = {'l', 0, 11, 0};
    unsigned char header[8], payload[32];
    if (send(fd, request, sizeof(request), MSG_NOSIGNAL) != sizeof(request)
        || !receive(fd, header, sizeof(header))) {
        fputs("X11 setup request or response was incomplete\n", stderr);
        close(fd);
        return 3;
    }
    size_t bytes = 4u * (header[6] | ((unsigned)header[7] << 8));
    const char reason[] = "TungPlayer X11 endpoint verified";
    if (header[2] != 11 || header[3] || header[4] || header[5] || bytes < sizeof(payload)
        || !receive(fd, payload, sizeof(payload))) {
        fputs("Invalid X11 setup response\n", stderr);
        close(fd);
        return 4;
    }
    if (probe ? header[0] != 0 || header[1] != sizeof(reason) - 1 || bytes != sizeof(payload)
                || memcmp(payload, reason, sizeof(reason) - 1) != 0
              : header[0] != 1 || payload[20] == 0) {
        fputs("X11 setup returned an unexpected status or payload\n", stderr);
        close(fd);
        return 5;
    }
    unsigned char discard[1024];
    for (size_t remaining = bytes - sizeof(payload); remaining;) {
        size_t count = remaining < sizeof(discard) ? remaining : sizeof(discard);
        if (!receive(fd, discard, count)) {
            fputs("X11 setup ended before the advertised length\n", stderr);
            close(fd);
            return 4;
        }
        remaining -= count;
    }
    close(fd);
    printf("X11 setup payload: %zu bytes\n", bytes);
    puts("tung-player-x11-abstract-ok");
    return 0;
}
