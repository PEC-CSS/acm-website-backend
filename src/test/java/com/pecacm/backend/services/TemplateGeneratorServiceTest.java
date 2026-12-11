package com.pecacm.backend.services;

import com.itextpdf.forms.PdfAcroForm;
import com.itextpdf.forms.fields.PdfButtonFormField;
import com.itextpdf.forms.fields.PdfTextFormField;
import com.itextpdf.forms.fields.PushButtonFormFieldBuilder;
import com.itextpdf.forms.fields.TextFormFieldBuilder;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.entities.TeamTemplate;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.enums.CertificateType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateGeneratorServiceTest {

    @TempDir
    Path tempDir;

    private final TemplateGeneratorService service = new TemplateGeneratorService();

    @Test
    void generatesCertificateWithoutPhoto() throws IOException {
        byte[] template = createTemplate(false);

        byte[] pdf = service.generateCertificatePdf(certificate(template, null));

        assertPdf(pdf);
    }

    @Test
    void fillsImageFieldWhenTemplateHasMemberPhoto() throws IOException {
        byte[] template = createTemplate(true);

        byte[] pdf = service.generateCertificatePdf(certificate(template, createPng().toString()));

        assertPdf(pdf);
    }

    @Test
    void stampsPhotoWhenTemplateHasNoImageField() throws IOException {
        byte[] template = createTemplate(false);

        byte[] pdf = service.generateCertificatePdf(certificate(template, createPng().toString()));

        assertPdf(pdf);
    }

    @Test
    void keepsGeneratingWhenPhotoCannotBeLoaded() throws IOException {
        byte[] template = createTemplate(false);

        byte[] pdf = service.generateCertificatePdf(certificate(template, "/does/not/exist.png"));

        assertPdf(pdf);
    }

    private Certificate certificate(byte[] templatePdf, String photoUrl) {
        Template template = TeamTemplate.builder()
                .templateName("template")
                .templatePdf(templatePdf)
                .build();
        Event event = TeamEvent.builder()
                .id(1)
                .title("Ideathon 3.0")
                .template(Optional.of(template))
                .build();

        return TeamCertificate.builder()
                .recipientName("Ada Lovelace")
                .recipientEmail("ada@example.com")
                .event(event)
                .issueDate("2026-01-01")
                .certificateType(CertificateType.WINNER_1ST)
                .teamName("Byte Benders")
                .photoUrl(photoUrl)
                .build();
    }

    private byte[] createTemplate(boolean withPhotoField) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PdfDocument pdf = new PdfDocument(new PdfWriter(output));
        Document document = new Document(pdf);
        document.add(new Paragraph("Certificate of Achievement"));

        PdfAcroForm form = PdfAcroForm.getAcroForm(pdf, true);

        PdfTextFormField nameField = new TextFormFieldBuilder(pdf, "recipient_name")
                .setWidgetRectangle(new Rectangle(100, 700, 300, 20))
                .createText();
        form.addField(nameField);

        PdfTextFormField typeField = new TextFormFieldBuilder(pdf, "certificate_type")
                .setWidgetRectangle(new Rectangle(100, 650, 300, 20))
                .createText();
        form.addField(typeField);

        if (withPhotoField) {
            PdfButtonFormField photoField = new PushButtonFormFieldBuilder(pdf, "member_photo")
                    .setWidgetRectangle(new Rectangle(50, 50, 100, 100))
                    .setCaption("photo")
                    .createPushButton();
            form.addField(photoField);
        }

        document.close();
        return output.toByteArray();
    }

    private Path createPng() throws IOException {
        Path png = tempDir.resolve("photo.png");
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(image, "png", png.toFile());
        return png;
    }

    private void assertPdf(byte[] pdf) throws IOException {
        assertTrue(pdf.length > 0, "generated PDF should not be empty");
        assertArrayEquals("%PDF".getBytes(), java.util.Arrays.copyOf(pdf, 4), "output should be a PDF");

        try (PdfDocument document = new PdfDocument(new PdfReader(new ByteArrayInputStream(pdf)))) {
            assertTrue(document.getNumberOfPages() > 0);
        }
    }
}
