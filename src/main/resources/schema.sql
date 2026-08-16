CREATE TABLE IF NOT EXISTS users (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(100) NOT NULL,
  email       VARCHAR(255) NOT NULL UNIQUE,
  cohort      VARCHAR(50),
  created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS membership_plan (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  code          VARCHAR(30) NOT NULL UNIQUE,
  description   VARCHAR(100),
  price         DECIMAL(10,2) NOT NULL,
  duration      INT NOT NULL,
  duration_unit VARCHAR(10) NOT NULL DEFAULT 'DAYS',
  active        BOOLEAN DEFAULT TRUE,
  created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS membership_tier (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  code        VARCHAR(30) NOT NULL UNIQUE,
  description VARCHAR(100),
  level       INT NOT NULL,
  created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS benefit (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  code        VARCHAR(50) NOT NULL UNIQUE,
  description VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS plan_tier_benefit (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  plan_id     BIGINT NOT NULL,
  tier_id     BIGINT NOT NULL,
  benefit_id  BIGINT NOT NULL,
  config      JSON NOT NULL DEFAULT '{}',
  CONSTRAINT fk_ptb_plan    FOREIGN KEY (plan_id)    REFERENCES membership_plan(id),
  CONSTRAINT fk_ptb_tier    FOREIGN KEY (tier_id)    REFERENCES membership_tier(id),
  CONSTRAINT fk_ptb_benefit FOREIGN KEY (benefit_id) REFERENCES benefit(id),
  CONSTRAINT uq_ptb UNIQUE (plan_id, tier_id, benefit_id)
);

CREATE TABLE IF NOT EXISTS tier_criteria (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  tier_id        BIGINT NOT NULL,
  criteria_type  VARCHAR(50) NOT NULL,
  threshold_value DECIMAL(20,2),
  threshold_text VARCHAR(100),
  "window"         INT,
  window_unit    VARCHAR(10),
  CONSTRAINT fk_tc_tier FOREIGN KEY (tier_id) REFERENCES membership_tier(id)
);

CREATE TABLE IF NOT EXISTS memberships (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT NOT NULL,
  plan_id         BIGINT NOT NULL,
  tier_id         BIGINT NOT NULL,
  status          VARCHAR(20) NOT NULL,
  active_user     BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN user_id END),
  start_date      TIMESTAMP NOT NULL,
  end_date        TIMESTAMP NOT NULL,
  idempotency_key VARCHAR(64),
  version         BIGINT DEFAULT 0,
  created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_m_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_m_plan FOREIGN KEY (plan_id) REFERENCES membership_plan(id),
  CONSTRAINT fk_m_tier FOREIGN KEY (tier_id) REFERENCES membership_tier(id),
  CONSTRAINT uq_memberships_key UNIQUE (idempotency_key)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_memberships_active_user
  ON memberships (active_user);

CREATE TABLE IF NOT EXISTS orders (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT NOT NULL,
  total_amount    DECIMAL(10,2) NOT NULL,
  status          VARCHAR(20) NOT NULL,
  idempotency_key VARCHAR(64),
  order_date      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_o_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT uq_orders_key UNIQUE (idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_orders_user_date ON orders (user_id, order_date);
