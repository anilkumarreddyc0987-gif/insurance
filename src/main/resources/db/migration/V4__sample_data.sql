-- SYNTHETIC DEMONSTRATION DATA ONLY. Every name, number, address and e-mail below is fictional
-- (07700 900xxx is a reserved drama range; example.com is a reserved domain).
-- Dates are relative to the day the migration runs so the demo always looks current.

INSERT INTO customers (customer_number, first_name, last_name, mobile, email, address_line, city, postal_code) VALUES
 ('CUST-1001','Avery','Testwood','07700 900101','avery.testwood@example.com','1 Sample Street','Leeds','LS1 1AA'),
 ('CUST-1002','Jordan','Demoson','07700 900102','jordan.demoson@example.com','2 Example Road','Manchester','M1 1AA'),
 ('CUST-1003','Morgan','Placeholder','07700 900103','morgan.placeholder@example.com','3 Fictional Avenue','Birmingham','B1 1AA'),
 ('CUST-1004','Riley','Samplefield','07700 900104','riley.samplefield@example.com','4 Mock Lane','Bristol','BS1 1AA'),
 ('CUST-1005','Casey','Dummyhurst','07700 900105','casey.dummyhurst@example.com','5 Test Close','London','E1 1AA'),
 ('CUST-1006','Taylor','Exampleby','07700 900106','taylor.exampleby@example.com','6 Demo Gardens','Leeds','LS2 2BB'),
 ('CUST-1007','Jamie','Mockford','07700 900107','jamie.mockford@example.com','7 Trial Way','Sheffield','S1 1AA'),
 ('CUST-1008','Sam','Fakeman','07700 900108','sam.fakeman@example.com','8 Sandbox Drive','Manchester','M2 2BB');

INSERT INTO vehicles (customer_id, registration_number, make, model, manufacture_year, colour)
SELECT c.id, v.reg, v.make, v.model, v.yr, v.colour FROM (
  SELECT 'CUST-1001' cn,'AB21 CDE' reg,'Ford' make,'Focus' model,2021 yr,'Blue' colour UNION ALL
  SELECT 'CUST-1001','AB19 XYZ','Vauxhall','Corsa',2019,'Red' UNION ALL
  SELECT 'CUST-1002','CD22 FGH','Toyota','Yaris',2022,'White' UNION ALL
  SELECT 'CUST-1003','EF20 JKL','Volkswagen','Golf',2020,'Black' UNION ALL
  SELECT 'CUST-1004','GH18 MNO','Nissan','Qashqai',2018,'Grey' UNION ALL
  SELECT 'CUST-1005','JK23 PQR','Tesla','Model 3',2023,'Silver' UNION ALL
  SELECT 'CUST-1006','LM17 STU','Honda','Civic',2017,'Green' UNION ALL
  SELECT 'CUST-1007','NP21 VWX','Kia','Sportage',2021,'Blue' UNION ALL
  SELECT 'CUST-1008','RS16 YZA','BMW','1 Series',2016,'Black'
) v JOIN customers c ON c.customer_number = v.cn;

INSERT INTO policies (policy_number, customer_id, status, start_date, expiry_date, premium_amount, payment_status,
                      coverage_types, exclusions, deductible, coverage_limit)
