package com.pecacm.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "external_certificate_batches", schema = "public")
@Getter
@NoArgsConstructor
public class ExternalCertificateBatch {

    @Id
    @Column(name = "event_id")
    private Integer eventId;

    @Column(name = "csv_content", nullable = false, columnDefinition = "TEXT")
    private String csvContent;

    public ExternalCertificateBatch(Integer eventId, String csvContent) {
        this.eventId = eventId;
        this.csvContent = csvContent;
    }
}
