package com.mycompany.dermacitas.security;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    @Test
    void hashesAndMatchesPasswordWithSalt() {
        char[] password = "Temporal1".toCharArray();
        String hash = PasswordHasher.hash(password);

        assertFalse(hash.equals("Temporal1"));
        assertTrue(hash.startsWith("$2a$12$"));
        assertTrue(PasswordHasher.matches(password, hash));
        assertFalse(PasswordHasher.matches("Temporal2".toCharArray(), hash));
        assertFalse(PasswordHasher.matches(password, "unsupported-hash"));
    }

    @Test
    void validatesPasswordPolicy() {
        assertTrue(PasswordHasher.isStrong("Derma2026"));
        assertFalse(PasswordHasher.isStrong("derma2026"));
        assertFalse(PasswordHasher.isStrong("DERMA2026"));
        assertFalse(PasswordHasher.isStrong("DermaCitas"));
        assertFalse(PasswordHasher.isStrong("Ab1"));
    }

    @Test
    void verifiesBcryptHashesAtDifferentSupportedCosts() {
        char[] password = "LegacyPass1".toCharArray();
        String bcryptHash = BCrypt.hashpw("LegacyPass1", BCrypt.gensalt(4));

        assertTrue(PasswordHasher.matches(password, bcryptHash));
        assertFalse(PasswordHasher.matches("WrongPass1".toCharArray(), bcryptHash));
        assertFalse(PasswordHasher.matches(password, "$2a$invalid"));
        assertFalse(PasswordHasher.matches(password, "$2a$10$short"));
    }
}
