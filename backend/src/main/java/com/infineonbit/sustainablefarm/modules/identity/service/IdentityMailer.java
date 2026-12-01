package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.core.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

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
        return send(email, "Sustainable Farm: your account",
                "Hello " + fullName + ",", "An account was created for you on Sustainable Farm. Choose your password with this link, valid 48 hours:", linkPath);
    }

    boolean sendPasswordReset(String email, String fullName, String linkPath) {
        return send(email, "Sustainable Farm: reset your password",
                "Hello " + fullName + ",", "Choose a new password with this link, valid 1 hour. If you did not ask for it, ignore this email.", linkPath);
    }

    private boolean send(String email, String subject, String greeting, String text, String linkPath) {
        String link = publicUrl.replaceAll("/+$", "") + linkPath;
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;\">"
                + "<p>" + HtmlUtils.htmlEscape(greeting) + "</p>"
                + "<p>" + HtmlUtils.htmlEscape(text) + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(link) + "\">" + HtmlUtils.htmlEscape(link) + "</a></p></div>";
        return notificationService.send(email, subject, html) && mailEnabled;
    }
}
