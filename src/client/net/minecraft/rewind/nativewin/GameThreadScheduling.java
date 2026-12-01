package net.minecraft.rewind.nativewin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;

public final class GameThreadScheduling {
    private GameThreadScheduling() {
    }

    public static long register(boolean enabled, Path gameDirectory) {
        try {
            if (!enabled || !System.getProperty("os.name", "").startsWith("Windows")) {
                return 0;
            }
            String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
            switch (arch) {
            case "amd64":
            case "x86_64":
                arch = "x86_64";
                break;
            case "x86":
            case "i386":
            case "i686":
                arch = "x86";
                break;
            case "aarch64":
            case "arm64":
                arch = "aarch64";
                break;
            default:
                return 0;
            }
            Path library = extractLibrary(gameDirectory.resolve(".rewind-natives"), arch);
            System.load(library.toAbsolutePath().toString());
            long handle = registerCurrentThread();
            if (handle == 0) {
                System.err.println("Rewind: Windows MMCSS registration was unavailable.");
            }
            return handle;
        } catch (IOException | LinkageError | SecurityException e) {
            System.err.println("Rewind: Windows MMCSS unavailable: " + e.getMessage());
            return 0;
        }
    }

    private static Path extractLibrary(Path directory, String target) throws IOException {
        String name = "rewind-mmcss-v1-" + target + ".dll";
        try (InputStream bundled = GameThreadScheduling.class.getResourceAsStream("/rewind/natives/" + name)) {
            if (bundled == null) {
                throw new IOException("missing " + name);
            }
            Files.createDirectories(directory);
            Path library = directory.resolve(name);
            Path temporary = Files.createTempFile(directory, "rewind-mmcss-", ".tmp");
            try {
                Files.copy(bundled, temporary, StandardCopyOption.REPLACE_EXISTING);
                if (!Files.isRegularFile(library) || Files.size(temporary) != Files.size(library)
                    || !Arrays.equals(Files.readAllBytes(temporary), Files.readAllBytes(library))) {
                    Files.move(temporary, library, StandardCopyOption.REPLACE_EXISTING);
                }
                return library;
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }

    public static void revert(long handle) {
        if (handle != 0 && !revertCurrentThread(handle)) {
            System.err.println("Rewind: Windows MMCSS cleanup failed.");
        }
    }

    private static native long registerCurrentThread();

    private static native boolean revertCurrentThread(long handle);
}
