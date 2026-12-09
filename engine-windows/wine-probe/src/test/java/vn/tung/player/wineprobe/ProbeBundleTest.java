package vn.tung.player.wineprobe;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class ProbeBundleTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void resolvesOnlyNormalizedGuestPaths() throws IOException {
        Path root = Paths.get("/example/runtime");
        assertEquals(root.resolve("usr/lib/wine/wine64"),
            ProbeBundle.entryPath(root, "usr/lib/wine/wine64"));
        for (String name : new String[]{"usr/../host", "/usr/lib/wine", "usr//lib", "usr/./lib", "usr/lib\\host"}) {
            assertThrows(IOException.class, () -> ProbeBundle.entryPath(root, name));
        }
    }

    @Test
    public void unpacksKnownBytesAndRefusesReplacement() throws Exception {
        byte[] contents = {16, 32, 48};
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("usr/lib/wine/wine64"));
            zip.write(contents);
            zip.closeEntry();
        }
        byte[] archive = bytes.toByteArray();
        Path staging = temporary.newFolder().toPath();
        ProbeBundle.unpack(new ByteArrayInputStream(archive), staging);
        assertArrayEquals(contents, Files.readAllBytes(staging.resolve("usr/lib/wine/wine64")));
        assertThrows(IOException.class, () -> ProbeBundle.unpack(new ByteArrayInputStream(archive), staging));
    }
}
