package com.infineonbit.sustainablefarm.core.security;

import java.util.List;

/**
 * The roles a module offers (ADR 0005). Each module declares one catalog as a Spring bean in its
 * own configuration; the identity module lists the catalogs and stores who holds which role.
 *
 * @param module the module id, as in the API paths and the frontend ("machinery", "cropstorage")
 * @param roles  the roles of the module
 */
public record ModuleRoleCatalog(String module, List<ModuleRole> roles) {

    public ModuleRoleCatalog {
        if (module == null || !module.matches("[a-z][a-z0-9]{1,39}")) {
            throw new IllegalArgumentException("A module id is 2 to 40 lower-case letters or digits: " + module);
        }
        roles = List.copyOf(roles);
    }

    /** The common catalog of a module whose writes need one role: EDITOR. */
    public static ModuleRoleCatalog editor(String module) {
        return new ModuleRoleCatalog(module, List.of(new ModuleRole(EDITOR, "Create, change and delete the data of the module")));
    }

    /** The role of the common catalog. */
    public static final String EDITOR = "EDITOR";

    public boolean offers(String role) {
        return roles.stream().anyMatch(r -> r.code().equals(role));
    }
}
