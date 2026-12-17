
package org.ghizlane.ebankservice.tools;

import org.ghizlane.ebankservice.entities.BankAccount;
import org.ghizlane.ebankservice.services.BankAccountService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BankAccountMcpTools {

    private final BankAccountService bankAccountService;

    public BankAccountMcpTools(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @Tool(description = "Récupérer la liste de tous les comptes bancaires")
    public List<BankAccount> getAllAccounts() {
        return bankAccountService.getAllAccounts();
    }

    @Tool(description = "Rechercher un compte bancaire par son identifiant")
    public BankAccount getAccountById(String id) {
        return bankAccountService.getAccountById(id);
    }

    @Tool(description = "Récupérer tous les comptes bancaires d'un client")
    public List<BankAccount> getAccountsByCustomerId(Long customerId) {
        return bankAccountService.getAccountsByCustomerId(customerId);
    }
}
