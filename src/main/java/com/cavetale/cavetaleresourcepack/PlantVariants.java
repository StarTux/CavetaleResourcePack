package com.cavetale.cavetaleresourcepack;

import com.cavetale.farming.PlantVariant;
import java.awt.image.BufferedImage;

/**
 * Bake pest damage into copies of crop textures. The result depends
 * only on the texture and its name, so rebuilding the pack does not
 * change it.
 */
public final class PlantVariants {
    private static final int MILDEW_COLOR = 0xECEEE4;

    private PlantVariants() { }

    public static BufferedImage make(final BufferedImage source, final PlantVariant variant, final String name) {
        final BufferedImage image = copy(source);
        final int seed = name.hashCode();
        switch (variant) {
        case MILDEW -> mildew(image, seed);
        case CHEWED -> chewed(image, seed);
        case NIBBLED -> nibbled(image, seed);
        default -> { }
        }
        return image;
    }

    private static BufferedImage copy(final BufferedImage source) {
        final BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y += 1) {
            for (int x = 0; x < source.getWidth(); x += 1) {
                result.setRGB(x, y, source.getRGB(x, y));
            }
        }
        return result;
    }

    /** A stable pseudo-random number from 0 to 99. */
    private static int roll(final int seed, final int x, final int y, final int salt) {
        int h = seed ^ (x * 73856093) ^ (y * 19349663) ^ (salt * 83492791);
        h ^= h >>> 16;
        h *= 0x45d9f3b;
        h ^= h >>> 16;
        return Math.floorMod(h, 100);
    }

    private static boolean opaque(final BufferedImage image, final int x, final int y) {
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) return false;
        return (image.getRGB(x, y) >>> 24) != 0;
    }

    /** Pale patches, blended so the shape of the leaf stays visible. */
    private static void mildew(final BufferedImage image, final int seed) {
        for (int y = 0; y < image.getHeight(); y += 1) {
            for (int x = 0; x < image.getWidth(); x += 1) {
                if (!opaque(image, x, y)) continue;
                if (roll(seed, x / 2, y / 2, 1) >= 35 || roll(seed, x, y, 2) >= 70) continue;
                final int argb = image.getRGB(x, y);
                image.setRGB(x, y, (argb & 0xFF000000) | blend(argb & 0xFFFFFF, MILDEW_COLOR, 0.75));
            }
        }
    }

    private static int blend(final int a, final int b, final double amount) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            final int ca = (a >> shift) & 0xFF;
            final int cb = (b >> shift) & 0xFF;
            result |= ((int) Math.round(ca + (cb - ca) * amount)) << shift;
        }
        return result;
    }

    /** Small holes, away from the stems at the bottom. */
    private static void chewed(final BufferedImage image, final int seed) {
        final int stems = image.getHeight() * 3 / 4;
        for (int y = 0; y < stems; y += 1) {
            for (int x = 0; x < image.getWidth(); x += 1) {
                if (!opaque(image, x, y)) continue;
                if (roll(seed, x / 2, y / 2, 3) < 16 || roll(seed, x, y, 4) < 8) {
                    image.setRGB(x, y, 0);
                }
            }
        }
    }

    /** Bites from the tops of the leaves, a layer or two deep. */
    private static void nibbled(final BufferedImage image, final int seed) {
        int top = image.getHeight();
        int bottom = 0;
        for (int y = 0; y < image.getHeight(); y += 1) {
            for (int x = 0; x < image.getWidth(); x += 1) {
                if (!opaque(image, x, y)) continue;
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
        }
        final int limit = top + (bottom - top + 1) * 7 / 10;
        for (int pass = 0; pass < 2; pass += 1) {
            final boolean[] bite = new boolean[image.getWidth() * image.getHeight()];
            for (int y = top; y < limit; y += 1) {
                for (int x = 0; x < image.getWidth(); x += 1) {
                    if (!opaque(image, x, y)) continue;
                    if (!opaque(image, x, y - 1) && roll(seed, x, y, 5 + pass) < (pass == 0 ? 55 : 35)) bite[y * image.getWidth() + x] = true;
                }
            }
            for (int i = 0; i < bite.length; i += 1) {
                if (bite[i]) image.setRGB(i % image.getWidth(), i / image.getWidth(), 0);
            }
        }
    }
}
