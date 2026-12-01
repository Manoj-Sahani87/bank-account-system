package com.example.bankaccountsystem.dto;

import com.example.bankaccountsystem.entity.Account;
import com.example.bankaccountsystem.entity.CurrentAccount;
import com.example.bankaccountsystem.entity.SavingsAccount;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AccountResponse(
        Long id,
        String accountNumber,
        String type,
        BigDecimal balance,
        String status,
        LocalDate openedOn,
        Long customerId,
        String customerName,
        BigDecimal interestRate,
        BigDecimal overdraftLimit
) {

    public static AccountResponse from(Account account) {
        String type = "UNKNOWN";
        BigDecimal interestRate = null;
        BigDecimal overdraftLimit = null;

        if (account instanceof SavingsAccount savings) {
            type = "SAVINGS";
            interestRate = savings.getInterestRate();
        } else if (account instanceof CurrentAccount current) {
            type = "CURRENT";
            overdraftLimit = current.getOverdraftLimit();
        }

        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                type,
                account.getBalance(),
                account.getStatus().name(),
                account.getOpenedOn(),
                account.getCustomer().getId(),
                account.getCustomer().getFullName(),
                interestRate,
                overdraftLimit
        );
    }
}
