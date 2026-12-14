CREATE TABLE account (
    id          uuid PRIMARY KEY,
    name        varchar(100)   NOT NULL,
    currency    varchar(3)     NOT NULL,
    type        varchar(20)    NOT NULL,
    balance     numeric(19, 4) NOT NULL DEFAULT 0,
    held        numeric(19, 4) NOT NULL DEFAULT 0,
    created_at  timestamptz    NOT NULL,
    version     bigint         NOT NULL DEFAULT 0,
    CONSTRAINT ck_account_held_not_negative CHECK (held >= 0),
    CONSTRAINT ck_account_customer_funded CHECK (type <> 'CUSTOMER' OR balance - held >= 0)
);

CREATE TABLE transfer (
    id                uuid PRIMARY KEY,
    idempotency_key   varchar(120)   NOT NULL,
    request_hash      varchar(64)    NOT NULL,
    debit_account_id  uuid           NOT NULL REFERENCES account (id),
    credit_account_id uuid           NOT NULL REFERENCES account (id),
    amount            numeric(19, 4) NOT NULL,
    currency          varchar(3)     NOT NULL,
    reference         varchar(140),
    hold_id           uuid,
    created_at        timestamptz    NOT NULL,
    CONSTRAINT uq_transfer_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT ck_transfer_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_transfer_different_accounts CHECK (debit_account_id <> credit_account_id)
);

CREATE TABLE posting (
    id          uuid PRIMARY KEY,
    transfer_id uuid           NOT NULL REFERENCES transfer (id),
    account_id  uuid           NOT NULL REFERENCES account (id),
    amount      numeric(19, 4) NOT NULL,
    currency    varchar(3)     NOT NULL,
    created_at  timestamptz    NOT NULL
);

CREATE INDEX idx_posting_account_created ON posting (account_id, created_at DESC);
CREATE INDEX idx_posting_transfer ON posting (transfer_id);

CREATE TABLE account_hold (
    id          uuid PRIMARY KEY,
    account_id  uuid           NOT NULL REFERENCES account (id),
    amount      numeric(19, 4) NOT NULL,
    currency    varchar(3)     NOT NULL,
    status      varchar(20)    NOT NULL,
    transfer_id uuid REFERENCES transfer (id),
    created_at  timestamptz    NOT NULL,
    closed_at   timestamptz,
    version     bigint         NOT NULL DEFAULT 0,
    CONSTRAINT ck_account_hold_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_account_hold_account_status ON account_hold (account_id, status);
