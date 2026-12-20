package com.yassine.notificationservice.clients;

import com.yassine.notificationservice.dto.CustomerDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * @author pc
 **/
@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(
            @Value("${services.customer.url:http://localhost:8056}")
            String customerServiceUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(customerServiceUrl)
                .build();
    }

    public CustomerDTO getCurrentCustomer(String token) {

        return restClient.get()
                .uri("/customers/me")
                .header("Authorization", token)
                .retrieve()
                .body(CustomerDTO.class);
    }
}
