package com.pecacm.backend.repository;

import com.pecacm.backend.entities.PostEventReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PostEventReviewRepository extends JpaRepository<PostEventReview, Integer> {
    Optional<PostEventReview> findByEventId(Integer eventId);

    boolean existsByEventId(Integer eventId);
}
