package com.infineonbit.sustainablefarm.core.security;

/**
 * A role a module offers. The roles of a catalog are ordered from the weakest to the strongest; a
 * person holds at most one role per module (ADR 0005, revision of 2026-12-02).
 *
 * @param code        the code stored and checked ("EDITOR"), upper case
 * @param description what the role allows, in English (the screens translate the code)
 * @param writes      whether the role may create, change and delete the data of the module
 */
public record ModuleRole(String code, String description, boolean writes) {

    public ModuleRole {
        if (code == null || !code.matches("[A-Z][A-Z0-9_]{1,39}")) {
            throw new IllegalArgumentException("A role code is 2 to 40 upper-case letters, digits or underscores: " + code);
        }
    }

    /** A role that reads the module only. */
    public static ModuleRole reader(String code, String description) {
        return new ModuleRole(code, description, false);
    }

    /** A role that reads and writes the module. */
    public static ModuleRole writer(String code, String description) {
        return new ModuleRole(code, description, true);
    }
}
