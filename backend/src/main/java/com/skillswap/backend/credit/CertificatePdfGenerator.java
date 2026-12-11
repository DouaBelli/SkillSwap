package com.skillswap.backend.credit;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Draws the certificate PDF (FR-17): the volunteer's name, the milestone and the date.
 * Uses the built-in Helvetica font, so names must use Latin letters.
 */
@Component
public class CertificatePdfGenerator {

    private static final Color BLUE = new Color(0x1E, 0x5A, 0xA8);
    private static final Color DARK = new Color(0x22, 0x2B, 0x38);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    public byte[] generate(String fullName, String milestoneTitle, int creditsRequired, OffsetDateTime issuedAt) {
        Document document = new Document(PageSize.A4.rotate(), 60, 60, 60, 60);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // blue frame around the page
            PdfContentByte canvas = writer.getDirectContent();
            Rectangle page = document.getPageSize();
            canvas.setColorStroke(BLUE);
            canvas.setLineWidth(5);
            canvas.rectangle(28, 28, page.getWidth() - 56, page.getHeight() - 56);
            canvas.stroke();

            document.add(centered("SkillSwap", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, BLUE), 30, 6));
            document.add(centered("Certificate of Volunteering", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 36, DARK), 0, 28));
            document.add(centered("This certificate is proudly given to", FontFactory.getFont(FontFactory.HELVETICA, 16, DARK), 0, 14));
            document.add(centered(fullName, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 32, BLUE), 0, 18));
            document.add(centered("for helping other students and earning " + creditsRequired
                    + " volunteer credits on SkillSwap.", FontFactory.getFont(FontFactory.HELVETICA, 16, DARK), 0, 12));
            document.add(centered(milestoneTitle, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, DARK), 0, 30));
            document.add(centered("Issued on " + DATE.format(issuedAt), FontFactory.getFont(FontFactory.HELVETICA, 14, DARK), 0, 0));

            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not create the certificate PDF.", e);
        }
        return out.toByteArray();
    }

    private static Paragraph centered(String text, Font font, float before, float after) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(before);
        p.setSpacingAfter(after);
        return p;
    }
}
