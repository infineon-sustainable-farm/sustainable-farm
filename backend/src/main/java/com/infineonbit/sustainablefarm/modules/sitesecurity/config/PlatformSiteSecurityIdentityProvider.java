package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * The adapter toward the platform identity (ADR 0005): the signed-in user of
 * {@link CurrentUserProvider}, with the Site Security role granted to it in the Administration
 * screen. It reads only the core contract, so the identity module stays detachable.
 *
 * <p>Without a platform identity (identity module detached or off), it answers as before: the
 * development identity in the {@code dev} profile, nobody elsewhere.</p>
 */
@Component
@Primary
public class PlatformSiteSecurityIdentityProvider implements SiteSecurityIdentityProvider {

    private final ObjectProvider<CurrentUserProvider> platform;
    private final ObjectProvider<DevelopmentSiteSecurityIdentityProvider> development;

    public PlatformSiteSecurityIdentityProvider(ObjectProvider<CurrentUserProvider> platform,
            ObjectProvider<DevelopmentSiteSecurityIdentityProvider> development) {
        this.platform = platform;
        this.development = development;
    }

    @Override
    public Optional<SiteSecurityIdentity> current() {
        CurrentUserProvider users = platform.getIfAvailable();
        if (users != null) {
            return users.current().map(PlatformSiteSecurityIdentityProvider::toIdentity);
        }
        DevelopmentSiteSecurityIdentityProvider dev = development.getIfAvailable();
        return dev == null ? Optional.empty() : dev.current();
    }

    static SiteSecurityIdentity toIdentity(CurrentUser user) {
        Set<String> globalRoles = user.platformAdmin() ? Set.of(SiteSecurityIdentity.PLATFORM_ADMIN) : Set.of();
        return new SiteSecurityIdentity(user.personId(), globalRoles, false,
                user.roleIn(SiteSecurityRoleCatalog.MODULE).orElse(null));
    }
}
