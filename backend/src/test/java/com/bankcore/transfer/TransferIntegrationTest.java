package com.bankcore.transfer;

import com.bankcore.account.domain.AccountType;
import com.bankcore.account.dto.AccountResponse;
import com.bankcore.account.dto.CreateAccountRequest;
import com.bankcore.account.repository.AccountRepository;
import com.bankcore.account.service.AccountService;
import com.bankcore.beneficiary.dto.BeneficiaryResponse;
import com.bankcore.beneficiary.dto.CreateBeneficiaryRequest;
import com.bankcore.beneficiary.service.BeneficiaryService;
import com.bankcore.identity.dto.RegisterRequest;
import com.bankcore.identity.service.AuthenticationService;
import com.bankcore.ledger.dto.ReconciliationResult;
import com.bankcore.ledger.service.LedgerService;
import com.bankcore.transfer.dto.TransferRequest;
import com.bankcore.transfer.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class TransferIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private AuthenticationService authenticationService;
    @Autowired
    private AccountService accountService;
    @Autowired
    private BeneficiaryService beneficiaryService;
    @Autowired
    private TransferService transferService;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private LedgerService ledgerService;

    @Test
    void concurrentTransfers_sameBalance_onlyOneSucceedsAndLedgerReconciles() throws Exception {
        authenticationService.register(new RegisterRequest(
                "Alice", "alice.concurrent@example.com", "+14155551111", "StrongPass123!"));
        authenticationService.register(new RegisterRequest(
                "Bob", "bob.concurrent@example.com", "+14155552222", "StrongPass123!"));

        AccountResponse aliceAcct = accountService.createAccount(
                "alice.concurrent@example.com",
                new CreateAccountRequest(AccountType.CURRENT, "USD", new BigDecimal("100.00")));
        AccountResponse bobAcct = accountService.createAccount(
                "bob.concurrent@example.com",
                new CreateAccountRequest(AccountType.SAVINGS, "USD", BigDecimal.ZERO));

        String bobAccountNumber = accountRepository.findById(bobAcct.id()).orElseThrow().getAccountNumber();
        BeneficiaryResponse ben = beneficiaryService.addBeneficiary(
                "alice.concurrent@example.com",
                new CreateBeneficiaryRequest(bobAccountNumber, "Bob"));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> task1 = () -> {
            ready.countDown();
            start.await();
            try {
                transferService.executeTransfer(
                        "alice.concurrent@example.com",
                        "concurrent-key-1",
                        new TransferRequest(aliceAcct.id(), ben.id(), new BigDecimal("80.00"), "USD", "T1"));
                return true;
            } catch (Exception ex) {
                return false;
            }
        };

        Callable<Boolean> task2 = () -> {
            ready.countDown();
            start.await();
            try {
                transferService.executeTransfer(
                        "alice.concurrent@example.com",
                        "concurrent-key-2",
                        new TransferRequest(aliceAcct.id(), ben.id(), new BigDecimal("80.00"), "USD", "T2"));
                return true;
            } catch (Exception ex) {
                return false;
            }
        };

        Future<Boolean> f1 = pool.submit(task1);
        Future<Boolean> f2 = pool.submit(task2);
        ready.await();
        start.countDown();

        List<Boolean> results = new ArrayList<>();
        results.add(f1.get(10, TimeUnit.SECONDS));
        results.add(f2.get(10, TimeUnit.SECONDS));
        pool.shutdown();

        long successes = results.stream().filter(Boolean::booleanValue).count();
        assertEquals(1, successes, "Exactly one concurrent transfer should succeed");

        BigDecimal aliceBalance = accountRepository.findById(aliceAcct.id()).orElseThrow().getBalance();
        assertEquals(0, aliceBalance.compareTo(new BigDecimal("20.0000")));

        ReconciliationResult reconciliation = ledgerService.reconcileAccountBalance(aliceAcct.id());
        assertTrue(reconciliation.balanced(), "Account balance must reconcile with ledger entries");
    }
}
