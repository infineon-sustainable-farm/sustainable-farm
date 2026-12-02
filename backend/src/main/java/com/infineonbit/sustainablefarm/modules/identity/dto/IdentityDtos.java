package com.infineonbit.sustainablefarm.modules.identity.dto;

import com.infineonbit.sustainablefarm.modules.identity.entity.AccountStatus;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.core.security.ModuleRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Requests and answers of the identity API. */
public final class IdentityDtos {

    private IdentityDtos() {
    }

    /** Whether sign-in is on: the frontend asks it first, and runs with open access when it is off. */
    public record AuthStatus(boolean enabled) {
    }

    public record SignInRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword) {
    }

    public record SetPasswordRequest(@NotBlank String token, @NotBlank String password) {
    }

    public record PasswordResetRequest(@NotBlank String email) {
    }

    /** The signed-in user, for the frontend. */
    public record Me(Long accountId, Long personId, String fullName, String email, GlobalRole globalRole,
            boolean mustChangePassword, Map<String, Set<String>> moduleRoles) {
    }

    public record Account(Long accountId, Long personId, String fullName, String email, AccountStatus status,
            GlobalRole globalRole, Instant lastLoginAt) {
    }

    public record InviteRequest(@NotNull Long personId, GlobalRole globalRole) {
    }

    public record AccountChange(AccountStatus status, GlobalRole globalRole) {
    }

    /**
     * A one-time link for the person: sent by email when email is on, otherwise to pass on.
     *
     * @param linkPath the path of the link in the application, to put after its address
     */
    public record OneTimeLink(Account account, String linkPath, boolean emailSent, Instant expiresAt) {
    }

    /** The account and module roles of a person, for the Staff screen. */
    public record PersonAccess(Long personId, Account account, Map<String, Set<String>> moduleRoles) {
    }

    public record ModuleRolesChange(@NotBlank String module, @NotNull Set<String> roles) {
    }

    public record Catalog(String module, List<ModuleRole> roles) {
    }
}
