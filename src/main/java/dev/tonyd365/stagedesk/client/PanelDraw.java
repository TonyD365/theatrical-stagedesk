package dev.tonyd365.stagedesk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.tonyd365.stagedesk.StageDesk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Draws boxes and text in a desk's panel frame (u right, depth away, h up; 1/16 block units). */
public final class PanelDraw {

    public static final ResourceLocation WHITE = StageDesk.id("textures/misc/white.png");
    public static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT;

    private final PoseStack pose;
    private final MultiBufferSource buffers;

    /** Where this drawing goes instead of the screen (the web mirror): null when drawing for real. */
    private final Rec rec;

    private PanelDraw(PoseStack pose, MultiBufferSource buffers) {
        this.pose = pose;
        this.buffers = buffers;
        this.rec = null;
    }

    private PanelDraw(Rec rec) {
        this.pose = null;
        this.buffers = null;
        this.rec = rec;
    }

    /** A drawing that is written down as a list of shapes (for the web mirror) instead of drawn: same calls, same numbers. */
    public static PanelDraw recording(Rec rec) {
        return new PanelDraw(rec);
    }

    /**
     * The shapes of one drawing as JSON ops, each a short array: {@code [0,x0,x1,s0,s1,z,rgb]} a face of a monitor,
     * {@code [1,text,x,s,size,argb,width]} monitor text (top-left corner), {@code [2,u0,u1,d0,d1,h0,h1,rgb]} a box of the deck,
     * {@code [3,text,u,d,h,size,argb,width]} text lying on the deck (far-left corner). Tilted parts (the monitors on the deck's
     * drawing) are left out.
     */
    public static final class Rec {
        private final StringBuilder sb = new StringBuilder("[");
        private final boolean monitor;
        private final double uOff;
        private boolean skip;
        private int n;

        /** {@code monitor}: the drawing is one monitor's glass (u counted from {@code uOff}); else the deck seen from above. */
        public Rec(boolean monitor, double uOff) {
            this.monitor = monitor;
            this.uOff = uOff;
        }

        private static String num(double v) {
            double r = Math.round(v * 1000) / 1000.0;
            return r == Math.rint(r) && Math.abs(r) < 1e9 ? Long.toString((long) r) : Double.toString(r);
        }

        private static String str(String t) {
            StringBuilder o = new StringBuilder("\"");
            for (int i = 0; i < t.length(); i++) {
                char c = t.charAt(i);
                if (c == '"' || c == '\\') {
                    o.append('\\').append(c);
                } else if (c < 0x20) {
                    o.append(String.format("\\u%04x", (int) c));
                } else {
                    o.append(c);
                }
            }
            return o.append('"').toString();
        }

        private void op(String s) {
            if (skip) {
                return;
            }
            if (n++ > 0) {
                sb.append(',');
            }
            sb.append('[').append(s).append(']');
        }

        void face(double u0, double u1, double h0, double h1, double z, int rgb) {
            op("0," + num(u0 - uOff) + "," + num(u1 - uOff) + "," + num(h0) + "," + num(h1) + "," + num(z) + "," + (rgb & 0xFFFFFF));
        }

        void box(double u0, double u1, double d0, double d1, double h0, double h1, int rgb) {
            if (monitor) {
                face(u0, u1, h0, h1, d0, rgb);
            } else {
                op("2," + num(u0) + "," + num(u1) + "," + num(d0) + "," + num(d1) + "," + num(h0) + "," + num(h1) + "," + (rgb & 0xFFFFFF));
            }
        }

        void front(String t, double u, double h, double size, int argb) {
            op("1," + str(t) + "," + num(u - uOff) + "," + num(h) + "," + num(size) + "," + (argb & 0xFFFFFF) + "," + num(width(t, size)));
        }

        void top(String t, double u, double d, double h, double size, int argb) {
            op("3," + str(t) + "," + num(u) + "," + num(d) + "," + num(h) + "," + num(size) + "," + (argb & 0xFFFFFF) + "," + num(width(t, size)));
        }

        public String json() {
            return sb + "]";
        }
    }

