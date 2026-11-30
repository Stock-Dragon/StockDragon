CREATE TABLE financial_instrument (
    id              UUID          PRIMARY KEY,
    created_at      TIMESTAMP     NOT NULL,
    updated_at      TIMESTAMP     NOT NULL,
    symbol          VARCHAR(32)   NOT NULL UNIQUE,
    name            VARCHAR(255)  NOT NULL,
    isin            VARCHAR(12),
    type_slug       VARCHAR(32)   NOT NULL,
    country_symbol  VARCHAR(8),
    stock_market    VARCHAR(64),
    currency_code   VARCHAR(3)    NOT NULL,
    logo_file_id    VARCHAR(255)
);

CREATE TABLE user_wallet (
    id          UUID       PRIMARY KEY,
    created_at  TIMESTAMP  NOT NULL,
    updated_at  TIMESTAMP  NOT NULL,
    user_id     UUID       NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE position (
    id                       UUID            PRIMARY KEY,
    created_at               TIMESTAMP       NOT NULL,
    updated_at               TIMESTAMP       NOT NULL,
    user_wallet_id           UUID            NOT NULL REFERENCES user_wallet (id) ON DELETE CASCADE,
    financial_instrument_id  UUID            NOT NULL REFERENCES financial_instrument (id),
    quantity                 NUMERIC(19, 6)  NOT NULL,
    UNIQUE (user_wallet_id, financial_instrument_id)
);

CREATE INDEX idx_position_financial_instrument ON position (financial_instrument_id);
