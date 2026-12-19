package com.yassine.creditservice.clients;
import com.yassine.creditservice.dto.CustomerDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * @author pc
 **/
@Component
public class CustomerClient {

    private final RestClient.Builder restClientBuilder;

    public CustomerClient(
            @Qualifier("loadBalancedRestClientBuilder")
            RestClient.Builder restClientBuilder) {
        this.restClientBuilder = restClientBuilder;
    }

    public CustomerDTO getCurrentCustomer(String token) {

        return restClientBuilder.build()
                .get()
                .uri("http://customer-service/customers/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(CustomerDTO.class);
    }
}