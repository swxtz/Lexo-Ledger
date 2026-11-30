package com.swxtz.lexoledger.domain.entity;

import com.swxtz.lexoledger.domain.exception.InsufficientFundsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        User user = new User("Gustavo Mendonça", "12345678901", "gustavo@lexoledger.com", "hashed_secret");
        wallet = new Wallet(user);
    }

    @Test
    @DisplayName("Should initialize wallet with zero balance and 4 decimal places")
    void shouldInitializeWithZeroBalance() {
        assertThat(wallet.getBalance()).isEqualByComparingTo("0.0000");
        assertThat(wallet.getBalance().scale()).isEqualTo(4);
    }

    @Test
    @DisplayName("Should increase balance when crediting a positive amount")
    void shouldCreditPositiveAmount() {
        wallet.credit(new BigDecimal("150.50"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("150.5000");
    }

    @Test
    @DisplayName("Should decrease balance when debiting within available funds")
    void shouldDebitAvailableFunds() {
        wallet.credit(new BigDecimal("200.00"));
        wallet.debit(new BigDecimal("75.25"));

        assertThat(wallet.getBalance()).isEqualByComparingTo("124.7500");
    }

    @Test
    @DisplayName("Should throw InsufficientFundsException when debit exceeds balance")
    void shouldThrowWhenDebitExceedsBalance() {
        wallet.credit(new BigDecimal("50.00"));

        assertThatThrownBy(() -> wallet.debit(new BigDecimal("50.01")))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("insufficient balance");

        assertThat(wallet.getBalance()).isEqualByComparingTo("50.0000");
    }

    @Test
    @DisplayName("Should reject zero, negative, or null amounts")
    void shouldRejectInvalidAmounts() {
        assertThatThrownBy(() -> wallet.credit(BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> wallet.credit(new BigDecimal("-10.00")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> wallet.debit(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}