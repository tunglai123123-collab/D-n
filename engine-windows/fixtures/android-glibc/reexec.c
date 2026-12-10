#define _POSIX_C_SOURCE 200809L
#include <gnu/libc-version.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

int main(int argc, char **argv)
{
    if (argc != 3 || !strstr(argv[0], "/libtung_glibc_launcher.so")
        || strcmp(argv[2], "fixture with spaces")) {
        fputs("Unexpected packaged launcher arguments\n", stderr);
        return 2;
    }
    if (strcmp(argv[1], "child") == 0) {
        printf("host-glibc=%s\n", gnu_get_libc_version());
        puts("tung-player-android-glibc-reexec-ok");
        return 0;
    }
    if (strcmp(argv[1], "parent")) return 2;
    char *child[] = {argv[0], "child", argv[2], NULL};
    execv(child[0], child);
    perror("re-exec packaged launcher");
    return 126;
}
