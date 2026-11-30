package com.swxtz.lexoledger.domain.entity;

import com.swxtz.lexoledger.domain.enums.EntryType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private EntryType entryType;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 4)
    private BigDecimal balanceAfter;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntry() {
    }

    public static LedgerEntry debit(Transaction transaction, Wallet wallet, BigDecimal amount) {
        LedgerEntry entry = new LedgerEntry();
        entry.transaction = transaction;
        entry.wallet = wallet;
        entry.entryType = EntryType.DEBIT;
        entry.amount = amount.negate().setScale(4, RoundingMode.HALF_EVEN);
        entry.balanceAfter = wallet.getBalance();
        entry.createdAt = Instant.now();
        return entry;
    }

    public static LedgerEntry credit(Transaction transaction, Wallet wallet, BigDecimal amount) {
        LedgerEntry entry = new LedgerEntry();
        entry.transaction = transaction;
        entry.wallet = wallet;
        entry.entryType = EntryType.CREDIT;
        entry.amount = amount.setScale(4, RoundingMode.HALF_EVEN);
        entry.balanceAfter = wallet.getBalance();
        entry.createdAt = Instant.now();
        return entry;
    }

    public UUID getId() { return id; }
    public Transaction getTransaction() { return transaction; }
    public Wallet getWallet() { return wallet; }
    public EntryType getEntryType() { return entryType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public Instant getCreatedAt() { return createdAt; }
}