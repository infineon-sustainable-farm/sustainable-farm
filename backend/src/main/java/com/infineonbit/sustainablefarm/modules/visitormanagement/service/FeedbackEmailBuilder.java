package com.infineonbit.sustainablefarm.modules.visitormanagement.service;

import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Feedback;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.BookingEmailBuilder.MailContent;
import org.springframework.web.util.HtmlUtils;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Builds the email that routes a visitor's feedback to the person in charge of the follow-up. It
 * goes to the farm staff, so it is written in English like the application's default language.
 * Every value written by a visitor is escaped.
 */
public final class FeedbackEmailBuilder {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm")
            .withZone(ZoneId.of("Africa/Ouagadougou"));

    private FeedbackEmailBuilder() {
    }

    public static MailContent routed(Feedback feedback) {
        String visitor = feedback.getVisitorName() == null ? "A visitor" : feedback.getVisitorName();
        String subject = "Visitor feedback to follow up: " + visitor + " (" + feedback.getRating() + "/5)";
        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;"
                + "border:1px solid #e2e8f0;border-radius:8px;overflow:hidden;\">");
        html.append("<div style=\"background:#065e55;color:#fff;padding:16px 24px;\">");
        html.append("<h2 style=\"margin:0;\">Visitor feedback</h2>");
        html.append("</div>");
        html.append("<div style=\"padding:24px;\">")
                .append("<p>This visitor feedback was sent to you from Visitor Management, for you to follow up.</p>")
                .append("<table style=\"border-collapse:collapse;width:100%;font-size:14px;\">")
                .append(row("Visitor", visitor))
                .append(row("Received", feedback.getSubmittedAt() == null ? "-" : WHEN.format(feedback.getSubmittedAt())))
                .append(row("Channel", feedback.getOrigin() == null ? "-" : feedback.getOrigin().name()))
                .append(row("Rating", feedback.getRating() + " / 5"))
                .append(row("Safety briefing clear", orDash(feedback.getBriefingClear())))
                .append(row("Learnt something new", orDash(feedback.getEducationalValue())))
                .append(row("Would recommend", orDash(feedback.getRecommend())))
                .append(row("Comment", orDash(feedback.getComment())))
                .append("</table>")
                .append("</div></div>");
        return new MailContent(subject, html.toString());
    }

    private static String orDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String row(String label, String value) {
        return "<tr><td style=\"border:1px solid #e2e8f0;padding:8px;color:#475569;\">"
                + HtmlUtils.htmlEscape(label) + "</td>"
                + "<td style=\"border:1px solid #e2e8f0;padding:8px;font-weight:600;\">"
                + HtmlUtils.htmlEscape(value) + "</td></tr>";
    }
}
