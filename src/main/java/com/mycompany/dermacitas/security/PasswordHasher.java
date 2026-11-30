package com.mycompany.dermacitas.security;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

/** Hashes and verifies passwords with BCrypt. */
public final class PasswordHasher {
    private static final int BCRYPT_COST = 12;
    private static final Pattern BCRYPT_HASH =
            Pattern.compile("\\$2a\\$(\\d{2})\\$[./A-Za-z0-9]{53}");

    private PasswordHasher() {
    }

    public static String hash(char[] password) {
        if (password == null) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        return BCrypt.hashpw(new String(password), BCrypt.gensalt(BCRYPT_COST));
    }

    public static boolean matches(char[] password, String encoded) {
        if (password == null || encoded == null) {
            return false;
        }
        Matcher bcryptMatcher = BCRYPT_HASH.matcher(encoded);
        if (!bcryptMatcher.matches()) {
            return false;
        }
        try {
            int cost = Integer.parseInt(bcryptMatcher.group(1));
            if (cost < 4 || cost > 16) {
                return false;
            }
            return BCrypt.checkpw(new String(password), encoded);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public static boolean isStrong(String password) {
        return password != null
                && password.length() >= 8
                && password.matches(".*[A-Z].*")
                && password.matches(".*[a-z].*")
                && password.matches(".*[0-9].*");
    }

}
