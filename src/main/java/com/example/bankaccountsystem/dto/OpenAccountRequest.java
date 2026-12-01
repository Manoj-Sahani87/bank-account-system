package com.example.bankaccountsystem.dto;

import com.example.bankaccountsystem.entity.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OpenAccountRequest(
        @NotNull(message = "Customer id is required")
        Long customerId,

        @NotNull(message = "Account type is required (SAVINGS or CURRENT)")
        AccountType type,

        @NotNull(message = "Opening balance is required")
        @DecimalMin(value = "0.00", message = "Opening balance cannot be negative")
        @Digits(integer = 15, fraction = 2, message = "Opening balance can have at most 2 decimal places")
        BigDecimal openingBalance,

        // Savings only. Optional, defaults to 4.00
        @DecimalMin(value = "0.00", message = "Interest rate cannot be negative")
        BigDecimal interestRate,

        // Current only. Optional, defaults to 5000.00
        @DecimalMin(value = "0.00", message = "Overdraft limit cannot be negative")
        BigDecimal overdraftLimit
) {
}
