package com.infineonbit.sustainablefarm.core.security;

import java.util.Map;
import java.util.Set;

/**
 * The signed-in user, as every module sees it (ADR 0005). It carries no password and no session:
 * only who the user is and which roles it holds.
 *
 * @param accountId   the account of the user
 * @param personId    the person of the shared directory (staff.api.PersonDirectory)
 * @param fullName    the name of the person
 * @param platformAdmin whether the user administers the platform (accounts and roles); a platform
 *                    admin holds every module role
 * @param moduleRoles the roles of the user, by module id ("machinery" -> {"EDITOR"})
 */
public record CurrentUser(Long accountId, Long personId, String fullName, boolean platformAdmin,
        Map<String, Set<String>> moduleRoles) {

    public CurrentUser {
        moduleRoles = moduleRoles == null ? Map.of() : Map.copyOf(moduleRoles);
    }

    /** Whether the user holds one of these roles in the module, or is a platform admin. */
    public boolean hasModuleRole(String module, String... roles) {
        if (platformAdmin) {
            return true;
        }
        Set<String> held = moduleRoles.getOrDefault(module, Set.of());
        for (String role : roles) {
            if (held.contains(role)) {
                return true;
            }
        }
        return false;
    }
}
