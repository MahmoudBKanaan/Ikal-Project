package com.ikal.ops.content.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Server-side image header inspection; client-reported dimensions are never trusted. */
public record HeroImageDimensions(int width, int height) {
    public static final int ASPECT_WIDTH = 4970;
    public static final int ASPECT_HEIGHT = 2297;
    public static final double ASPECT_TOLERANCE = 0.01d;

    public HeroImageDimensions {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("hero image dimensions must be positive");
        }
    }

    public static HeroImageDimensions inspect(byte[] content, String contentType) {
        if (content == null || content.length < 12) {
            throw new IllegalArgumentException("hero image content is invalid");
        }
        String normalized = contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
        HeroImageDimensions dimensions = switch (normalized) {
            case "image/webp" -> inspectWebp(content);
            case "image/png", "image/jpeg" -> inspectWithImageIo(content);
            default -> throw new IllegalArgumentException("hero image must be PNG, JPEG, or WebP");
        };
        dimensions.requireCurrentAspectRatio();
        return dimensions;
    }

    public void requireCurrentAspectRatio() {
        double expected = (double) ASPECT_WIDTH / ASPECT_HEIGHT;
        double actual = (double) width / height;
        if (Math.abs(actual - expected) > expected * ASPECT_TOLERANCE) {
            throw new IllegalArgumentException(
                    "hero image aspect ratio must match 4970:2297 (approximately 2.16:1)");
        }
    }

    private static HeroImageDimensions inspectWithImageIo(byte[] content) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
            if (image == null) {
                throw new IllegalArgumentException("hero image content is invalid");
            }
            return new HeroImageDimensions(image.getWidth(), image.getHeight());
        } catch (IOException exception) {
            throw new IllegalArgumentException("hero image content is invalid", exception);
        }
    }

    private static HeroImageDimensions inspectWebp(byte[] content) {
        if (!ascii(content, 0, "RIFF") || !ascii(content, 8, "WEBP")) {
            throw new IllegalArgumentException("hero WebP header is invalid");
        }
        if (ascii(content, 12, "VP8X") && content.length >= 30) {
            return new HeroImageDimensions(1 + littleEndian24(content, 24),
                    1 + littleEndian24(content, 27));
        }
        if (ascii(content, 12, "VP8L") && content.length >= 25 && unsigned(content[20]) == 0x2f) {
            int b1 = unsigned(content[21]);
            int b2 = unsigned(content[22]);
            int b3 = unsigned(content[23]);
            int b4 = unsigned(content[24]);
            int width = 1 + (((b2 & 0x3f) << 8) | b1);
            int height = 1 + (((b4 & 0x0f) << 10) | (b3 << 2) | ((b2 & 0xc0) >> 6));
            return new HeroImageDimensions(width, height);
        }
        if (ascii(content, 12, "VP8 ") && content.length >= 30
                && unsigned(content[23]) == 0x9d
                && unsigned(content[24]) == 0x01
                && unsigned(content[25]) == 0x2a) {
            int width = (unsigned(content[26]) | unsigned(content[27]) << 8) & 0x3fff;
            int height = (unsigned(content[28]) | unsigned(content[29]) << 8) & 0x3fff;
            return new HeroImageDimensions(width, height);
        }
        throw new IllegalArgumentException("hero WebP dimensions are unavailable");
    }

    private static boolean ascii(byte[] value, int offset, String expected) {
        if (offset < 0 || value.length < offset + expected.length()) return false;
        for (int index = 0; index < expected.length(); index++) {
            if (unsigned(value[offset + index]) != expected.charAt(index)) return false;
        }
        return true;
    }

    private static int littleEndian24(byte[] value, int offset) {
        return unsigned(value[offset])
                | unsigned(value[offset + 1]) << 8
                | unsigned(value[offset + 2]) << 16;
    }

    private static int unsigned(byte value) {
        return value & 0xff;
    }
}
