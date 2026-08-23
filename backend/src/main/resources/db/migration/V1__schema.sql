-- ---------------------------------------------------------------------------
-- V1 — Schema inicial do CRM de venda de carros
--
-- Decisoes (ver docs/06-premissas-e-decisoes.md):
--  * Enums modelados como VARCHAR + CHECK, nao como tipo ENUM do Postgres.
--    Motivo: ALTER TYPE ... ADD VALUE nao roda dentro de transacao, o que
--    complica migrations futuras. CHECK e trivial de evoluir.
--  * IDs em UUID gerados pela aplicacao (evita enumeracao sequencial de IDs).
--  * created_at / updated_at em TIMESTAMPTZ, preenchidos pela auditoria do JPA.
-- ---------------------------------------------------------------------------

-- --- Usuarios (D1: autenticacao JWT) ---------------------------------------
CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(160) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    name          VARCHAR(120) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX ux_users_email ON users (LOWER(email));

-- --- Veiculos ---------------------------------------------------------------
CREATE TABLE vehicles (
    id         UUID          PRIMARY KEY,
    brand      VARCHAR(60)   NOT NULL,
    model      VARCHAR(80)   NOT NULL,
    model_year INTEGER       NOT NULL,
    price      NUMERIC(12,2) NOT NULL,
    color      VARCHAR(40)   NOT NULL,
    mileage    INTEGER       NOT NULL,
    status     VARCHAR(20)   NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL,

    CONSTRAINT ck_vehicles_status     CHECK (status IN ('AVAILABLE', 'RESERVED', 'SOLD')),
    CONSTRAINT ck_vehicles_model_year CHECK (model_year BETWEEN 1900 AND 2100),
    CONSTRAINT ck_vehicles_price      CHECK (price >= 0),
    CONSTRAINT ck_vehicles_mileage    CHECK (mileage >= 0)
);

CREATE INDEX ix_vehicles_status ON vehicles (status);
CREATE INDEX ix_vehicles_brand_model ON vehicles (LOWER(brand), LOWER(model));
CREATE INDEX ix_vehicles_price ON vehicles (price);

-- --- Clientes ---------------------------------------------------------------
CREATE TABLE customers (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    main_interest VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,

    CONSTRAINT ck_customers_main_interest CHECK (
        main_interest IN ('SUV', 'HATCH', 'SEDAN', 'UTILITY', 'USED_CAR', 'NEW_CAR')
    )
);

-- Premissa: e-mail de cliente e unico (case-insensitive).
CREATE UNIQUE INDEX ux_customers_email ON customers (LOWER(email));
CREATE INDEX ix_customers_name ON customers (LOWER(name));
CREATE INDEX ix_customers_main_interest ON customers (main_interest);

-- --- Oportunidades ----------------------------------------------------------
CREATE TABLE opportunities (
    id             UUID          PRIMARY KEY,
    customer_id    UUID          NOT NULL,
    vehicle_id     UUID          NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    proposed_value NUMERIC(12,2) NOT NULL,
    notes          TEXT,
    created_at     TIMESTAMPTZ   NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL,

    CONSTRAINT fk_opportunities_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_opportunities_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE RESTRICT,
    CONSTRAINT ck_opportunities_status CHECK (
        status IN ('NEW_LEAD', 'IN_NEGOTIATION', 'PROPOSAL_SENT', 'SOLD', 'LOST')
    ),
    CONSTRAINT ck_opportunities_proposed_value CHECK (proposed_value >= 0),
    CONSTRAINT ck_opportunities_notes_length   CHECK (notes IS NULL OR LENGTH(notes) <= 2000)
);

CREATE INDEX ix_opportunities_status ON opportunities (status);
CREATE INDEX ix_opportunities_customer ON opportunities (customer_id);
CREATE INDEX ix_opportunities_vehicle ON opportunities (vehicle_id);
