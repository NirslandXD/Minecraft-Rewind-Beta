import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class ClientProbe {
    private ClientProbe() {
    }

    public static void main(String[] args) throws Exception {
        ClassLoader cl = ClientProbe.class.getClassLoader();
        Class<?> mc = Class.forName("net.minecraft.client.Minecraft", false, cl);
        Class<?> applet = Class.forName("net.minecraft.client.MinecraftApplet", false, cl);
        Class<?> block = Class.forName("uu", false, cl);
        Method mainMethod = mc.getMethod("main", String[].class);
        if (mainMethod == null) {
            throw new IllegalStateException("Minecraft.main(String[]) not found");
        }
        Class<?> scheduling = Class.forName("net.minecraft.rewind.nativewin.GameThreadScheduling", true, cl);
        Method register = scheduling.getMethod("register", boolean.class, Path.class);
        Method revert = scheduling.getMethod("revert", long.class);
        Path missing = Paths.get(".build-tools", "mmcss-probe", "unused");
        assertNoScheduling(register, missing, false);
        if (!System.getProperty("os.name", "").startsWith("Windows")) {
            assertNoScheduling(register, missing, true);
        }
        revert.invoke(null, 0L);
        System.out.println("ClientProbe OK: " + mc.getName() + ", " + applet.getName() + ", Block=" + block.getName());
    }

    private static void assertNoScheduling(Method register, Path missing, boolean enabled) throws Exception {
        if (!Long.valueOf(0).equals(register.invoke(null, enabled, missing)) || Files.exists(missing)) {
            throw new IllegalStateException("MMCSS fallback touched native files or returned a registration");
        }
    }
}
