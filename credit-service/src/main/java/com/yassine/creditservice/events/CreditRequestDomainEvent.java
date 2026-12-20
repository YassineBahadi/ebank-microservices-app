package com.yassine.creditservice.events;

/**
 * @author pc
 **/
public record CreditRequestDomainEvent(
        CreditRequestEvent event,
        String topic
) {
}