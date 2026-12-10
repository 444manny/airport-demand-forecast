ALTER TABLE flight_movement
    ALTER COLUMN airport_icao          TYPE VARCHAR(16),
    ALTER COLUMN est_departure_airport TYPE VARCHAR(16),
    ALTER COLUMN est_arrival_airport   TYPE VARCHAR(16),
    ALTER COLUMN callsign              TYPE VARCHAR(16),
    ALTER COLUMN icao24                TYPE VARCHAR(16);
