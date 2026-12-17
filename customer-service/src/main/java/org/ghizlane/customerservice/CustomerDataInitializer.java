
package org.ghizlane.customerservice;

import org.ghizlane.customerservice.entities.Customer;
import org.ghizlane.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CustomerDataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;

    public CustomerDataInitializer(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public void run(String... args) throws Exception {

        customerRepository.save(new Customer(null, "Ahmed", "ahmed@gmail.com"));
        customerRepository.save(new Customer(null, "Sara", "sara@gmail.com"));
        customerRepository.save(new Customer(null, "Youssef", "youssef@gmail.com"));
    }
}
