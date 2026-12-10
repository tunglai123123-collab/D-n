package vn.tung.player.windows;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class PackagedGlibcHost {
    private PackagedGlibcHost() {}

    public static ProcessBuilder newProcess(Context context, File libraries, File workingDirectory,
                                            List<String> arguments) throws IOException {
        if (arguments.isEmpty()) throw new IllegalArgumentException("No guest executable was provided");

        File data = context.getDataDir().getCanonicalFile();
        File libraryDirectory = privateDirectory(data, libraries);
        File work = privateDirectory(data, workingDirectory);
        File runtime = new File(context.getApplicationInfo().nativeLibraryDir, "libtung_glibc_launcher.so");
        if (!runtime.isFile() || !runtime.canExecute()) {
            throw new IOException("The packaged glibc launcher is unavailable");
        }

        List<String> command = new ArrayList<>(1 + arguments.size());
        command.add(runtime.getAbsolutePath());
        command.addAll(arguments);
        ProcessBuilder process = new ProcessBuilder(command).directory(work);
        process.environment().clear();
        process.environment().put("TUNG_GLIBC_LIBRARY_DIR", libraryDirectory.getPath());
        return process;
    }

    private static File privateDirectory(File root, File directory) throws IOException {
        File canonical = directory.getCanonicalFile();
        if (!canonical.toPath().startsWith(root.toPath()) || !canonical.isDirectory()) {
            throw new IOException("Runtime directory is outside the app's private storage");
        }
        return canonical;
    }
}
