package com.infineonbit.sustainablefarm.core.security;

import java.util.Map;
import java.util.Optional;

/**
 * The signed-in user, as every module sees it (ADR 0005). It carries no password and no session:
 * only who the user is and which role it holds in each module.
 *
 * @param accountId     the account of the user
 * @param personId      the person of the shared directory (staff.api.PersonDirectory)
 * @param fullName      the name of the person
 * @param platformAdmin whether the user administers the platform (accounts and roles); a platform
 *                      admin enters every module with every right
 * @param moduleRoles   the role of the user in each module it may open ("machinery" -> "EDITOR")
 */
public record CurrentUser(Long accountId, Long personId, String fullName, boolean platformAdmin,
        Map<String, String> moduleRoles) {

    public CurrentUser {
        moduleRoles = moduleRoles == null ? Map.of() : Map.copyOf(moduleRoles);
    }

    /** The role of the user in the module, if it holds one. */
    public Optional<String> roleIn(String module) {
        return Optional.ofNullable(moduleRoles.get(module));
    }

    /** Whether the user may open the module: it holds a role there, or is a platform admin. */
    public boolean hasModuleAccess(String module) {
        return platformAdmin || moduleRoles.containsKey(module);
    }

    /** Whether the user holds one of these roles in the module, or is a platform admin. */
    public boolean hasModuleRole(String module, String... roles) {
        if (platformAdmin) {
            return true;
        }
        String held = moduleRoles.get(module);
        for (String role : roles) {
            if (role.equals(held)) {
                return true;
            }
        }
        return false;
    }
}
