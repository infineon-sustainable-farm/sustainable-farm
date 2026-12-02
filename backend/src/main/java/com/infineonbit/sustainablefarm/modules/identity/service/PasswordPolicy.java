package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * What a password must be (ADR 0005): 12 to 128 characters, no composition rule, and not one of
 * the most common passwords nor the email it signs in with.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    private static final Set<String> COMMON = Set.of(
            "123456789012", "1234567890123", "12345678901234", "111111111111", "000000000000",
            "password1234", "password12345", "passwordpassword", "motdepasse123", "azertyuiop12",
            "qwertyuiop12", "qwerty123456", "azerty123456", "iloveyou1234", "administrator",
            "admin1234567", "welcome12345", "letmein12345", "changeme1234", "sustainablefarm",
            "sustainable-farm", "farmfarmfarm", "abcdefghijkl", "abc123456789", "passw0rd1234");

    /** @throws BadRequestException naming what is wrong, in the {@code password} field */
    public void check(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH) {
            throw new BadRequestException("The password needs at least " + MIN_LENGTH + " characters.");
        }
        if (password.length() > MAX_LENGTH) {
            throw new BadRequestException("The password can have at most " + MAX_LENGTH + " characters.");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(lower) || lower.chars().distinct().count() < 4) {
            throw new BadRequestException("This password is too common. Choose another one.");
        }
        if (email != null && lower.equals(email.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("The password cannot be the email.");
        }
    }
}
