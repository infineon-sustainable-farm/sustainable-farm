package com.infineonbit.sustainablefarm.modules.visitormanagement.service;

import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Feedback;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.FeedbackChannel;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.BookingEmailBuilder.MailContent;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackEmailBuilderTest {

    private Feedback feedback() {
        Feedback feedback = new Feedback();
        feedback.setVisitorName("Julia <Becker>");
        feedback.setRating(4);
        feedback.setOrigin(FeedbackChannel.ON_SITE);
        feedback.setRecommend("yes");
        feedback.setComment("Great tour <script>alert(1)</script>");
        feedback.setSubmittedAt(Instant.parse("2026-12-03T10:30:00Z"));
        return feedback;
    }

    @Test
    void theMail_showsTheFeedback_escaped_withAButtonToTheScreen() {
        MailContent mail = FeedbackEmailBuilder.routed(feedback(), "https://farm.example/");

        assertThat(mail.subject()).isEqualTo("Visitor feedback to follow up: Julia <Becker> (4/5)");
        assertThat(mail.html())
                .contains("★★★★☆")
                .contains("On-site tablet")
                .contains("Yes")
                .contains("3 December 2026, 10:30")
                .contains("Julia &lt;Becker&gt;")
                .contains("&lt;script&gt;")
                .doesNotContain("<script>")
                .contains("href=\"https://farm.example/visitormanagement/feedback\"");
    }

    @Test
    void noButton_withoutTheAddressOfTheApplication() {
        assertThat(FeedbackEmailBuilder.routed(feedback(), "").html()).doesNotContain("Open the feedback");
    }
}
