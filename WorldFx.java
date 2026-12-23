package nova;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class WorldFx {
    private static class Spark { Vec3d pos, vel; int age; }
    private static class Ring { Vec3d pos; int age; }
    private static class Dot { Vec3d pos; int age; }

    private final List<Spark> sparks = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final List<Dot> trail = new ArrayList<>();

    private BufferBuilder buf;
    private Matrix4f matrix;
    private Vec3d cam;

    public void clear() { sparks.clear(); rings.clear(); trail.clear(); }

    public void burst(LivingEntity e) {
        for (int i = 0; i < 18; i++) {
            Spark s = new Spark();
            s.pos = new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.6, e.getZ());
            s.vel = new Vec3d(Math.random() - 0.5, Math.random() - 0.3, Math.random() - 0.5).multiply(0.35);
            sparks.add(s);
        }
    }

    public void ring(Vec3d pos) { Ring r = new Ring(); r.pos = pos; rings.add(r); }

    public void trail(Vec3d pos) { Dot d = new Dot(); d.pos = pos; trail.add(d); }

    public void tick() {
        sparks.removeIf(s -> {
            s.pos = s.pos.add(s.vel);
            s.vel = s.vel.multiply(0.86).add(0, -0.012, 0);
            return ++s.age > 16;
        });
        rings.removeIf(r -> ++r.age > 14);
        trail.removeIf(d -> ++d.age > 12);
    }

    private void v(Vec3d p, int color) {
        buf.vertex(matrix, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(color);
    }

    private void quad(Vec3d a, int ca, Vec3d b, int cb, Vec3d c, int cc, Vec3d d, int cd) {
        v(a, ca); v(b, cb); v(c, cc); v(d, cd);
    }

    /** Плоске кільце зі згасанням до обох країв; height задає нахил (конус). */
    private void band(Vec3d o, double inner, double outer, double height, int alphaIn, int alphaOut, double spin) {
        for (int i = 0; i < 48; i++) {
            double t = i / 48.0, n = (i + 1) / 48.0;
            double a = t * Math.PI * 2, b = n * Math.PI * 2;
            quad(o.add(Math.cos(a) * inner, height, Math.sin(a) * inner), Config.color(t + spin, alphaIn),
                 o.add(Math.cos(a) * outer, 0, Math.sin(a) * outer), Config.color(t + spin, alphaOut),
                 o.add(Math.cos(b) * outer, 0, Math.sin(b) * outer), Config.color(n + spin, alphaOut),
                 o.add(Math.cos(b) * inner, height, Math.sin(b) * inner), Config.color(n + spin, alphaIn));
        }
    }

    public void render(WorldRenderContext context, LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || context.matrixStack() == null) return;
        Camera camera = context.camera();
        cam = camera.getPos();
        matrix = context.matrixStack().peek().getPositionMatrix();
        float delta = context.tickCounter().getTickDelta(false);
        double time = System.currentTimeMillis() / 1000.0;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        if (target != null && Config.ON[2]) {
            double wave = Math.sin(time * 2.5);
            double h = (wave + 1) / 2 * target.getHeight();
            double r = target.getWidth() * 0.9;
            Vec3d o = target.getLerpedPos(delta).add(0, h, 0);
            double tail = -Math.cos(time * 2.5) * 0.35;
            // світна стіна, що тягнеться за кільцем
            band(o, r, r, tail, 0, 140, time * 0.3);
            band(o, r - 0.03, r + 0.03, 0, 255, 255, time * 0.3);
        }

        if (Config.ON[3]) for (Ring ring : rings) {
            double p = (ring.age + delta) / 15.0;
            double r = 0.3 + (1 - Math.pow(1 - p, 3)) * 1.6;
            int alpha = (int) (230 * (1 - p));
            band(ring.pos, r * 0.6, r, 0, 0, alpha, p);
            band(ring.pos, r, r + 0.06, 0, alpha, 0, p);
        }

        if (Config.ON[4]) for (int i = 1; i < trail.size(); i++) {
            Dot a = trail.get(i - 1), b = trail.get(i);
            if (a.pos.squaredDistanceTo(b.pos) > 4) continue;
            int ca = Config.color(i / 12.0, 150 - a.age * 12), cb = Config.color((i + 1) / 12.0, 150 - b.age * 12);
            quad(a.pos, ca, b.pos, cb, b.pos.add(0, 0.6, 0), cb & 0xFFFFFF, a.pos.add(0, 0.6, 0), ca & 0xFFFFFF);
        }

        if (Config.ON[5] && !mc.options.getPerspective().isFirstPerson()) {
            Vec3d o = mc.player.getLerpedPos(delta).add(0, mc.player.getHeight() - 0.05, 0);
            band(o, 0.01, 0.65, 0.3, 200, 110, time * 0.2);
            band(o, 0.63, 0.68, 0, 255, 255, time * 0.2);
        }

        if (Config.ON[1]) {
            Vector3f right = new Vector3f(1, 0, 0).rotate(camera.getRotation());
            Vector3f up = new Vector3f(0, 1, 0).rotate(camera.getRotation());
            for (Spark s : sparks) {
                Vec3d p = s.pos.add(s.vel.multiply(delta));
                double fade = Math.max(0, 1 - (s.age + delta) / 17.0);
                for (int layer = 0; layer < 2; layer++) {
                    double size = (layer == 0 ? 0.14 : 0.05) * (0.4 + fade);
                    int c = Config.color(s.vel.x * 3, (int) ((layer == 0 ? 90 : 255) * fade));
                    Vec3d x = new Vec3d(right.x, right.y, right.z).multiply(size);
                    Vec3d y = new Vec3d(up.x, up.y, up.z).multiply(size);
                    quad(p.add(x), c, p.add(y), c, p.subtract(x), c, p.subtract(y), c);
                }
            }
        }

        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
