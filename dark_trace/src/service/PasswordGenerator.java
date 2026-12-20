package service;

import java.security.SecureRandom;

/*
 * Generates a genuinely random password.
 * It is NOT derived from the user's password, because predictable
 * transformations (a -> @, o -> 0 ...) are exactly what attackers try first.
 */
public final class PasswordGenerator {

    private static final String UPPER   = "ABCDEFGHJKLMNPQRSTUVWXYZ";   // no I, O
    private static final String LOWER   = "abcdefghijkmnopqrstuvwxyz";  // no l
    private static final String DIGITS  = "23456789";                   // no 0, 1
    private static final String SYMBOLS = "!@#$%^&*-_=+?";
    private static final String ALL     = UPPER + LOWER + DIGITS + SYMBOLS;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGenerator() { }

    public static String generate(int length) {

        if (length < 12)
            length = 12;

        char[] out = new char[length];

        // Guarantee one of each class
        out[0] = pick(UPPER);
        out[1] = pick(LOWER);
        out[2] = pick(DIGITS);
        out[3] = pick(SYMBOLS);

        for (int i = 4; i < length; i++)
            out[i] = pick(ALL);

        // Fisher-Yates shuffle so the guaranteed characters aren't always first
        for (int i = length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = out[i];
            out[i] = out[j];
            out[j] = tmp;
        }

        return new String(out);
    }

    private static char pick(String chars) {
        return chars.charAt(RANDOM.nextInt(chars.length()));
    }
}
