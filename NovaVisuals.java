package nova;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class NovaVisuals implements ClientModInitializer {
    private final WorldFx fx = new WorldFx();
    private KeyBinding menuKey;
    private LivingEntity target;
    private int targetTicks;
    private float shownHp = 1;
    private boolean wasOnGround = true;

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Меню Nova", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "Nova Visuals"));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player
                    && entity instanceof LivingEntity living && living.isAlive()) {
                if (target != living) shownHp = 1;
                target = living;
                targetTicks = 100;
                if (Config.ON[1]) fx.burst(living);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> fx.render(context, target));
        HudRenderCallback.EVENT.register((ctx, counter) -> hud(ctx));
    }

    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        if (mc.player == null || mc.world == null) {
            target = null;
            fx.clear();
            return;
        }
        if (mc.isPaused()) return;
        var p = mc.player;
        fx.tick();

        if (target != null && (--targetTicks <= 0 || !target.isAlive() || target.getWorld() != mc.world
                || p.distanceTo(target) > 8 || !p.canSee(target))) target = null;

        boolean ground = p.isOnGround();
        if (wasOnGround && !ground && p.getVelocity().y > 0) fx.ring(new Vec3d(p.getX(), p.prevY + 0.05, p.getZ()));
        wasOnGround = ground;

        double dx = p.getX() - p.prevX, dz = p.getZ() - p.prevZ;
        if (dx * dx + dz * dz > 0.003) fx.trail(new Vec3d(p.prevX, p.prevY + 0.05, p.prevZ));
    }

    private void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.ON[0] || mc.player == null || mc.options.hudHidden) return;
        var tr = mc.textRenderer;
        int cx = ctx.getScaledWindowWidth() / 2;

        PlayerListEntry self = mc.getNetworkHandler() == null ? null
            : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        String info = mc.getCurrentFps() + " FPS  •  " + (self == null ? 0 : self.getLatency()) + " ms";
        int w = tr.getWidth("NOVA") + tr.getWidth(info) + 30;
        Ui.round(ctx, cx - w / 2, 4, w, 18, 9, 0xC00E0E14);
        ctx.drawTextWithShadow(tr, "NOVA", cx - w / 2 + 10, 9, Config.color(System.currentTimeMillis() / 3000.0, 255));
        ctx.drawTextWithShadow(tr, info, cx - w / 2 + 20 + tr.getWidth("NOVA"), 9, 0xFFE5E7EB);

        if (target == null) return;
        int x = cx + 16, y = ctx.getScaledWindowHeight() / 2 + 16;
        float hp = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
        shownHp += (hp - shownHp) * 0.08f;
        Ui.round(ctx, x, y, 144, 42, 8, 0xD00E0E14);
        if (target instanceof AbstractClientPlayerEntity other) {
            PlayerSkinDrawer.draw(ctx, other.getSkinTextures(), x + 6, y + 6, 30);
        } else {
            Ui.round(ctx, x + 6, y + 6, 30, 30, 6, 0xFF1F1F2B);
            ctx.drawCenteredTextWithShadow(tr, "?", x + 21, y + 17, Config.color(0, 255));
        }
        ctx.drawTextWithShadow(tr, tr.trimToWidth(target.getName().getString(), 96), x + 42, y + 8, 0xFFFFFFFF);
        ctx.drawTextWithShadow(tr, String.format("%.1f HP", target.getHealth()), x + 42, y + 20, 0xFFAAAAB8);
        Ui.round(ctx, x + 42, y + 32, 96, 4, 2, 0xFF2A2A36);
        ctx.fill(x + 42, y + 32, x + 42 + (int) (96 * Math.max(hp, shownHp)), y + 36, 0x80FFFFFF);
        Ui.bar(ctx, x + 42, y + 32, (int) (96 * hp), 4);
    }
}
