package com.example.bankaccountsystem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("SAVINGS")
public class SavingsAccount extends Account {

    private static final BigDecimal MIN_BALANCE = new BigDecimal("500.00");

    // Percent per year, for example 4.00 means 4%
    @Column(precision = 5, scale = 2)
    private BigDecimal interestRate;

    protected SavingsAccount() {
    }

    public SavingsAccount(String accountNumber, Customer customer, BigDecimal interestRate) {
        super(accountNumber, customer);
        this.interestRate = interestRate;
    }

    @Override
    public BigDecimal getMinimumBalance() {
        return MIN_BALANCE;
    }

    public BigDecimal getInterestRate() {
        return interestRate;
    }
}
