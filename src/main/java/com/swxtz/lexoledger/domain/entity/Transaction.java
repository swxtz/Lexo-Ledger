package com.swxtz.lexoledger.domain.entity;

import com.swxtz.lexoledger.domain.enums.TransactionStatus;
import com.swxtz.lexoledger.domain.enums.TransactionType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payer_wallet_id")
    private Wallet payerWallet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payee_wallet_id", nullable = false)
    private Wallet payeeWallet;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Transaction() {
    }

    public static Transaction createDeposit(UUID idempotencyKey, Wallet payeeWallet, BigDecimal amount) {
        Transaction tx = new Transaction();
        tx.idempotencyKey = idempotencyKey;
        tx.type = TransactionType.DEPOSIT;
        tx.status = TransactionStatus.COMPLETED;
        tx.amount = amount.setScale(4, RoundingMode.HALF_EVEN);
        tx.payerWallet = null;
        tx.payeeWallet = payeeWallet;
        tx.createdAt = Instant.now();
        return tx;
    }

    public static Transaction createTransfer(UUID idempotencyKey, Wallet payerWallet, Wallet payeeWallet, BigDecimal amount) {
        Transaction tx = new Transaction();
        tx.idempotencyKey = idempotencyKey;
        tx.type = TransactionType.TRANSFER;
        tx.status = TransactionStatus.COMPLETED;
        tx.amount = amount.setScale(4, RoundingMode.HALF_EVEN);
        tx.payerWallet = payerWallet;
        tx.payeeWallet = payeeWallet;
        tx.createdAt = Instant.now();
        return tx;
    }

    public UUID getId() { return id; }
    public UUID getIdempotencyKey() { return idempotencyKey; }
    public TransactionType getType() { return type; }
    public TransactionStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public Wallet getPayerWallet() { return payerWallet; }
    public Wallet getPayeeWallet() { return payeeWallet; }
    public Instant getCreatedAt() { return createdAt; }
}