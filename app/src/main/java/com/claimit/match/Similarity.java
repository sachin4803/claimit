package com.claimit.match;

import java.nio.ByteBuffer;
import java.util.Locale;

/** Step 2 of matching: a score for how alike two reports are. */
public final class Similarity {

    // Starting values. Adjust them only with the "adjust" part of the evaluation data.
    static final double SAME_NAME = 0.25;
    static final double SAME_COLOUR = 0.05;
    static final double SAME_BRAND = 0.05;

    private Similarity() {
    }

    /**
     * Closeness in meaning, plus a little for the same name, colour or brand. A different colour is
     * not punished, because two people may see the same colour differently.
     */
    public static double score(ItemFacts a, float[] meaningOfA, ItemFacts b, float[] meaningOfB) {
        double score = cosine(meaningOfA, meaningOfB);
        score += same(a.name(), b.name()) ? SAME_NAME : 0;
        score += same(a.colour(), b.colour()) ? SAME_COLOUR : 0;
        score += same(a.brand(), b.brand()) ? SAME_BRAND : 0;
        return score;
    }

    static double cosine(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("The two vectors have different lengths");
        }
        double dot = 0;
        double lengthA = 0;
        double lengthB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            lengthA += a[i] * a[i];
            lengthB += b[i] * b[i];
        }
        return lengthA == 0 || lengthB == 0 ? 0 : dot / Math.sqrt(lengthA * lengthB);
    }

    private static boolean same(String a, String b) {
        return a != null && b != null && !tidy(a).isEmpty() && tidy(a).equals(tidy(b));
    }

    private static String tidy(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    public static byte[] toBytes(float[] vector) {
        ByteBuffer buffer = ByteBuffer.allocate(vector.length * Float.BYTES);
        buffer.asFloatBuffer().put(vector);
        return buffer.array();
    }

    public static float[] fromBytes(byte[] bytes) {
        float[] vector = new float[bytes.length / Float.BYTES];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(vector);
        return vector;
    }
}
