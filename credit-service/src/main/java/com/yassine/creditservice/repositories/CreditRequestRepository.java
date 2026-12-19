package com.yassine.creditservice.repositories;

import com.yassine.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * @author pc
 **/
public interface CreditRequestRepository
        extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    boolean existsByReference(String reference);
}