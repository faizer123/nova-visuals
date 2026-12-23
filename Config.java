package nova;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final String[] NAMES = {"HUD", "Іскри удару", "Маркер цілі", "Кола стрибка", "Шлейф", "Капелюх"};
    public static final boolean[] ON = {true, true, true, true, true, true};
    // пари кольорів для градієнта
    public static final int[][] THEMES = {
        {0x8B5CF6, 0x22D3EE}, {0xF472B6, 0x8B5CF6}, {0x34D399, 0x22D3EE},
        {0xFB923C, 0xF43F5E}, {0xE5E7EB, 0x60A5FA}
    };
    public static int theme = 0;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nova_visuals.properties"); }

    /** Колір градієнта у точці t (повторюється з періодом 1) з прозорістю alpha 0..255. */
    public static int color(double t, int alpha) {
        double k = 1 - Math.abs((t - Math.floor(t)) * 2 - 1);
        int a = THEMES[theme][0], b = THEMES[theme][1], out = 0;
        for (int s = 0; s <= 16; s += 8) {
            int from = (a >> s) & 255, to = (b >> s) & 255;
            out |= (int) (from + (to - from) * k) << s;
        }
        return Math.max(0, Math.min(255, alpha)) << 24 | out;
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
            for (int i = 0; i < ON.length; i++) ON[i] = Boolean.parseBoolean(p.getProperty("m" + i, "true"));
            theme = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), THEMES.length);
        } catch (IOException | NumberFormatException ignored) { }
    }

    public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < ON.length; i++) p.setProperty("m" + i, String.valueOf(ON[i]));
        p.setProperty("color", String.valueOf(theme));
        try (OutputStream out = Files.newOutputStream(file())) { p.store(out, null); }
        catch (IOException ignored) { }
    }
}
