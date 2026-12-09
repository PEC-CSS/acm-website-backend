package com.pecacm.backend.entities;

import com.pecacm.backend.enums.CertificateType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "certificates")
public class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_name")
    private String recipientName;

    @Column(name = "recipient_email")
    private String recipientEmail;

    @Column(name = "certificate_url")
    private String certificateUrl;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(name = "issue_date")
    private String issueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "certificate_type")
    @Builder.Default
    private CertificateType certificateType = CertificateType.PARTICIPATION;

    @Column(name = "team_name")
    private String teamName;

    @Column(name = "photo_url", length = 1024)
    private String photoUrl;
}
