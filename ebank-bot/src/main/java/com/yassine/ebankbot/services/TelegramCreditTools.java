package com.yassine.ebankbot.services;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
/**
 * @author pc
 **/


import java.util.Map;

public class TelegramCreditTools {

    private final RestClient restClient;
    private final String token;

    public TelegramCreditTools(RestClient.Builder builder, String token) {
        this.restClient = builder.build();
        this.token = token;
    }

    @Tool(description = "Consulter les demandes de crédit de l'utilisateur actuellement connecté. Ne demande jamais un identifiant client.")
    public String getMyCreditRequests() {
        return restClient.get()
                .uri("http://localhost:8059/credit-requests/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(String.class);
    }

    @Tool(description = "Soumettre une demande de crédit pour l'utilisateur connecté. À utiliser uniquement après avoir présenté le montant et la durée et obtenu sa confirmation explicite.")
    public String submitCreditRequest(
            @ToolParam(description = "Montant du crédit souhaité") Double amount,
            @ToolParam(description = "Durée du crédit en mois") Integer duration) {

        if (amount == null || amount <= 0 || duration == null || duration <= 0) {
            return "Montant ou durée invalide.";
        }

        Map<String, Object> request = Map.of(
                "amount", amount,
                "duration", duration
        );

        return restClient.post()
                .uri("http://localhost:8059/credit-requests")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(request)
                .retrieve()
                .body(String.class);
    }
}