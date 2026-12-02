package com.infineonbit.sustainablefarm.core.security;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The roles a module offers (ADR 0005). Each module declares one catalog as a Spring bean in its
 * own configuration; the identity module lists the catalogs and stores who holds which role.
 *
 * <p>Declaring a catalog puts the module behind the default rule of {@link ModuleRoleInterceptor}:
 * reading needs a role of the module, writing a role that {@link ModuleRole#writes() writes}.</p>
 *
 * @param module      the module id: the name of its package under {@code modules}, as in the
 *                    frontend ("machinery", "cropstorage")
 * @param roles       the roles of the module, from the weakest to the strongest
 * @param sharedReads whether every signed-in user reads the module (shared referentials such as
 *                    farm and staff); writing still needs a role that writes
 */
public record ModuleRoleCatalog(String module, List<ModuleRole> roles, boolean sharedReads) {

    /** The role of the standard catalog that reads. */
    public static final String VIEWER = "VIEWER";

    /** The role of the standard catalog that reads and writes. */
    public static final String EDITOR = "EDITOR";

    public ModuleRoleCatalog {
        if (module == null || !module.matches("[a-z][a-z0-9]{1,39}")) {
            throw new IllegalArgumentException("A module id is 2 to 40 lower-case letters or digits: " + module);
        }
        roles = List.copyOf(roles);
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("The module " + module + " offers no role.");
        }
        Set<String> codes = new HashSet<>();
        for (ModuleRole role : roles) {
            if (!codes.add(role.code())) {
                throw new IllegalArgumentException("The module " + module + " offers the role " + role.code() + " twice.");
            }
        }
    }

    /** A module with its own roles. */
    public static ModuleRoleCatalog of(String module, ModuleRole... roles) {
        return new ModuleRoleCatalog(module, List.of(roles), false);
    }

    /** The common catalog of a business module: VIEWER reads, EDITOR reads and writes. */
    public static ModuleRoleCatalog standard(String module) {
        return new ModuleRoleCatalog(module, standardRoles(), false);
    }

    /** The catalog of a shared referential: every signed-in user reads it, EDITOR writes it. */
    public static ModuleRoleCatalog sharedReferential(String module) {
        return new ModuleRoleCatalog(module, standardRoles(), true);
    }

    private static List<ModuleRole> standardRoles() {
        return List.of(
                ModuleRole.reader(VIEWER, "Read the data of the module"),
                ModuleRole.writer(EDITOR, "Read, create, change and delete the data of the module"));
    }

    public Optional<ModuleRole> role(String code) {
        return roles.stream().filter(r -> r.code().equals(code)).findFirst();
    }

    public boolean offers(String code) {
        return role(code).isPresent();
    }

    /** Whether this role of the module writes; false for a role the catalog does not offer. */
    public boolean writes(String code) {
        return role(code).map(ModuleRole::writes).orElse(false);
    }

    /** The position of a role, from 0 (weakest); -1 for a role the catalog does not offer. */
    public int rank(String code) {
        for (int i = 0; i < roles.size(); i++) {
            if (roles.get(i).code().equals(code)) {
                return i;
            }
        }
        return -1;
    }
}
