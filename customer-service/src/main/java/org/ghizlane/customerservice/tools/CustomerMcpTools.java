
package org.ghizlane.customerservice.tools;

import org.ghizlane.customerservice.entities.Customer;
import org.ghizlane.customerservice.service.CustomerService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerMcpTools {

    private final CustomerService customerService;

    public CustomerMcpTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Tool(description = "Récupérer la liste de tous les clients de la banque")
    public List<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    @Tool(description = "Rechercher un client par son identifiant")
    public Customer getCustomerById(Long id) {
        return customerService.findCustomerById(id);
    }

    @Tool(description = "Enregistrer un nouveau client dans la banque")
    public Customer saveCustomer(Customer customer) {
        return customerService.saveCustomer(customer);
    }
}
