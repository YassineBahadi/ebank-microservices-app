package com.yassine.creditservice.events;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
/**
 * @author pc
 **/


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditRequestEvent {

    private String eventId;

    // CREATED ou DECIDED
    private String eventType;

    private String reference;

    private Long customerId;

    private Double amount;

    private Integer duration;

    private String status;

    private String decisionReason;

    private LocalDateTime submissionDate;

    private LocalDateTime decisionDate;
}