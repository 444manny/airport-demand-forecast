CREATE TABLE flight_movement (
    id                    BIGSERIAL PRIMARY KEY,
    ingested_at           TIMESTAMPTZ NOT NULL,
    source                VARCHAR(32) NOT NULL,
    airport_icao          VARCHAR(4)  NOT NULL,
    direction             VARCHAR(10) NOT NULL CHECK (direction IN ('ARRIVAL', 'DEPARTURE')),
    icao24                VARCHAR(6)  NOT NULL,
    callsign              VARCHAR(8),
    first_seen            TIMESTAMPTZ NOT NULL,
    last_seen             TIMESTAMPTZ NOT NULL,
    est_departure_airport VARCHAR(4),
    est_arrival_airport   VARCHAR(4),
    movement_time         TIMESTAMPTZ NOT NULL,
    UNIQUE (source, direction, icao24, first_seen, last_seen)
);

CREATE INDEX idx_flight_movement_airport_time
    ON flight_movement (airport_icao, movement_time);
