package com.citu.ojt.certificate.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.certificate.api.CertificateResponse;
import com.citu.ojt.certificate.api.CertificateVerificationResponse;
import com.citu.ojt.certificate.api.EligibleInternResponse;
import com.citu.ojt.certificate.domain.Certificate;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.storage.StorageService;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class CertificatePdfService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMMM d, yyyy");
    private static final Color MAROON = new Color(123, 17, 19);
    private static final Color INK = new Color(30, 30, 35);

    private final QrCodeService qrCodeService;

    public CertificatePdfService(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    public byte[] generate(
            String studentName,
            String studentNumber,
            String companyName,
            String positionTitle,
            double completedHours,
            String issuedByName,
            String issuedAt,
            String serial,
            String verificationCode,
            String verificationUrl
    ) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 42, 42, 42, 42);
            PdfWriter.getInstance(document, output);
            document.open();

            Paragraph brand = new Paragraph("CIT-U OJT INTERNSHIP MANAGEMENT SYSTEM",
                    new Font(Font.HELVETICA, 12, Font.BOLD, MAROON));
            brand.setAlignment(Element.ALIGN_CENTER);
            document.add(brand);

            Paragraph title = new Paragraph("Certificate of Internship Completion",
                    new Font(Font.HELVETICA, 30, Font.BOLD, INK));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(28);
            document.add(title);

            Paragraph subtitle = new Paragraph("This certifies that",
                    new Font(Font.HELVETICA, 14, Font.NORMAL, new Color(100, 100, 108)));
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingBefore(30);
            document.add(subtitle);

            Paragraph name = new Paragraph(studentName,
                    new Font(Font.HELVETICA, 28, Font.BOLD, MAROON));
            name.setAlignment(Element.ALIGN_CENTER);
            name.setSpacingBefore(18);
            document.add(name);

            Paragraph body = new Paragraph(
                    "Student " + studentNumber + " has successfully completed "
                            + formatHours(completedHours) + " hours of internship as "
                            + positionTitle + " at " + companyName + ".",
                    new Font(Font.HELVETICA, 14, Font.NORMAL, INK));
            body.setAlignment(Element.ALIGN_CENTER);
            body.setLeading(22);
            body.setSpacingBefore(22);
            document.add(body);

            Paragraph issued = new Paragraph("Issued " + issuedAt,
                    new Font(Font.HELVETICA, 11, Font.NORMAL, new Color(100, 100, 108)));
            issued.setAlignment(Element.ALIGN_CENTER);
            issued.setSpacingBefore(22);
            document.add(issued);

            Paragraph signer = new Paragraph(issuedByName,
                    new Font(Font.HELVETICA, 13, Font.BOLD, INK));
            signer.setAlignment(Element.ALIGN_CENTER);
            signer.setSpacingBefore(55);
            document.add(signer);

            Paragraph role = new Paragraph("Authorized Company Representative",
                    new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(100, 100, 108)));
            role.setAlignment(Element.ALIGN_CENTER);
            document.add(role);

            Paragraph codes = new Paragraph(
                    "Serial: " + serial + "   |   Verification code: " + verificationCode,
                    new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(120, 120, 128)));
            codes.setAlignment(Element.ALIGN_CENTER);
            codes.setSpacingBefore(35);
            document.add(codes);

            byte[] qr = qrCodeService.png(verificationUrl, 120);
            Image qrImage = Image.getInstance(qr);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            qrImage.setSpacingBefore(10);
            document.add(qrImage);

            Paragraph scan = new Paragraph("Scan to verify",
                    new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(120, 120, 128)));
            scan.setAlignment(Element.ALIGN_CENTER);
            document.add(scan);

            document.close();
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate certificate PDF", ex);
        }
    }

    private String formatHours(double hours) {
        return hours == Math.rint(hours)
                ? String.valueOf((long) hours)
                : String.format(java.util.Locale.ENGLISH, "%.1f", hours);
    }

    static String formatDate(java.time.LocalDateTime value) {
        return value.format(DATE_FMT);
    }
}
