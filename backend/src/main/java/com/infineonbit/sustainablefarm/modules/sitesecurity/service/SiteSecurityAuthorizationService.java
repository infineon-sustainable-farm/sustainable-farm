package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityRole;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityIdentity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityIdentityProvider;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityPrincipal;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityOperatorEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityOperatorRepository;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the Site Security authorization of the caller's person. With the platform identity, the
 * role is the one granted in the Administration screen (a platform admin is ADMIN); a USER reads
 * only what the permissions and zones of its operator assignment open, nothing without one. An
 * identity that carries no role falls back to the operator assignment alone.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SiteSecurityAuthorizationService {

    private final SiteSecurityIdentityProvider identityProvider;
    private final SiteSecurityOperatorRepository operatorRepository;

    public Optional<SiteSecurityPrincipal> currentPrincipal() {
        return identityProvider.current().flatMap(this::resolve);
    }

    Optional<SiteSecurityPrincipal> resolve(SiteSecurityIdentity identity) {
        if (identity.development()) {
            return Optional.of(SiteSecurityPrincipal.development());
        }
        Optional<SiteSecurityOperatorEntity> operator = operatorRepository.findByPersonId(identity.personId());
        if (identity.globalRoles().contains(SiteSecurityIdentity.PLATFORM_ADMIN)
                || SiteSecurityRole.ADMIN.name().equals(identity.moduleRole())) {
            return Optional.of(new SiteSecurityPrincipal(operator.map(SiteSecurityOperatorEntity::getId).orElse(null),
                    SiteSecurityRole.ADMIN, Set.of(), Set.of()));
        }
        if (SiteSecurityRole.USER.name().equals(identity.moduleRole())) {
            // The platform grants the role; the permissions and zones stay this module's.
            return Optional.of(operator
                    .map(o -> new SiteSecurityPrincipal(o.getId(), SiteSecurityRole.USER, o.getPermissions(),
                            o.toPrincipal().zoneCodes()))
                    .orElseGet(() -> new SiteSecurityPrincipal(null, SiteSecurityRole.USER, Set.of(), Set.of())));
        }
        return operator.map(SiteSecurityOperatorEntity::toPrincipal);
    }
}
