package nova;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final String[] NAMES = {"HUD", "Партикли удару", "Кільце цілі", "Кола стрибка", "Шлейф", "Капелюх"};
    public static final boolean[] ON = {true, true, true, true, true, true};
    public static final int[] COLORS = {0x8B5CF6, 0x22D3EE, 0xF472B6, 0x4ADE80, 0xF87171};
    public static int color = 0;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nova_visuals.properties"); }

    public static int rgb() { return COLORS[color]; }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
            for (int i = 0; i < ON.length; i++) ON[i] = Boolean.parseBoolean(p.getProperty("m" + i, "true"));
            color = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
        } catch (IOException | NumberFormatException ignored) { }
    }

    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < ON.length; i++) p.setProperty("m" + i, String.valueOf(ON[i]));
        p.setProperty("color", String.valueOf(color));
        try (OutputStream out = Files.newOutputStream(file())) { p.store(out, null); }
        catch (IOException ignored) { }
    }
}
