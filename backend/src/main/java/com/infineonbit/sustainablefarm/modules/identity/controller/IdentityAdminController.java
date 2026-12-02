package com.infineonbit.sustainablefarm.modules.identity.controller;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Account;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.AccountChange;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Catalog;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.InviteRequest;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.ModuleRoleChange;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.NewUserRequest;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.OneTimeLink;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.PersonAccess;
import com.infineonbit.sustainablefarm.modules.identity.service.AccountService;
import com.infineonbit.sustainablefarm.modules.identity.service.IdentityCurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.identity.service.ModuleRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Accounts and module roles, administered from the Administration screen (ADR 0005). The routes under
 * {@code /accounts} and {@code /people} are for platform admins (security chain); the role
 * catalogs are readable by every signed-in user, to label the roles.
 */
@RestController
@IdentityEnabled
@RequestMapping("/api/identity")
@RequiredArgsConstructor
public class IdentityAdminController {

    private final AccountService accountService;
    private final ModuleRoleService moduleRoleService;

    @GetMapping("/module-roles")
    public List<Catalog> catalogs() {
        return moduleRoleService.catalogs();
    }

    @GetMapping("/accounts")
    public List<Account> accounts() {
        return accountService.list();
    }

    @PostMapping("/accounts/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public OneTimeLink invite(@Valid @RequestBody InviteRequest request) {
        return accountService.invite(request.personId(), request.globalRole());
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public OneTimeLink createUser(@Valid @RequestBody NewUserRequest request) {
        return accountService.createUser(request.fullName(), request.email(), request.globalRole(), request.moduleRoles());
    }

    @PatchMapping("/accounts/{accountId}")
    public Account change(@PathVariable Long accountId, @RequestBody AccountChange change) {
        return accountService.change(accountId, change, IdentityCurrentUserProvider.currentAccountId().orElse(null));
    }

    @PostMapping("/accounts/{accountId}/password-reset-link")
    public OneTimeLink resetLink(@PathVariable Long accountId) {
        return accountService.resetLink(accountId);
    }

    @GetMapping("/people")
    public List<PersonAccess> people(@RequestParam(required = false) String q) {
        return accountService.people(q);
    }

    @GetMapping("/people/{personId}")
    public PersonAccess access(@PathVariable Long personId) {
        return accountService.accessOf(personId);
    }

    @PutMapping("/people/{personId}/module-roles/{module}")
    public PersonAccess setRole(@PathVariable Long personId, @PathVariable String module,
            @RequestBody ModuleRoleChange change) {
        moduleRoleService.set(personId, module, change.role());
        return accountService.accessOf(personId);
    }
}
