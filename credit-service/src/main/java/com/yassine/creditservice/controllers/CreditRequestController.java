package com.yassine.creditservice.controllers;

import com.yassine.creditservice.entities.CreditRequest;
import com.yassine.creditservice.entities.CreditRequestStatus;
import com.yassine.creditservice.services.CreditRequestService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

/**
 * @author pc
 **/
@RestController
@RequestMapping("/credit-requests")
@AllArgsConstructor
public class CreditRequestController {

    private final CreditRequestService creditRequestService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest submitRequest(
            @RequestBody CreditRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.submitRequest(
                request, jwt.getTokenValue());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getAllRequests() {
        return creditRequestService.getAllRequests();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> getMyRequests(
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.getRequestsForCurrentCustomer(
                jwt.getTokenValue());
    }

    @PutMapping("/{reference}/decision")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditRequest processDecision(
            @PathVariable String reference,
            @RequestParam CreditRequestStatus decision,
            @RequestParam(required = false) String reason) {

        try {
            return creditRequestService.processDecision(
                    reference, decision, reason);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, e.getMessage());
        }
    }
}