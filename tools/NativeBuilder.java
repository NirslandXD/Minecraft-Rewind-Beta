import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.jar.JarFile;

public final class NativeBuilder {
    private static final String ZIG_VERSION = "0.15.2";
    private static final String[] ARCHITECTURES = {"x86", "x86_64", "aarch64"};
    private static final int[] MACHINES = {0x014c, 0x8664, 0xaa64};
    private static final String NATIVE_CLASS = "net/minecraft/rewind/nativewin/GameThreadScheduling.class";

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !(args[0].equals("package") || args[0].equals("verify"))) {
            throw new IllegalArgumentException("Usage: NativeBuilder.java <package|verify> <client.jar>");
        }
        Path jar = Path.of(args[1]).toAbsolutePath();
        if (args[0].equals("package")) {
            compileAndPackage(jar);
        }
        verify(jar);
    }

    private static void compileAndPackage(Path jar) throws Exception {
        String zig = System.getenv().getOrDefault("REWIND_ZIG", "zig");
        Process probe = new ProcessBuilder(zig, "version").redirectErrorStream(true).start();
        String version = new String(probe.getInputStream().readAllBytes()).trim();
        if (probe.waitFor() != 0 || !version.equals(ZIG_VERSION)) {
            throw new IOException("Client builds require Zig " + ZIG_VERSION + ", got " + version);
        }

        boolean windows = System.getProperty("os.name").startsWith("Windows");
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path includes = javaHome.resolve("include");
        String hostHeaders = windows ? "win32" : Files.isDirectory(includes.resolve("darwin")) ? "darwin" : "linux";
        Path stage = Files.createTempDirectory(Path.of(".build-tools"), "mmcss-").toAbsolutePath();
        try {
            for (String arch : ARCHITECTURES) {
                Path dll = stage.resolve(entry(arch));
                Files.createDirectories(dll.getParent());
                List<String> command = new ArrayList<>(List.of(zig, "cc", "-target", arch + "-windows-gnu",
                    "-shared", "-Os", "-s", "-Wall", "-Wextra", "-Werror", "-Wno-cast-function-type-mismatch",
                    "-I" + includes, "-I" + includes.resolve(hostHeaders), "src/native/rewind_mmcss.c", "-o", dll.toString()));
                if (arch.equals("x86")) {
                    command.add("src/native/rewind_mmcss_x86.def");
                }
                run(command);
            }
            Path jarTool = javaHome.resolve("bin").resolve(windows ? "jar.exe" : "jar");
            run(List.of(jarTool.toString(), "uf", jar.toString(), "-C", stage.toString(), "rewind"));
        } finally {
            try (Stream<Path> paths = Files.walk(stage)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static String entry(String arch) {
        return "rewind/natives/rewind-mmcss-v1-" + arch + ".dll";
    }

    private static void run(List<String> command) throws IOException, InterruptedException {
        if (new ProcessBuilder(command).inheritIO().start().waitFor() != 0) {
            throw new IOException("Build command failed: " + command);
        }
    }

    private static void verify(Path jar) throws IOException {
        try (JarFile file = new JarFile(jar.toFile())) {
            if (file.getEntry(NATIVE_CLASS) == null) {
                throw new IOException("Missing client scheduling class in " + jar);
            }
            for (int i = 0; i < ARCHITECTURES.length; i++) {
                String name = entry(ARCHITECTURES[i]);
                var entry = file.getEntry(name);
                if (entry == null) {
                    throw new IOException("Missing " + name + " in " + jar);
                }
                byte[] data;
                try (var input = file.getInputStream(entry)) {
                    data = input.readAllBytes();
                }
                ByteBuffer pe = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
                int offset = data.length >= 64 ? pe.getInt(60) : -1;
                if (offset < 64 || offset > data.length - 24 || pe.getShort(0) != 0x5a4d
                    || pe.getInt(offset) != 0x4550 || Short.toUnsignedInt(pe.getShort(offset + 4)) != MACHINES[i]
                    || (pe.getShort(offset + 22) & 0x2000) == 0) {
                    throw new IOException("Invalid Windows DLL machine or flags: " + name);
                }
            }
        }
        System.out.println("Verified x86, x86_64 and ARM64 Windows MMCSS libraries in " + jar);
    }
}
