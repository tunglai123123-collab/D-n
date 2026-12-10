#define _POSIX_C_SOURCE 200809L
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

static int append_filename(char output[PATH_MAX], const char *directory, const char *name)
{
    const int length = snprintf(output, PATH_MAX, "%s%s", directory, name);
    return length >= 0 && length < PATH_MAX;
}

int main(int argc, char **argv)
{
    if (unsetenv("LD_PRELOAD") || unsetenv("LD_AUDIT") || unsetenv("LD_LIBRARY_PATH")) {
        perror("Tung Player: runtime environment");
        return 126;
    }
    const char *trace = getenv("TUNG_GLIBC_TRACE");
    const int tracing = trace && strcmp(trace, "1") == 0;
    const char *libraries = getenv("TUNG_GLIBC_LIBRARY_DIR");
    if (argc < 2 || !libraries || libraries[0] != '/' || strpbrk(libraries, ":;$")) {
        fputs("Tung Player: expected a guest executable and one absolute glibc library directory\n", stderr);
        return 64;
    }

    char launcher[PATH_MAX];
    const ssize_t length = readlink("/proc/self/exe", launcher, sizeof(launcher) - 1);
    if (length < 1 || (size_t)length >= sizeof(launcher) - 1) {
        fputs("Tung Player: cannot identify the runtime launcher\n", stderr);
        return 126;
    }
    launcher[length] = '\0';
    char directory[PATH_MAX];
    const char *slash = strrchr(launcher, '/');
    if (!slash) return 126;
    size_t prefix = (size_t)(slash - launcher) + 1;
    memcpy(directory, launcher, prefix);
    directory[prefix] = '\0';

    char loader[PATH_MAX], engine[PATH_MAX];
    if (!append_filename(loader, directory, "libtung_glibc_loader.so")
        || !append_filename(engine, directory, "libtung_box64_glibc.so")) {
        fputs("Tung Player: runtime paths exceed the supported length\n", stderr);
        return 126;
    }

    char **command = calloc((size_t)argc + 7, sizeof(*command));
    if (!command) {
        perror("Tung Player: runtime arguments");
        return 126;
    }
    command[0] = loader;
    command[1] = "--inhibit-cache";
    command[2] = "--library-path";
    command[3] = (char *)libraries;
    // Box64 uses argv[0] to find the executable that starts wineserver and other guest processes.
    command[4] = "--argv0";
    command[5] = launcher;
    command[6] = engine;
    memcpy(command + 7, argv + 1, (size_t)(argc - 1) * sizeof(*argv));

    if (tracing) {
        fputs("tung-player-glibc-launch\n", stderr);
    }
    execv(loader, command);
    perror("Tung Player: start packaged glibc loader");
    free(command);
    return 126;
}
