package com.infineonbit.sustainablefarm.modules.visitormanagement.service;

import com.infineonbit.sustainablefarm.core.notification.EmailLayout;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Detail;
import com.infineonbit.sustainablefarm.core.notification.EmailLayout.Lang;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.Booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds the subject and HTML body of booking confirmation / reminder emails, in French (the
 * language of the visitors of the farm), in the platform layout ({@link EmailLayout}).
 */
public final class BookingEmailBuilder {

    private static final Locale FRENCH = Locale.FRENCH;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FRENCH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH'h'mm", FRENCH);

    private BookingEmailBuilder() {
    }

    public static MailContent confirmation(Booking booking) {
        String subject = "Votre réservation " + reference(booking) + " est confirmée";
        String html = EmailLayout.of(Lang.FR)
                .preheader("Réservation " + reference(booking) + " : " + booking.getActivity().getName()
                        + ", " + date(booking) + ".")
                .eyebrow("Réservation confirmée")
                .title("À bientôt à la ferme !")
                .paragraph(greeting(booking))
                .paragraph("Merci pour votre réservation. Elle est confirmée : voici le récapitulatif de votre visite.")
                .details(details(booking))
                .paragraph("Le paiement se fait à l'arrivée, en espèces, par Orange Money ou par Moov Money.")
                .note("Pour toute modification ou annulation, contactez la ferme en indiquant la référence "
                        + reference(booking) + ".")
                .build();
        return new MailContent(subject, html);
    }

    public static MailContent reminder(Booking booking) {
        String subject = "Rappel : " + booking.getActivity().getName() + " demain à la ferme";
        String html = EmailLayout.of(Lang.FR)
                .preheader("Votre activité " + booking.getActivity().getName() + " a lieu dans moins de 24 heures.")
                .eyebrow("Rappel")
                .title("C'est pour demain !")
                .paragraph(greeting(booking))
                .paragraph("Votre activité a lieu dans moins de 24 heures. Nous avons hâte de vous accueillir.")
                .details(details(booking))
                .note("Pensez à prévoir de l'eau et un chapeau : la visite se fait en grande partie à l'extérieur.")
                .build();
        return new MailContent(subject, html);
    }

    private static List<Detail> details(Booking booking) {
        return List.of(
                new Detail("Référence", reference(booking)),
                new Detail("Activité", booking.getActivity().getName()),
                new Detail("Date", capitalize(date(booking))),
                new Detail("Créneau", booking.getTimeSlot().getStartTime().format(TIME)
                        + " – " + booking.getTimeSlot().getEndTime().format(TIME)),
                new Detail("Personnes", String.valueOf(booking.getPeopleCount())),
                new Detail("Total", total(booking)));
    }

    private static String greeting(Booking booking) {
        String name = booking.getVisitorFullName();
        return name == null || name.isBlank() ? "Bonjour," : "Bonjour " + name + ",";
    }

    private static String date(Booking booking) {
        return booking.getTimeSlot().getDate().format(DATE);
    }

    /** "12 000 FCFA": whole francs, grouped by thousands the French way. */
    private static String total(Booking booking) {
        BigDecimal amount = booking.getActivity().getPrice().amount()
                .multiply(BigDecimal.valueOf(booking.getPeopleCount()))
                .setScale(0, RoundingMode.HALF_UP);
        return NumberFormat.getIntegerInstance(FRENCH).format(amount).replace(' ', ' ') + " FCFA";
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String reference(Booking booking) {
        String id = booking.getId() == null ? "" : String.format("%05d", booking.getId());
        return "BK-" + id;
    }

    public record MailContent(String subject, String html) {
    }
}
