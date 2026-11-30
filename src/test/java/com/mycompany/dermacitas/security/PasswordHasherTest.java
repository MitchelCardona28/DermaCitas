package com.mycompany.dermacitas.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    @Test
    void hashesAndMatchesPasswordWithSalt() {
        char[] password = "Temporal1".toCharArray();
        String hash = PasswordHasher.hash(password);

        assertFalse(hash.equals("Temporal1"));
        assertTrue(hash.startsWith("$pbkdf2-sha256$"));
        assertTrue(PasswordHasher.matches(password, hash));
        assertFalse(PasswordHasher.matches("Temporal2".toCharArray(), hash));
    }

    @Test
    void validatesPasswordPolicy() {
        assertTrue(PasswordHasher.isStrong("Derma2026"));
        assertFalse(PasswordHasher.isStrong("derma2026"));
        assertFalse(PasswordHasher.isStrong("DERMA2026"));
        assertFalse(PasswordHasher.isStrong("DermaCitas"));
        assertFalse(PasswordHasher.isStrong("Ab1"));
    }
}
