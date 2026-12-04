package com.infineonbit.sustainablefarm.core.notification;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Real SMTP notification sink, active when {@code app.mail.enabled=true}.
 *
 * <p>Delivery failures are logged and swallowed so that a broken mail relay
 * never blocks the surrounding business operation (per the module rules).</p>
 *
 * <p>Each message carries a plain text version next to the HTML one, and the logo of
 * {@link EmailLayout} attached inline when the HTML refers to it.</p>
 */
@Service
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
public class SmtpNotificationServiceImpl implements NotificationService {

    private static final String SENDER_NAME = "Sustainable Farm";

    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationServiceImpl.class);

    private final JavaMailSender mailSender;
    private final String from;

    public SmtpNotificationServiceImpl(JavaMailSender mailSender,
                                       @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public boolean send(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            // A bare address gets the platform's name; an address written "Name <address>" is kept.
            if (from.contains("<")) {
                helper.setFrom(from);
            } else {
                helper.setFrom(from, SENDER_NAME);
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plainText(htmlBody), htmlBody);
            if (htmlBody.contains("cid:" + EmailLayout.LOGO_CID)) {
                helper.addInline(EmailLayout.LOGO_CID, new ClassPathResource(EmailLayout.LOGO_RESOURCE), "image/png");
            }
            mailSender.send(message);
            log.info("Email sent to {} (subject: {})", to, subject);
            return true;
        } catch (Exception e) {
            log.error("Failed to send email to {} (subject: {}): {}", to, subject, e.getMessage());
            return false;
        }
    }

    private static final Pattern LINK =
            Pattern.compile("(?is)<a [^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>");

    /** The text version of an HTML email: blocks on their own lines, links kept, tags removed. */
    static String plainText(String html) {
        // A link: its text, then the address when the text is not the address already.
        String withLinks = LINK.matcher(html).replaceAll(m -> {
            String label = m.group(2).replaceAll("<[^>]+>", "").strip();
            String href = m.group(1);
            return Matcher.quoteReplacement(label.equals(href) ? href : label + " (" + href + ")");
        });
        String text = withLinks
                .replaceAll("(?is)<(head|title|style)[^>]*>.*?</\\1>", "")
                .replaceAll("(?is)<div style=\"display:none[^>]*>.*?</div>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|h1|tr|table)>", "\n")
                .replaceAll("(?i)</td>", "  ")
                .replaceAll("<[^>]+>", "");
        text = HtmlUtils.htmlUnescape(text).replace('\u00a0', ' ');
        return text.lines().map(String::strip).filter(line -> !line.isEmpty())
                .reduce((a, b) -> a + "\n" + b).orElse("");
    }
}