CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       full_name VARCHAR(150) NOT NULL,
                       document VARCHAR(14) NOT NULL UNIQUE,
                       email VARCHAR(150) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE wallets (
                         id UUID PRIMARY KEY,
                         user_id UUID NOT NULL UNIQUE REFERENCES users(id),
                         balance NUMERIC(19, 4) NOT NULL DEFAULT 0.0000 CHECK (balance >= 0),
                         version BIGINT NOT NULL DEFAULT 0,
                         updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE transactions (
                              id UUID PRIMARY KEY,
                              idempotency_key UUID NOT NULL UNIQUE,
                              type VARCHAR(20) NOT NULL,
                              status VARCHAR(20) NOT NULL,
                              amount NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
                              payer_wallet_id UUID REFERENCES wallets(id),
                              payee_wallet_id UUID NOT NULL REFERENCES wallets(id),
                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ledger_entries (
                                id UUID PRIMARY KEY,
                                transaction_id UUID NOT NULL REFERENCES transactions(id),
                                wallet_id UUID NOT NULL REFERENCES wallets(id),
                                entry_type VARCHAR(10) NOT NULL,
                                amount NUMERIC(19, 4) NOT NULL,
                                balance_after NUMERIC(19, 4) NOT NULL,
                                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_payer ON transactions(payer_wallet_id);
CREATE INDEX idx_transactions_payee ON transactions(payee_wallet_id);
CREATE INDEX idx_ledger_wallet_created ON ledger_entries(wallet_id, created_at DESC);