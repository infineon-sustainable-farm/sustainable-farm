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
 *       email, with the password {@code app.identity.demo-password} ({@code APP_DEMO_PASSWORD},
 *       set in application-dev.properties only); the person of {@code app.identity.demo-admin-email}
 *       (else the first one) is platform admin (docs/SETUP.md).</li>
 * </ul>
 */
@Component
@IdentityEnabled
@RequiredArgsConstructor
public class IdentityStartup {

    private static final Logger log = LoggerFactory.getLogger(IdentityStartup.class);

    private final AccountService accountService;
    private final PersonDirectory personDirectory;
    private final Environment environment;

    @Value("${app.identity.demo-password:}")
    private String demoPassword;

    @Value("${app.identity.demo-admin-email:}")
    private String demoAdminEmail;

    @Value("${app.identity.admin.email:}")
    private String adminEmail;

    @Value("${app.identity.admin.name:Platform admin}")
    private String adminName;

    @Value("${app.identity.admin.password:}")
    private String adminPassword;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (environment.acceptsProfiles(Profiles.of("dev")) && !demoPassword.isBlank() && !accountService.hasAccounts()) {
            List<PersonDto> people = personDirectory.listActive().stream()
                    .filter(p -> p.email() != null && !p.email().isBlank()).toList();
            // The demo admin: the person of app.identity.demo-admin-email, else the first one.
            PersonDto admin = people.stream().filter(p -> p.email().equalsIgnoreCase(demoAdminEmail)).findFirst()
                    .orElse(people.isEmpty() ? null : people.get(0));
            for (PersonDto person : people) {
                accountService.createDemoAccount(person, person == admin ? GlobalRole.PLATFORM_ADMIN : GlobalRole.MEMBER, demoPassword);
            }
            if (admin != null) {
                log.info("Demo accounts created: {} people, admin {} (password in docs/SETUP.md)", people.size(), admin.email());
            }
        }
        if (!adminEmail.isBlank() && !adminPassword.isBlank()) {
            accountService.ensureAdmin(adminEmail, adminName, adminPassword);
        }
    }
}
