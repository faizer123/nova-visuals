package nova;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private final float[] anim = new float[Config.NAMES.length];

    public MenuScreen() {
        super(Text.literal("NOVA VISUALS"));
        for (int i = 0; i < anim.length; i++) anim[i] = Config.ON[i] ? 1 : 0;
    }

    private int left() { return width / 2 - 135; }
    private int top() { return height / 2 - 80; }
    private int cardX(int i) { return left() + 10 + (i % 2) * 127; }
    private int cardY(int i) { return top() + 32 + (i / 2) * 32; }
    private int swatchX(int i) { return left() + 60 + i * 22; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int x = left(), y = top();
        Ui.round(ctx, x, y, 270, 160, 8, 0xF00E0E14);
        ctx.drawTextWithShadow(textRenderer, title, x + 12, y + 11, Config.color(0, 255));
        Ui.bar(ctx, x + 12, y + 24, 246, 1);

        for (int i = 0; i < Config.NAMES.length; i++) {
            int cx = cardX(i), cy = cardY(i);
            anim[i] += ((Config.ON[i] ? 1 : 0) - anim[i]) * Math.min(1, delta * 0.4f);
            boolean hover = inside(mouseX, mouseY, cx, cy, 123, 28);
            Ui.round(ctx, cx, cy, 123, 28, 6, hover ? 0xFF262633 : 0xFF1A1A24);
            ctx.drawTextWithShadow(textRenderer, Config.NAMES[i], cx + 8, cy + 10,
                Config.ON[i] ? 0xFFFFFFFF : 0xFF7C7C8A);
            Ui.round(ctx, cx + 96, cy + 9, 20, 10, 5, Config.ON[i] ? Config.color(0, 255) : 0xFF3A3A48);
            Ui.round(ctx, cx + 98 + Math.round(anim[i] * 10), cy + 11, 6, 6, 3, 0xFFFFFFFF);
        }

        ctx.drawTextWithShadow(textRenderer, "Тема", x + 14, y + 138, 0xFFAAAAB8);
        int keep = Config.theme;
        for (int i = 0; i < Config.THEMES.length; i++) {
            if (i == keep) Ui.round(ctx, swatchX(i) - 2, y + 133, 20, 18, 6, 0xFFFFFFFF);
            Config.theme = i;
            Ui.round(ctx, swatchX(i), y + 135, 16, 14, 5, Config.color(0.25, 255));
        }
        Config.theme = keep;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < Config.NAMES.length; i++)
            if (inside(mx, my, cardX(i), cardY(i), 123, 28)) { Config.ON[i] = !Config.ON[i]; return true; }
        for (int i = 0; i < Config.THEMES.length; i++)
            if (inside(mx, my, swatchX(i), top() + 135, 16, 14)) { Config.theme = i; return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void close() { Config.save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
