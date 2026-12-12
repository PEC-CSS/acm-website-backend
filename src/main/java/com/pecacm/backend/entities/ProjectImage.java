package com.pecacm.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "project_images", schema = "public", indexes = @Index(name = "idx_project_images_project", columnList = "project_id"))
@Builder
public class ProjectImage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Project project;

    @Column(name = "image_url", nullable = false, columnDefinition = "TEXT")
    private String imageUrl;

    /* Opaque key from the ImageStorage provider, needed to delete the file */
    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "is_cover", nullable = false)
    private boolean cover;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;
}
