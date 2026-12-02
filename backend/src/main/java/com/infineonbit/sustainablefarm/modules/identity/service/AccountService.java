package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.exception.BusinessRuleException;
import com.infineonbit.sustainablefarm.core.exception.ConflictException;
import com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException;
import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Account;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.AccountChange;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.OneTimeLink;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.PersonAccess;
import com.infineonbit.sustainablefarm.modules.identity.entity.AccountStatus;
import com.infineonbit.sustainablefarm.modules.identity.entity.AccountToken;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.entity.TokenPurpose;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.repository.AccountTokenRepository;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDetails;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The accounts: the first admin, invitations, password changes and resets, and the admin actions
 * (ADR 0005). An account belongs to a person of the shared directory and signs in with its email.
 */
@Service
@IdentityEnabled
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    static final Duration INVITATION_VALIDITY = Duration.ofHours(48);
    static final Duration RESET_VALIDITY = Duration.ofHours(1);
    static final String INVITATION_PATH = "/accept-invitation?token=";
    static final String RESET_PATH = "/reset-password?token=";

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserAccountRepository accounts;
    private final AccountTokenRepository tokens;
    private final PersonDirectory personDirectory;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final IdentityMailer mailer;
    private final ModuleRoleService moduleRoles;

    // ---------- first admin and demo accounts ----------

    /**
     * Creates the first platform admin when there is none: the person with this email in the
     * directory (created if missing), with a temporary password to change at the first sign-in.
     */
    @Transactional
    public void ensureAdmin(String email, String fullName, String temporaryPassword) {
        if (accounts.countByGlobalRoleAndStatus(GlobalRole.PLATFORM_ADMIN, AccountStatus.ACTIVE) > 0) {
            return;
        }
        String normalized = normalize(email);
        passwordPolicy.check(temporaryPassword, normalized);
        PersonDto person = personDirectory.findByEmail(normalized)
                .orElseGet(() -> personDirectory.create(new PersonDetails(fullName, normalized, null, true)));
        UserAccount admin = accounts.findByPersonId(person.id()).orElseGet(UserAccount::new);
        admin.setPersonId(person.id());
        admin.setEmail(normalized);
        admin.setGlobalRole(GlobalRole.PLATFORM_ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        setPassword(admin, temporaryPassword);
        admin.setMustChangePassword(true);
        accounts.save(admin);
        log.info("First platform admin created for person {}", person.id());
    }

    /** Creates an active account with a known password, for the demo data set only. */
    @Transactional
    public void createDemoAccount(PersonDto person, GlobalRole role, String password) {
        if (person.email() == null || person.email().isBlank() || accounts.findByPersonId(person.id()).isPresent()) {
            return;
        }
        UserAccount account = new UserAccount();
        account.setPersonId(person.id());
        account.setEmail(normalize(person.email()));
        account.setGlobalRole(role);
        account.setStatus(AccountStatus.ACTIVE);
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setPasswordChangedAt(Instant.now());
        accounts.save(account);
    }

    public boolean hasAccounts() {
        return accounts.count() > 0;
    }

    // ---------- invitations ----------

    /** Invites a person of the directory: an account waiting for its password, and a 48-hour link. */
    @Transactional
    public OneTimeLink invite(Long personId, GlobalRole role) {
        PersonDto person = personDirectory.findById(personId)
                .orElseThrow(() -> new BadRequestException("Person " + personId + " not found in the people directory"));
        if (!person.active()) {
            throw new BusinessRuleException("This person is deactivated in the people directory.");
        }
        if (person.email() == null || person.email().isBlank()) {
            throw new BusinessRuleException("This person has no email in the Staff directory: add one first.");
        }
        String email = normalize(person.email());
        UserAccount account = accounts.findByPersonId(personId).orElseGet(UserAccount::new);
        if (account.getId() != null && account.getStatus() != AccountStatus.INVITED) {
            throw new ConflictException("This person already has an account.");
        }
        accounts.findByEmail(email).filter(other -> !other.getPersonId().equals(personId)).ifPresent(other -> {
            throw new ConflictException("Another account already signs in with " + email + ".");
        });
        account.setPersonId(personId);
        account.setEmail(email);
        account.setStatus(AccountStatus.INVITED);
        account.setGlobalRole(role == null ? GlobalRole.MEMBER : role);
        account = accounts.save(account);
        String token = issue(account, TokenPurpose.INVITATION, INVITATION_VALIDITY);
        boolean sent = mailer.sendInvitation(email, person.fullName(), INVITATION_PATH + token);
        return new OneTimeLink(toAccount(account, person), INVITATION_PATH + token, sent,
                Instant.now().plus(INVITATION_VALIDITY));
    }

    /**
     * Adds a user from the Administration screen: the person of the directory with this email, or a
     * new one; an invitation; the module roles. All or nothing: an unknown role, or a person who
     * already has an account, leaves the directory as it was.
     */
    @Transactional
    public OneTimeLink createUser(String fullName, String email, GlobalRole role, Map<String, String> roles) {
        String normalized = normalize(email);
        PersonDto person = personDirectory.findByEmail(normalized)
                .orElseGet(() -> personDirectory.create(new PersonDetails(fullName.trim(), normalized, null, true)));
        if (accounts.findByPersonId(person.id()).isPresent()) {
            throw new ConflictException(person.fullName() + " already has an account: find the person in the list.");
        }
        OneTimeLink link = invite(person.id(), role);
        if (roles != null) {
            roles.forEach((module, code) -> moduleRoles.set(person.id(), module, code));
        }
        return link;
    }

    /** Sets the password of an invited account and activates it. */
    @Transactional
    public void acceptInvitation(String token, String password) {
        AccountToken link = usableToken(token, TokenPurpose.INVITATION);
        UserAccount account = accounts.findById(link.getAccountId()).orElseThrow(this::invalidLink);
        if (account.getStatus() != AccountStatus.INVITED) {
            throw invalidLink();
        }
        passwordPolicy.check(password, account.getEmail());
        setPassword(account, password);
        account.setStatus(AccountStatus.ACTIVE);
        tokens.retire(account.getId(), TokenPurpose.INVITATION, Instant.now());
    }

    // ---------- passwords ----------

    @Transactional
    public void changePassword(Long accountId, String currentPassword, String newPassword) {
        UserAccount account = accounts.findById(accountId).orElseThrow(() -> new ResourceNotFoundException("No account " + accountId));
        if (account.getPasswordHash() == null || !passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new BadRequestException("The current password is not right.");
        }
        if (passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            throw new BadRequestException("Choose a password different from the current one.");
        }
        passwordPolicy.check(newPassword, account.getEmail());
        setPassword(account, newPassword);
    }

    /**
     * Sends a reset link to an active account. Answers the same whether the email exists or not,
     * so that the form cannot be used to find accounts.
     */
    @Transactional
    public void requestPasswordReset(String email) {
        accounts.findByEmail(normalize(email)).filter(UserAccount::isActive).ifPresent(account -> {
            String token = issue(account, TokenPurpose.PASSWORD_RESET, RESET_VALIDITY);
            String name = personDirectory.nameOf(account.getPersonId());
            mailer.sendPasswordReset(account.getEmail(), name == null ? "" : name, RESET_PATH + token);
        });
    }

    /** A reset link made by an admin, to pass on when email is off. */
    @Transactional
    public OneTimeLink resetLink(Long accountId) {
        UserAccount account = accounts.findById(accountId).orElseThrow(() -> new ResourceNotFoundException("No account " + accountId));
        if (!account.isActive()) {
            throw new BusinessRuleException("Only an active account can reset its password.");
        }
        String token = issue(account, TokenPurpose.PASSWORD_RESET, RESET_VALIDITY);
        PersonDto person = personDirectory.findById(account.getPersonId()).orElse(null);
        boolean sent = mailer.sendPasswordReset(account.getEmail(), person == null ? "" : person.fullName(), RESET_PATH + token);
        return new OneTimeLink(toAccount(account, person), RESET_PATH + token, sent, Instant.now().plus(RESET_VALIDITY));
    }

    @Transactional
    public void confirmPasswordReset(String token, String password) {
        AccountToken link = usableToken(token, TokenPurpose.PASSWORD_RESET);
        UserAccount account = accounts.findById(link.getAccountId()).filter(UserAccount::isActive).orElseThrow(this::invalidLink);
        passwordPolicy.check(password, account.getEmail());
        setPassword(account, password);
        account.setFailedAttempts(0);
        account.setLockedUntil(null);
        tokens.retire(account.getId(), TokenPurpose.PASSWORD_RESET, Instant.now());
    }

    // ---------- admin ----------

    public List<Account> list() {
        List<UserAccount> all = accounts.findAll();
        Map<Long, PersonDto> people = personDirectory.findAllById(all.stream().map(UserAccount::getPersonId).toList());
        return all.stream()
                .map(account -> toAccount(account, people.get(account.getPersonId())))
                .sorted(Comparator.comparing(a -> a.fullName() == null ? "" : a.fullName()))
                .toList();
    }

    public PersonAccess accessOf(Long personId) {
        PersonDto person = personDirectory.findById(personId)
                .orElseThrow(() -> new ResourceNotFoundException("Person " + personId + " not found in the people directory"));
        Account account = accounts.findByPersonId(personId).map(a -> toAccount(a, person)).orElse(null);
        return new PersonAccess(personId, person.fullName(), person.email(), account, moduleRoles.rolesOf(personId));
    }

    /**
     * The active people of the directory whose name or email contains {@code search} (every one for
     * a blank search), by name, with their account and module roles: the Administration screen.
     */
    public List<PersonAccess> people(String search) {
        List<PersonDto> people = personDirectory.searchActive(search == null ? "" : search.trim());
        List<Long> ids = people.stream().map(PersonDto::id).toList();
        Map<Long, UserAccount> byPerson = new HashMap<>();
        accounts.findByPersonIdIn(ids).forEach(a -> byPerson.put(a.getPersonId(), a));
        Map<Long, Map<String, String>> roles = moduleRoles.rolesOf(ids);
        return people.stream()
                .map(person -> {
                    UserAccount account = byPerson.get(person.id());
                    return new PersonAccess(person.id(), person.fullName(), person.email(),
                            account == null ? null : toAccount(account, person),
                            roles.getOrDefault(person.id(), Map.of()));
                })
                .toList();
    }

    /** Disables or enables an account, or changes its global role; an admin cannot lock itself out. */
    @Transactional
    public Account change(Long accountId, AccountChange change, Long actingAccountId) {
        UserAccount account = accounts.findById(accountId).orElseThrow(() -> new ResourceNotFoundException("No account " + accountId));
        boolean self = account.getId().equals(actingAccountId);
        if (change.status() != null && change.status() != account.getStatus()) {
            if (change.status() == AccountStatus.INVITED) {
                throw new BadRequestException("An account cannot go back to invited.");
            }
            if (account.getStatus() == AccountStatus.INVITED) {
                throw new BusinessRuleException("An invited account becomes active when the person sets a password.");
            }
            if (self && change.status() == AccountStatus.DISABLED) {
                throw new BusinessRuleException("You cannot disable your own account.");
            }
            if (change.status() == AccountStatus.DISABLED) {
                requireAnotherAdmin(account);
            }
            account.setStatus(change.status());
        }
        if (change.globalRole() != null && change.globalRole() != account.getGlobalRole()) {
            if (self) {
                throw new BusinessRuleException("You cannot change your own platform role.");
            }
            if (change.globalRole() != GlobalRole.PLATFORM_ADMIN) {
                requireAnotherAdmin(account);
            }
            account.setGlobalRole(change.globalRole());
        }
        return toAccount(accounts.save(account), personDirectory.findById(account.getPersonId()).orElse(null));
    }

    // ---------- helpers ----------

    private void requireAnotherAdmin(UserAccount account) {
        if (account.getGlobalRole() == GlobalRole.PLATFORM_ADMIN && account.isActive()
                && accounts.countByGlobalRoleAndStatus(GlobalRole.PLATFORM_ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new BusinessRuleException("The platform needs at least one active admin.");
        }
    }

    private String issue(UserAccount account, TokenPurpose purpose, Duration validity) {
        Instant now = Instant.now();
        tokens.retire(account.getId(), purpose, now);
        String token = OneTimeTokens.newToken();
        AccountToken link = new AccountToken();
        link.setAccountId(account.getId());
        link.setPurpose(purpose);
        link.setTokenHash(OneTimeTokens.hash(token));
        link.setExpiresAt(now.plus(validity));
        tokens.save(link);
        return token;
    }

    private AccountToken usableToken(String token, TokenPurpose purpose) {
        return Optional.ofNullable(token)
                .flatMap(t -> tokens.findByTokenHash(OneTimeTokens.hash(t)))
                .filter(t -> t.getPurpose() == purpose && t.isUsable(Instant.now()))
                .orElseThrow(this::invalidLink);
    }

    private BadRequestException invalidLink() {
        return new BadRequestException("This link is not valid anymore. Ask for a new one.");
    }

    private void setPassword(UserAccount account, String password) {
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setPasswordChangedAt(Instant.now());
        account.setMustChangePassword(false);
    }

    static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    static Account toAccount(UserAccount account, PersonDto person) {
        return new Account(account.getId(), account.getPersonId(), person == null ? null : person.fullName(),
                account.getEmail(), account.getStatus(), account.getGlobalRole(), account.getLastLoginAt());
    }
}
