package com.community.volunteer.util;

import com.community.volunteer.dto.CertificateViewDto;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/**
 * Generates landscape PDF participation certificates using OpenPDF.
 */
@Component
public class CertificatePdfGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMMM yyyy");

    public byte[] generate(CertificateViewDto cert) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 50, 50, 45, 45);

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // Draw decorative double border
            PdfContentByte canvas = writer.getDirectContent();
            float width = PageSize.A4.rotate().getWidth();
            float height = PageSize.A4.rotate().getHeight();

            canvas.setColorStroke(new Color(25, 135, 84));
            canvas.setLineWidth(4f);
            canvas.rectangle(24, 24, width - 48, height - 48);
            canvas.stroke();

            canvas.setColorStroke(new Color(13, 110, 253));
            canvas.setLineWidth(1.2f);
            canvas.rectangle(32, 32, width - 64, height - 64);
            canvas.stroke();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(25, 135, 84));
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 30, new Color(33, 37, 41));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 14, new Color(108, 117, 125));
            Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 26, new Color(13, 110, 253));
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 14, new Color(33, 37, 41));
            Font eventFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, new Color(25, 135, 84));
            Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 11, new Color(90, 98, 104));

            Paragraph brand = new Paragraph("COMMUNITY VOLUNTEER REGISTRATION SYSTEM", brandFont);
            brand.setAlignment(Element.ALIGN_CENTER);
            brand.setSpacingAfter(12f);
            document.add(brand);

            Paragraph title = new Paragraph("CERTIFICATE OF APPRECIATION", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10f);
            document.add(title);

            Paragraph presented = new Paragraph("This certificate is proudly presented to", subtitleFont);
            presented.setAlignment(Element.ALIGN_CENTER);
            presented.setSpacingAfter(14f);
            document.add(presented);

            Paragraph recipient = new Paragraph(cert.getVolunteerName(), nameFont);
            recipient.setAlignment(Element.ALIGN_CENTER);
            recipient.setSpacingAfter(14f);
            document.add(recipient);

            Paragraph contribution = new Paragraph(
                    "for outstanding community service and active participation in", bodyFont);
            contribution.setAlignment(Element.ALIGN_CENTER);
            contribution.setSpacingAfter(10f);
            document.add(contribution);

            Paragraph eventTitle = new Paragraph(cert.getEventName(), eventFont);
            eventTitle.setAlignment(Element.ALIGN_CENTER);
            eventTitle.setSpacingAfter(6f);
            document.add(eventTitle);

            String detailsText = String.format(
                    "%s  |  Location: %s  |  Event Date: %s  |  Verified Hours: %.1f hrs",
                    cert.getEventCategory().getDisplayName(),
                    cert.getLocation(),
                    cert.getEventDate().format(DATE_FMT),
                    cert.getHours());
            Paragraph details = new Paragraph(detailsText, bodyFont);
            details.setAlignment(Element.ALIGN_CENTER);
            details.setSpacingAfter(36f);
            document.add(details);

            Paragraph footer = new Paragraph(
                    "Certificate Number: " + cert.getCertificateNumber()
                            + "    |    Issued Date: " + cert.getIssuedDate().format(DATE_FMT),
                    metaFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to generate certificate PDF", ex);
        }
    }
}
