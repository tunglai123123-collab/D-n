package vn.tung.player.wineprobe;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class ProbeBundle {
    private static final long MAX_BYTES = 768L * 1024 * 1024;
    private static final int MAX_ENTRIES = 25000;

    private ProbeBundle() {
    }

    static void unpack(InputStream input, Path root) throws IOException, InterruptedException {
        int count = 0;
        long bytes = 0;
        byte[] buffer = new byte[64 * 1024];
        try (ZipInputStream zip = new ZipInputStream(input)) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                if (++count > MAX_ENTRIES || entry.isDirectory()) {
                    throw new IOException("Unexpected Wine bundle entry.");
                }
                Path output = entryPath(root, entry.getName());
                Files.createDirectories(output.getParent());
                try (var file = Files.newOutputStream(output, StandardOpenOption.CREATE_NEW)) {
                    for (int n; (n = zip.read(buffer)) != -1;) {
                        if (Thread.interrupted()) {
                            throw new InterruptedException();
                        }
                        bytes += n;
                        if (bytes > MAX_BYTES) {
                            throw new IOException("Wine bundle exceeds the storage limit.");
                        }
                        file.write(buffer, 0, n);
                    }
                }
                zip.closeEntry();
            }
        }
        if (count == 0) {
            throw new IOException("Wine bundle is empty.");
        }
    }

    static Path entryPath(Path root, String name) throws IOException {
        if (name.length() > 512 || !name.startsWith("usr/") || name.indexOf('\\') >= 0
            || name.chars().anyMatch(Character::isISOControl)) {
            throw new IOException("Invalid path in Wine bundle.");
        }
        for (String component : name.split("/", -1)) {
            if (component.isEmpty() || component.equals(".") || component.equals("..")) {
                throw new IOException("Invalid name in Wine bundle.");
            }
        }
        Path output = root.resolve(name).normalize();
        if (!output.startsWith(root)) {
            throw new IOException("Wine bundle path escapes its root.");
        }
        return output;
    }

    static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        List<Path> paths;
        try (var walk = Files.walk(root)) {
            paths = walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList());
        }
        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }
}
