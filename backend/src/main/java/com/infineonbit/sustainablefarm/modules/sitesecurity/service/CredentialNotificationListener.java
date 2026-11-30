package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.core.notification.NotificationService;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialNotificationStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityCredentialRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Emails a credential holder once the change is committed, on another thread: a mail failure
 * never undoes or delays the change. The address is the person's email in the shared people
 * directory, read at sending time. The result is stored so that the interface can show it.
 * Logs carry the credential id, never the email.
 */
@Component
@RequiredArgsConstructor
public class CredentialNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(CredentialNotificationListener.class);

    private final SiteSecurityCredentialRepository credentialRepository;
    private final PersonDirectory personDirectory;
    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCredentialNotification(CredentialNotificationEvent event) {
        SiteSecurityCredential credential = credentialRepository.findWithZoneById(event.credentialId()).orElse(null);
        if (credential == null) {
            return;
        }
        PersonDto person = personDirectory.findById(credential.getPersonId()).orElse(null);
        if (person == null || person.email() == null || person.email().isBlank()) {
            return;
        }
        boolean isGrant = event.type() == CredentialNotificationEvent.Type.GRANTED;
        if (isGrant && credential.getStatus() == CredentialStatus.REVOKED) {
            return;
        }

        CredentialNotificationStatus result = send(event, credential, person);
        if (isGrant) {
            credentialRepository.updateGrantNotificationStatus(credential.getId(), result, CredentialStatus.REVOKED);
        } else {
            credentialRepository.updateNotificationStatus(credential.getId(), result);
        }
    }

    private CredentialNotificationStatus send(CredentialNotificationEvent event, SiteSecurityCredential credential,
            PersonDto person) {
        try {
            CredentialEmailBuilder.MailContent mail =
                    CredentialEmailBuilder.build(event.type(), credential, person.fullName());
            if (notificationService.send(person.email(), mail.subject(), mail.html())) {
                return CredentialNotificationStatus.SENT;
            }
        } catch (RuntimeException e) {
            log.warn("Email error for credential {}: {}", credential.getId(), e.getClass().getSimpleName());
        }
        log.warn("The {} email for credential {} was not sent.", event.type(), credential.getId());
        return CredentialNotificationStatus.FAILED;
    }
}
