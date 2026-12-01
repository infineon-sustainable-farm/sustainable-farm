package com.infineonbit.sustainablefarm.modules.identity.controller;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.config.IdentitySecurityConfig;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.AuthStatus;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.ChangePasswordRequest;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Me;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.PasswordResetRequest;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.SetPasswordRequest;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.SignInRequest;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.service.AccountService;
import com.infineonbit.sustainablefarm.modules.identity.service.IdentityCurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.identity.service.MeService;
import com.infineonbit.sustainablefarm.modules.identity.service.SignInService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Sign-in, sign-out, the signed-in user and the password links (ADR 0005). */
@RestController
@IdentityEnabled
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final SignInService signInService;
    private final AccountService accountService;
    private final MeService meService;
    private final SecurityContextRepository securityContextRepository;

    /** Open: tells the frontend that sign-in is on. Without the identity module this route does not exist. */
    @GetMapping("/auth/status")
    public AuthStatus status() {
        return new AuthStatus(true);
    }

    /** Opens a session; the session id changes, against session fixation. */
    @PostMapping("/auth/login")
    public Me login(@Valid @RequestBody SignInRequest request, HttpServletRequest http, HttpServletResponse response) {
        UserAccount account = signInService.signIn(request.email(), request.password());
        HttpSession existing = http.getSession(false);
        if (existing != null) {
            http.changeSessionId();
        } else {
            http.getSession(true);
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(IdentitySecurityConfig.authenticationOf(account));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, http, response);
        return meService.me(account.getId());
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest http) {
        SecurityContextHolder.clearContext();
        HttpSession session = http.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public Me me() {
        return meService.me(IdentityCurrentUserProvider.currentAccountId()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.")));
    }

    @PostMapping("/auth/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long accountId = IdentityCurrentUserProvider.currentAccountId()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
        accountService.changePassword(accountId, request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/invitations/accept")
    public ResponseEntity<Void> acceptInvitation(@Valid @RequestBody SetPasswordRequest request) {
        accountService.acceptInvitation(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }

    /** Always 202: the answer does not tell whether the email has an account. */
    @PostMapping("/auth/password-reset")
    public ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        accountService.requestPasswordReset(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/auth/password-reset/confirm")
    public ResponseEntity<Void> confirmPasswordReset(@Valid @RequestBody SetPasswordRequest request) {
        accountService.confirmPasswordReset(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }
}
