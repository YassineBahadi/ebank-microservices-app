package com.yassine.creditservice.events;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * @author pc
 **/
@Component
@RequiredArgsConstructor
public class CreditRequestTransactionListener {

    private final CreditRequestEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(CreditRequestDomainEvent domainEvent) {
        publisher.publish(domainEvent);
    }
}