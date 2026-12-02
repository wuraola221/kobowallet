package com.kobowallet.kobowallet.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class WalletTest {
    @Test
    void debitShouldReduceWalletBalance() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        wallet.debit(new BigDecimal("1500.00"));

        assertEquals(0, new BigDecimal("3500.00").compareTo(wallet.getBalance()));
    }

    @Test
    void creditShouldIncreaseWalletBalance() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("4000.00"),
                "NGN"
        );

        wallet.credit(new BigDecimal("5000.00"));

        assertEquals(0, new BigDecimal("9000.00").compareTo(wallet.getBalance()));
    }

    @Test
    void debitShouldRejectInsufficientBalance() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        assertThrows(
                IllegalStateException.class, () -> wallet.debit(new BigDecimal("6000.00")));

        assertEquals(0, new BigDecimal("5000.00").compareTo(wallet.getBalance()));
    }

    @Test
    void debitShouldRejectZeroAndNegativeAmounts() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.debit(BigDecimal.ZERO));

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.debit(new BigDecimal("-1000.00")));

        assertEquals(0, new BigDecimal("5000.00").compareTo(wallet.getBalance()));
    }

    @Test
    void creditShouldRejectZeroAndNegativeAmounts() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.credit(BigDecimal.ZERO)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.credit(new BigDecimal("-1000.00"))
        );

        assertEquals(0, new BigDecimal("5000.00").compareTo(wallet.getBalance()));
    }

    @Test
    void debitShouldRejectNullAmount() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.debit(null));

        assertEquals(0, new BigDecimal("5000.00").compareTo(wallet.getBalance()));
    }

    @Test
    void creditShouldRejectNullAmount() {
        Wallet wallet = new Wallet(
                UUID.randomUUID(),
                new BigDecimal("5000.00"),
                "NGN"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> wallet.credit(null));

        assertEquals(0, new BigDecimal("5000.00").compareTo(wallet.getBalance()));
    }
}
