package nova;

import net.minecraft.client.gui.DrawContext;

public class Ui {
    /** Заокруглений прямокутник. */
    public static void round(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int cut = r - (int) Math.round(Math.sqrt(r * r - d * d));
            ctx.fill(x + cut, y + i, x + w - cut, y + i + 1, color);
            ctx.fill(x + cut, y + h - i - 1, x + w - cut, y + h - i, color);
        }
    }

    /** Горизонтальна градієнтна смуга, що переливається. */
    public static void bar(DrawContext ctx, int x, int y, int w, int h) {
        double time = System.currentTimeMillis() / 3000.0;
        for (int i = 0; i < w; i++) ctx.fill(x + i, y, x + i + 1, y + h, Config.color(time + i / 160.0, 255));
    }
}
