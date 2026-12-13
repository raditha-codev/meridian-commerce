-- Baseline regional tax rates
INSERT INTO tax_rates (id, region_code, region_name, rate, active, created_at, updated_at)
VALUES (100, 'US-CA', 'California', 0.0825, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO tax_rates (id, region_code, region_name, rate, active, created_at, updated_at)
VALUES (101, 'US-NY', 'New York', 0.08875, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO tax_rates (id, region_code, region_name, rate, active, created_at, updated_at)
VALUES (102, 'US-OR', 'Oregon', 0.0000, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO tax_rates (id, region_code, region_name, rate, active, created_at, updated_at)
VALUES (103, 'LK-WP', 'Western Province', 0.1800, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
