package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.core.notification.EmailLayout;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Detail;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Lang;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds the emails sent to a credential holder, in French, in the platform layout
 * ({@link EmailLayout}). The subjects are fixed because the mail layer logs them, so they must
 * never contain personal data.
 */
final class CredentialEmailBuilder {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    record MailContent(String subject, String html) {
    }

    private CredentialEmailBuilder() {
    }

    static MailContent build(CredentialNotificationEvent.Type type, SiteSecurityCredential credential, String holderName) {
        return switch (type) {
            case GRANTED -> new MailContent("Votre accès au site a été accordé", EmailLayout.of(Lang.FR)
                    .preheader("Votre accès à la zone " + credential.getZone().getName() + " est actif.")
                    .eyebrow("Sécurité du site")
                    .title("Votre accès est accordé")
                    .paragraph(greeting(holderName))
                    .paragraph("Un accès au site de la ferme vous a été accordé. Voici ce qu'il vous permet.")
                    .details(details(credential, holderName))
                    .note("Cet accès est personnel. Pour toute question, contactez l'équipe de sécurité du site.")
                    .build());
            case REVOKED -> new MailContent("Votre accès au site a été révoqué", EmailLayout.of(Lang.FR)
                    .preheader("Votre accès au site n'est plus valable.")
                    .eyebrow("Sécurité du site")
                    .title("Votre accès a été révoqué")
                    .paragraph(greeting(holderName))
                    .paragraph("Votre accès au site de la ferme a été révoqué : il n'est plus valable à partir "
                            + "de maintenant.")
                    .details(details(credential, holderName))
                    .note("Si vous pensez qu'il s'agit d'une erreur, contactez l'équipe de sécurité du site.")
                    .build());
        };
    }

    private static List<Detail> details(SiteSecurityCredential credential, String holderName) {
        return List.of(
                new Detail("Titulaire", holderName),
                new Detail("Zone", credential.getZone().getName()),
                new Detail("Niveau d'accès", credential.getZone().getCode()),
                new Detail("Valable jusqu'au", credential.getValidUntil() == null
                        ? "Sans limite de durée" : credential.getValidUntil().format(DATE)));
    }

    private static String greeting(String holderName) {
        return holderName == null || holderName.isBlank() ? "Bonjour," : "Bonjour " + holderName + ",";
    }
}
