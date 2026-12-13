package com.pecacm.backend.services;

import com.itextpdf.forms.PdfAcroForm;
import com.itextpdf.forms.fields.PdfTextFormField;
import com.itextpdf.forms.fields.TextFormFieldBuilder;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.IndividualEvent;
import com.pecacm.backend.entities.Template;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.repository.EventRepository;
import com.pecacm.backend.repository.EventImageRepository;
import com.pecacm.backend.repository.CertificateRepository;
import com.pecacm.backend.repository.SubgroupRepository;
import com.pecacm.backend.repository.TransactionRepository;
import com.pecacm.backend.repository.UserRepository;
import com.pecacm.backend.services.ImageStorage;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private SupportService supportService;

    @Mock
    private SubgroupRepository subgroupRepository;

    @Mock
    private EventImageRepository eventImageRepository;

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private ImageStorage imageStorage;

    @InjectMocks
    private EventService eventService;

    @BeforeEach
    void setUp() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        eventService = new EventService(eventRepository, userRepository, transactionRepository, supportService,
                subgroupRepository, eventImageRepository, certificateRepository, imageStorage, validator);
    }

    @Test
    void pagesEventsUsingDefaultPageSize() {
        Page<Event> expected = new PageImpl<>(
                List.of(IndividualEvent.builder().id(1).title("Ideathon").build()));

        when(eventRepository.findAll(PageRequest.of(0, Constants.EVENTS_DEFAULT_PAGE_SIZE)))
                .thenReturn(expected);

        Page<Event> page = eventService.findAll(Optional.empty(), Optional.empty());

        assertEquals(expected, page);
    }

    @Test
    void pagesEventsUsingRequestedOffsetAndSize() {
        Page<Event> expected = new PageImpl<>(List.of());

        when(eventRepository.findAll(PageRequest.of(2, 5))).thenReturn(expected);

        Page<Event> page = eventService.findAll(Optional.of(2), Optional.of(5));

        assertEquals(expected, page);
    }

    @Test
    void findsEventTypeAndReturnsLazyReferenceForCertificateCreation() {
        Event eventReference = IndividualEvent.builder().id(1).build();
        when(eventRepository.isTeamEventById(1)).thenReturn(Optional.of(false));
        when(eventRepository.getReferenceById(1)).thenReturn(eventReference);

        EventService.CertificateEventReference result = eventService.findCertificateEventReference(1);

        assertEquals(eventReference, result.event());
        assertFalse(result.teamEvent());
    }

    @Test
    void certificateEventReferenceLookupRejectsMissingEvent() {
        when(eventRepository.isTeamEventById(404)).thenReturn(Optional.empty());

        AcmException exception = assertThrows(AcmException.class,
                () -> eventService.findCertificateEventReference(404));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(eventRepository, never()).getReferenceById(404);
    }

    @Test
    void attachTemplateStoresPdfBytesOnTheTemplateEntity() throws IOException {
        Event event = IndividualEvent.builder().id(1).title("Ideathon").build();
        byte[] pdf = certificateTemplatePdf();
        when(eventRepository.findById(1)).thenReturn(Optional.of(event));
        when(eventRepository.save(event)).thenReturn(event);

        Event updatedEvent = eventService.attachTemplate(
                1, new ByteArrayInputStream(pdf), "template.pdf");

        Template template = updatedEvent.getTemplate();
        assertEquals("template.pdf", template.getTemplateName());
        assertArrayEquals(pdf, template.getTemplatePdf());
        verify(eventRepository).save(event);
    }

    private byte[] certificateTemplatePdf() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PdfDocument pdf = new PdfDocument(new PdfWriter(output));
        Document document = new Document(pdf);
        document.add(new Paragraph("Certificate"));
        PdfAcroForm form = PdfAcroForm.getAcroForm(pdf, true);
        PdfTextFormField nameField = new TextFormFieldBuilder(pdf, Constants.PDF_FIELD_RECIPIENT_NAME)
                .setWidgetRectangle(new Rectangle(100, 700, 300, 20))
                .createText();
        form.addField(nameField);
        document.close();
        return output.toByteArray();
    }

    @Test
    void saveRunsBeanValidationBeforePersisting() {
        Event invalid = IndividualEvent.builder().title(" ").description("desc").build();

        AcmException exception = assertThrows(AcmException.class, () -> eventService.save(invalid));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("title"));
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void savePersistsValidEvent() {
        Event valid = IndividualEvent.builder().title("Ideathon").description("desc").build();
        when(eventRepository.save(valid)).thenReturn(valid);

        Event saved = eventService.save(valid);

        assertEquals(valid, saved);
        verify(eventRepository).save(valid);
    }

    @Test
    void saveRejectsInvalidDateRangeEvenWhenBuiltDirectly() {        Event invalid = IndividualEvent.builder()
                .title("Ideathon")
                .description("desc")
                .startDate(java.time.LocalDateTime.of(2026, 1, 2, 10, 0))
                .endDate(java.time.LocalDateTime.of(2026, 1, 1, 10, 0))
                .build();

        AcmException exception = assertThrows(AcmException.class, () -> eventService.save(invalid));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("after the start date"));
        verify(eventRepository, never()).save(any(Event.class));
    }
}
