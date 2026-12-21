-- Phase 1 baseline: proves Flyway + MySQL connectivity.
-- The real schema (customers, policies, claims ...) arrives in Phase 2 as V2__*.sql
CREATE TABLE app_info (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    info_key    VARCHAR(100) NOT NULL,
    info_value  VARCHAR(255) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_info_key UNIQUE (info_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO app_info (info_key, info_value) VALUES ('schema.baseline', 'phase-1');
