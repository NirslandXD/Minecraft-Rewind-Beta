import java.lang.reflect.Method;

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
        System.out.println("ClientProbe OK: " + mc.getName() + ", " + applet.getName() + ", Block=" + block.getName());
    }
}
