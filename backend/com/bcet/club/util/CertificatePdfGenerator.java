package com.bcet.club.util;

import com.bcet.club.entity.Certificate;
import com.bcet.club.entity.CertificateConfig;
import com.bcet.club.entity.Event;
import com.bcet.club.entity.User;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

/**
 * Generates an A4 landscape BCET participation certificate PDF with OpenPDF and ZXing QR code.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CertificatePdfGenerator {

    private static final Color NAVY = new Color(15, 23, 42);
    private static final Color PRIMARY_BLUE = new Color(29, 78, 216);
    private static final Color GOLD = new Color(180, 130, 30);
    private static final Color MUTED = new Color(71, 85, 105);
    private static final Color LIGHT_BG = new Color(248, 250, 252);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMMM yyyy");

    private final QrCodeGenerator qrCodeGenerator;
    private final FileStorageService fileStorageService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public byte[] generateCertificatePdf(Certificate certificate, CertificateConfig config) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 44, 44, 38, 36);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            drawCertificateBorder(writer.getDirectContentUnder(), document.getPageSize());

            User student = certificate.getStudent();
            Event event = certificate.getEvent();

            // Header bar with College Logo, College Name, and Club Logo
            PdfPTable header = new PdfPTable(new float[]{1.2f, 4.6f, 1.2f});
            header.setWidthPercentage(100);
            header.setSpacingAfter(12f);

            header.addCell(buildLogoCell(config.getCollegeLogoPath(), "BCET", Element.ALIGN_LEFT));

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            Paragraph collegeP = new Paragraph(
                    config.getCollegeName().toUpperCase(),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, NAVY));
            collegeP.setAlignment(Element.ALIGN_CENTER);
            titleCell.addElement(collegeP);

            Paragraph subP = new Paragraph(
                    "APPROVED BY AICTE  •  AFFILIATED TO MAKAUT, WEST BENGAL",
                    FontFactory.getFont(FontFactory.HELVETICA, 8.5f, MUTED));
            subP.setAlignment(Element.ALIGN_CENTER);
            subP.setSpacingBefore(2f);
            titleCell.addElement(subP);

            Paragraph clubP = new Paragraph(
                    "ORGANIZED BY " + (event.getClub() != null ? event.getClub().getName().toUpperCase() : "BCET VOLUNTEER HUB"),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, PRIMARY_BLUE));
            clubP.setAlignment(Element.ALIGN_CENTER);
            clubP.setSpacingBefore(6f);
            titleCell.addElement(clubP);
            header.addCell(titleCell);

            header.addCell(buildLogoCell(
                    event.getClub() != null ? event.getClub().getLogoPath() : null,
                    event.getClub() != null ? event.getClub().getCode() : "BCET",
                    Element.ALIGN_RIGHT));
            document.add(header);

            // Certificate Body (wrapped in PdfPTable for reliable rendering)
            PdfPTable bodyTable = new PdfPTable(1);
            bodyTable.setWidthPercentage(100);
            bodyTable.setSpacingAfter(18f);

            PdfPCell bodyCell = new PdfPCell();
            bodyCell.setBorder(Rectangle.NO_BORDER);
            bodyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            bodyCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            // Certificate Headline
            Paragraph heading = new Paragraph(
                    "CERTIFICATE OF PARTICIPATION",
                    FontFactory.getFont(FontFactory.TIMES_BOLD, 28, NAVY));
            heading.setAlignment(Element.ALIGN_CENTER);
            heading.setSpacingBefore(6f);
            heading.setSpacingAfter(10f);
            bodyCell.addElement(heading);

            Paragraph presentedTo = new Paragraph(
                    "THIS CERTIFICATE IS PROUDLY PRESENTED TO",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, GOLD));
            presentedTo.setAlignment(Element.ALIGN_CENTER);
            presentedTo.setSpacingAfter(8f);
            bodyCell.addElement(presentedTo);

            // Student Name
            String studentDisplayName = student.getName() != null && !student.getName().isBlank()
                    ? student.getName()
                    : student.getEmail();
            Paragraph studentNameP = new Paragraph(
                    studentDisplayName,
                    FontFactory.getFont(FontFactory.TIMES_BOLD, 26, PRIMARY_BLUE));
            studentNameP.setAlignment(Element.ALIGN_CENTER);
            studentNameP.setSpacingAfter(4f);
            bodyCell.addElement(studentNameP);

            String deptText = student.getDepartment() != null ? student.getDepartment().name() : "BCET";
            String yearText = student.getYear() != null ? ("  |  Year " + student.getYear()) : "";
            String rollText = student.getRollNumber() != null && !student.getRollNumber().isBlank()
                    ? ("Roll No: " + student.getRollNumber() + "  |  ")
                    : "";
            Paragraph studentMetaP = new Paragraph(
                    rollText + "Department: " + deptText + yearText,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, MUTED));
            studentMetaP.setAlignment(Element.ALIGN_CENTER);
            studentMetaP.setSpacingAfter(14f);
            bodyCell.addElement(studentMetaP);

            // Participation Narrative
            String formattedDateRange = event.getDateTo() != null && !event.getDateFrom().equals(event.getDateTo())
                    ? event.getDateFrom().format(DATE_FMT) + " to " + event.getDateTo().format(DATE_FMT)
                    : event.getDateFrom().format(DATE_FMT);
            String bodyText = String.format(
                    "for successfully participating in \"%s\" (%s) hosted by %s on %s at %s.",
                    event.getTitle(),
                    event.getCategory().getDisplayName(),
                    event.getClub() != null ? event.getClub().getName() : "BCET Volunteer Hub",
                    formattedDateRange,
                    event.getVenue()
            );
            Paragraph bodyP = new Paragraph(
                    bodyText,
                    FontFactory.getFont(FontFactory.HELVETICA, 12.5f, NAVY));
            bodyP.setAlignment(Element.ALIGN_CENTER);
            bodyP.setLeading(18f);
            bodyP.setIndentationLeft(36f);
            bodyP.setIndentationRight(36f);
            bodyP.setSpacingAfter(6f);
            bodyCell.addElement(bodyP);

            bodyTable.addCell(bodyCell);
            document.add(bodyTable);

            // Footer: Principal Signatory | QR Code + Cert ID | Coordinator Signatory
            PdfPTable footer = new PdfPTable(new float[]{2.2f, 2.0f, 2.2f});
            footer.setWidthPercentage(100);

            footer.addCell(buildSignatoryCell(
                    config.getPrincipalSignaturePath(),
                    config.getPrincipalName(),
                    config.getPrincipalTitle() != null ? config.getPrincipalTitle() : "Principal, BCET Durgapur"));

            footer.addCell(buildQrVerificationCell(certificate));

            footer.addCell(buildSignatoryCell(
                    config.getCoordinatorSignaturePath(),
                    config.getCoordinatorName(),
                    config.getCoordinatorTitle() != null ? config.getCoordinatorTitle() : "Faculty Coordinator"));

            document.add(footer);
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate certificate PDF.", ex);
        }
    }

    private void drawCertificateBorder(PdfContentByte canvas, Rectangle page) {
        float w = page.getWidth();
        float h = page.getHeight();

        // Subtle off-white background
        canvas.saveState();
        canvas.setColorFill(LIGHT_BG);
        canvas.rectangle(14, 14, w - 28, h - 28);
        canvas.fill();

        // Outer Navy border
        canvas.setColorStroke(NAVY);
        canvas.setLineWidth(3.5f);
        canvas.rectangle(18, 18, w - 36, h - 36);
        canvas.stroke();

        // Inner Gold accent border
        canvas.setColorStroke(GOLD);
        canvas.setLineWidth(1.2f);
        canvas.rectangle(26, 26, w - 52, h - 52);
        canvas.stroke();
        canvas.restoreState();
    }

    private PdfPCell buildLogoCell(String webPath, String fallbackLabel, int alignment) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setFixedHeight(64f);

        Image img = loadUploadedImage(webPath, 58f, 58f);
        if (img != null) {
            img.setAlignment(alignment);
            cell.addElement(img);
        } else {
            Paragraph badge = new Paragraph(
                    fallbackLabel,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, PRIMARY_BLUE));
            badge.setAlignment(alignment);
            cell.addElement(badge);
        }
        return cell;
    }

    private PdfPCell buildSignatoryCell(String signaturePath, String name, String title) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_BOTTOM);
        cell.setPaddingTop(8f);

        Image sig = loadUploadedImage(signaturePath, 110f, 38f);
        if (sig != null) {
            sig.setAlignment(Element.ALIGN_CENTER);
            cell.addElement(sig);
        } else {
            Paragraph spacer = new Paragraph(" ", FontFactory.getFont(FontFactory.HELVETICA, 20));
            cell.addElement(spacer);
        }

        Paragraph line = new Paragraph("__________________________",
                FontFactory.getFont(FontFactory.HELVETICA, 10, MUTED));
        line.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(line);

        Paragraph nameP = new Paragraph(name, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY));
        nameP.setAlignment(Element.ALIGN_CENTER);
        nameP.setSpacingBefore(3f);
        cell.addElement(nameP);

        Paragraph titleP = new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA, 8.5f, MUTED));
        titleP.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(titleP);
        return cell;
    }

    private PdfPCell buildQrVerificationCell(Certificate certificate) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        try {
            String verifyUrl = baseUrl + "/verify/" + certificate.getCertificateNumber();
            byte[] qrPng = qrCodeGenerator.generatePng(verifyUrl, 96, 96);
            Image qrImage = Image.getInstance(qrPng);
            qrImage.scaleToFit(72f, 72f);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            cell.addElement(qrImage);
        } catch (Exception ex) {
            log.warn("Unable to embed QR image in certificate {}", certificate.getCertificateNumber(), ex);
        }

        Paragraph certNoP = new Paragraph(
                "Certificate ID: " + certificate.getCertificateNumber(),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, NAVY));
        certNoP.setAlignment(Element.ALIGN_CENTER);
        certNoP.setSpacingBefore(4f);
        cell.addElement(certNoP);

        Paragraph dateP = new Paragraph(
                "Issued: " + certificate.getIssuedDate().format(DATE_FMT),
                FontFactory.getFont(FontFactory.HELVETICA, 8f, MUTED));
        dateP.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(dateP);

        return cell;
    }

    private Image loadUploadedImage(String webPath, float maxW, float maxH) {
        try {
            Path resolved = fileStorageService.resolveUploadedFile(webPath);
            if (resolved != null && Files.isRegularFile(resolved)) {
                Image img = Image.getInstance(resolved.toAbsolutePath().toString());
                img.scaleToFit(maxW, maxH);
                return img;
            }
        } catch (Exception ex) {
            log.warn("Could not embed image {} into PDF: {}", webPath, ex.getMessage());
        }
        return null;
    }
}
