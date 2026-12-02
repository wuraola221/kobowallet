
package com.kobowallet.kobowallet.service;

import com.kobowallet.kobowallet.entity.Wallet;
import com.kobowallet.kobowallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @InjectMocks
    private WalletService walletService;

    private UUID userId;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        wallet = new Wallet(userId, new BigDecimal("5000.00"), "NGN");
    }

    @Test
    void shouldWithdrawSuccessfully() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.of(wallet));

        walletService.withdraw(userId, new BigDecimal("2000.00"));

        assertEquals(0, new BigDecimal("3000.00")
                .compareTo(wallet.getBalance()));

        verify(walletRepository).findByUserIdWithLock(userId);
    }


    @Test
    void shouldThrowExceptionWhenWalletDoesNotExist() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(userId, new BigDecimal("2000.00")));

        assertEquals("Wallet not found", exception.getMessage());

        verify(walletRepository).findByUserIdWithLock(userId);
    }


    @Test
    void shouldThrowExceptionWhenBalanceIsInsufficient() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.of(wallet));

        BigDecimal initialBalance = wallet.getBalance();

        assertThrows(IllegalStateException.class,
                () -> walletService.withdraw(userId, new BigDecimal("7000.00")));
        assertEquals(0, initialBalance.compareTo(wallet.getBalance()));

        verify(walletRepository).findByUserIdWithLock(userId);
    }


    @Test
    void shouldRejectNullWithdrawalAmount() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.of(wallet));

        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(userId, null));
    }

    @Test
    void shouldRejectZeroWithdrawalAmount() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.of(wallet));

        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(userId, BigDecimal.ZERO));
    }

    @Test
    void shouldRejectNegativeWithdrawalAmount() {

        when(walletRepository.findByUserIdWithLock(userId))
                .thenReturn(Optional.of(wallet));

        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(userId, new BigDecimal("-500.00")));
    }


}
