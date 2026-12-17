
package org.ghizlane.ebankservice.services;

import org.ghizlane.ebankservice.clients.CustomerRestClient;
import org.ghizlane.ebankservice.entities.BankAccount;
import org.ghizlane.ebankservice.entities.Customer;
import org.ghizlane.ebankservice.repository.BankAccountRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.Date;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerIntegrationService customerIntegrationService;
    private final CustomerRestClient customerRestClient;

    public BankAccountService(
            BankAccountRepository bankAccountRepository,
            CustomerIntegrationService customerIntegrationService,
            CustomerRestClient customerRestClient) {

        this.bankAccountRepository = bankAccountRepository;
        this.customerIntegrationService = customerIntegrationService;
        this.customerRestClient = customerRestClient;
    }

    public List<BankAccount> getAllAccounts() {

        List<BankAccount> accounts = bankAccountRepository.findAll();

        accounts.forEach(account -> {
            Customer customer = customerIntegrationService
                    .findCustomerById(account.getCustomerId());

            account.setCustomer(customer);
        });

        return accounts;
    }

    public BankAccount getAccountById(String id) {

        BankAccount account = bankAccountRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Account not found"));

        Customer customer = customerIntegrationService
                .findCustomerById(account.getCustomerId());

        account.setCustomer(customer);

        return account;
    }

    public List<BankAccount> getAccountsByCustomerId(Long customerId) {

        List<BankAccount> accounts =
                bankAccountRepository.findByCustomerId(customerId);

        accounts.forEach(account -> {
            Customer customer = customerIntegrationService
                    .findCustomerById(account.getCustomerId());

            account.setCustomer(customer);
        });

        return accounts;
    }

    public BankAccount saveAccount(BankAccount account) {

        // Appel direct : vérifier réellement l'existence du client.
        // On ne doit pas accepter un client de remplacement du fallback.
        Customer customer = customerRestClient
                .findCustomerById(account.getCustomerId());

        account.setId(UUID.randomUUID().toString());
        account.setCreatedAt(new Date());

        return bankAccountRepository.save(account);
    }
}
