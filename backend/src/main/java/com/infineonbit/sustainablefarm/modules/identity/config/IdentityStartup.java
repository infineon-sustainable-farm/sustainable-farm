package com.infineonbit.sustainablefarm.modules.identity.config;

import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.service.AccountService;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Accounts at startup, once the people are loaded:
 * <ul>
 *   <li>every profile: the first platform admin from {@code APP_ADMIN_EMAIL}, {@code APP_ADMIN_NAME}
 *       and {@code APP_ADMIN_PASSWORD}, when there is no active admin (temporary password, to change
 *       at the first sign-in);</li>
 *   <li>{@code dev} profile, on a database without accounts: one account per demo person with an
 *       email, password {@value #DEMO_PASSWORD}; the first one is platform admin (docs/SETUP.md).</li>
 * </ul>
 */
@Component
@IdentityEnabled
@RequiredArgsConstructor
public class IdentityStartup {

    /** The password of every demo account, documented in docs/SETUP.md; never used outside dev. */
    public static final String DEMO_PASSWORD = "farm-demo-2026";

    private static final Logger log = LoggerFactory.getLogger(IdentityStartup.class);

    private final AccountService accountService;
    private final PersonDirectory personDirectory;
    private final Environment environment;

    @Value("${app.identity.admin.email:}")
    private String adminEmail;

    @Value("${app.identity.admin.name:Platform admin}")
    private String adminName;

    @Value("${app.identity.admin.password:}")
    private String adminPassword;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (environment.acceptsProfiles(Profiles.of("dev")) && !accountService.hasAccounts()) {
            List<PersonDto> people = personDirectory.listActive().stream()
                    .filter(p -> p.email() != null && !p.email().isBlank()).toList();
            for (int i = 0; i < people.size(); i++) {
                accountService.createDemoAccount(people.get(i), i == 0 ? GlobalRole.PLATFORM_ADMIN : GlobalRole.MEMBER, DEMO_PASSWORD);
            }
            if (!people.isEmpty()) {
                log.info("Demo accounts created: {} people, admin {}, password {}", people.size(), people.get(0).email(), DEMO_PASSWORD);
            }
        }
        if (!adminEmail.isBlank() && !adminPassword.isBlank()) {
            accountService.ensureAdmin(adminEmail, adminName, adminPassword);
        }
    }
}
