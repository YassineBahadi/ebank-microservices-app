package com.yassine.creditservice.events;

import com.yassine.creditservice.entities.CreditRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * @author pc
 **/
@Component
@RequiredArgsConstructor
public class CreditRequestEventPublisher {

    private final KafkaTemplate<String, CreditRequestEvent> kafkaTemplate;

    public void publish(CreditRequestDomainEvent domainEvent) {

        kafkaTemplate.send(
                domainEvent.topic(),
                domainEvent.event().getReference(),
                domainEvent.event()
        ).whenComplete((result, exception) -> {

            if (exception != null) {
                System.err.println(
                        "Erreur publication Kafka : "
                                + exception.getMessage()
                );
            } else {
                System.out.println(
                        "Événement publié dans "
                                + domainEvent.topic()
                                + " - Référence : "
                                + domainEvent.event().getReference()
                );
            }
        });
    }
}