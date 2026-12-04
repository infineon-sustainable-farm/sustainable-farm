package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.core.notification.EmailLayout;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Lang;
import com.infineonbit.sustainablefarm.core.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The emails of identity: an invitation and a password reset, each with its one-time link. Sent
 * through {@link NotificationService}: the console one in development, SMTP when
 * {@code app.mail.enabled=true}. When it is not sent, the admin screen shows the link to pass on.
 */
@Component
@RequiredArgsConstructor
class IdentityMailer {

    private final NotificationService notificationService;

    @Value("${app.identity.public-url:http://localhost:3000}")
    private String publicUrl;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    /** @return whether the email was really sent (false with the console notification) */
    boolean sendInvitation(String email, String fullName, String linkPath) {
        String html = EmailLayout.of(Lang.EN)
                .preheader("Your Sustainable Farm account is ready: choose your password.")
                .eyebrow("Your account")
                .title("Welcome to Sustainable Farm")
                .paragraph(greeting(fullName))
                .paragraph("An account was created for you on Sustainable Farm, the platform of the farm from the "
                        + "orchard to export. To sign in, first choose your password.")
                .button("Choose my password", link(linkPath))
                .note("This link works once and stays valid for 48 hours. If you were not expecting this "
                        + "invitation, you can ignore this email.")
                .build();
        return notificationService.send(email, "Sustainable Farm: your account", html) && mailEnabled;
    }

    boolean sendPasswordReset(String email, String fullName, String linkPath) {
        String html = EmailLayout.of(Lang.EN)
                .preheader("Choose a new password for your Sustainable Farm account.")
                .eyebrow("Password")
                .title("Reset your password")
                .paragraph(greeting(fullName))
                .paragraph("We received a request to reset the password of your Sustainable Farm account. "
                        + "Choose a new one with the button below.")
                .button("Choose a new password", link(linkPath))
                .note("This link works once and stays valid for 1 hour. If you did not ask for it, ignore this "
                        + "email: your password does not change.")
                .build();
        return notificationService.send(email, "Sustainable Farm: reset your password", html) && mailEnabled;
    }

    private static String greeting(String fullName) {
        return fullName == null || fullName.isBlank() ? "Hello," : "Hello " + fullName + ",";
    }

    private String link(String linkPath) {
        return publicUrl.replaceAll("/+$", "") + linkPath;
    }
}
