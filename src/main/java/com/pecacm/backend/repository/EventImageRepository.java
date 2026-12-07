package com.pecacm.backend.repository;

import com.pecacm.backend.entities.EventImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventImageRepository extends JpaRepository<EventImage, Integer> {
    @Query("SELECT i.publicId FROM EventImage i WHERE i.event.id = :eventId")
    List<String> findPublicIdsByEventId(@Param("eventId") Integer eventId);
}
