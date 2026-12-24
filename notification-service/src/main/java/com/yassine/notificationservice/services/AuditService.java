package com.yassine.notificationservice.services;

import com.yassine.notificationservice.entities.AuditEvent;
import com.yassine.notificationservice.events.CreditRequestEvent;
import com.yassine.notificationservice.repositories.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author pc
 **/
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditEventRepository repository;

    @Transactional
    public void record(CreditRequestEvent event) {

        if (repository.existsByEventId(event.getEventId())) {
            return;
        }

        AuditEvent audit = AuditEvent.builder()
                .eventId(event.getEventId())
                .eventType(event.getEventType())
                .reference(event.getReference())
                .customerId(event.getCustomerId())
                .amount(event.getAmount())
                .duration(event.getDuration())
                .status(event.getStatus())
                .decisionReason(event.getDecisionReason())
                .submissionDate(event.getSubmissionDate())
                .decisionDate(event.getDecisionDate())
                .receivedAt(LocalDateTime.now())
                .build();

        repository.save(audit);
    }

    public List<AuditEvent> getHistory(String reference) {
        return repository.findByReferenceOrderByReceivedAtAsc(reference);
    }
}