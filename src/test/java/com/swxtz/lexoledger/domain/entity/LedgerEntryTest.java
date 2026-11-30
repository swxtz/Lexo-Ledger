package com.swxtz.lexoledger.domain.entity;

import com.swxtz.lexoledger.domain.enums.EntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LedgerEntryTest {

    @Test
    @DisplayName("Should create balanced double-entry debit and credit records summing to zero")
    void shouldCreateBalancedDoubleEntryRecords() {
        User payer = new User("Alice", "11111111111", "alice@lexoledger.com", "hash");
        User payee = new User("Bob", "22222222222", "bob@lexoledger.com", "hash");

        Wallet payerWallet = new Wallet(payer);
        Wallet payeeWallet = new Wallet(payee);
        payerWallet.credit(new BigDecimal("500.00"));

        BigDecimal transferAmount = new BigDecimal("120.00");
        payerWallet.debit(transferAmount);
        payeeWallet.credit(transferAmount);

        Transaction tx = Transaction.createTransfer(UUID.randomUUID(), payerWallet, payeeWallet, transferAmount);
        LedgerEntry debitEntry = LedgerEntry.debit(tx, payerWallet, transferAmount);
        LedgerEntry creditEntry = LedgerEntry.credit(tx, payeeWallet, transferAmount);

        assertThat(debitEntry.getEntryType()).isEqualTo(EntryType.DEBIT);
        assertThat(debitEntry.getAmount()).isEqualByComparingTo("-120.0000");
        assertThat(debitEntry.getBalanceAfter()).isEqualByComparingTo("380.0000");

        assertThat(creditEntry.getEntryType()).isEqualTo(EntryType.CREDIT);
        assertThat(creditEntry.getAmount()).isEqualByComparingTo("120.0000");
        assertThat(creditEntry.getBalanceAfter()).isEqualByComparingTo("120.0000");

        BigDecimal algebraicSum = debitEntry.getAmount().add(creditEntry.getAmount());
        assertThat(algebraicSum).isEqualByComparingTo("0.0000");
    }
}