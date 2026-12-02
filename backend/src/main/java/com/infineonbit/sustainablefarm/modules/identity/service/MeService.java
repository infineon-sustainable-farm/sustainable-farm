package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Me;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The signed-in user as the frontend reads it: who, its platform role and the modules it may open. */
@Service
@IdentityEnabled
@RequiredArgsConstructor
public class MeService {

    private final UserAccountRepository accounts;
    private final PersonDirectory personDirectory;
    private final ModuleRoleService moduleRoles;

    @Transactional(readOnly = true)
    public Me me(Long accountId) {
        UserAccount account = accounts.findById(accountId).filter(UserAccount::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
        return new Me(account.getId(), account.getPersonId(), personDirectory.nameOf(account.getPersonId()),
                account.getEmail(), account.getGlobalRole(), account.isMustChangePassword(),
                moduleRoles.accessOf(account.getPersonId(), account.getGlobalRole() == GlobalRole.PLATFORM_ADMIN));
    }
}
