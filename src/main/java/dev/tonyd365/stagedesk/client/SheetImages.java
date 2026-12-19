package dev.tonyd365.stagedesk.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.tonyd365.stagedesk.desk.SheetFree;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** The background pictures of Magic Sheets, read once from config/stagedesk/magicsheets and kept as a coarse grid of colours (a block is a quarter cell). */
final class SheetImages {
    /** The picture as blocks: width, height and 0xAARRGGBB per block. */
    record Img(int w, int h, int[] rgb) {
    }

    private static final Map<String, Img> CACHE = new HashMap<>();
    private static final Map<String, Long> FAILED = new HashMap<>();
    /** The sheet is 15 cells of 2.85 wide: 60 blocks across; a block is 0.7125 x 0.575 units. */
    private static final int BLOCKS_W = 60;
    private static final double BLOCK_ASPECT = 0.7125 / 0.575;

    /** A picture as a real texture at its full size. */
    record Tex(ResourceLocation id, int w, int h) {
    }

    private static final Map<String, Tex> TEX = new HashMap<>();
    private static final Map<String, Long> TEX_FAILED = new HashMap<>();

    /** The picture of this file as a registered texture (full resolution, true colours), or null while it cannot be read. */
    static Tex texture(String name) {
        Tex t = TEX.get(name);
        if (t != null) {
            return t;
        }
        Long failed = TEX_FAILED.get(name);
        if (failed != null && System.currentTimeMillis() - failed < 5000) {
            return null;
        }
        try {
            if (name.contains("/") || name.contains("\\") || name.contains("..")) {
                throw new IllegalArgumentException(name);
            }
            Path p = SheetFree.picDir().resolve(name);
            try (InputStream in = Files.newInputStream(p)) {
                NativeImage src = NativeImage.read(in);
                DynamicTexture dt = new DynamicTexture(src); // the texture owns the image from here
                dt.setFilter(true, false);
                ResourceLocation id = new ResourceLocation("stagedesk", "dynamic/sheetbg_" + Integer.toHexString(name.hashCode()) + "_" + TEX.size());
                Minecraft.getInstance().getTextureManager().register(id, dt);
                t = new Tex(id, src.getWidth(), src.getHeight());
            }
            TEX.put(name, t);
            return t;
        } catch (Exception | LinkageError x) {
            TEX_FAILED.put(name, System.currentTimeMillis());
            return null;
        }
    }

    private SheetImages() {
    }

    static Img get(String name) {
        Img i = CACHE.get(name);
        if (i != null) {
            return i;
        }
        Long failed = FAILED.get(name);
        if (failed != null && System.currentTimeMillis() - failed < 5000) {
            return null;
        }
        try {
            if (name.contains("/") || name.contains("\\") || name.contains("..")) {
                throw new IllegalArgumentException(name);
            }
            Path p = SheetFree.picDir().resolve(name);
            try (InputStream in = Files.newInputStream(p); NativeImage src = NativeImage.read(in)) {
                i = shrink(src);
            }
            CACHE.put(name, i);
            return i;
        } catch (Exception | LinkageError x) {
            FAILED.put(name, System.currentTimeMillis());
            return null;
        }
    }

    private static Img shrink(NativeImage src) {
        int w = BLOCKS_W, h = Math.max(1, Math.min(240, (int) Math.round(BLOCKS_W * (double) src.getHeight() / src.getWidth() * BLOCK_ASPECT)));
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            int y0 = y * src.getHeight() / h, y1 = Math.max(y0 + 1, (y + 1) * src.getHeight() / h);
            for (int x = 0; x < w; x++) {
                int x0 = x * src.getWidth() / w, x1 = Math.max(x0 + 1, (x + 1) * src.getWidth() / w);
                long r = 0, g = 0, b = 0, a = 0, n = 0;
                for (int yy = y0; yy < y1; yy += Math.max(1, (y1 - y0) / 4)) {
                    for (int xx = x0; xx < x1; xx += Math.max(1, (x1 - x0) / 4)) {
                        int v = src.getPixelRGBA(xx, yy); // ABGR
                        r += v & 255;
                        g += v >> 8 & 255;
                        b += v >> 16 & 255;
                        a += v >>> 24;
                        n++;
                    }
                }
                out[y * w + x] = (int) (a / n) << 24 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
            }
        }
        return new Img(w, h, out);
    }
}
