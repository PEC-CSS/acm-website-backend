package com.pecacm.backend.repository;

import com.pecacm.backend.entities.Certificate;
import com.pecacm.backend.enums.CertificateSendStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Long> {
        Optional<Certificate> findById(Long id);
        boolean existsByRecipientEmailAndEventId(String email, Integer eventId);
        boolean existsByEventId(Integer eventId);

        long deleteByEventIdAndSendStatusIn(Integer eventId, Collection<CertificateSendStatus> sendStatuses);

        List<Certificate> findBySendStatus(CertificateSendStatus sendStatus);

        List<Certificate> findBySendStatusAndEventId(CertificateSendStatus sendStatus, Integer eventId);

        boolean existsByIdAndSendStatus(Long id, CertificateSendStatus sendStatus);

        boolean existsByRecipientEmailAndEventIdAndSendStatus(String email, Integer eventId,
                        CertificateSendStatus sendStatus);

        @EntityGraph(attributePaths = { "event", "event.template" })
        List<Certificate> findByEventId(Integer eventId);

        @Modifying
        @Query("UPDATE Certificate c SET c.sendStatus = :newStatus, c.sendError = null " +
                        "WHERE c.event.id = :eventId AND c.sendStatus = :oldStatus")
        int updateSendStatusForEvent(@Param("eventId") Integer eventId,
                        @Param("oldStatus") CertificateSendStatus oldStatus,
                        @Param("newStatus") CertificateSendStatus newStatus);

        @Modifying
        @Query("UPDATE Certificate c SET c.sendStatus = :newStatus, c.sendError = :error, " +
                        "c.lastAttemptAt = :attemptAt WHERE c.id = :id")
        int updateSendStatusById(@Param("id") Long id,
                        @Param("newStatus") CertificateSendStatus newStatus,
                        @Param("error") String error,
                        @Param("attemptAt") LocalDateTime attemptAt);
}
