-- Insurance product catalogue (company-designed master data). Customers are issued a policy FROM a product;
-- the product's terms are copied onto the policy so later catalogue changes never alter policies already issued.
CREATE TABLE insurance_products (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    code           VARCHAR(30)   NOT NULL,
    name           VARCHAR(100)  NOT NULL,
    description    VARCHAR(300)  NULL,
    coverage_types VARCHAR(200)  NOT NULL,
    exclusions     VARCHAR(200)  NULL,
    deductible     DECIMAL(10,2) NOT NULL DEFAULT 0,
    coverage_limit DECIMAL(12,2) NOT NULL,
    base_premium   DECIMAL(10,2) NOT NULL,
    term_months    INT           NOT NULL DEFAULT 12,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_insurance_products_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE policies ADD COLUMN product_name VARCHAR(100) NULL;

-- SYNTHETIC DEMONSTRATION PRODUCTS ONLY.
INSERT INTO insurance_products (code, name, description, coverage_types, exclusions, deductible, coverage_limit, base_premium, term_months) VALUES
 ('MOTOR-BASIC','Motor Basic','Essential cover for accidental damage and recovery.','ACCIDENT_REPAIR,TOWING','THEFT,WINDSCREEN',350.00,12000.00,450.00,12),
 ('MOTOR-STANDARD','Motor Standard','Accident, theft, recovery and roadside help.','ACCIDENT_REPAIR,THEFT,TOWING,ROADSIDE_ASSISTANCE','WINDSCREEN',250.00,20000.00,620.00,12),
 ('MOTOR-COMPREHENSIVE','Motor Comprehensive','Full cover including windscreen replacement.','ACCIDENT_REPAIR,THEFT,TOWING,ROADSIDE_ASSISTANCE,WINDSCREEN',NULL,200.00,40000.00,950.00,12),
 ('THEFT-PROTECT','Theft Protect','Theft cover with vehicle recovery.','THEFT,TOWING',NULL,300.00,15000.00,380.00,12),
 ('ROADSIDE-ASSIST','Roadside Assist','Breakdown assistance and towing only.','ROADSIDE_ASSISTANCE,TOWING',NULL,0.00,2000.00,120.00,12);
