CREATE TABLE terminal (
    id   SMALLINT PRIMARY KEY,
    code VARCHAR(8)  NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL
);

INSERT INTO terminal (id, code, name) VALUES
    (1, 'T1', 'Terminal 1'),
    (2, 'T2', 'Terminal 2');

-- One row per flight per ingestion run. Snapshots are never overwritten,
-- so delay history can be used as training data later.
CREATE TABLE flight_snapshot (
    id              BIGSERIAL PRIMARY KEY,
    ingested_at     TIMESTAMPTZ NOT NULL,
    source          VARCHAR(32) NOT NULL,
    flight_number   VARCHAR(16) NOT NULL,
    airline_code    VARCHAR(8),
    direction       VARCHAR(10) NOT NULL CHECK (direction IN ('ARRIVAL', 'DEPARTURE')),
    terminal_id     SMALLINT REFERENCES terminal (id),
    scheduled_time  TIMESTAMPTZ NOT NULL,
    estimated_time  TIMESTAMPTZ,
    status          VARCHAR(32),
    passenger_est   INTEGER,
    raw_payload     JSONB
);

CREATE INDEX idx_flight_snapshot_terminal_scheduled
    ON flight_snapshot (terminal_id, scheduled_time);
CREATE INDEX idx_flight_snapshot_ingested_at
    ON flight_snapshot (ingested_at);