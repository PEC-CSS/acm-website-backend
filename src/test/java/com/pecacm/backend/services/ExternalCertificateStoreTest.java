package com.pecacm.backend.services;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.entities.Event;
import com.pecacm.backend.entities.ExternalCertificateBatch;
import com.pecacm.backend.entities.TeamCertificate;
import com.pecacm.backend.entities.TeamEvent;
import com.pecacm.backend.enums.CertificateType;
import com.pecacm.backend.repository.ExternalCertificateBatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExternalCertificateStoreTest {

    @Mock
    private ExternalCertificateBatchRepository repository;

    private ExternalCertificateStore store;

    @BeforeEach
    void setUp() {
        store = new ExternalCertificateStore(repository);
    }

    @Test
    void savesLoadsAndDeletesTheEventBatchInTheDatabase() {
        Event event = TeamEvent.builder().id(7).title("Ideathon").build();
        Certificate certificate = TeamCertificate.builder()
                .recipientName("Ada Lovelace")
                .recipientEmail("ada@example.com")
                .certificateType(CertificateType.WINNER_1ST)
                .teamName("Byte Benders")
                .issueDate("2026-01-02")
                .build();

        store.save(7, List.of(certificate));

        ArgumentCaptor<ExternalCertificateBatch> batchCaptor =
                ArgumentCaptor.forClass(ExternalCertificateBatch.class);
        verify(repository).save(batchCaptor.capture());
        ExternalCertificateBatch savedBatch = batchCaptor.getValue();
        assertTrue(savedBatch.getCsvContent().contains("ada@example.com"));
        when(repository.findById(7)).thenReturn(Optional.of(savedBatch), Optional.empty());

        List<Certificate> loaded = store.load(7, event);

        assertEquals(1, loaded.size());
        assertEquals("ada@example.com", loaded.get(0).getRecipientEmail());
        assertEquals("Byte Benders", ((TeamCertificate) loaded.get(0)).getTeamName());
        assertEquals(event, loaded.get(0).getEvent());

        store.delete(7);

        verify(repository).deleteById(7);
        assertTrue(store.load(7, event).isEmpty());
    }
}
