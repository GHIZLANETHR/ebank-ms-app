
package org.ghizlane.ebankservice.services;

import org.ghizlane.ebankservice.clients.CustomerRestClient;
import org.ghizlane.ebankservice.entities.Customer;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

@Service
public class CustomerIntegrationService {

    private final CustomerRestClient customerRestClient;

    public CustomerIntegrationService(
            CustomerRestClient customerRestClient) {
        this.customerRestClient = customerRestClient;
    }

    @CircuitBreaker(
            name = "customerService",
            fallbackMethod = "customerFallback"
    )
    public Customer findCustomerById(Long id) {
        return customerRestClient.findCustomerById(id);
    }

    public Customer customerFallback(Long id, Throwable exception) {

        System.out.println("Customer-Service indisponible : "
                + exception.getMessage());

        return new Customer(
                id,
                "Customer Service indisponible",
                null
        );
    }
}
