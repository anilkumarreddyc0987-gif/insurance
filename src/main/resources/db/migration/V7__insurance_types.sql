-- Insurance TYPES (vehicle, health, life, home, travel). V6 introduced the product catalogue with vehicle products
-- only, so everything that already exists is a vehicle product or policy. V6 must stay exactly as it was applied.
ALTER TABLE insurance_products ADD COLUMN category VARCHAR(20) NOT NULL DEFAULT 'VEHICLE' AFTER code;
CREATE INDEX idx_insurance_products_category ON insurance_products (category);

ALTER TABLE policies ADD COLUMN category VARCHAR(20) NOT NULL DEFAULT 'VEHICLE' AFTER status;

-- SYNTHETIC DEMONSTRATION PRODUCTS ONLY. Benefit codes for non-vehicle types are free text.
INSERT INTO insurance_products (code, category, name, description, coverage_types, exclusions, deductible, coverage_limit, base_premium, term_months) VALUES
 ('HEALTH-ESSENTIAL','HEALTH','Health Essential','Hospital stays and outpatient consultations.','INPATIENT,OUTPATIENT',NULL,100.00,50000.00,540.00,12),
 ('HEALTH-FAMILY','HEALTH','Health Family Plus','Wider health cover including dental, optical and maternity.','INPATIENT,OUTPATIENT,DENTAL,OPTICAL,MATERNITY',NULL,150.00,120000.00,1480.00,12),
 ('LIFE-TERM','LIFE','Term Life','Lump sum on death or critical illness.','DEATH_BENEFIT,CRITICAL_ILLNESS',NULL,0.00,250000.00,310.00,12),
 ('HOME-STANDARD','HOME','Home Buildings and Contents','Buildings, contents and temporary accommodation.','BUILDINGS,CONTENTS,ALTERNATIVE_ACCOMMODATION',NULL,250.00,150000.00,410.00,12),
 ('TRAVEL-SINGLE','TRAVEL','Travel Single Trip','Medical expenses, cancellation and baggage for one trip.','MEDICAL_EXPENSES,CANCELLATION,BAGGAGE',NULL,50.00,10000.00,45.00,1);
