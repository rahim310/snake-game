package snake.resources;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

final class SpriteTools {
    private SpriteTools() {}

    private static final float TINT_MIN_SATURATION = 0.2f;   // greyer pixels (eyes, outlines) keep their color

    /** cover = keep the aspect ratio and crop the overflow. */
    static BufferedImage scale(BufferedImage src, int w, int h, boolean cover) {
        int dw = w;
        int dh = h;
        if (cover) {
            double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
            dw = (int) Math.ceil(src.getWidth() * s);
            dh = (int) Math.ceil(src.getHeight() * s);
        }

        BufferedImage out = blank(w, h);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        g.dispose();
        return out;
    }

    static BufferedImage rotate(BufferedImage src, double angle) {
        BufferedImage out = blank(src.getWidth(), src.getHeight());
        Graphics2D g = out.createGraphics();
        g.rotate(angle, src.getWidth() / 2.0, src.getHeight() / 2.0);
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    /** Shifts every saturated pixel to the given hue. */
    static BufferedImage tint(BufferedImage src, float hue) {
        if (src == null) return null;

        BufferedImage out = blank(src.getWidth(), src.getHeight());
        float[] hsb = new float[3];
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = argb >>> 24;
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);

                if (alpha != 0 && hsb[1] > TINT_MIN_SATURATION) {
                    int rgb = Color.HSBtoRGB(hue, Math.min(1f, hsb[1] * 1.1f), hsb[2]);
                    out.setRGB(x, y, (alpha << 24) | (rgb & 0xFFFFFF));
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static BufferedImage blank(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }
}
