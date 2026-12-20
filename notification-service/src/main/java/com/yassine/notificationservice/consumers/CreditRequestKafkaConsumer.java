package com.yassine.notificationservice.consumers;

import com.yassine.notificationservice.events.CreditRequestEvent;
import com.yassine.notificationservice.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * @author pc
 **/
@Component
@RequiredArgsConstructor
public class CreditRequestKafkaConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "credit-request-decided",
            groupId = "notification-service-group"
    )
    public void consume(CreditRequestEvent event) {

        System.out.println(
                "Événement Kafka reçu : " + event.getEventId()
        );

        notificationService.processCreditRequestEvent(event);
    }
}