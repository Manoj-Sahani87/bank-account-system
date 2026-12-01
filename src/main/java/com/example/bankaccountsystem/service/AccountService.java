package com.example.bankaccountsystem.service;

import com.example.bankaccountsystem.dto.AccountResponse;
import com.example.bankaccountsystem.dto.AmountRequest;
import com.example.bankaccountsystem.dto.OpenAccountRequest;
import com.example.bankaccountsystem.dto.TransactionResponse;
import com.example.bankaccountsystem.dto.TransferRequest;
import com.example.bankaccountsystem.dto.TransferResponse;
import com.example.bankaccountsystem.entity.Account;
import com.example.bankaccountsystem.entity.AccountStatus;
import com.example.bankaccountsystem.entity.AccountType;
import com.example.bankaccountsystem.entity.CurrentAccount;
import com.example.bankaccountsystem.entity.Customer;
import com.example.bankaccountsystem.entity.SavingsAccount;
import com.example.bankaccountsystem.entity.Transaction;
import com.example.bankaccountsystem.entity.TransactionType;
import com.example.bankaccountsystem.exception.InsufficientFundsException;
import com.example.bankaccountsystem.exception.InvalidOperationException;
import com.example.bankaccountsystem.exception.ResourceNotFoundException;
import com.example.bankaccountsystem.repository.AccountRepository;
import com.example.bankaccountsystem.repository.CustomerRepository;
import com.example.bankaccountsystem.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class AccountService {

    private static final BigDecimal DEFAULT_INTEREST_RATE = new BigDecimal("4.00");
    private static final BigDecimal DEFAULT_OVERDRAFT_LIMIT = new BigDecimal("5000.00");

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository,
                          CustomerRepository customerRepository,
                          TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public AccountResponse openAccount(OpenAccountRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        String accountNumber = generateAccountNumber(request.type());
        Account account;
        if (request.type() == AccountType.SAVINGS) {
            BigDecimal rate = request.interestRate() != null ? request.interestRate() : DEFAULT_INTEREST_RATE;
            account = new SavingsAccount(accountNumber, customer, rate);
        } else {
            BigDecimal limit = request.overdraftLimit() != null ? request.overdraftLimit() : DEFAULT_OVERDRAFT_LIMIT;
            account = new CurrentAccount(accountNumber, customer, limit);
        }

        BigDecimal opening = money(request.openingBalance());
        if (opening.compareTo(account.getMinimumBalance()) < 0) {
            throw new InvalidOperationException(
                    "Opening balance must be at least " + account.getMinimumBalance() + " for this account type");
        }
        account.setBalance(opening);

        Account saved = accountRepository.save(account);
        if (opening.signum() > 0) {
            transactionRepository.save(
                    new Transaction(saved, TransactionType.DEPOSIT, opening, opening, "Opening deposit"));
        }
        return AccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse deposit(Long accountId, AmountRequest request) {
        Account account = loadForUpdate(accountId);
        requireActive(account);

        BigDecimal amount = money(request.amount());
        account.setBalance(account.getBalance().add(amount));
        transactionRepository.save(
                new Transaction(account, TransactionType.DEPOSIT, amount, account.getBalance(), request.note()));
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse withdraw(Long accountId, AmountRequest request) {
        Account account = loadForUpdate(accountId);
        requireActive(account);

        BigDecimal amount = money(request.amount());
        requireEnoughFunds(account, amount);
        account.setBalance(account.getBalance().subtract(amount));
        transactionRepository.save(
                new Transaction(account, TransactionType.WITHDRAWAL, amount, account.getBalance(), request.note()));
        return AccountResponse.from(account);
    }

    // Either everything below succeeds, or nothing is saved (@Transactional rolls it all back)
    @Transactional
    public TransferResponse transfer(TransferRequest request) {
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new InvalidOperationException("Cannot transfer to the same account");
        }

        // Always lock the account with the smaller id first, so two opposite transfers cannot deadlock
        Long firstId = Math.min(request.fromAccountId(), request.toAccountId());
        Long secondId = Math.max(request.fromAccountId(), request.toAccountId());
        Account first = loadForUpdate(firstId);
        Account second = loadForUpdate(secondId);
        Account from = first.getId().equals(request.fromAccountId()) ? first : second;
        Account to = from == first ? second : first;

        requireActive(from);
        requireActive(to);

        BigDecimal amount = money(request.amount());
        requireEnoughFunds(from, amount);

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        String noteOut = request.note() != null ? request.note() : "Transfer to " + to.getAccountNumber();
        String noteIn = request.note() != null ? request.note() : "Transfer from " + from.getAccountNumber();
        transactionRepository.save(
                new Transaction(from, TransactionType.TRANSFER_OUT, amount, from.getBalance(), noteOut));
        transactionRepository.save(
                new Transaction(to, TransactionType.TRANSFER_IN, amount, to.getBalance(), noteIn));

        return new TransferResponse(from.getId(), to.getId(), amount, from.getBalance(), to.getBalance());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getStatement(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new ResourceNotFoundException("Account not found");
        }
        return transactionRepository.findByAccountIdOrderByCreatedAtDescIdDesc(accountId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    private Account loadForUpdate(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }

    private void requireActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidOperationException("Account " + account.getAccountNumber() + " is frozen");
        }
    }

    private void requireEnoughFunds(Account account, BigDecimal amount) {
        BigDecimal balanceAfter = account.getBalance().subtract(amount);
        if (balanceAfter.compareTo(account.getMinimumBalance()) < 0) {
            throw new InsufficientFundsException(
                    "Insufficient funds: the balance cannot go below " + account.getMinimumBalance());
        }
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String generateAccountNumber(AccountType type) {
        String prefix = type == AccountType.SAVINGS ? "SB" : "CA";
        String number;
        do {
            number = prefix + String.format("%010d", ThreadLocalRandom.current().nextLong(10_000_000_000L));
        } while (accountRepository.findByAccountNumber(number).isPresent());
        return number;
    }
}
