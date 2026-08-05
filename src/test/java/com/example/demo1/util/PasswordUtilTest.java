package com.example.demo1.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashProducesStableHash() {
        String salt = PasswordUtil.randomSalt();
        String h1 = PasswordUtil.hash("admin123", salt);
        String h2 = PasswordUtil.hash("admin123", salt);
        assertTrue(h1.equals(h2));
    }

    @Test
    void verifyAcceptsCorrectPassword() {
        String salt = PasswordUtil.randomSalt();
        String hash = PasswordUtil.hash("secret", salt);
        assertTrue(PasswordUtil.verify("secret", salt, hash));
        assertFalse(PasswordUtil.verify("wrong", salt, hash));
    }

    @Test
    void saltsAreUnique() {
        assertNotEquals(PasswordUtil.randomSalt(), PasswordUtil.randomSalt());
    }
}
