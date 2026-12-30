package com.claimit.photo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Turns an uploaded picture into a small JPEG of about 200 KB. The picture is drawn again from its
 * pixels, so hidden data such as the GPS location is not carried over.
 */
public final class PhotoProcessor {

    static final int MAX_SIDE = 1200;
    static final int TARGET_BYTES = 200 * 1024;
    private static final long MAX_PIXELS = 100_000_000L;
    private static final float[] QUALITIES = {0.82f, 0.7f, 0.6f, 0.5f, 0.4f};

    private PhotoProcessor() {
    }

    public static byte[] toSmallJpeg(byte[] upload) {
        try {
            BufferedImage picture = read(upload);
            BufferedImage small = drawUpright(picture, ExifOrientation.read(upload));
            byte[] jpeg = null;
            for (float quality : QUALITIES) {
                jpeg = writeJpeg(small, quality);
                if (jpeg.length <= TARGET_BYTES) {
                    break;
                }
            }
            return jpeg;
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new InvalidPhotoException("This photo could not be read. Please try another JPG or PNG.");
        }
    }

    private static BufferedImage read(byte[] upload) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidPhotoException("Please upload a JPG or PNG photo.");
            }
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png")) {
                    throw new InvalidPhotoException("Please upload a JPG or PNG photo.");
                }
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw new InvalidPhotoException("This photo is too large. Please upload a smaller one.");
                }
                // Skip pixels while reading a huge photo, so it does not fill up the memory.
                int step = Math.max(1, Math.max(width, height) / (MAX_SIDE * 2));
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        }
    }

    /** Phones often save a photo sideways with a note saying how to turn it. This applies the note. */
    private static BufferedImage drawUpright(BufferedImage picture, int orientation) {
        int width = picture.getWidth();
        int height = picture.getHeight();
        boolean sideways = orientation >= 5;
        double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(width, height));
        int outWidth = Math.max(1, (int) Math.round((sideways ? height : width) * scale));
        int outHeight = Math.max(1, (int) Math.round((sideways ? width : height) * scale));

        AffineTransform transform = AffineTransform.getScaleInstance(scale, scale);
        transform.concatenate(switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
            default -> new AffineTransform();
        });

        BufferedImage result = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, outWidth, outHeight);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(picture, transform, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private static byte[] writeJpeg(BufferedImage picture, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.write(null, new IIOImage(picture, null, null), param);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
