package com.mycompany.dermacitas.util;

import java.security.SecureRandom;

/** Creates strong temporary passwords for CU-03, CU-04 and CU-07. */
public final class TemporaryPasswordGenerator {
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String ALL = UPPER + LOWER + DIGITS;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPasswordGenerator() {
    }

    public static char[] generate() {
        char[] result = new char[12];
        result[0] = pick(UPPER);
        result[1] = pick(LOWER);
        result[2] = pick(DIGITS);
        for (int i = 3; i < result.length; i++) {
            result[i] = pick(ALL);
        }
        for (int i = result.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char current = result[i];
            result[i] = result[j];
            result[j] = current;
        }
        return result;
    }

    private static char pick(String alphabet) {
        return alphabet.charAt(RANDOM.nextInt(alphabet.length()));
    }
}
