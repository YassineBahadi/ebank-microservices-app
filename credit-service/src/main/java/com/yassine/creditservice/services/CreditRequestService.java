package com.yassine.creditservice.services;

import com.yassine.creditservice.entities.CreditRequest;
import com.yassine.creditservice.entities.CreditRequestStatus;
import com.yassine.creditservice.repositories.CreditRequestRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * @author pc
 **/
@Service
@AllArgsConstructor
public class CreditRequestService {

    private final CreditRequestRepository creditRequestRepository;

    @Transactional
    public CreditRequest submitRequest(CreditRequest request) {

        if (request.getCustomerId() == null ||
                request.getAmount() == null ||
                request.getAmount() <= 0 ||
                request.getDuration() == null ||
                request.getDuration() <= 0) {
            throw new IllegalArgumentException(
                    "Les informations de la demande sont invalides."
            );
        }

        request.setId(null);
        request.setReference(UUID.randomUUID().toString());
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSubmissionDate(LocalDateTime.now());
        request.setDecisionDate(null);
        request.setDecisionReason(null);

        return creditRequestRepository.save(request);
    }

    public List<CreditRequest> getAllRequests() {
        return creditRequestRepository.findAll();
    }

    public List<CreditRequest> getRequestsByCustomer(Long customerId) {
        return creditRequestRepository.findAll()
                .stream()
                .filter(request -> request.getCustomerId().equals(customerId))
                .toList();
    }
}