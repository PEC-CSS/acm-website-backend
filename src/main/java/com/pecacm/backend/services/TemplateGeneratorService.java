package com.pecacm.backend.services;

import com.itextpdf.forms.PdfAcroForm;
import com.itextpdf.forms.fields.PdfButtonFormField;
import com.itextpdf.forms.fields.PdfFormField;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.enums.CertificateType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
public class TemplateGeneratorService {

    /**
     * Fallback position/size (in points) used when the template has no
     * {@code member_photo} AcroForm image field. Bottom-left corner of page 1.
     */
    private static final float PHOTO_X = 36f;
    private static final float PHOTO_Y = 36f;
    private static final float PHOTO_WIDTH = 90f;
    private static final float PHOTO_HEIGHT = 90f;

    public byte[] generateCertificatePdf(Certificate certificate) {
        requireEventData(certificate);

        Template template = certificate.getEvent().getTemplate();
        byte[] templatePdf = template.getTemplatePdf();

        log.info("Generating certificate by filling pre-designed PDF form: {}", template.getTemplateName());

        requireTemplateExists(templatePdf);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            try (PdfReader reader = new PdfReader(new ByteArrayInputStream(templatePdf));
                 PdfWriter writer = new PdfWriter(baos);
                 PdfDocument pdf = new PdfDocument(reader, writer)) {

                PdfAcroForm form = PdfAcroForm.getAcroForm(pdf, true);

                setFieldValue(form, Constants.PDF_FIELD_RECIPIENT_NAME, certificate.getRecipientName());
                setFieldValue(form, Constants.PDF_FIELD_EVENT_NAME, certificate.getEvent().getTitle());
                setFieldValue(form, Constants.PDF_FIELD_ISSUE_DATE, certificate.getIssueDate());
                setFieldValue(form, Constants.PDF_FIELD_CERTIFICATE_TYPE, certificateType(certificate).getDisplayName());
                setFieldValue(form, Constants.PDF_FIELD_TEAM_NAME, teamName(certificate));

                embedMemberPhoto(pdf, form, certificate.getPhotoUrl());

                form.flattenFields();
            }catch (Exception e) {
                log.error("Failed to fill PDF form fields", e);
                throw new RuntimeException(ErrorConstants.PDF_PROCESSING_FAILED, e);
            }
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate certificate from PDF form", e);
            throw new RuntimeException(ErrorConstants.PDF_PROCESSING_FAILED, e);
        }
    }

    private void requireTemplateExists(byte[] templatePdf) {
        if (templatePdf == null || templatePdf.length == 0) {
            log.error("Template PDF bytes are missing from the database");
            throw new RuntimeException(ErrorConstants.TEMPLATE_PDF_MISSING);
        }
    }

    private void requireEventData(Certificate certificate) {
        if (certificate.getEvent() == null || certificate.getEvent().getTemplate() == null) {
            throw new RuntimeException(ErrorConstants.TEMPLATE_NOT_ASSIGNED);
        }
    }

    private CertificateType certificateType(Certificate certificate) {
        return certificate.getCertificateType() == null
                ? CertificateType.PARTICIPATION
                : certificate.getCertificateType();
    }

    private String teamName(Certificate certificate) {
        return certificate instanceof TeamCertificate teamCertificate ? teamCertificate.getTeamName() : null;
    }

    private void setFieldValue(PdfAcroForm form, String fieldName, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        PdfFormField field = form.getField(fieldName);
        if (field != null) {
            field.setValue(value);
        }
    }

    private void embedMemberPhoto(PdfDocument pdf, PdfAcroForm form, String photoUrl) {
        if (photoUrl == null || photoUrl.isBlank()) {
            return;
        }

        try {
            byte[] photoBytes = loadPhotoBytes(photoUrl);
            if (photoBytes.length == 0) {
                return;
            }
            ImageData imageData = ImageDataFactory.create(photoBytes);

            PdfFormField field = form.getField(Constants.PDF_FIELD_MEMBER_PHOTO);
            if (field instanceof PdfButtonFormField button && button.isPushButton()) {
                setButtonImage(button, imageData);
            } else {
                stampPhoto(pdf, imageData);
            }
        } catch (Exception e) {
            // A broken photo must never stop the certificate from being generated.
            log.warn("Could not embed member photo '{}': {}", photoUrl, e.getMessage());
        }
    }

    private void setButtonImage(PdfButtonFormField button, ImageData imageData) throws IOException {
        java.nio.file.Path tempFile = java.nio.file.Files.createTempFile("member-photo", ".png");
        try {
            java.nio.file.Files.write(tempFile, imageData.getData());
            button.setImage(tempFile.toAbsolutePath().toString());
        } finally {
            java.nio.file.Files.deleteIfExists(tempFile);
        }
    }

    private void stampPhoto(PdfDocument pdf, ImageData imageData) {
        if (pdf.getNumberOfPages() < 1) {
            return;
        }
        PdfCanvas canvas = new PdfCanvas(pdf.getPage(1));
        canvas.addImageFittedIntoRectangle(imageData,
                new Rectangle(PHOTO_X, PHOTO_Y, PHOTO_WIDTH, PHOTO_HEIGHT), false);
        canvas.release();
    }

    /**
     * Photos are remote-only: arbitrary filesystem paths and plain HTTP are
     * rejected so a certificate cannot read local files or leak internal
     * network resources. Downloads are bounded to avoid unbounded memory use.
     */
    private byte[] loadPhotoBytes(String photoUrl) throws IOException, InterruptedException {
        URI uri;
        try {
            uri = URI.create(photoUrl);
        } catch (IllegalArgumentException e) {
            throw new IOException(ErrorConstants.PHOTO_URL_NOT_PUBLIC_HTTPS);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !isPublicHost(uri.getHost())) {
            throw new IOException(ErrorConstants.PHOTO_URL_NOT_PUBLIC_HTTPS);
        }

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                // Never follow redirects: a public URL could redirect to an
                // internal address and bypass the public-host check above.
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException(ErrorConstants.PHOTO_DOWNLOAD_FAILED + response.statusCode());
            }
            long declaredLength = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            if (declaredLength > Constants.PHOTO_MAX_BYTES) {
                throw new IOException(ErrorConstants.PHOTO_TOO_LARGE);
            }
            return readLimited(body, Constants.PHOTO_MAX_BYTES);
        }
    }

    private byte[] readLimited(InputStream input, int maxBytes) throws IOException {
        byte[] data = input.readNBytes(maxBytes + 1);
        if (data.length > maxBytes) {
            throw new IOException(ErrorConstants.PHOTO_TOO_LARGE);
        }
        return data;
    }

    private boolean isPublicHost(String host) {
        if (host == null || host.isBlank() || "localhost".equalsIgnoreCase(host)
                || host.toLowerCase().endsWith(".localhost")) {
            return false;
        }
        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (!isPublicAddress(address)) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private boolean isPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        if (address instanceof Inet6Address) {
            // Unique local addresses (fc00::/7) are not covered by isSiteLocalAddress.
            return (address.getAddress()[0] & 0xFE) != 0xFC;
        }
        return true;
    }
}
