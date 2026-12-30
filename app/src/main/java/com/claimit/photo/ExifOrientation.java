package com.claimit.photo;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Reads the "which way is up" number (1 to 8) that phones store inside a JPEG. */
final class ExifOrientation {

    private static final int NORMAL = 1;
    private static final int ORIENTATION_TAG = 0x0112;

    private ExifOrientation() {
    }

    static int read(byte[] file) {
        try {
            return find(ByteBuffer.wrap(file));
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            return NORMAL; // damaged or unusual data: show the photo as it is
        }
    }

    private static int find(ByteBuffer data) {
        if (data.capacity() < 4 || (data.getShort(0) & 0xFFFF) != 0xFFD8) {
            return NORMAL; // not a JPEG
        }
        int position = 2;
        while (position + 4 <= data.capacity()) {
            int marker = data.getShort(position) & 0xFFFF;
            if ((marker & 0xFF00) != 0xFF00 || marker == 0xFFDA) {
                return NORMAL; // reached the picture itself
            }
            int length = data.getShort(position + 2) & 0xFFFF;
            // "Exif" followed by two zero bytes
            if (marker == 0xFFE1 && length >= 16 && data.getInt(position + 4) == 0x45786966) {
                return readTag(data, position + 10);
            }
            position += 2 + length;
        }
        return NORMAL;
    }

    private static int readTag(ByteBuffer data, int start) {
        ByteBuffer tiff = data.duplicate();
        tiff.order(data.getShort(start) == 0x4949 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
        int directory = start + tiff.getInt(start + 4);
        int entries = tiff.getShort(directory) & 0xFFFF;
        for (int i = 0; i < entries; i++) {
            int entry = directory + 2 + i * 12;
            if ((tiff.getShort(entry) & 0xFFFF) == ORIENTATION_TAG) {
                int value = tiff.getShort(entry + 8) & 0xFFFF;
                return value >= 1 && value <= 8 ? value : NORMAL;
            }
        }
        return NORMAL;
    }
}