SELECT p.pn, c.id, p.st, p.sd, p.ed, p.prem, p.pay, p.cov, p.exc, p.ded, p.lim FROM (
  SELECT 'POL-2001' pn,'CUST-1001' cn,'ACTIVE' st,DATE_SUB(CURDATE(),INTERVAL 200 DAY) sd,DATE_ADD(CURDATE(),INTERVAL 165 DAY) ed,640.00 prem,'PAID' pay,'ACCIDENT_REPAIR,THEFT,TOWING,ROADSIDE_ASSISTANCE,WINDSCREEN' cov,NULL exc,250.00 ded,25000.00 lim UNION ALL
  SELECT 'POL-2002','CUST-1002','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 100 DAY),DATE_ADD(CURDATE(),INTERVAL 265 DAY),480.00,'PAID','ACCIDENT_REPAIR,TOWING,ROADSIDE_ASSISTANCE',NULL,300.00,18000.00 UNION ALL
  SELECT 'POL-2003','CUST-1003','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 340 DAY),DATE_ADD(CURDATE(),INTERVAL 20 DAY),720.00,'PAID','ACCIDENT_REPAIR,THEFT,TOWING','WINDSCREEN',400.00,22000.00 UNION ALL
  SELECT 'POL-2004','CUST-1004','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 60 DAY),DATE_ADD(CURDATE(),INTERVAL 305 DAY),560.00,'OVERDUE','ACCIDENT_REPAIR,TOWING',NULL,350.00,15000.00 UNION ALL
  SELECT 'POL-2005','CUST-1005','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 30 DAY),DATE_ADD(CURDATE(),INTERVAL 335 DAY),980.00,'PENDING','ACCIDENT_REPAIR,THEFT,TOWING,ROADSIDE_ASSISTANCE,WINDSCREEN',NULL,200.00,40000.00 UNION ALL
  SELECT 'POL-2006','CUST-1006','EXPIRED',DATE_SUB(CURDATE(),INTERVAL 400 DAY),DATE_SUB(CURDATE(),INTERVAL 35 DAY),450.00,'PAID','ACCIDENT_REPAIR,TOWING',NULL,300.00,12000.00 UNION ALL
  SELECT 'POL-2007','CUST-1007','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 150 DAY),DATE_ADD(CURDATE(),INTERVAL 215 DAY),610.00,'PAID','ACCIDENT_REPAIR,THEFT,TOWING,ROADSIDE_ASSISTANCE',NULL,250.00,20000.00 UNION ALL
  SELECT 'POL-2008','CUST-1008','CANCELLED',DATE_SUB(CURDATE(),INTERVAL 250 DAY),DATE_ADD(CURDATE(),INTERVAL 115 DAY),520.00,'PAID','ACCIDENT_REPAIR',NULL,300.00,10000.00 UNION ALL
  SELECT 'POL-2009','CUST-1001','ACTIVE',DATE_SUB(CURDATE(),INTERVAL 90 DAY),DATE_ADD(CURDATE(),INTERVAL 275 DAY),390.00,'PAID','ACCIDENT_REPAIR,TOWING',NULL,300.00,14000.00
) p JOIN customers c ON c.customer_number = p.cn;

INSERT INTO policy_vehicles (policy_id, vehicle_id)
SELECT p.id, v.id FROM (
  SELECT 'POL-2001' pn,'AB21 CDE' reg UNION ALL SELECT 'POL-2009','AB19 XYZ' UNION ALL
  SELECT 'POL-2002','CD22 FGH' UNION ALL SELECT 'POL-2003','EF20 JKL' UNION ALL
  SELECT 'POL-2004','GH18 MNO' UNION ALL SELECT 'POL-2005','JK23 PQR' UNION ALL
  SELECT 'POL-2006','LM17 STU' UNION ALL SELECT 'POL-2007','NP21 VWX' UNION ALL
  SELECT 'POL-2008','RS16 YZA'
) m JOIN policies p ON p.policy_number = m.pn JOIN vehicles v ON v.registration_number = m.reg;

INSERT INTO claims (claim_number, customer_id, policy_id, vehicle_id, incident_date, description,
                    requested_amount, approved_amount, status)
SELECT k.cn, c.id, p.id, v.id, k.idt, k.descr, k.req, k.appr, k.st FROM (
  SELECT 'CLM-000001' cn,'POL-2001' pn,'AB21 CDE' reg,DATE_SUB(CURDATE(),INTERVAL 12 DAY) idt,'Rear bumper damaged in a car park collision.' descr,1450.00 req,NULL appr,'SUBMITTED' st UNION ALL
  SELECT 'CLM-000002','POL-2002','CD22 FGH',DATE_SUB(CURDATE(),INTERVAL 25 DAY),'Front wing scratched by a passing vehicle.',820.00,NULL,'UNDER_REVIEW' UNION ALL
  SELECT 'CLM-000003','POL-2003','EF20 JKL',DATE_SUB(CURDATE(),INTERVAL 40 DAY),'Side mirror and door panel damage.',1100.00,1000.00,'APPROVED' UNION ALL
  SELECT 'CLM-000004','POL-2007','NP21 VWX',DATE_SUB(CURDATE(),INTERVAL 60 DAY),'Vehicle towed after engine failure.',350.00,350.00,'SETTLED' UNION ALL
  SELECT 'CLM-000005','POL-2004','GH18 MNO',DATE_SUB(CURDATE(),INTERVAL 18 DAY),'Collision at a junction; photos requested.',2300.00,NULL,'ADDITIONAL_INFORMATION_REQUIRED' UNION ALL
  SELECT 'CLM-000006','POL-2005','JK23 PQR',DATE_SUB(CURDATE(),INTERVAL 8 DAY),'Cracked rear windscreen.',600.00,NULL,'REJECTED'
) k JOIN policies p ON p.policy_number = k.pn
    JOIN customers c ON c.id = p.customer_id
    JOIN vehicles v ON v.registration_number = k.reg;

INSERT INTO claim_status_history (claim_id, from_status, to_status, changed_by, remarks)
SELECT id, NULL, 'SUBMITTED', 'system', 'Claim registered (sample data)' FROM claims;
INSERT INTO claim_status_history (claim_id, from_status, to_status, changed_by, remarks)
SELECT id, 'SUBMITTED', status, 'system', 'Sample status progression' FROM claims WHERE status <> 'SUBMITTED';

