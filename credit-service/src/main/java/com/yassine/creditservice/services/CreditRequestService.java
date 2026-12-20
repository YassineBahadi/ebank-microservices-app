package com.yassine.creditservice.services;

import com.yassine.creditservice.clients.CustomerClient;
import com.yassine.creditservice.dto.CustomerDTO;
import com.yassine.creditservice.entities.CreditRequest;
import com.yassine.creditservice.entities.CreditRequestStatus;
import com.yassine.creditservice.events.CreditRequestDomainEvent;
import com.yassine.creditservice.events.CreditRequestEvent;
import com.yassine.creditservice.repositories.CreditRequestRepository;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * @author pc
 **/
@Service
@RequiredArgsConstructor
public class CreditRequestService {

    private static final String CREATED_TOPIC = "credit-request-created";
    private static final String DECIDED_TOPIC = "credit-request-decided";

    private final CreditRequestRepository creditRequestRepository;
    private final CustomerClient customerClient;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public CreditRequest submitRequest(CreditRequest request, String token) {

        CustomerDTO customer = customerClient.getCurrentCustomer(token);

        if (request.getAmount() == null || request.getAmount() <= 0
                || request.getDuration() == null || request.getDuration() <= 0) {
            throw new IllegalArgumentException(
                    "Les informations de la demande sont invalides.");
        }

        request.setId(null);
        request.setCustomerId(customer.getId());
        request.setReference(UUID.randomUUID().toString());
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSubmissionDate(LocalDateTime.now());
        request.setDecisionDate(null);
        request.setDecisionReason(null);

        CreditRequest savedRequest = creditRequestRepository.save(request);

        publishEvent(savedRequest, "CREATED", CREATED_TOPIC);

        return savedRequest;
    }

    public List<CreditRequest> getAllRequests() {
        return creditRequestRepository.findAll();
    }

    public List<CreditRequest> getRequestsForCurrentCustomer(String token) {
        CustomerDTO customer = customerClient.getCurrentCustomer(token);
        return getRequestsByCustomer(customer.getId());
    }

    public List<CreditRequest> getRequestsByCustomer(Long customerId) {
        return creditRequestRepository.findAll()
                .stream()
                .filter(request -> request.getCustomerId().equals(customerId))
                .toList();
    }

    @Transactional
    public CreditRequest processDecision(
            String reference,
            CreditRequestStatus decision,
            String reason) {

        CreditRequest request = creditRequestRepository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Demande de crédit introuvable."));

        if (request.getStatus() != CreditRequestStatus.PENDING) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée.");
        }

        if (decision != CreditRequestStatus.ACCEPTED
                && decision != CreditRequestStatus.REJECTED) {
            throw new IllegalArgumentException("Décision invalide.");
        }

        if (decision == CreditRequestStatus.REJECTED
                && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException(
                    "Le motif du rejet est obligatoire.");
        }

        request.setStatus(decision);
        request.setDecisionReason(
                decision == CreditRequestStatus.REJECTED ? reason : null);
        request.setDecisionDate(LocalDateTime.now());

        CreditRequest savedRequest = creditRequestRepository.save(request);

        publishEvent(savedRequest, "DECIDED", DECIDED_TOPIC);

        return savedRequest;
    }

    private void publishEvent(
            CreditRequest request,
            String eventType,
            String topic) {

        CreditRequestEvent event = CreditRequestEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .reference(request.getReference())
                .customerId(request.getCustomerId())
                .amount(request.getAmount())
                .duration(request.getDuration())
                .status(request.getStatus().name())
                .decisionReason(request.getDecisionReason())
                .submissionDate(request.getSubmissionDate())
                .decisionDate(request.getDecisionDate())
                .build();

        applicationEventPublisher.publishEvent(
                new CreditRequestDomainEvent(event, topic)
        );
    }
}