    public static PanelDraw begin(PoseStack pose, MultiBufferSource buffers, Direction facing) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180F - facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);
        return new PanelDraw(pose, buffers);
    }

    /** Enters the frame of a tilted plane: its bottom edge at (depth d0, h0), leaning back {@code deg}; inside, h runs up the plane. */
    public void tilt(double d0, double h0, double deg) {
        if (rec != null) {
            rec.skip = true;
            return;
        }
        pose.pushPose();
        pose.translate(0, h0 / 16, d0 / 16);
        pose.mulPose(Axis.XP.rotationDegrees((float) deg));
    }

    /** Draws what follows scaled {@code k} across and in depth (not in height); undo with {@link #unscale()}. The web recording stays in the deck's own frame. */
    public void scale(double k) {
        if (rec != null) {
            return;
        }
        pose.pushPose();
        pose.translate(1, 0, 0); // u runs from x = 1 (u = 0) toward -x, so the deck grows from that edge, not from x = 0
        pose.scale((float) k, 1F, (float) k);
        pose.translate(-1, 0, 0);
    }

    public void unscale() {
        if (rec != null) {
            return;
        }
        pose.popPose();
    }

    /** Moves what follows {@code du} across (u); undo with {@link #untilt()}. */
    public void shift(double du) {
        if (rec != null) {
            return;
        }
        pose.pushPose();
        pose.translate(-du / 16, 0, 0);
    }

    /** What follows is moved by (du, dd, dh) and scaled by k about the origin; undo with {@link #untilt()}. */
    public void frame(double du, double dd, double dh, double k) {
        if (rec != null) {
            return;
        }
        pose.pushPose();
        pose.translate(-du / 16, dh / 16, dd / 16);
        pose.translate(1, 0, 0);
        pose.scale((float) k, (float) k, (float) k);
        pose.translate(-1, 0, 0);
    }

    public void untilt() {
        if (rec != null) {
            rec.skip = false;
            return;
        }
        pose.popPose();
    }

    public void end() {
        if (rec != null) {
            return;
        }
        pose.popPose();
    }

    public void box(double u0, double u1, double d0, double d1, double h0, double h1, int rgb, int light) {
        if (rec != null) {
            rec.box(u0, u1, d0, d1, h0, h1, rgb);
            return;
        }
        if (muted) {
            return;
        }
        float x0 = (float) ((16 - u1) / 16), x1 = (float) ((16 - u0) / 16);
        float y0 = (float) (h0 / 16), y1 = (float) (h1 / 16);
        float z0 = (float) (d0 / 16), z1 = (float) (d1 / 16);
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        quad(vc, m, n, light, r, g, b, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(vc, m, n, light, r * 8 / 10, g * 8 / 10, b * 8 / 10, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(vc, m, n, light, r * 7 / 10, g * 7 / 10, b * 7 / 10, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(vc, m, n, light, r * 7 / 10, g * 7 / 10, b * 7 / 10, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(vc, m, n, light, r * 7 / 10, g * 7 / 10, b * 7 / 10, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
    }

    /** A straight line of width {@code w} on the screen plane, from (ua, ha) to (ub, hb): smooth icon strokes. */
    public void line(double ua, double ha, double ub, double hb, double w, double depth, int rgb, int light) {
        double du = ub - ua, dh = hb - ha, len = Math.sqrt(du * du + dh * dh);
        if (len < 1e-6) {
            return;
        }
        if (rec != null) { // the web mirror has rectangles only: short squares along the line
            int n = (int) Math.ceil(len / (w * 0.7));
            for (int i = 0; i <= n; i++) {
                double u = ua + du * i / n, h = ha + dh * i / n;
                rec.face(u - w / 2, u + w / 2, h - w / 2, h + w / 2, depth, rgb);
            }
            return;
        }
        if (muted) {
            return;
        }
        double nu = -dh / len * w / 2, nh = du / len * w / 2;
        float z = (float) (depth / 16);
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        quad(vc, pose.last().pose(), pose.last().normal(), light, r, g, b, 0, 0, -1,
                (float) ((16 - (ua + nu)) / 16), (float) ((ha + nh) / 16), z, (float) ((16 - (ua - nu)) / 16), (float) ((ha - nh) / 16), z,
                (float) ((16 - (ub - nu)) / 16), (float) ((hb - nh) / 16), z, (float) ((16 - (ub + nu)) / 16), (float) ((hb + nh) / 16), z);
    }

    /** One flat face looking at the operator (for screen content: a fifth of a box's faces). */
    public void face(double u0, double u1, double h0, double h1, double depth, int rgb, int light) {
        if (rec != null) {
            rec.face(u0, u1, h0, h1, depth, rgb);
            return;
        }
        if (muted) {
            return;
        }
        float x0 = (float) ((16 - u1) / 16), x1 = (float) ((16 - u0) / 16);
        float y0 = (float) (h0 / 16), y1 = (float) (h1 / 16), z = (float) (depth / 16);
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        quad(vc, pose.last().pose(), pose.last().normal(), light, r, g, b, 0, 0, -1, x1, y1, z, x1, y0, z, x0, y0, z, x0, y1, z);
    }

    /** A picture (a registered texture) on a flat face looking at the operator, the part (tu0..tu1, tv0..tv1) of it. Not drawn for the
     * web mirror: returns false then, and the caller draws something else. */
    public boolean image(ResourceLocation tex, double u0, double u1, double h0, double h1, double depth, float tu0, float tv0, float tu1, float tv1, int light) {
        if (rec != null) {
            return false;
        }
        if (muted) {
            return true;
        }
        float x0 = (float) ((16 - u1) / 16), x1 = (float) ((16 - u0) / 16);
        float y0 = (float) (h0 / 16), y1 = (float) (h1 / 16), z = (float) (depth / 16);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        v(vc, m, n, light, 255, 255, 255, 0, 0, -1, x1, y1, z, tu0, tv0);
        v(vc, m, n, light, 255, 255, 255, 0, 0, -1, x1, y0, z, tu0, tv1);
        v(vc, m, n, light, 255, 255, 255, 0, 0, -1, x0, y0, z, tu1, tv1);
        v(vc, m, n, light, 255, 255, 255, 0, 0, -1, x0, y1, z, tu1, tv0);
        return true;
    }

    /** Nothing is drawn while set: the desk and what its displays show are kept apart, each skipping the other. */
    static boolean muted;

    /** Whether text is drawn (skipped from far away). */
    public static boolean drawText = true;

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int r, int g, int b, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        v(vc, m, n, light, r, g, b, nx, ny, nz, ax, ay, az, 0, 0);
        v(vc, m, n, light, r, g, b, nx, ny, nz, bx, by, bz, 0, 1);
        v(vc, m, n, light, r, g, b, nx, ny, nz, cx, cy, cz, 1, 1);
        v(vc, m, n, light, r, g, b, nx, ny, nz, dx, dy, dz, 1, 0);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int r, int g, int b, float nx, float ny, float nz,
                          float x, float y, float z, float u, float vv) {
        vc.vertex(m, x, y, z).color(r, g, b, 255).uv(u, vv).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    /** The desk's screen font (Inter, assets/stagedesk/font/eos.json); glyphs it lacks (CJK) come from the vanilla font. */
    public static final Style EOS = Style.EMPTY.withFont(StageDesk.id("eos"));

    private static FormattedCharSequence eos(String text) {
        return FormattedCharSequence.forward(text, EOS);
    }

    /** Width of {@code text} in model units at {@code size} (model units per 8 px line). */
    public static double width(String text, double size) {
        return Minecraft.getInstance().font.width(eos(text)) * size / 8.0;
    }

    /** Text on a vertical face looking at the operator; (u, h) is its top-left corner. */
    public void frontText(String text, double u, double h, double depth, double size, int argb) {
        if (rec != null) {
            rec.front(text, u, h, size, argb);
            return;
        }
        if (!drawText || muted) {
            return;
        }
        pose.pushPose();
        pose.translate((16 - u) / 16, h / 16, depth / 16 - 0.003);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        draw(text, size, argb);
    }

    /** Text lying on a top face, readable by the operator; (u, depth) is its far-left corner. */
    public void topText(String text, double u, double depth, double h, double size, int argb) {
        if (rec != null) {
            rec.top(text, u, depth, h, size, argb);
            return;
        }
        if (!drawText || muted) {
            return;
        }
        pose.pushPose();
        pose.translate((16 - u) / 16, h / 16 + 0.002, depth / 16);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        draw(text, size, argb);
    }

    private void draw(String text, double size, int argb) {
        float k = (float) (size / 8.0 / 16.0);
        pose.scale(k, -k, k);
        //? if >=1.20 {
        Minecraft.getInstance().font.drawInBatch(eos(text), 0, 0, argb, false, pose.last().pose(), buffers,
                Font.DisplayMode.POLYGON_OFFSET, 0, FULL_BRIGHT);
        //?} else
        /*Minecraft.getInstance().font.drawInBatch(eos(text), 0, 0, argb, false, pose.last().pose(), buffers, false, 0, FULL_BRIGHT);*/
        pose.popPose();
    }
}
