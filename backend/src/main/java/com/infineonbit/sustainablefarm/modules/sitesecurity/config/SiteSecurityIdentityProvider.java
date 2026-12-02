package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import java.util.Optional;

/**
 * Boundary toward the platform authentication. The active implementation is
 * {@link PlatformSiteSecurityIdentityProvider}, built on the core contract of ADR 0005; without the
 * platform identity only the development profile has an identity, elsewhere every request is
 * refused.
 */
public interface SiteSecurityIdentityProvider {
    Optional<SiteSecurityIdentity> current();
}
