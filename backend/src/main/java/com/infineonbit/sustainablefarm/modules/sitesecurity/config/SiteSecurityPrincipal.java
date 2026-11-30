package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.Permission;

import java.util.Set;

/**
 * The caller of a Site Security endpoint, resolved from the platform identity: its operator,
 * role, read permissions and the codes of the zones it covers.
 *
 * @param operatorId the operator, {@code null} for the development identity
 */
public record SiteSecurityPrincipal(Long operatorId, SiteSecurityRole role,
        Set<Permission> permissions, Set<String> zoneCodes) {

    public SiteSecurityPrincipal {
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        zoneCodes = zoneCodes == null ? Set.of() : Set.copyOf(zoneCodes);
    }

    /** The development identity: an admin that is no operator. */
    public static SiteSecurityPrincipal development() {
        return new SiteSecurityPrincipal(null, SiteSecurityRole.ADMIN, Set.of(), Set.of());
    }

    public boolean isAdmin() {
        return role == SiteSecurityRole.ADMIN;
    }

    public boolean can(Permission permission) {
        return isAdmin() || permissions.contains(permission);
    }

    public boolean seesAllZones() {
        return isAdmin();
    }

    public boolean seesZone(String zoneCode) {
        return seesAllZones() || (zoneCode != null && zoneCodes.contains(zoneCode));
    }

    @Override
    public String toString() {
        return "SiteSecurityPrincipal[operatorId=" + operatorId + ", role=" + role + "]";
    }
}
