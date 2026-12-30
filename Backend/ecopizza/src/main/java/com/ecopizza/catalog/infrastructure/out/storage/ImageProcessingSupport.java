package com.ecopizza.catalog.infrastructure.out.storage;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Utilidad compartida de redimensionado y codificación de imágenes para adaptadores de almacenamiento.
 */
final class ImageProcessingSupport {

    record EncodedImage(byte[] bytes, String extension, String mimeType) {
    }

    private ImageProcessingSupport() {
    }

    static String getExtension(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        }
        return ".jpg";
    }

    static String getFormatName(String extension) {
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case ".png" -> "png";
            case ".gif" -> "gif";
            case ".webp" -> "webp";
            default -> "jpg";
        };
    }

    static String getMimeType(String extension) {
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case ".png" -> "image/png";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    static BufferedImage resizeImage(BufferedImage original, int targetWidth, int targetHeight) {
        int origWidth = original.getWidth();
        int origHeight = original.getHeight();
        if (origWidth <= targetWidth && origHeight <= targetHeight) {
            return original;
        }
        double widthRatio = (double) targetWidth / origWidth;
        double heightRatio = (double) targetHeight / origHeight;
        double ratio = Math.min(widthRatio, heightRatio);

        int newWidth = Math.max(1, (int) (origWidth * ratio));
        int newHeight = Math.max(1, (int) (origHeight * ratio));

        int imageType = original.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage resized = new BufferedImage(newWidth, newHeight, imageType);

        Graphics2D g2d = resized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
        g2d.dispose();

        return resized;
    }

    static BufferedImage resizeImageExact(BufferedImage original, int width, int height) {
        int imageType = original.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage resized = new BufferedImage(Math.max(1, width), Math.max(1, height), imageType);

        Graphics2D g2d = resized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(original, 0, 0, width, height, null);
        g2d.dispose();

        return resized;
    }

    static EncodedImage encodeImageBytes(BufferedImage image, String extension) throws IOException {
        String formatName = getFormatName(extension);
        BufferedImage targetImage = image;
        if ("jpg".equalsIgnoreCase(formatName) && image.getColorModel().hasAlpha()) {
            targetImage = toRgbImage(image);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        if (ImageIO.write(targetImage, formatName, baos)) {
            return new EncodedImage(baos.toByteArray(), extension, getMimeType(extension));
        }

        BufferedImage rgbImage = targetImage.getColorModel().hasAlpha() ? toRgbImage(targetImage) : targetImage;
        ByteArrayOutputStream fallbackBaos = new ByteArrayOutputStream();
        ImageIO.write(rgbImage, "jpg", fallbackBaos);
        return new EncodedImage(fallbackBaos.toByteArray(), ".jpg", "image/jpeg");
    }

    private static BufferedImage toRgbImage(BufferedImage source) {
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, source.getWidth(), source.getHeight());
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return rgb;
    }
}