INSERT INTO providers (name, category, address_line, city, postal_code, phone, email, working_hours, in_network) VALUES
 ('Northside Repair Centre','REPAIR_SHOP','10 Workshop Row','Leeds','LS1 2AA','0113 496 0101','info@northside.example.com','Mon-Fri 08:00-18:00',TRUE),
 ('Pennine Authorised Service','AUTHORISED_SERVICE_CENTRE','22 Motor Park','Manchester','M1 3BB','0161 496 0102','service@pennine.example.com','Mon-Sat 08:00-17:30',TRUE),
 ('RapidTow 24','TOWING','Unit 4 Depot Road','Birmingham','B2 4CC','0121 496 0103','dispatch@rapidtow.example.com','24 hours',TRUE),
 ('RoadHelp Assist','ROADSIDE_ASSISTANCE','5 Breakdown Street','Bristol','BS2 5DD','0117 496 0104','help@roadhelp.example.com','24 hours',TRUE),
 ('City Auto Repairs','REPAIR_SHOP','88 High Street','London','E1 6EE','020 7946 0105','hello@cityauto.example.com','Mon-Fri 09:00-17:00',FALSE),
 ('Steel City Towing','TOWING','Yard 2 Foundry Lane','Sheffield','S1 7FF','0114 496 0106','tow@steelcity.example.com','24 hours',TRUE),
 ('Leeds Authorised Motors','AUTHORISED_SERVICE_CENTRE','31 Dealer Drive','Leeds','LS2 8GG','0113 496 0107','sales@leedsmotors.example.com','Mon-Sat 08:30-18:00',TRUE),
 ('Manchester Roadside Rescue','ROADSIDE_ASSISTANCE','9 Rescue Road','Manchester','M2 9HH','0161 496 0108','rescue@mcrroadside.example.com','24 hours',FALSE);

INSERT INTO interactions (reference_number, customer_id, channel, category, status, subject, concern, follow_up_date, resolution, created_by)
SELECT i.rn, c.id, i.ch, i.cat, i.st, i.subj, i.concern, i.fu, i.res, 'system' FROM (
  SELECT 'INT-000001' rn,'CUST-1001' cn,'PHONE' ch,'CLAIM_STATUS' cat,'OPEN' st,'Asking about claim progress' subj,'Customer wants an update on the bumper repair claim.' concern,DATE_ADD(CURDATE(),INTERVAL 2 DAY) fu,NULL res UNION ALL
  SELECT 'INT-000002','CUST-1002','EMAIL','PAYMENT_QUERY','IN_PROGRESS','Direct debit date query','Customer asked to move the monthly payment date.',DATE_ADD(CURDATE(),INTERVAL 5 DAY),NULL UNION ALL
  SELECT 'INT-000003','CUST-1003','WEB','RENEWAL','WAITING_FOR_CUSTOMER','Renewal quotation','Renewal quote sent; waiting for the customer to confirm.',DATE_ADD(CURDATE(),INTERVAL 7 DAY),NULL UNION ALL
  SELECT 'INT-000004','CUST-1004','PHONE','COMPLAINT','ESCALATED','Delay in claim handling','Customer unhappy about the wait for a decision.',DATE_ADD(CURDATE(),INTERVAL 1 DAY),NULL UNION ALL
  SELECT 'INT-000005','CUST-1005','CHAT','POLICY_QUERY','RESOLVED','Coverage question','Asked whether windscreen damage is covered.',NULL,'Confirmed windscreen cover applies under the policy terms.' UNION ALL
  SELECT 'INT-000006','CUST-1006','PHONE','RENEWAL','CLOSED','Expired policy','Customer called about an expired policy.',NULL,'Customer decided not to renew.' UNION ALL
  SELECT 'INT-000007','CUST-1007','PHONE','VEHICLE_BREAKDOWN','RESOLVED','Breakdown on motorway','Vehicle broke down; tow arranged.',NULL,'Towing provider dispatched and vehicle recovered.' UNION ALL
  SELECT 'INT-000008','CUST-1008','OTHER','GENERAL_ENQUIRY','OPEN','General enquiry','Customer asked how to update contact details.',DATE_ADD(CURDATE(),INTERVAL 3 DAY),NULL
) i JOIN customers c ON c.customer_number = i.cn;

INSERT INTO interaction_status_history (interaction_id, from_status, to_status, changed_by, note)
SELECT id, NULL, status, 'system', 'Interaction recorded (sample data)' FROM interactions;

INSERT INTO interaction_comments (interaction_id, author, comment_text)
SELECT id, 'system', 'Initial note added (sample data).' FROM interactions WHERE status IN ('OPEN','IN_PROGRESS','ESCALATED');
