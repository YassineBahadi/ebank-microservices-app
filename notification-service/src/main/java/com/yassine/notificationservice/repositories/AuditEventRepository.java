package com.yassine.notificationservice.repositories;

import com.yassine.notificationservice.entities.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * @author pc
 **/
public interface AuditEventRepository
        extends JpaRepository<AuditEvent, Long> {

    boolean existsByEventId(String eventId);

    List<AuditEvent> findByReferenceOrderByReceivedAtAsc(String reference);
}