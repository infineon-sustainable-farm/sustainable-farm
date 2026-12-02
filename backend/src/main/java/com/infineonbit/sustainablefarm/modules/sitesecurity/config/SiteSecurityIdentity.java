package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import java.util.Set;

/**
 * The caller as the platform authentication supplies it. Site Security never authenticates
 * anyone: it only resolves its own role, permissions and zones for this identity.
 *
 * <p>With the platform identity (ADR 0005), {@link PlatformSiteSecurityIdentityProvider} gives the
 * person of the shared people directory, the platform roles and the Site Security role granted in
 * the Administration screen.</p>
 *
 * @param personId    the caller's person in the shared directory; empty only for the
 *                    development identity
 * @param globalRoles platform roles ({@link #PLATFORM_ADMIN} administers the platform)
 * @param development the profile-scoped development identity, which acts as an administrator
 * @param moduleRole  the Site Security role granted by the platform ({@code ADMIN} or {@code USER});
 *                    {@code null} when the identity source grants none, the operator assignment
 *                    then decides alone
 */
public record SiteSecurityIdentity(Long personId, Set<String> globalRoles, boolean development, String moduleRole) {

    /** The platform role that administers the platform, and so every module. */
    public static final String PLATFORM_ADMIN = "PLATFORM_ADMIN";

    public SiteSecurityIdentity {
        if (personId == null && !development) {
            throw new IllegalArgumentException("A person id is required.");
        }
        globalRoles = globalRoles == null ? Set.of() : Set.copyOf(globalRoles);
    }

    public SiteSecurityIdentity(Long personId, Set<String> globalRoles, boolean development) {
        this(personId, globalRoles, development, null);
    }
}
