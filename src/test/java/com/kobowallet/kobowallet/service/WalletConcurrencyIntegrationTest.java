
package com.kobowallet.kobowallet.service;

import com.kobowallet.kobowallet.entity.Wallet;
import com.kobowallet.kobowallet.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers
class WalletConcurrencyIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private WalletService walletService;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @Test
    void shouldStartPostgresAndApplyFlywayMigrations() {

        assertTrue(POSTGRES.isRunning());

        Integer tableCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                AND table_name IN (
                    'users',
                    'wallets',
                    'transfers',
                    'ledger_entries'
                )
                """,
                Integer.class);

        assertEquals(4, tableCount);
    }

    @Test
    void shouldPreventConcurrentWithdrawalsFromOverdrawingWallet()
            throws Exception {

        // Create a user directly in the database.
        UUID userId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, full_name)
                VALUES (?, ?)
                RETURNING id
                """,
                UUID.class,
                "concurrency-" + UUID.randomUUID() + "@example.com",
                "Concurrency Test");

        // Create a wallet with an initial balance of ₦5,000.
        Wallet wallet = walletRepository.saveAndFlush(
                new Wallet(
                        userId,
                        new BigDecimal("5000.00"),
                        "NGN"));

        // Coordinate the two withdrawal attempts.
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // Each task attempts to withdraw ₦4,000.
            java.util.concurrent.Callable<String> withdrawal = () -> {

                ready.countDown();
                start.await();

                try {
                    walletService.withdraw(userId, new BigDecimal("4000.00"));

                    return "SUCCESS";

                } catch (IllegalStateException exception) {
                    return exception.getMessage();
                }
            };

            Future<String> firstWithdrawal = executor.submit(withdrawal);
            Future<String> secondWithdrawal = executor.submit(withdrawal);

            assertTrue(ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            String firstResult = firstWithdrawal.get(15, TimeUnit.SECONDS);
            String secondResult = secondWithdrawal.get(15, TimeUnit.SECONDS);

// Exactly one withdrawal should succeed.
            assertEquals(1, ("SUCCESS".equals(firstResult) ? 1 : 0) + ("SUCCESS".equals(secondResult) ? 1 : 0));

// Exactly one withdrawal should fail due to insufficient funds.
            assertEquals(1, ("Insufficient wallet balance".equals(firstResult) ? 1 : 0) + ("Insufficient wallet balance".equals(secondResult) ? 1 : 0));

// Check  final wallet balance
            Wallet updatedWallet = walletRepository
                    .findByUserId(userId)
                    .orElseThrow();

            assertEquals(new BigDecimal("1000.00"), updatedWallet.getBalance());
        } finally {
            executor.shutdownNow();
        }
    }

}
