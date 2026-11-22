package com.example.bankaccountsystem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("CURRENT")
public class CurrentAccount extends Account {

    // How far below zero the balance may go
    @Column(precision = 19, scale = 2)
    private BigDecimal overdraftLimit;

    protected CurrentAccount() {
    }

    public CurrentAccount(String accountNumber, Customer customer, BigDecimal overdraftLimit) {
        super(accountNumber, customer);
        this.overdraftLimit = overdraftLimit;
    }

    public BigDecimal getOverdraftLimit() {
        return overdraftLimit;
    }
}
