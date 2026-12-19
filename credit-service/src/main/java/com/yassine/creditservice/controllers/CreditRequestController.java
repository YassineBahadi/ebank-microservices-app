package com.yassine.creditservice.controllers;

import com.yassine.creditservice.entities.CreditRequest;
import com.yassine.creditservice.entities.CreditRequestStatus;
import com.yassine.creditservice.services.CreditRequestService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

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
    public CreditRequest submitRequest(@RequestBody CreditRequest request) {
        return creditRequestService.submitRequest(request);
    }

    @GetMapping
    public List<CreditRequest> getAllRequests() {
        return creditRequestService.getAllRequests();
    }

    @GetMapping("/customer/{customerId}")
    public List<CreditRequest> getRequestsByCustomer(
            @PathVariable Long customerId) {
        return creditRequestService.getRequestsByCustomer(customerId);
    }


    @PutMapping("/{reference}/decision")
    public CreditRequest processDecision(
            @PathVariable String reference,
            @RequestParam CreditRequestStatus decision,
            @RequestParam(required = false) String reason) {

        return creditRequestService.processDecision(
                reference, decision, reason);
    }
}