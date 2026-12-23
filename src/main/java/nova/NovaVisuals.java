package nova;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class NovaVisuals implements ClientModInitializer {
    private KeyBinding menuKey;
    private LivingEntity target;
    private int targetTicks;
    private int age;
    private boolean wasOnGround = true;
    private final List<double[]> rings = new ArrayList<>(); // x, y, z, вік

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Меню Nova", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "Nova Visuals"));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient && player == mc.player && entity instanceof LivingEntity living) {
                target = living;
                targetTicks = 100;
                if (Config.ON[1]) burst(mc, living);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> hud(ctx));
    }

    private void dust(MinecraftClient mc, double x, double y, double z, float size) {
        mc.world.addParticle(new DustParticleEffect(Config.rgb(), size), x, y, z, 0, 0, 0);
    }

    private void circle(MinecraftClient mc, double x, double y, double z, double r, int points, double spin, float size) {
        for (int i = 0; i < points; i++) {
            double a = spin + Math.PI * 2 * i / points;
            dust(mc, x + Math.cos(a) * r, y, z + Math.sin(a) * r, size);
        }
    }

    private void burst(MinecraftClient mc, LivingEntity e) {
        for (int i = 0; i < 24; i++) {
            dust(mc, e.getX() + (Math.random() - 0.5) * 1.2,
                     e.getY() + Math.random() * e.getHeight(),
                     e.getZ() + (Math.random() - 0.5) * 1.2, 1.0f);
        }
    }

    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        if (mc.player == null || mc.world == null) {
            target = null;
            rings.clear();
            return;
        }
        if (mc.isPaused()) return;
        age++;
        var p = mc.player;

        // ціль зникає, якщо померла, далеко або за стіною
        if (target != null && (--targetTicks <= 0 || !target.isAlive() || target.getWorld() != mc.world
                || p.distanceTo(target) > 8 || !p.canSee(target))) target = null;
        if (target != null && Config.ON[2]) {
            double h = (Math.sin(age * 0.15) + 1) / 2 * target.getHeight();
            circle(mc, target.getX(), target.getY() + h, target.getZ(), target.getWidth(), 12, age * 0.1, 0.6f);
        }

        boolean ground = p.isOnGround();
        if (Config.ON[3] && wasOnGround && !ground && p.getVelocity().y > 0)
            rings.add(new double[]{p.getX(), p.getY() + 0.05, p.getZ(), 0});
        wasOnGround = ground;
        rings.removeIf(r -> {
            r[3]++;
            circle(mc, r[0], r[1], r[2], 0.3 + r[3] * 0.15, 20, 0, 0.5f);
            return r[3] >= 8;
        });

        double dx = p.getX() - p.prevX, dz = p.getZ() - p.prevZ;
        if (Config.ON[4] && dx * dx + dz * dz > 0.005)
            dust(mc, p.getX() - dx * 2, p.getY() + 0.1, p.getZ() - dz * 2, 0.9f);

        // капелюх тільки від третьої особи, щоб не заважав огляду
        if (Config.ON[5] && !mc.options.getPerspective().isFirstPerson() && age % 2 == 0) {
            for (int layer = 0; layer < 4; layer++) {
                circle(mc, p.getX(), p.getY() + p.getHeight() + 0.05 + layer * 0.08, p.getZ(),
                       0.55 - layer * 0.15, 16 - layer * 4, age * 0.05, 0.35f);
            }
        }
    }

    private void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.ON[0] || mc.player == null || mc.options.hudHidden) return;
        int accent = 0xFF000000 | Config.rgb();
        int cx = ctx.getScaledWindowWidth() / 2;

        String info = "Nova  |  " + mc.getCurrentFps() + " FPS";
        int w = mc.textRenderer.getWidth(info) + 12;
        panel(ctx, cx - w / 2, 4, w, 16, accent);
        ctx.drawTextWithShadow(mc.textRenderer, info, cx - w / 2 + 6, 9, 0xFFFFFFFF);

        if (target != null) {
            int x = cx + 20, y = ctx.getScaledWindowHeight() / 2 + 20;
            panel(ctx, x, y, 120, 32, accent);
            ctx.drawTextWithShadow(mc.textRenderer,
                mc.textRenderer.trimToWidth(target.getName().getString(), 108), x + 6, y + 6, 0xFFFFFFFF);
            float hp = Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()));
            ctx.fill(x + 6, y + 20, x + 114, y + 26, 0xFF333333);
            ctx.fill(x + 6, y + 20, x + 6 + (int) (108 * hp), y + 26, accent);
        }
    }

    private void panel(DrawContext ctx, int x, int y, int w, int h, int accent) {
        ctx.fill(x, y, x + w, y + h, 0xA0101018);
        ctx.fill(x, y, x + w, y + 1, accent);
    }
}
