package com.claimit.photo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class PhotoProcessorTest {

    @Test
    void makesLargePhotoSmall() throws IOException {
        BufferedImage result = decode(PhotoProcessor.toSmallJpeg(picture(4000, 3000, "png")));
        assertEquals(1200, result.getWidth());
        assertEquals(900, result.getHeight());
    }

    @Test
    void turnsSidewaysPhotoUprightAndDropsHiddenData() throws IOException {
        byte[] upload = withOrientation(picture(800, 400, "jpg"), 6);
        assertEquals(6, ExifOrientation.read(upload));

        byte[] result = PhotoProcessor.toSmallJpeg(upload);
        BufferedImage picture = decode(result);
        assertEquals(400, picture.getWidth());
        assertEquals(800, picture.getHeight());
        assertTrue(!new String(result, StandardCharsets.ISO_8859_1).contains("Exif"));
    }

    @Test
    void refusesFilesThatAreNotPhotos() {
        assertThrows(InvalidPhotoException.class,
                () -> PhotoProcessor.toSmallJpeg("<script>".getBytes(StandardCharsets.UTF_8)));
    }

    private static byte[] picture(int width, int height, String format) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, bytes);
        return bytes.toByteArray();
    }

    private static BufferedImage decode(byte[] bytes) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    /** Adds the small note a phone writes when it is held sideways. */
    private static byte[] withOrientation(byte[] jpeg, int orientation) {
        byte[] note = {(byte) 0xFF, (byte) 0xE1, 0, 34, 'E', 'x', 'i', 'f', 0, 0,
                'M', 'M', 0, 42, 0, 0, 0, 8, 0, 1,
                0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) orientation, 0, 0, 0, 0, 0, 0};
        byte[] result = new byte[jpeg.length + note.length];
        System.arraycopy(jpeg, 0, result, 0, 2);
        System.arraycopy(note, 0, result, 2, note.length);
        System.arraycopy(jpeg, 2, result, 2 + note.length, jpeg.length - 2);
        return result;
    }
}
