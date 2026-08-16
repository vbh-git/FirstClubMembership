INSERT INTO membership_plan (id, code, description, price, duration, duration_unit, active) VALUES
  (1, 'TEST_MONTHLY',   'Demo: 15s membership',    10.00,  15,  'SECONDS', TRUE),
  (2, 'TEST_QUARTERLY', 'Demo: 45s membership',    25.00,  45,  'SECONDS', TRUE),
  (3, 'MONTHLY',        'Standard monthly',        199.00, 30,  'DAYS',    TRUE),
  (4, 'QUARTERLY',      'Standard quarterly',      549.00, 90,  'DAYS',    TRUE),
  (5, 'YEARLY',         'Standard yearly',        1999.00, 365, 'DAYS',    TRUE),
  (6, 'TEST_YEARLY',    'Demo: 600s membership',  50.00,   600, 'SECONDS', TRUE);
ALTER TABLE membership_plan ALTER COLUMN id RESTART WITH 100;

INSERT INTO membership_tier (id, code, description, level) VALUES
  (1, 'SILVER',   'Entry tier', 1),
  (2, 'GOLD',     'Mid tier',   2),
  (3, 'PLATINUM', 'Top tier',   3);
ALTER TABLE membership_tier ALTER COLUMN id RESTART WITH 100;

INSERT INTO benefit (id, code, description) VALUES
  (1, 'FREE_DELIVERY',   'Free delivery above min order'),
  (2, 'DISCOUNT',        'Percent discount'),
  (3, 'EXCLUSIVE_DEALS', 'Access to exclusive deals'),
  (4, 'PRIORITY_SUPPORT','Priority customer support');
ALTER TABLE benefit ALTER COLUMN id RESTART WITH 100;

INSERT INTO plan_tier_benefit (plan_id, tier_id, benefit_id, config) VALUES
  (1, 1, 1, JSON '{"type":"FREE_ABOVE","minOrderAmount":100}'),
  (1, 1, 2, JSON '{"type":"PERCENT","amount":5}'),
  (1, 2, 2, JSON '{"type":"PERCENT","amount":10}'),
  (2, 3, 2, JSON '{"type":"PERCENT","amount":15}'),
  (2, 3, 4, JSON '{"type":"FLAG","enabled":true}'),
  (5, 1, 1, JSON '{"type":"FREE_ABOVE","minOrderAmount":500}'),
  (5, 2, 2, JSON '{"type":"PERCENT","amount":10}'),
  (5, 3, 2, JSON '{"type":"PERCENT","amount":15}'),
  (6, 1, 1, JSON '{"type":"FREE_ABOVE","minOrderAmount":100}'),
  (6, 1, 2, JSON '{"type":"PERCENT","amount":5}'),
  (6, 2, 2, JSON '{"type":"PERCENT","amount":10}'),
  (6, 2, 3, JSON '{"type":"DEAL_BUNDLE","dealCount":3,"validSeconds":600}'),
  (6, 3, 2, JSON '{"type":"PERCENT","amount":15}'),
  (6, 3, 4, JSON '{"type":"FLAG","enabled":true}'),
  (6, 3, 3, JSON '{"type":"DEAL_BUNDLE","dealCount":5,"validSeconds":600}');

INSERT INTO tier_criteria (tier_id, criteria_type, threshold_value, threshold_text, "window", window_unit) VALUES
  (2, 'ORDER_COUNT',               3,      NULL,  30,     'SECONDS'),
  (2, 'TOTAL_ORDER_VALUE_MONTHLY', 5000,   NULL,  30,     'SECONDS'),
  (2, 'COHORT',                    NULL,   'VIP', NULL,   NULL),
  (3, 'ORDER_COUNT',               5,      NULL,  30,     'SECONDS'),
  (3, 'TOTAL_ORDER_VALUE_MONTHLY', 10000,  NULL,  30,     'SECONDS');
