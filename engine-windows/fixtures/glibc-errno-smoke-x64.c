/* Checks the glibc libc bindings and the Linux library chain needed by Wine. */
#define _GNU_SOURCE
#include <assert.h>
#include <dlfcn.h>
#include <errno.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

extern ssize_t __getdelim(char **line, size_t *capacity, int delimiter, FILE *stream);

struct ThreadCheck {
    uintptr_t errno_address;
    int actual_error;
};

static void *check_thread_errno(void *argument)
{
    struct ThreadCheck *check = argument;
    int *slot = &errno;
    *slot = EINVAL;
    int close_result = close(-1);
    check->errno_address = (uintptr_t)slot;
    check->actual_error = close_result == -1 ? *slot : 0;
    return NULL;
}

static int check_getdelim(void)
{
    char input[] = "wine\0x64,rest";
    FILE *stream = fmemopen(input, sizeof(input) - 1, "r");
    if (!stream) return 0;

    char *line = NULL;
    size_t capacity = 0;
    ssize_t length = __getdelim(&line, &capacity, ',', stream);
    int valid = length == 9 && capacity >= 10 && line && memcmp(line, input, 9) == 0 && line[9] == '\0';
    free(line);
    fclose(stream);
    return valid;
}

int main(int argc, char **argv)
{
    /* Force the versioned PLT binding. Only the CI control invokes this mode. */
    if (argc == 2 && strcmp(argv[1], "assert-failure") == 0) {
        __assert_fail("tung-player-assert-bridge", __FILE__, __LINE__, __func__);
    }
    if (!check_getdelim()) {
        fputs("glibc __getdelim failed to return the delimiter, byte count, or terminated buffer\n", stderr);
        return 6;
    }

    struct ThreadCheck check = {0, 0};
    int *main_errno = &errno;
    pthread_t worker;
    *main_errno = EAGAIN;
    int started = pthread_create(&worker, NULL, check_thread_errno, &check);
    if (started != 0) {
        fprintf(stderr, "pthread_create: %d\n", started);
        return 1;
    }
    if (pthread_join(worker, NULL) != 0 || !check.errno_address
        || check.errno_address == (uintptr_t)main_errno
        || check.actual_error != EBADF || *main_errno != EAGAIN) {
        fputs("glibc errno location is not consistent with per-thread host errno\n", stderr);
        return 2;
    }

    void *lzma = dlopen("liblzma.so.5", RTLD_NOW | RTLD_LOCAL);
    if (!lzma) {
        fprintf(stderr, "liblzma.so.5: %s\n", dlerror());
        return 3;
    }
    uint32_t (*lzma_version_number)(void) = (uint32_t (*)(void))dlsym(lzma, "lzma_version_number");
    if (!lzma_version_number || !lzma_version_number()) {
        fputs("Guest liblzma version call failed\n", stderr);
        dlclose(lzma);
        return 4;
    }

    void *unwind = dlopen("libunwind.so.8", RTLD_NOW | RTLD_LOCAL);
    if (!unwind) {
        fprintf(stderr, "libunwind.so.8: %s\n", dlerror());
        dlclose(lzma);
        return 5;
    }
    dlclose(unwind);
    dlclose(lzma);
    puts("tung-player-glibc-stdio-ok");
    return 0;
}
