package com.yassine.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * @author pc
 **/
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String reference;

    private Long customerId;

    private Double amount;

    private Integer duration;

    @Enumerated(EnumType.STRING)
    private CreditRequestStatus status;

    private String decisionReason;

    private LocalDateTime submissionDate;

    private LocalDateTime decisionDate;
}
