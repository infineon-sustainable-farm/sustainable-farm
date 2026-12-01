package com.infineonbit.sustainablefarm.core.security;

/**
 * A role a module offers.
 *
 * @param code        the code stored and checked ("EDITOR"), upper case
 * @param description what the role allows, in English (the screens translate the code)
 */
public record ModuleRole(String code, String description) {

    public ModuleRole {
        if (code == null || !code.matches("[A-Z][A-Z0-9_]{1,39}")) {
            throw new IllegalArgumentException("A role code is 2 to 40 upper-case letters, digits or underscores: " + code);
        }
    }
}
