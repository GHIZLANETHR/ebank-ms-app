
package org.ghizlane.ebankservice;

import org.ghizlane.ebankservice.entities.AccountType;
import org.ghizlane.ebankservice.entities.BankAccount;
import org.ghizlane.ebankservice.repository.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.UUID;

@Component
public class BankAccountDataInitializer implements CommandLineRunner {

    private final BankAccountRepository bankAccountRepository;

    public BankAccountDataInitializer(
            BankAccountRepository bankAccountRepository) {
        this.bankAccountRepository = bankAccountRepository;
    }

    @Override
    public void run(String... args) {

        bankAccountRepository.save(new BankAccount(
                UUID.randomUUID().toString(),
                new Date(),
                12000,
                AccountType.CURRENT_ACCOUNT,
                1L,
                null
        ));

        bankAccountRepository.save(new BankAccount(
                UUID.randomUUID().toString(),
                new Date(),
                8500,
                AccountType.SAVING_ACCOUNT,
                2L,
                null
        ));

        bankAccountRepository.save(new BankAccount(
                UUID.randomUUID().toString(),
                new Date(),
                15000,
                AccountType.CURRENT_ACCOUNT,
                1L,
                null
        ));
    }
}
