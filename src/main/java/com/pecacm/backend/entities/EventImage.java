package com.pecacm.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "event_images", schema = "public", indexes = @Index(name = "idx_event_images_event", columnList = "event_id"))
@Builder
public class EventImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Event event;

    @Column(name = "image_url", nullable = false, columnDefinition = "TEXT")
    private String imageUrl;

    /* Cloudinary public id, needed to delete the asset */
    @Column(name = "public_id", nullable = false)
    private String publicId;

    @Column(name = "is_cover", nullable = false)
    private boolean cover;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;
}
