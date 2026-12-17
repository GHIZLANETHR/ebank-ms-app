
package org.ghizlane.ebankservice.controller;

import org.ghizlane.ebankservice.entities.BankAccount;
import org.ghizlane.ebankservice.services.BankAccountService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;

    public BankAccountController(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @GetMapping
    public List<BankAccount> getAllAccounts() {
        return bankAccountService.getAllAccounts();
    }

    @GetMapping("/{id}")
    public BankAccount getAccountById(@PathVariable String id) {
        return bankAccountService.getAccountById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<BankAccount> getAccountsByCustomerId(
            @PathVariable Long customerId) {
        return bankAccountService.getAccountsByCustomerId(customerId);
    }

    @PostMapping
    public BankAccount saveAccount(@RequestBody BankAccount account) {
        return bankAccountService.saveAccount(account);
    }
}
