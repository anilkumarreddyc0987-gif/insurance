-- Core business schema: customers, policies, vehicles, claims, providers, interactions, audit.
-- Enumerations are stored as VARCHAR and mapped with @Enumerated(EnumType.STRING).

CREATE TABLE customers (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    customer_number VARCHAR(20)  NOT NULL,
    first_name      VARCHAR(60)  NOT NULL,
    last_name       VARCHAR(60)  NOT NULL,
    mobile          VARCHAR(20)  NOT NULL,
    email           VARCHAR(150) NOT NULL,
    address_line    VARCHAR(200) NOT NULL,
    city            VARCHAR(80)  NOT NULL,
    postal_code     VARCHAR(12)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_customers_number UNIQUE (customer_number),
    INDEX idx_customers_name (last_name, first_name),
    INDEX idx_customers_mobile (mobile),
    INDEX idx_customers_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE vehicles (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    customer_id        BIGINT      NOT NULL,
    registration_number VARCHAR(15) NOT NULL,
    make               VARCHAR(50) NOT NULL,
    model              VARCHAR(50) NOT NULL,
    manufacture_year   INT         NOT NULL,
    colour             VARCHAR(30) NULL,
    created_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicles_registration UNIQUE (registration_number),
    CONSTRAINT fk_vehicles_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE policies (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    policy_number   VARCHAR(30)   NOT NULL,
    customer_id     BIGINT        NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    start_date      DATE          NOT NULL,
    expiry_date     DATE          NOT NULL,
    premium_amount  DECIMAL(10,2) NOT NULL,
    payment_status  VARCHAR(20)   NOT NULL,
    coverage_types  VARCHAR(200)  NOT NULL,
    exclusions      VARCHAR(200)  NULL,
    deductible      DECIMAL(10,2) NOT NULL DEFAULT 0,
    coverage_limit  DECIMAL(12,2) NOT NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_policies_number UNIQUE (policy_number),
    CONSTRAINT fk_policies_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    INDEX idx_policies_status (status),
    INDEX idx_policies_expiry (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE policy_vehicles (
    policy_id  BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    PRIMARY KEY (policy_id, vehicle_id),
    CONSTRAINT fk_pv_policy  FOREIGN KEY (policy_id)  REFERENCES policies (id) ON DELETE CASCADE,
    CONSTRAINT fk_pv_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE claims (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    claim_number     VARCHAR(30)   NOT NULL,
    customer_id      BIGINT        NOT NULL,
    policy_id        BIGINT        NOT NULL,
    vehicle_id       BIGINT        NOT NULL,
    incident_date    DATE          NOT NULL,
    description      VARCHAR(2000) NOT NULL,
    requested_amount DECIMAL(12,2) NOT NULL,
    approved_amount  DECIMAL(12,2) NULL,
    status           VARCHAR(40)   NOT NULL,
    assigned_to_id   BIGINT        NULL,
    internal_remarks TEXT          NULL,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_claims_number UNIQUE (claim_number),
    CONSTRAINT fk_claims_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_claims_policy   FOREIGN KEY (policy_id)   REFERENCES policies (id),
    CONSTRAINT fk_claims_vehicle  FOREIGN KEY (vehicle_id)  REFERENCES vehicles (id),
    CONSTRAINT fk_claims_assignee FOREIGN KEY (assigned_to_id) REFERENCES users (id),
    INDEX idx_claims_status (status),
    INDEX idx_claims_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE claim_documents (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    claim_id          BIGINT       NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename   VARCHAR(100) NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    uploaded_by       VARCHAR(50)  NOT NULL,
    uploaded_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_claim_documents_stored UNIQUE (stored_filename),
    CONSTRAINT fk_claim_documents_claim FOREIGN KEY (claim_id) REFERENCES claims (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE claim_status_history (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    claim_id    BIGINT       NOT NULL,
    from_status VARCHAR(40)  NULL,
    to_status   VARCHAR(40)  NOT NULL,
    changed_by  VARCHAR(50)  NOT NULL,
    remarks     VARCHAR(1000) NULL,
    changed_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_claim_history_claim FOREIGN KEY (claim_id) REFERENCES claims (id) ON DELETE CASCADE,
    INDEX idx_claim_history_claim (claim_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE providers (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(120) NOT NULL,
    category      VARCHAR(40)  NOT NULL,
    address_line  VARCHAR(200) NOT NULL,
    city          VARCHAR(80)  NOT NULL,
    postal_code   VARCHAR(12)  NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    email         VARCHAR(150) NULL,
    working_hours VARCHAR(120) NOT NULL,
    in_network    BOOLEAN      NOT NULL DEFAULT TRUE,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_providers_city (city),
    INDEX idx_providers_postal (postal_code),
    INDEX idx_providers_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE interactions (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    reference_number VARCHAR(30)   NOT NULL,
    customer_id      BIGINT        NOT NULL,
    channel          VARCHAR(20)   NOT NULL,
    category         VARCHAR(30)   NOT NULL,
    status           VARCHAR(30)   NOT NULL,
    subject          VARCHAR(150)  NOT NULL,
    concern          VARCHAR(2000) NOT NULL,
    assigned_to_id   BIGINT        NULL,
    follow_up_date   DATE          NULL,
    resolution       VARCHAR(2000) NULL,
    created_by       VARCHAR(50)   NOT NULL,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_interactions_ref UNIQUE (reference_number),
    CONSTRAINT fk_interactions_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_interactions_assignee FOREIGN KEY (assigned_to_id) REFERENCES users (id),
    INDEX idx_interactions_status (status),
    INDEX idx_interactions_followup (follow_up_date),
    INDEX idx_interactions_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE interaction_comments (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    interaction_id BIGINT        NOT NULL,
    author         VARCHAR(50)   NOT NULL,
    comment_text   VARCHAR(2000) NOT NULL,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_icomments_interaction FOREIGN KEY (interaction_id) REFERENCES interactions (id) ON DELETE CASCADE,
    INDEX idx_icomments_interaction (interaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE interaction_status_history (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    interaction_id BIGINT        NOT NULL,
    from_status    VARCHAR(30)   NULL,
    to_status      VARCHAR(30)   NOT NULL,
    changed_by     VARCHAR(50)   NOT NULL,
    note           VARCHAR(1000) NULL,
    changed_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_ihistory_interaction FOREIGN KEY (interaction_id) REFERENCES interactions (id) ON DELETE CASCADE,
    INDEX idx_ihistory_interaction (interaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE audit_logs (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)   NOT NULL,
    action      VARCHAR(60)   NOT NULL,
    entity_type VARCHAR(40)   NULL,
    entity_id   VARCHAR(40)   NULL,
    details     VARCHAR(500)  NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
