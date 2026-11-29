import codechicken.diffpatch.DiffOperation;
import codechicken.diffpatch.PatchOperation;
import codechicken.diffpatch.util.PatchMode;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONObject;

public final class PatchTool {
    private static final int MAX_JAVA8_MAJOR = 52;
    private static final Set<String> FORBIDDEN_SIGNATURES = new HashSet<String>(Arrays.asList(
        "META-INF/MOJANG_C.SF",
        "META-INF/MOJANG_C.DSA",
        "META-INF/CODESIGN.SF",
        "META-INF/CODESIGN.DSA"
    ));

    private PatchTool() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            printUsage();
            System.exit(2);
        }

        String cmd = args[0];
        if ("sha256".equals(cmd)) {
            requireArgs(args, 2);
            System.out.println(sha256Hex(Paths.get(args[1])));
        } else if ("verify-lock".equals(cmd)) {
            requireArgs(args, 2);
            verifyLock(Paths.get(args[1]));
        } else if ("sync-config".equals(cmd)) {
            requireArgs(args, 3);
            syncConfig(Paths.get(args[1]), Paths.get(args[2]));
        } else if ("apply-workspace".equals(cmd)) {
            if (args.length < 4) {
                printUsage();
                System.exit(2);
            }
            List<Path> overlays = new ArrayList<Path>();
            for (int i = 4; i < args.length; i++) {
                overlays.add(Paths.get(args[i]));
            }
            applyWorkspace(Paths.get(args[1]), Paths.get(args[2]), Paths.get(args[3]), overlays);
        } else if ("export-patches".equals(cmd)) {
            if (args.length < 4) {
                printUsage();
                System.exit(2);
            }
            List<Path> overlays = new ArrayList<Path>();
            for (int i = 4; i < args.length; i++) {
                overlays.add(Paths.get(args[i]));
            }
            exportPatches(Paths.get(args[1]), Paths.get(args[2]), Paths.get(args[3]), overlays);
        } else if ("verify-jar".equals(cmd)) {
            if (args.length < 3 || args.length > 4) {
                printUsage();
                System.exit(2);
            }
            Path baseJar = args.length == 4 ? Paths.get(args[3]) : null;
            verifyJar(args[1], Paths.get(args[2]), baseJar);
        } else if ("smoke-server".equals(cmd)) {
            if (args.length < 3 || args.length > 4) {
                printUsage();
                System.exit(2);
            }
            Path javaBin = args.length == 4 ? Paths.get(args[3]) : Paths.get(System.getProperty("java.home"), "bin", "java");
            smokeServer(Paths.get(args[1]), Paths.get(args[2]), javaBin);
        } else {
            System.err.println("Unknown command: " + cmd);
            printUsage();
            System.exit(2);
        }
    }

    private static void printUsage() {
        System.err.println("Usage:");
        System.err.println("  PatchTool sha256 <file>");
        System.err.println("  PatchTool verify-lock <lock.json>");
        System.err.println("  PatchTool sync-config <template> <target>");
        System.err.println("  PatchTool apply-workspace <src_original> <src> <patchesDir> [overlayDirs...]");
        System.err.println("  PatchTool export-patches <src_original> <src> <patchesDir> [overlayDirs...]");
        System.err.println("  PatchTool verify-jar <client|server> <built.jar> [base-vanilla.jar]");
        System.err.println("  PatchTool smoke-server <server.jar> <workDir> [javaExecutable]");
    }

    private static void requireArgs(String[] args, int count) {
        if (args.length != count) {
            printUsage();
            System.exit(2);
        }
    }

    private static void syncConfig(Path template, Path target) throws IOException {
        if (!Files.exists(template)) {
            throw new IOException("Config template not found: " + template);
        }
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.copy(template, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void verifyLock(Path lockPath) throws Exception {
        String content = new String(Files.readAllBytes(lockPath), StandardCharsets.UTF_8);
        JSONObject lock = new JSONObject(content);
        List<String> failures = new ArrayList<String>();

        JSONObject retromcp = lock.getJSONObject("retromcp");
        Path cliJar = Paths.get(retromcp.getString("jarName"));
        checkFileSha256(cliJar, retromcp.getString("sha256"), failures);

        JSONObject mappings = lock.getJSONObject("mappings").getJSONObject("files");
        Iterator<String> mapKeys = mappings.keys();
        while (mapKeys.hasNext()) {
            String rel = mapKeys.next();
            checkFileSha256(Paths.get(rel), mappings.getString(rel), failures);
        }

        JSONObject vanillaJars = lock.getJSONObject("vanillaJars");
        Iterator<String> jarKeys = vanillaJars.keys();
        while (jarKeys.hasNext()) {
            String rel = jarKeys.next();
            JSONObject entry = vanillaJars.getJSONObject(rel);
            checkFileSha256(Paths.get(rel), entry.getString("sha256"), failures);
        }

        if (!failures.isEmpty()) {
            for (String f : failures) {
                System.err.println("LOCK CHECK FAILED: " + f);
            }
            System.exit(1);
        }
        System.out.println("Lockfile verification passed (" + lock.getString("minecraftVersion")
            + ", RetroMCP " + retromcp.getString("version") + ").");
    }

    private static void checkFileSha256(Path path, String expectedSha256, List<String> failures) throws Exception {
        if (!Files.exists(path)) {
            failures.add("Missing file: " + path);
            return;
        }
        String actual = sha256Hex(path);
        if (!actual.equalsIgnoreCase(expectedSha256)) {
            failures.add(path + " SHA-256 mismatch: expected " + expectedSha256 + ", got " + actual);
        } else {
            System.out.println("  OK " + path + " (" + actual.substring(0, 12) + "...)");
        }
    }

    private static String sha256Hex(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream is = Files.newInputStream(path)) {
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) != -1) {
                digest.update(buf, 0, read);
            }
        }
        byte[] hash = digest.digest();
        StringBuilder sb = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static void applyWorkspace(Path srcOriginal, Path srcDir, Path patchesDir, List<Path> overlays)
            throws IOException {
        if (!Files.isDirectory(srcOriginal)) {
            throw new IOException("Original source directory does not exist: " + srcOriginal);
        }

        deleteDirectory(srcDir);
        copyDirectory(srcOriginal, srcDir, false);

        int patchCount = 0;
        if (Files.isDirectory(patchesDir)) {
            List<Path> patchFiles = collectFilesWithSuffix(patchesDir, ".patch");
            if (!patchFiles.isEmpty()) {
                Path stagedPatches = Files.createTempDirectory("retromcp-patches-");
                try {
                    for (Path patchFile : patchFiles) {
                        Path rel = patchesDir.relativize(patchFile);
                        Path target = stagedPatches.resolve(rel);
                        Files.createDirectories(target.getParent());
                        Files.copy(patchFile, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    PatchOperation op = PatchOperation.builder()
                        .basePath(srcDir)
                        .patchesPath(stagedPatches)
                        .aPrefix("a/")
                        .bPrefix("b/")
                        .outputPath(srcDir)
                        .mode(PatchMode.OFFSET)
                        .lineSeparator("\n")
                        .build();
                    boolean ok = op.doPatch();
                    op.getSummary().print(new PrintStream(baos, true, "UTF-8"), false);
                    String summary = baos.toString("UTF-8");
                    if (!ok) {
                        System.err.println(summary);
                        throw new IOException("Applying patches from " + patchesDir + " failed.");
                    }
                    patchCount = patchFiles.size();
                    System.out.println("Applied " + patchCount + " patch(es) from " + patchesDir + " -> " + srcDir);
                } finally {
                    deleteDirectory(stagedPatches);
                }
            } else {
                System.out.println("No .patch files in " + patchesDir + "; clean baseline restored to " + srcDir);
            }
        }

        int overlayCount = 0;
        for (Path overlayDir : overlays) {
            if (Files.isDirectory(overlayDir)) {
                overlayCount += copyDirectory(overlayDir, srcDir, true);
            }
        }
        System.out.println("Copied " + overlayCount + " original overlay file(s) into " + srcDir);
    }

    private static void exportPatches(Path srcOriginal, Path srcDir, Path patchesDir, List<Path> overlays)
            throws IOException {
        if (!Files.isDirectory(srcOriginal) || !Files.isDirectory(srcDir)) {
            throw new IOException("Both src_original and src must exist: " + srcOriginal + ", " + srcDir);
        }

        Files.createDirectories(patchesDir);
        clearPatchFiles(patchesDir);

        Path tempOut = Files.createTempDirectory("retromcp-diff-");
        try {
            DiffOperation diff = DiffOperation.builder()
                .aPath(srcOriginal)
                .bPath(srcDir)
                .aPrefix("a/")
                .bPrefix("b/")
                .singleDiff(false)
                .lineSeparator("\n")
                .outputPath(tempOut)
                .filter(path -> path.endsWith(".java") && Files.exists(srcOriginal.resolve(path)))
                .build();

            boolean hasDiff = diff.doDiff();
            if (hasDiff) {
                List<Path> generated = collectFilesWithSuffix(tempOut, ".patch");
                for (Path p : generated) {
                    Path rel = tempOut.relativize(p);
                    Path dest = patchesDir.resolve(rel);
                    Files.createDirectories(dest.getParent());
                    Files.copy(p, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                System.out.println("Exported " + generated.size() + " patch file(s) to " + patchesDir);
            } else {
                System.out.println("No modifications to original sources in " + srcDir);
            }
        } finally {
            deleteDirectory(tempOut);
        }

        Set<String> trackedOverlayFiles = new HashSet<String>();
        for (Path overlayDir : overlays) {
            if (Files.isDirectory(overlayDir)) {
                for (Path p : collectAllFiles(overlayDir)) {
                    if (!".gitkeep".equals(p.getFileName().toString())) {
                        trackedOverlayFiles.add(normalizeRel(overlayDir.relativize(p)));
                    }
                }
            }
        }

        List<String> untrackedAdditions = new ArrayList<String>();
        for (Path p : collectAllFiles(srcDir)) {
            String rel = normalizeRel(srcDir.relativize(p));
            if (!Files.exists(srcOriginal.resolve(rel)) && !trackedOverlayFiles.contains(rel)) {
                untrackedAdditions.add(rel);
            }
        }
        Collections.sort(untrackedAdditions);
        if (!untrackedAdditions.isEmpty()) {
            System.out.println("WARNING: Found files in " + srcDir + " not in src_original or tracked overlays:");
            for (String rel : untrackedAdditions) {
                System.out.println("  - " + rel);
            }
            System.out.println("Move original additions into src/common, src/client, src/server, or src/resources/* to track them in Git.");
        }
    }

    private static void verifyJar(String side, Path jarPath, Path baseJarPath) throws IOException {
        if (!"client".equals(side) && !"server".equals(side)) {
            throw new IllegalArgumentException("Side must be 'client' or 'server', got: " + side);
        }
        if (!Files.isRegularFile(jarPath)) {
            throw new IOException("Built JAR does not exist: " + jarPath);
        }

        Set<String> builtEntries = new HashSet<String>();
        int classCount = 0;
        int maxClassMajor = 0;
        int java5Count = 0;
        int java8Count = 0;
        boolean hasPaulscode = false;
        boolean hasJcraft = false;
        String mainClass = null;

        try (JarFile jf = new JarFile(jarPath.toFile(), true)) {
            Manifest manifest = jf.getManifest();
            if (manifest != null) {
                Attributes attrs = manifest.getMainAttributes();
                mainClass = attrs.getValue(Attributes.Name.MAIN_CLASS);
            }

            Enumeration<JarEntry> entries = jf.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory()) {
                    continue;
                }
                builtEntries.add(name);

                if (FORBIDDEN_SIGNATURES.contains(name.toUpperCase())) {
                    throw new IOException("Forbidden signature artifact left in JAR: " + name);
                }

                byte[] data;
                try (InputStream is = jf.getInputStream(entry)) {
                    data = readAll(is);
                }

                if (name.startsWith("paulscode/")) {
                    hasPaulscode = true;
                }
                if (name.startsWith("com/jcraft/")) {
                    hasJcraft = true;
                }

                if (name.endsWith(".class")) {
                    classCount++;
                    if (data.length < 8
                        || (data[0] & 0xff) != 0xCA
                        || (data[1] & 0xff) != 0xFE
                        || (data[2] & 0xff) != 0xBA
                        || (data[3] & 0xff) != 0xBE) {
                        throw new IOException("Invalid class magic in " + name);
                    }
                    int major = ((data[6] & 0xff) << 8) | (data[7] & 0xff);
                    if (major > maxClassMajor) {
                        maxClassMajor = major;
                    }
                    if (major > MAX_JAVA8_MAJOR) {
                        throw new IOException(
                            "Class " + name + " has bytecode major version " + major
                                + " (> Java 8 / 52), incompatible with Beta 1.7.3 Prism Launcher Java 8 runtime!"
                        );
                    }
                    if (major == 49) {
                        java5Count++;
                    } else if (major == 52) {
                        java8Count++;
                    }
                }
            }
        }

        if (classCount == 0) {
            throw new IOException("No .class files found in " + jarPath);
        }

        List<String> requiredEntries = new ArrayList<String>();
        requiredEntries.add("lang/en_US.lang");
        requiredEntries.add("lang/stats_US.lang");
        if ("client".equals(side)) {
            requiredEntries.add("net/minecraft/client/Minecraft.class");
            requiredEntries.add("net/minecraft/client/MinecraftApplet.class");
            requiredEntries.add("terrain.png");
            requiredEntries.add("gui/items.png");
            requiredEntries.add("gui/gui.png");
            requiredEntries.add("title/mclogo.png");
            requiredEntries.add("pack.png");
            if (!hasPaulscode || !hasJcraft) {
                throw new IOException("Client JAR is missing bundled audio libraries (paulscode/ or com/jcraft/).");
            }
        } else {
            requiredEntries.add("net/minecraft/server/MinecraftServer.class");
            requiredEntries.add("META-INF/MANIFEST.MF");
            if (!"net.minecraft.server.MinecraftServer".equals(mainClass)) {
                throw new IOException("Server JAR Main-Class mismatch: expected net.minecraft.server.MinecraftServer, got " + mainClass);
            }
        }

        for (String req : requiredEntries) {
            if (!builtEntries.contains(req)) {
                throw new IOException("Built " + side + " JAR missing required entry: " + req);
            }
        }

        if (baseJarPath != null) {
            if (!Files.isRegularFile(baseJarPath)) {
                throw new IOException("Base vanilla JAR not found: " + baseJarPath);
            }
            List<String> missingFromBase = new ArrayList<String>();
            try (ZipFile baseZip = new ZipFile(baseJarPath.toFile())) {
                Enumeration<? extends ZipEntry> baseEntries = baseZip.entries();
                while (baseEntries.hasMoreElements()) {
                    ZipEntry be = baseEntries.nextElement();
                    if (be.isDirectory()) {
                        continue;
                    }
                    String name = be.getName();
                    if (FORBIDDEN_SIGNATURES.contains(name.toUpperCase())) {
                        continue;
                    }
                    if (!builtEntries.contains(name)) {
                        missingFromBase.add(name);
                    }
                }
            }
            if (!missingFromBase.isEmpty()) {
                throw new IOException(
                    "Built " + side + " JAR is incomplete; missing " + missingFromBase.size()
                        + " vanilla entries (first: " + missingFromBase.get(0) + ")"
                );
            }
        }

        System.out.println(
            "Verified " + side + " replacement JAR: " + jarPath
                + " (entries=" + builtEntries.size()
                + ", classes=" + classCount
                + ", maxMajor=" + maxClassMajor
                + ", java5=" + java5Count
                + ", java8=" + java8Count
                + ", size=" + Files.size(jarPath) + " bytes)"
        );
    }

    private static void smokeServer(Path serverJar, Path workDir, Path javaBin) throws Exception {
        Path absJar = serverJar.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absJar)) {
            throw new IOException("Server JAR not found: " + absJar);
        }
        deleteDirectory(workDir);
        Files.createDirectories(workDir);

        ProcessBuilder pb = new ProcessBuilder(
            javaBin.toAbsolutePath().toString(),
            "-Xmx512M",
            "-jar",
            absJar.toString(),
            "nogui"
        );
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);
        Process proc = pb.start();

        final boolean[] ready = new boolean[]{false};
        final List<String> lines = Collections.synchronizedList(new ArrayList<String>());
        Thread reader = new Thread(new Runnable() {
            @Override
            public void run() {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        lines.add(line);
                        if (line.contains("Done (")) {
                            ready[0] = true;
                        }
                    }
                } catch (IOException ignored) {
                }
            }
        });
        reader.setDaemon(true);
        reader.start();

        long deadline = System.currentTimeMillis() + 90_000L;
        while (!ready[0] && proc.isAlive() && System.currentTimeMillis() < deadline) {
            Thread.sleep(250L);
        }

        if (proc.isAlive()) {
            try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream(), StandardCharsets.UTF_8))) {
                bw.write("stop\n");
                bw.flush();
            } catch (IOException ignored) {
            }
        }

        boolean exited = proc.waitFor(20L, TimeUnit.SECONDS);
        if (!exited) {
            proc.destroyForcibly();
            throw new IOException("Server smoke test did not stop cleanly within 20s.");
        }
        reader.join(2000L);

        if (!ready[0] || proc.exitValue() != 0) {
            for (String l : lines) {
                System.err.println(l);
            }
            throw new IOException("Server smoke test failed (ready=" + ready[0] + ", exit=" + proc.exitValue() + ")");
        }
        System.out.println("Server smoke test passed (booted world + nether and stopped cleanly with exit code 0).");
    }

    private static byte[] readAll(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int read;
        while ((read = is.read(buf)) != -1) {
            out.write(buf, 0, read);
        }
        return out.toByteArray();
    }

    private static String normalizeRel(Path path) {
        return path.toString().replace('\\', '/');
    }

    private static List<Path> collectFilesWithSuffix(Path root, String suffix) throws IOException {
        List<Path> out = new ArrayList<Path>();
        if (!Files.isDirectory(root)) {
            return out;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (file.getFileName().toString().endsWith(suffix)) {
                    out.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return out;
    }

    private static List<Path> collectAllFiles(Path root) throws IOException {
        List<Path> out = new ArrayList<Path>();
        if (!Files.isDirectory(root)) {
            return out;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                out.add(file);
                return FileVisitResult.CONTINUE;
            }
        });
        return out;
    }

    private static int copyDirectory(Path src, Path dst, boolean skipGitkeep) throws IOException {
        final int[] count = new int[]{0};
        Files.walkFileTree(src, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path targetDir = dst.resolve(src.relativize(dir));
                Files.createDirectories(targetDir);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (skipGitkeep && ".gitkeep".equals(file.getFileName().toString())) {
                    return FileVisitResult.CONTINUE;
                }
                Path targetFile = dst.resolve(src.relativize(file));
                Files.createDirectories(targetFile.getParent());
                Files.copy(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
                count[0]++;
                return FileVisitResult.CONTINUE;
            }
        });
        return count[0];
    }

    private static void clearPatchFiles(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (file.getFileName().toString().endsWith(".patch")) {
                    Files.delete(file);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (!dir.equals(root)) {
                    String[] list = dir.toFile().list();
                    if (list != null && list.length == 0) {
                        Files.delete(dir);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteDirectory(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
