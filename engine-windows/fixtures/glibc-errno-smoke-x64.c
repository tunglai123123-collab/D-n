/* Checks the glibc errno ABI and the Linux library chain needed by Wine. */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <unistd.h>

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

int main(void)
{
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
    puts("tung-player-glibc-errno-lzma-ok");
    return 0;
}
