package com.infineonbit.sustainablefarm.modules.visitormanagement.service;

import com.infineonbit.sustainablefarm.core.notification.EmailLayout;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Detail;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Lang;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Feedback;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.FeedbackChannel;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.BookingEmailBuilder.MailContent;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds the email that routes a visitor's feedback to the person in charge of the follow-up, in
 * the platform layout ({@link EmailLayout}). It goes to the farm staff, so it is written in
 * English like the application's default language. The layout escapes every value, including
 * what the visitor typed.
 */
public final class FeedbackEmailBuilder {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)
            .withZone(ZoneId.of("Africa/Ouagadougou"));

    /** Path of the feedback screen in the application. */
    private static final String FEEDBACK_PATH = "/visitormanagement/feedback";

    private FeedbackEmailBuilder() {
    }

    /**
     * @param publicUrl address of the application, for the button that opens the feedback screen;
     *                  no button when blank
     */
    public static MailContent routed(Feedback feedback, String publicUrl) {
        String visitor = feedback.getVisitorName() == null || feedback.getVisitorName().isBlank()
                ? "A visitor" : feedback.getVisitorName();
        String subject = "Visitor feedback to follow up: " + visitor + " (" + feedback.getRating() + "/5)";
        String button = publicUrl == null || publicUrl.isBlank()
                ? null : publicUrl.replaceAll("/+$", "") + FEEDBACK_PATH;

        EmailLayout layout = EmailLayout.of(Lang.EN)
                .preheader(visitor + " rated the visit " + feedback.getRating() + "/5. It was sent to you to follow up.")
                .eyebrow("Visitor Management · Feedback")
                .title("A visitor's feedback for you")
                .paragraph("Hello,")
                .paragraph("This feedback was sent to you from Visitor Management, so that you can follow it up.")
                .details(List.of(
                        new Detail("Visitor", visitor),
                        new Detail("Received", feedback.getSubmittedAt() == null ? null : WHEN.format(feedback.getSubmittedAt())),
                        new Detail("Collected", channel(feedback.getOrigin())),
                        new Detail("Rating", stars(feedback.getRating()) + "  " + feedback.getRating() + " / 5"),
                        new Detail("Safety briefing clear", answer(feedback.getBriefingClear())),
                        new Detail("Learnt something new", answer(feedback.getEducationalValue())),
                        new Detail("Would recommend the visit", answer(feedback.getRecommend()))));
        if (feedback.getComment() != null && !feedback.getComment().isBlank()) {
            layout.paragraph("Their comment:").quote(feedback.getComment());
        }
        String html = layout
                .button(button == null ? null : "Open the feedback", button)
                .note("Once followed up, you can let the Visitor Management team know so they can close it.")
                .build();
        return new MailContent(subject, html);
    }

    private static String stars(int rating) {
        int filled = Math.max(0, Math.min(5, rating));
        return "★".repeat(filled) + "☆".repeat(5 - filled);
    }

    private static String channel(FeedbackChannel channel) {
        if (channel == null) {
            return null;
        }
        return switch (channel) {
            case ON_SITE -> "On-site tablet, at the end of the visit";
            case EMAIL -> "Survey sent by email";
            case SMS -> "Survey sent by SMS";
            case WHATSAPP -> "Survey sent by WhatsApp";
        };
    }

    /** The survey answers are free words ("yes", "medium"…): shown with a capital letter. */
    private static String answer(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
