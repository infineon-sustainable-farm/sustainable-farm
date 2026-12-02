package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Checks an email and a password. Five failures in a row lock the account for 15 minutes. Every
 * refusal gives the same answer, whether the account exists, is locked, invited or disabled, and
 * an unknown email still costs one hash check, so that sign-in reveals nothing about accounts.
 */
@Service
@IdentityEnabled
@RequiredArgsConstructor
public class SignInService {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK = Duration.ofMinutes(15);

    private static final Logger log = LoggerFactory.getLogger(SignInService.class);

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    /** A hash of nothing, checked for an unknown email so that it takes as long as a known one. */
    private String decoyHash;

    /** @return the account, active and unlocked, whose password matches */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public UserAccount signIn(String email, String password) {
        Instant now = Instant.now();
        Optional<UserAccount> found = accounts.findByEmail(AccountService.normalize(email));
        if (found.isEmpty() || found.get().getPasswordHash() == null) {
            passwordEncoder.matches(password, decoy());
            throw refused();
        }
        UserAccount account = found.get();
        boolean matches = passwordEncoder.matches(password, account.getPasswordHash());
        if (!account.isActive() || account.isLocked(now)) {
            throw refused();
        }
        if (!matches) {
            account.setFailedAttempts(account.getFailedAttempts() + 1);
            if (account.getFailedAttempts() >= MAX_FAILURES) {
                account.setLockedUntil(now.plus(LOCK));
                account.setFailedAttempts(0);
                log.warn("Account {} locked for {} minutes after {} failed sign-ins", account.getId(), LOCK.toMinutes(), MAX_FAILURES);
            }
            accounts.save(account);
            throw refused();
        }
        account.setFailedAttempts(0);
        account.setLockedUntil(null);
        account.setLastLoginAt(now);
        if (passwordEncoder.upgradeEncoding(account.getPasswordHash())) {
            account.setPasswordHash(passwordEncoder.encode(password));
        }
        return accounts.save(account);
    }

    private String decoy() {
        if (decoyHash == null) {
            decoyHash = passwordEncoder.encode("decoy-password-never-used");
        }
        return decoyHash;
    }

    private static ResponseStatusException refused() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password, or the account is not active.");
    }
}
