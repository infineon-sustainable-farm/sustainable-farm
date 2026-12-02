package com.infineonbit.sustainablefarm.modules.identity.dto;

import com.infineonbit.sustainablefarm.modules.identity.entity.AccountStatus;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.core.security.ModuleRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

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

    /**
     * The signed-in user, for the frontend.
     *
     * @param moduleAccess the modules it may open, with its role there and whether that role writes
     */
    public record Me(Long accountId, Long personId, String fullName, String email, GlobalRole globalRole,
            boolean mustChangePassword, Map<String, ModuleAccess> moduleAccess) {
    }

    /** The role of a user in a module, and whether that role writes. */
    public record ModuleAccess(String role, boolean writes) {
    }

    public record Account(Long accountId, Long personId, String fullName, String email, AccountStatus status,
            GlobalRole globalRole, Instant lastLoginAt) {
    }

    public record InviteRequest(@NotNull Long personId, GlobalRole globalRole) {
    }

    /**
     * A new user, from the Administration screen: the person (found by email in the directory, or
     * created), its platform role and its module roles; the account is invited at once.
     */
    public record NewUserRequest(@NotBlank @Size(max = 200) String fullName, @NotBlank @Email @Size(max = 200) String email,
            GlobalRole globalRole, Map<String, String> moduleRoles) {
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

    /**
     * A person of the directory with its account (null without one) and its role in each module, for
     * the Administration screen.
     */
    public record PersonAccess(Long personId, String fullName, String email, Account account,
            Map<String, String> moduleRoles) {
    }

    /** The role to give in a module; {@code null} removes the access to the module. */
    public record ModuleRoleChange(String role) {
    }

    /**
     * The roles of a module, from the weakest to the strongest.
     *
     * @param sharedReads whether every signed-in user reads the module (a shared referential)
     */
    public record Catalog(String module, List<ModuleRole> roles, boolean sharedReads) {
    }
}
