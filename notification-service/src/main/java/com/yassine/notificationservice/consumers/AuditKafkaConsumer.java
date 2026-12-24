package com.yassine.notificationservice.consumers;

import com.yassine.notificationservice.events.CreditRequestEvent;
import com.yassine.notificationservice.services.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * @author pc
 **/
@Component
@RequiredArgsConstructor
public class AuditKafkaConsumer {

    private final AuditService auditService;

    @KafkaListener(
            topics = {
                    "credit-request-created",
                    "credit-request-decided"
            },
            groupId = "credit-audit-service-group"
    )
    public void consume(CreditRequestEvent event) {
        auditService.record(event);
    }
}