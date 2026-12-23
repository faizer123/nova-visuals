package nova;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("Nova Visuals")); }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 90;
        for (int i = 0; i < Config.NAMES.length; i++) {
            final int n = i;
            addDrawableChild(ButtonWidget.builder(label(n), b -> {
                Config.ON[n] = !Config.ON[n];
                b.setMessage(label(n));
            }).dimensions(x, y + i * 24, 200, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Змінити колір"), b ->
            Config.color = (Config.color + 1) % Config.COLORS.length
        ).dimensions(x, y + Config.NAMES.length * 24 + 6, 200, 20).build());
    }

    private Text label(int i) {
        return Text.literal(Config.NAMES[i] + ": " + (Config.ON[i] ? "§aУВІМК" : "§cВИМК"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 110, 0xFF000000 | Config.rgb());
    }

    @Override
    public void close() { Config.save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
