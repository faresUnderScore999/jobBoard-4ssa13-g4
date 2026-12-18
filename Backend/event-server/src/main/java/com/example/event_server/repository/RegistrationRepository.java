package com.example.event_server.repository;

import com.example.event_server.entity.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    List<Registration> findByUserIdOrderByIdDesc(String userId);
    Optional<Registration> findByIdAndUserId(Long id, String userId);
    @Query("""
            SELECT COUNT(r) FROM Registration r WHERE r.event.id = :eventId
            AND (:userId IS NULL OR r.userId = :userId)
            AND UPPER(TRIM(r.status)) NOT IN ('CANCELLED', 'CANCELED', 'DELETED')
            """)
    long countActive(@Param("eventId") Long eventId, @Param("userId") String userId);

    List<Registration> findByEventId(Long eventId);
}