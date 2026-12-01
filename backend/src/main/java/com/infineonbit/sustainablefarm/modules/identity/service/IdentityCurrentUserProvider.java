package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * The {@link CurrentUserProvider} of the platform: the account of the session, its person and its
 * module roles. Read fresh on every call, so a disabled account or a changed role applies at once.
 */
@Component
@IdentityEnabled
@RequiredArgsConstructor
public class IdentityCurrentUserProvider implements CurrentUserProvider {

    private final UserAccountRepository accounts;
    private final PersonDirectory personDirectory;
    private final ModuleRoleService moduleRoles;

    @Override
    @Transactional(readOnly = true)
    public Optional<CurrentUser> current() {
        return currentAccountId()
                .flatMap(accounts::findById)
                .filter(UserAccount::isActive)
                .map(account -> new CurrentUser(account.getId(), account.getPersonId(),
                        personDirectory.nameOf(account.getPersonId()),
                        account.getGlobalRole() == GlobalRole.PLATFORM_ADMIN,
                        moduleRoles.rolesOf(account.getPersonId())));
    }

    /** The account id of the session, the principal of its authentication. */
    public static Optional<Long> currentAccountId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || !(authentication.getPrincipal() instanceof Long accountId)) {
            return Optional.empty();
        }
        return Optional.of(accountId);
    }
}
