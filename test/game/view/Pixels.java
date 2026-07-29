package game.view;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Pixel comparisons for the view tests. Every method grabs each image's raster in one
 * call rather than asking for pixels one at a time: the scene canvas is over a million
 * pixels, and per-pixel {@code getRGB} turned the suite into a half-minute affair.
 */
final class Pixels {

    private Pixels() {}

    static int[] of(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    static int countDifferences(BufferedImage a, BufferedImage b) {
        int[] left = of(a);
        int[] right = of(b);
        if (left.length != right.length) {
            throw new IllegalArgumentException("images differ in size, so they cannot be compared pixelwise");
        }
        int count = 0;
        for (int i = 0; i < left.length; i++) {
            if (left[i] != right[i]) count++;
        }
        return count;
    }

    static boolean identical(BufferedImage a, BufferedImage b) {
        return a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight() && countDifferences(a, b) == 0;
    }

    /** True when any pixel differs from {@code rgb}. */
    static boolean anyPixelDiffersFrom(BufferedImage image, int rgb) {
        for (int pixel : of(image)) {
            if (pixel != rgb) return true;
        }
        return false;
    }

    /** Bounding box of every differing pixel, or null when the images match. */
    static Rectangle changedBounds(BufferedImage a, BufferedImage b) {
        int[] left = of(a);
        int[] right = of(b);
        int width = a.getWidth();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        for (int i = 0; i < left.length; i++) {
            if (left[i] != right[i]) {
                int x = i % width;
                int y = i / width;
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }
        return maxX < 0 ? null : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** True when any pixel inside {@code region} differs between the two images. */
    static boolean differsInside(BufferedImage a, BufferedImage b, Rectangle region) {
        int[] left = a.getRGB(region.x, region.y, region.width, region.height, null, 0, region.width);
        int[] right = b.getRGB(region.x, region.y, region.width, region.height, null, 0, region.width);
        for (int i = 0; i < left.length; i++) {
            if (left[i] != right[i]) return true;
        }
        return false;
    }
}
