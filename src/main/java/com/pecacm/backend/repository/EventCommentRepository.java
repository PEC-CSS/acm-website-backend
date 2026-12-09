package com.pecacm.backend.repository;

import com.pecacm.backend.entities.EventComment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventCommentRepository extends JpaRepository<EventComment, Integer> {
    List<EventComment> findByEventIdOrderByCreatedAtAscIdAsc(Integer eventId, PageRequest pageRequest);

    Optional<EventComment> findByIdAndEventId(Integer id, Integer eventId);
}
