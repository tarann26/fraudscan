CREATE TABLE IF NOT EXISTS claims (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    vin             VARCHAR(17) NOT NULL,
    repair_cost     NUMERIC(12, 2) NOT NULL,
    days_since_loss INTEGER NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_claims_vin ON claims(vin);

CREATE TABLE IF NOT EXISTS alert_events (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id        UUID NOT NULL REFERENCES claims(id),
    severity        VARCHAR(10) NOT NULL CHECK (severity IN ('LOW','MEDIUM','HIGH')),
    composite_score INTEGER NOT NULL,
    status          VARCHAR(10) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','RESOLVED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at     TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_alerts_severity ON alert_events(severity);
CREATE INDEX IF NOT EXISTS idx_alerts_status   ON alert_events(status);

CREATE TABLE IF NOT EXISTS score_breakdowns (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_id      UUID NOT NULL REFERENCES alert_events(id),
    rule_name     VARCHAR(64) NOT NULL,
    partial_score INTEGER NOT NULL
);

-- Duplicate VIN window function query (used by DuplicateVinRule)
-- SELECT vin, COUNT(*) OVER (PARTITION BY vin ORDER BY created_at
--   RANGE BETWEEN INTERVAL '30 days' PRECEDING AND CURRENT ROW) AS vin_count_30d
-- FROM claims;
