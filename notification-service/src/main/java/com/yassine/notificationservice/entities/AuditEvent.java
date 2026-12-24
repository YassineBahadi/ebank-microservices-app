package com.yassine.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * @author pc
 **/
@Entity
@Table(name = "audit_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    private String eventType;
    private String reference;
    private Long customerId;
    private Double amount;
    private Integer duration;
    private String status;

    @Column(length = 1000)
    private String decisionReason;

    private LocalDateTime submissionDate;
    private LocalDateTime decisionDate;
    private LocalDateTime receivedAt;
}