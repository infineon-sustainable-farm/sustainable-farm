package com.infineonbit.sustainablefarm.core.notification;

import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Detail;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Lang;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EmailLayoutTest {

    @Test
    void theLayout_carriesTheBrand_theContent_andTheFooterInItsLanguage() {
        String html = EmailLayout.of(Lang.FR)
                .preheader("Aperçu")
                .eyebrow("Réservation confirmée")
                .title("À bientôt à la ferme !")
                .paragraph("Bonjour Awa,")
                .details(List.of(new Detail("Référence", "BK-00012"), new Detail("Personnes", null)))
                .button("Voir ma réservation", "https://farm.example/b/12")
                .note("Paiement à l'arrivée.")
                .build();

        assertThat(html).startsWith("<!DOCTYPE html>").contains("<html lang=\"fr\">")
                .contains("src=\"cid:" + EmailLayout.LOGO_CID + "\"")
                .contains("Sustainable Farm")
                .contains("À bientôt à la ferme !")
                .contains("BK-00012")
                .contains("—")
                .contains("href=\"https://farm.example/b/12\"")
                .contains("Si le bouton ne fonctionne pas")
                .contains("Merci de ne pas y répondre");
    }

    @Test
    void everyText_isEscaped() {
        String html = EmailLayout.of(Lang.EN)
                .title("<b>Title</b>")
                .paragraph("<script>alert(1)</script>")
                .details(List.of(new Detail("Name", "<img src=x onerror=alert(1)>")))
                .quote("\"quoted\" & <i>styled</i>")
                .build();

        assertThat(html).doesNotContain("<script>").doesNotContain("<img src=x").doesNotContain("<i>styled")
                .contains("&lt;script&gt;").contains("&lt;b&gt;Title&lt;/b&gt;");
    }

    @Test
    void noButton_withoutAnAddress() {
        String html = EmailLayout.of(Lang.EN).title("Hello").button("Open", null).build();

        assertThat(html).doesNotContain("Open</a>").doesNotContain("If the button does not work");
    }
}
