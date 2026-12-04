package com.infineonbit.sustainablefarm.core.notification;

import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The one look of every email the platform sends: the Sustainable Farm header with its logo, a
 * title, paragraphs, an optional table of details, an optional quote, an optional button with the
 * link written out below it, a note and the footer.
 *
 * <p>Email clients only render tables and inline styles reliably (Gmail, Outlook, Apple Mail), so
 * the layout is built that way, 600 px wide, with the colours of the application theme
 * ({@code frontend/src/index.css}). The logo is attached to the message and referenced by
 * {@link #LOGO_CID}: no remote image to block. Every text is escaped here, so callers pass raw
 * values, including what visitors typed.</p>
 */
public final class EmailLayout {

    /** Content id of the logo, attached inline by {@link SmtpNotificationServiceImpl}. */
    public static final String LOGO_CID = "sf-logo";

    /** Classpath resource of the logo attached to the messages. */
    public static final String LOGO_RESOURCE = "mail/logo.png";

    // Application theme (frontend/src/index.css).
    private static final String PRIMARY = "#0a8276";
    private static final String PRIMARY_PRESSED = "#065e55";
    private static final String PRIMARY_TINT = "#f0fdfa";
    private static final String TEXT = "#0b1c30";
    private static final String MUTED = "#6b7280";
    private static final String BORDER = "#e5e7eb";
    private static final String PAGE = "#f8f9ff";
    private static final String FONT = "'Inter','Segoe UI',Roboto,Helvetica,Arial,sans-serif";

    /** The fixed words of the layout, in the language of the email. */
    public enum Lang {
        EN("en", "Sustainable Farm", "If the button does not work, copy this link into your browser:",
                "This email was sent automatically by Sustainable Farm. Please do not reply to it.",
                "From Banfora, Burkina Faso, to Germany"),
        FR("fr", "Sustainable Farm", "Si le bouton ne fonctionne pas, copiez ce lien dans votre navigateur :",
                "Cet e-mail a été envoyé automatiquement par Sustainable Farm. Merci de ne pas y répondre.",
                "De Banfora, Burkina Faso, jusqu'en Allemagne");

        private final String code;
        private final String brand;
        private final String linkFallback;
        private final String automated;
        private final String tagline;

        Lang(String code, String brand, String linkFallback, String automated, String tagline) {
            this.code = code;
            this.brand = brand;
            this.linkFallback = linkFallback;
            this.automated = automated;
            this.tagline = tagline;
        }
    }

    private final Lang lang;
    private String preheader = "";
    private String eyebrow;
    private String title = "";
    private final List<String> blocks = new ArrayList<>();
    private String buttonLabel;
    private String buttonUrl;
    private String note;

    private EmailLayout(Lang lang) {
        this.lang = lang;
    }

    public static EmailLayout of(Lang lang) {
        return new EmailLayout(lang);
    }

    /** The line mail clients show next to the subject in the inbox (hidden in the message). */
    public EmailLayout preheader(String text) {
        this.preheader = text == null ? "" : text;
        return this;
    }

    /** A small label above the title, e.g. the module the email comes from. */
    public EmailLayout eyebrow(String text) {
        this.eyebrow = text;
        return this;
    }

    public EmailLayout title(String text) {
        this.title = text == null ? "" : text;
        return this;
    }

    public EmailLayout paragraph(String text) {
        if (text != null && !text.isBlank()) {
            blocks.add("<p style=\"margin:0 0 16px;font-size:15px;line-height:24px;color:" + TEXT + ";\">"
                    + esc(text) + "</p>");
        }
        return this;
    }

    /** A table of label / value rows, on a light tinted panel. Blank values show a dash. */
    public EmailLayout details(List<Detail> rows) {
        if (rows == null || rows.isEmpty()) {
            return this;
        }
        StringBuilder html = new StringBuilder();
        html.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
                .append("style=\"margin:8px 0 24px;background:").append(PRIMARY_TINT)
                .append(";border:1px solid #ccfbf1;border-radius:10px;border-collapse:separate;\">");
        for (int i = 0; i < rows.size(); i++) {
            Detail row = rows.get(i);
            String divider = i < rows.size() - 1 ? "border-bottom:1px solid #ccfbf1;" : "";
            html.append("<tr>")
                    .append("<td style=\"padding:12px 16px;").append(divider).append("font-size:13px;line-height:20px;color:")
                    .append(MUTED).append(";width:42%;vertical-align:top;\">").append(esc(row.label())).append("</td>")
                    .append("<td style=\"padding:12px 16px;").append(divider).append("font-size:14px;line-height:20px;color:")
                    .append(TEXT).append(";font-weight:600;vertical-align:top;\">")
                    .append(esc(row.value() == null || row.value().isBlank() ? "—" : row.value())).append("</td>")
                    .append("</tr>");
        }
        html.append("</table>");
        blocks.add(html.toString());
        return this;
    }

    /** A quoted text, e.g. a visitor's comment. */
    public EmailLayout quote(String text) {
        if (text != null && !text.isBlank()) {
            blocks.add("<div style=\"margin:0 0 24px;padding:12px 16px;border-left:4px solid " + PRIMARY
                    + ";background:#f9fafb;font-size:15px;line-height:24px;font-style:italic;color:" + TEXT + ";\">"
                    + esc(text) + "</div>");
        }
        return this;
    }

    /** The main action: a button, with the link written out below it for clients that block buttons. */
    public EmailLayout button(String label, String url) {
        this.buttonLabel = label;
        this.buttonUrl = url;
        return this;
    }

    /** A small note under the content, e.g. how long a link stays valid. */
    public EmailLayout note(String text) {
        this.note = text;
        return this;
    }

    public String build() {
        StringBuilder html = new StringBuilder(4096);
        html.append("<!DOCTYPE html><html lang=\"").append(lang.code).append("\"><head>")
                .append("<meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<meta name=\"color-scheme\" content=\"light\"><meta name=\"supported-color-schemes\" content=\"light\">")
                .append("<title>").append(esc(title)).append("</title></head>")
                .append("<body style=\"margin:0;padding:0;background:").append(PAGE).append(";\">");

        // Preheader: shown in the inbox list, hidden in the message.
        html.append("<div style=\"display:none;max-height:0;overflow:hidden;opacity:0;mso-hide:all;\">")
                .append(esc(preheader)).append("</div>");

        html.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background:")
                .append(PAGE).append(";\"><tr><td align=\"center\" style=\"padding:32px 12px;\">")
                .append("<table role=\"presentation\" width=\"600\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
                .append("style=\"width:100%;max-width:600px;font-family:").append(FONT).append(";\">");

        // Header: logo and name, over a band in the primary colour.
        html.append("<tr><td style=\"background:#ffffff;border:1px solid ").append(BORDER)
                .append(";border-bottom:0;border-radius:14px 14px 0 0;padding:0;\">")
                .append("<div style=\"height:6px;line-height:6px;font-size:0;background:").append(PRIMARY)
                .append(";border-radius:14px 14px 0 0;\">&nbsp;</div>")
                .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:0;\"><tr>")
                .append("<td style=\"padding:22px 0 18px 32px;vertical-align:middle;\">")
                .append("<img src=\"cid:").append(LOGO_CID).append("\" width=\"50\" height=\"40\" alt=\"\" ")
                .append("style=\"display:block;border:0;width:50px;height:40px;\"></td>")
                .append("<td style=\"padding:22px 32px 18px 12px;vertical-align:middle;\">")
                .append("<div style=\"font-size:17px;line-height:22px;font-weight:700;color:").append(TEXT).append(";\">")
                .append(esc(lang.brand)).append("</div>")
                .append("<div style=\"font-size:12px;line-height:18px;color:").append(MUTED).append(";\">")
                .append(esc(lang.tagline)).append("</div></td></tr></table></td></tr>");

        // Content card.
        html.append("<tr><td style=\"background:#ffffff;border:1px solid ").append(BORDER)
                .append(";border-top:1px solid ").append(BORDER).append(";border-radius:0 0 14px 14px;padding:32px;\">");
        if (eyebrow != null && !eyebrow.isBlank()) {
            html.append("<div style=\"margin:0 0 8px;font-size:12px;line-height:16px;font-weight:700;letter-spacing:1px;")
                    .append("text-transform:uppercase;color:").append(PRIMARY).append(";\">").append(esc(eyebrow)).append("</div>");
        }
        html.append("<h1 style=\"margin:0 0 16px;font-size:24px;line-height:32px;font-weight:700;color:").append(TEXT)
                .append(";\">").append(esc(title)).append("</h1>");
        blocks.forEach(html::append);

        if (buttonLabel != null && buttonUrl != null && !buttonUrl.isBlank()) {
            html.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:8px 0 24px;\"><tr>")
                    .append("<td align=\"center\" bgcolor=\"").append(PRIMARY).append("\" style=\"border-radius:10px;background:")
                    .append(PRIMARY).append(";\">")
                    .append("<a href=\"").append(esc(buttonUrl)).append("\" target=\"_blank\" style=\"display:inline-block;")
                    .append("padding:14px 28px;font-size:15px;line-height:20px;font-weight:700;color:#ffffff;")
                    .append("text-decoration:none;border-radius:10px;\">").append(esc(buttonLabel)).append("</a>")
                    .append("</td></tr></table>")
                    .append("<p style=\"margin:0 0 4px;font-size:12px;line-height:18px;color:").append(MUTED).append(";\">")
                    .append(esc(lang.linkFallback)).append("</p>")
                    .append("<p style=\"margin:0 0 16px;font-size:12px;line-height:18px;word-break:break-all;\">")
                    .append("<a href=\"").append(esc(buttonUrl)).append("\" style=\"color:").append(PRIMARY_PRESSED)
                    .append(";\">").append(esc(buttonUrl)).append("</a></p>");
        }
        if (note != null && !note.isBlank()) {
            html.append("<p style=\"margin:16px 0 0;padding-top:16px;border-top:1px solid ").append(BORDER)
                    .append(";font-size:13px;line-height:20px;color:").append(MUTED).append(";\">")
                    .append(esc(note)).append("</p>");
        }
        html.append("</td></tr>");

        // Footer.
        html.append("<tr><td align=\"center\" style=\"padding:20px 32px 0;font-size:12px;line-height:18px;color:")
                .append(MUTED).append(";\">").append(esc(lang.automated)).append("<br>")
                .append("Sustainable Farm · Banfora, Burkina Faso</td></tr>");

        html.append("</table></td></tr></table></body></html>");
        return html.toString();
    }

    private static String esc(String text) {
        return text == null ? "" : HtmlUtils.htmlEscape(text, "UTF-8");
    }

    /** One row of {@link #details(List)}. */
    public record Detail(String label, String value) {
    }
}
