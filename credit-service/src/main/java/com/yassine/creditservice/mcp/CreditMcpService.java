package com.yassine.creditservice.mcp;

import com.yassine.creditservice.entities.CreditRequest;
import com.yassine.creditservice.services.CreditRequestService;
import lombok.AllArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author pc
 **/
@Service
@AllArgsConstructor
public class CreditMcpService {

    private final CreditRequestService creditRequestService;

    @Tool(description = "Soumettre une nouvelle demande de crédit pour un client E-Bank.")
    public CreditRequest submitCreditRequest(
            @ToolParam(description = "Identifiant du client E-Bank") Long customerId,
            @ToolParam(description = "Montant du crédit demandé") Double amount,
            @ToolParam(description = "Durée du crédit en mois") Integer duration) {

        CreditRequest request = new CreditRequest();
        request.setCustomerId(customerId);
        request.setAmount(amount);
        request.setDuration(duration);

        return creditRequestService.submitRequest(request);
    }

    @Tool(description = "Consulter les demandes de crédit d'un client E-Bank.")
    public List<CreditRequest> getCreditRequestsByCustomer(
            @ToolParam(description = "Identifiant du client E-Bank") Long customerId) {

        return creditRequestService.getRequestsByCustomer(customerId);
    }
}